import { useEffect, useState } from 'react'
import { Plus, Eye, Trash2, CalendarClock } from 'lucide-react'
import DataTable from '../components/DataTable'
import Modal from '../components/Modal'
import Loading from '../components/Loading'
import { customerApi, productApi, invoiceApi, paymentApi, getApiError } from '../services/api'
import { formatCurrency, formatDate, statusClass, getAllocationMap } from '../utils'

export default function Invoices() {
  const [invoices, setInvoices] = useState([])
  const [payments, setPayments] = useState([])
  const [customers, setCustomers] = useState([])
  const [products, setProducts] = useState([])
  const [loading, setLoading] = useState(true)
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')
  const [search, setSearch] = useState('')
  const [status, setStatus] = useState('ALL')
  const [sortOrder, setSortOrder] = useState('OUTSTANDING')
  const [modal, setModal] = useState('')
  const [selected, setSelected] = useState(null)
  const [customerId, setCustomerId] = useState('')
  const [items, setItems] = useState([{ productCode: '', quantity: 1 }])

  const load = async () => {
    setLoading(true)
    setError('')
    try {
      const [invoiceResult, customerResult, productResult, paymentResult] = await Promise.allSettled([
        invoiceApi.get(''), customerApi.get('/get-all'), productApi.get(''), paymentApi.get(''),
      ])
      if (invoiceResult.status === 'fulfilled') setInvoices(invoiceResult.value.data || [])
      if (customerResult.status === 'fulfilled') setCustomers(customerResult.value.data || [])
      if (productResult.status === 'fulfilled') setProducts(productResult.value.data || [])
      if (paymentResult.status === 'fulfilled') setPayments(paymentResult.value.data || [])
      const failed = [invoiceResult, customerResult, productResult, paymentResult].find((result) => result.status === 'rejected')
      if (failed) setError(getApiError(failed.reason, 'One or more invoice data services are unavailable.'))
    } finally {
      setLoading(false)
    }
  }
  useEffect(() => { load() }, [])

  const allocationMap = getAllocationMap(payments)
  const openCreate = () => {
    setCustomerId('')
    setItems([{ productCode: '', quantity: 1 }])
    setModal('create')
  }
  const addItem = () => setItems((current) => [...current, { productCode: '', quantity: 1 }])
  const updateItem = (index, field, value) => setItems((current) => current.map((item, itemIndex) => itemIndex === index ? { ...item, [field]: value } : item))
  const removeItem = (index) => setItems((current) => current.filter((_, itemIndex) => itemIndex !== index))

  const grandTotal = items.reduce((sum, item) => {
    const product = products.find((entry) => entry.productCode === item.productCode)
    return sum + (product ? Number(product.unitPrice) * Number(item.quantity || 0) : 0)
  }, 0)

  const createInvoice = async () => {
    if (!customerId) { setError('Select a customer.'); return }
    if (items.some((item) => !item.productCode || Number(item.quantity) <= 0)) { setError('Select a product and enter a positive quantity for every item.'); return }
    setSubmitting(true)
    setError('')
    setSuccess('')
    try {
      await invoiceApi.post(`/create/${customerId}`, { items: items.map((item) => ({ productCode: item.productCode, quantity: Number(item.quantity) })) })
      setSuccess('Invoice created successfully.')
      setModal('')
      await load()
    } catch (requestError) {
      setError(getApiError(requestError))
    } finally {
      setSubmitting(false)
    }
  }

  const showOverdue = async () => {
    setLoading(true)
    setError('')
    try {
      const response = await invoiceApi.get('/overdue')
      setInvoices(response.data || [])
    } catch (requestError) {
      setError(getApiError(requestError))
    } finally {
      setLoading(false)
    }
  }
  const deleteInvoice = async (invoice) => {
    if (!window.confirm(`Delete invoice ${invoice.invoiceNumber}?`)) return
    setError('')
    setSuccess('')
    try {
      setSubmitting(true)
      // Invoice DTO does not expose invoice id, so delete cannot map safely to /{id}.
      setError('Delete is unavailable: the Invoice response does not expose the numeric invoice ID required by the backend.')
    } finally {
      setSubmitting(false)
    }
  }

  const getInvoiceStatus = (invoice) => String(
    invoice.status ?? invoice.invoiceStatus ?? invoice.invoice?.status ?? '',
  ).toUpperCase()
  const getDateValue = (invoice, fields) => {
    const raw = fields.map((field) => invoice[field] ?? invoice.invoice?.[field]).find((value) => value != null)
    if (!raw) return null
    const timestamp = new Date(raw).getTime()
    return Number.isNaN(timestamp) ? null : timestamp
  }
  const statusPriority = sortOrder === 'PARTIALLY_PAID'
    ? { PARTIALLY_PAID: 0, UNPAID: 1, PAID: 2 }
    : { UNPAID: 0, PARTIALLY_PAID: 1, PAID: 2 }
  const filtered = invoices.filter((invoice) => {
    const invoiceNumber = invoice.invoiceNumber ?? invoice.invoice?.invoiceNumber ?? ''
    const customerName = invoice.customerName ?? invoice.invoice?.customerName ?? ''
    const matchesSearch = `${invoiceNumber} ${customerName}`.toLowerCase().includes(search.toLowerCase())
    return matchesSearch && (status === 'ALL' || getInvoiceStatus(invoice) === status)
  }).sort((left, right) => {
    if (sortOrder === 'LATEST' || sortOrder === 'OLDEST') {
      const direction = sortOrder === 'LATEST' ? -1 : 1
      const leftDate = getDateValue(left, ['invoiceDate', 'createdAt'])
      const rightDate = getDateValue(right, ['invoiceDate', 'createdAt'])
      if (leftDate === null) return rightDate === null ? 0 : 1
      if (rightDate === null) return -1
      return direction * (leftDate - rightDate)
    }
    const priority = (statusPriority[getInvoiceStatus(left)] ?? 3) - (statusPriority[getInvoiceStatus(right)] ?? 3)
    if (priority !== 0) return priority
    return (getDateValue(left, ['dueDate', 'dueAt']) ?? Number.MAX_SAFE_INTEGER)
      - (getDateValue(right, ['dueDate', 'dueAt']) ?? Number.MAX_SAFE_INTEGER)
  })

  const getInvoicePaymentTotals = (invoice) => {
    const totalAmount = Number(invoice.totalAmount ?? invoice.invoice?.totalAmount ?? 0)
    const invoiceId = invoice.id ?? invoice.invoice?.id
    const allocation = allocationMap[invoiceId]
    const status = getInvoiceStatus(invoice)
    const totalPaid = allocation?.totalPaid
      ?? (status === 'PAID' ? totalAmount : status === 'UNPAID' ? 0 : null)
    if (totalPaid === null) return null
    const cappedPaid = Math.min(totalPaid, totalAmount)
    return { totalPaid: cappedPaid, balanceAmount: Math.max(totalAmount - cappedPaid, 0) }
  }

  const columns = [
    { key: 'invoiceNumber', label: 'Invoice Number' },
    { key: 'customerName', label: 'Customer' },
    { key: 'invoiceDate', label: 'Invoice Date', render: (row) => formatDate(row.invoiceDate) },
    { key: 'dueDate', label: 'Due Date', render: (row) => formatDate(row.dueDate) },
    { key: 'totalAmount', label: 'Total Amount', render: (row) => formatCurrency(row.totalAmount) },
    { key: 'totalPaid', label: 'Total Paid', render: (row) => {
      const totals = getInvoicePaymentTotals(row)
      return totals ? formatCurrency(totals.totalPaid) : 'Unavailable'
    } },
    { key: 'balanceAmount', label: 'Balance Amount', render: (row) => {
      const totals = getInvoicePaymentTotals(row)
      return totals ? formatCurrency(totals.balanceAmount) : 'Unavailable'
    } },
    { key: 'status', label: 'Status', render: (row) => <span className={`status ${statusClass(row.status)}`}>{row.status}</span> },
    { key: 'actions', label: 'Actions', render: (row) => <div className="action-group">
      <button className="table-action" title="View details" onClick={() => { setSelected(row); setModal('details') }}><Eye size={15} /></button>
      <button className="table-action danger" title="Delete invoice" onClick={() => deleteInvoice(row)}><Trash2 size={15} /></button>
    </div> },
  ]

  return (
    <div className="page-stack">
      <div className="page-toolbar">
        <div><h2>Invoices</h2><p>Create and track customer invoices</p></div>
        <div className="toolbar-actions">
          <input className="toolbar-input" value={search} onChange={(event) => setSearch(event.target.value)} placeholder="Search invoice/customer" />
          <select className="toolbar-select" value={status} onChange={(event) => setStatus(event.target.value)}>
            <option value="ALL">All statuses</option><option value="UNPAID">Unpaid</option><option value="PARTIALLY_PAID">Partially paid</option><option value="PAID">Paid</option>
          </select>
          <select className="toolbar-select" value={sortOrder} onChange={(event) => setSortOrder(event.target.value)} aria-label="Sort invoices">
            <option value="OUTSTANDING">Outstanding First</option><option value="PARTIALLY_PAID">Partially Paid First</option>
            <option value="UNPAID">Unpaid First</option><option value="LATEST">Latest Invoice First</option><option value="OLDEST">Oldest Invoice First</option>
          </select>
          <button className="secondary-button" onClick={showOverdue}><CalendarClock size={17} /> Overdue</button>
          <button className="primary-button" onClick={openCreate}><Plus size={18} /> Create Invoice</button>
        </div>
      </div>
      {error && <div className="alert error">{error}</div>}
      {success && <div className="alert success">{success}</div>}
      {loading ? <Loading label="Loading invoices..." /> : <section className="panel"><DataTable columns={columns} rows={filtered} empty="No invoices found." /></section>}

      <Modal open={modal === 'create'} title="Create Invoice" size="large" onClose={() => setModal('')}
        footer={<><button className="secondary-button" onClick={() => setModal('')}>Cancel</button><button className="primary-button" onClick={createInvoice} disabled={submitting}>{submitting ? 'Creating...' : 'Create Invoice'}</button></>}>
        <div className="form-grid">
          <label className="full-field">Customer *<select value={customerId} onChange={(event) => setCustomerId(event.target.value)}><option value="">Select customer</option>{customers.map((customer) => <option key={customer.id} value={customer.id}>{customer.customerName} ({customer.customerCode})</option>)}</select></label>
        </div>
        <div className="invoice-items">
          <div className="section-heading"><h3>Invoice Items</h3><button className="secondary-button small" onClick={addItem}><Plus size={15} /> Add Item</button></div>
          {items.map((item, index) => {
            const product = products.find((entry) => entry.productCode === item.productCode)
            return <div className="invoice-item-row" key={index}>
              <select value={item.productCode} onChange={(event) => updateItem(index, 'productCode', event.target.value)}><option value="">Select product</option>{products.map((entry) => <option key={entry.productCode} value={entry.productCode}>{entry.productName} — {entry.productCode}</option>)}</select>
              <input type="number" min="0.000000001" step="0.001" value={item.quantity} onChange={(event) => updateItem(index, 'quantity', event.target.value)} />
              <div className="line-preview"><span>Unit Price</span><strong>{product ? formatCurrency(product.unitPrice) : '-'}</strong></div>
              <div className="line-preview"><span>Line Total</span><strong>{product ? formatCurrency(Number(product.unitPrice) * Number(item.quantity || 0)) : '-'}</strong></div>
              {items.length > 1 && <button className="icon-button danger" onClick={() => removeItem(index)}><Trash2 size={16} /></button>}
            </div>
          })}
          <div className="grand-total"><span>Grand Total</span><strong>{formatCurrency(grandTotal)}</strong></div>
        </div>
      </Modal>
      <Modal open={modal === 'details'} title={`Invoice ${selected?.invoiceNumber || ''}`} size="large" onClose={() => setModal('')}>
        {selected && <>
          <div className="detail-grid">
            <div><span>Customer</span><strong>{selected.customerName}</strong></div><div><span>Status</span><strong>{selected.status}</strong></div>
            <div><span>Invoice Date</span><strong>{formatDate(selected.invoiceDate)}</strong></div><div><span>Due Date</span><strong>{formatDate(selected.dueDate)}</strong></div>
            <div><span>Total Amount</span><strong>{formatCurrency(selected.totalAmount)}</strong></div>
          </div>
          <h3 className="subsection-title">Invoice Items</h3>
          <DataTable columns={[
            { key: 'productName', label: 'Product' }, { key: 'quantity', label: 'Quantity' },
            { key: 'unitPrice', label: 'Unit Price', render: (row) => formatCurrency(row.unitPrice) },
            { key: 'lineTotal', label: 'Line Total', render: (row) => formatCurrency(row.lineTotal) },
          ]} rows={selected.items || []} empty="No invoice items." />
        </>}
      </Modal>
    </div>
  )
}
