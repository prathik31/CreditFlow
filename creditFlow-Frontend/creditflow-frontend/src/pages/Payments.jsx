import { useEffect, useState } from 'react'
import { Plus, Eye } from 'lucide-react'
import DataTable from '../components/DataTable'
import Modal from '../components/Modal'
import Loading from '../components/Loading'
import { customerApi, invoiceApi, paymentApi, getApiError } from '../services/api'
import { formatCurrency, formatDate } from '../utils'

export default function Payments() {
  const [payments, setPayments] = useState([])
  const [customers, setCustomers] = useState([])
  const [invoices, setInvoices] = useState([])
  const [loading, setLoading] = useState(true)
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')
  const [search, setSearch] = useState('')
  const [customerFilter, setCustomerFilter] = useState('')
  const [modal, setModal] = useState('')
  const [selected, setSelected] = useState(null)
  const [form, setForm] = useState({ customerId: '', amount: '', paymentMethod: 'CASH', notes: '', paymentDate: '' })
  const [manualMode, setManualMode] = useState(false)
  const [allocations, setAllocations] = useState([])

  const load = async () => {
    setLoading(true)
    setError('')
    try {
      const [paymentResult, customerResult, invoiceResult] = await Promise.allSettled([
        paymentApi.get(''), customerApi.get('/get-all'), invoiceApi.get(''),
      ])
      if (paymentResult.status === 'fulfilled') setPayments(paymentResult.value.data || [])
      if (customerResult.status === 'fulfilled') setCustomers(customerResult.value.data || [])
      if (invoiceResult.status === 'fulfilled') setInvoices(invoiceResult.value.data || [])
      const failed = [paymentResult, customerResult, invoiceResult].find((result) => result.status === 'rejected')
      if (failed) setError(getApiError(failed.reason, 'One or more payment services are unavailable.'))
    } finally {
      setLoading(false)
    }
  }
  useEffect(() => { load() }, [])

  const openCreate = () => {
    setForm({ customerId: '', amount: '', paymentMethod: 'CASH', notes: '', paymentDate: '' })
    setManualMode(false)
    setAllocations([])
    setModal('create')
  }
  const openDetails = (payment) => { setSelected(payment); setModal('details') }

  const customerInvoices = form.customerId
    ? invoices.filter((invoice) => String(invoice.customerId) === String(form.customerId) && invoice.status !== 'PAID')
    : []
  const allocationTotal = allocations.reduce((sum, allocation) => sum + Number(allocation.allocatedAmount || 0), 0)

  const submitPayment = async () => {
    if (!form.customerId || Number(form.amount) <= 0 || !form.paymentMethod) {
      setError('Select a customer, enter a positive amount, and select a payment method.')
      return
    }
    if (manualMode && Math.abs(allocationTotal - Number(form.amount)) > 0.001) {
      setError('Manual allocation total must exactly equal the payment amount.')
      return
    }
    setSubmitting(true)
    setError('')
    setSuccess('')
    try {
      const body = {
        customerId: Number(form.customerId),
        amount: Number(form.amount),
        paymentMethod: form.paymentMethod,
        notes: form.notes || undefined,
        paymentDate: form.paymentDate ? form.paymentDate : undefined,
        allocations: manualMode ? allocations
          .filter((allocation) => allocation.invoiceId && Number(allocation.allocatedAmount) > 0)
          .map((allocation) => ({ invoiceId: Number(allocation.invoiceId), allocatedAmount: Number(allocation.allocatedAmount) }))
          : [],
      }
      const response = await paymentApi.post('', body)
      setSelected(response.data)
      setSuccess('Payment recorded successfully.')
      setModal('details')
      await load()
    } catch (requestError) {
      const message = getApiError(requestError, 'Unable to record the payment.')
      setError(requestError.response?.status === 409
        ? `Payment could not be recorded: ${message}`
        : message)
    } finally {
      setSubmitting(false)
    }
  }

  const filtered = payments.filter((payment) => {
    const matchesSearch = payment.paymentReference?.toLowerCase().includes(search.toLowerCase())
    const matchesCustomer = !customerFilter || String(payment.customerId) === String(customerFilter)
    return matchesSearch && matchesCustomer
  })
  const customerName = (customerId) => customers.find((customer) => String(customer.id) === String(customerId))?.customerName || `Customer #${customerId}`

  const columns = [
    { key: 'paymentReference', label: 'Payment Reference' },
    { key: 'customerId', label: 'Customer', render: (row) => customerName(row.customerId) },
    { key: 'paymentDate', label: 'Payment Date', render: (row) => formatDate(row.paymentDate) },
    { key: 'amount', label: 'Amount', render: (row) => formatCurrency(row.amount) },
    { key: 'paymentMethod', label: 'Payment Method' },
    { key: 'actions', label: 'Actions', render: (row) => <button className="table-action" onClick={() => openDetails(row)}><Eye size={15} /> View</button> },
  ]

  return (
    <div className="page-stack">
      <div className="page-toolbar">
        <div><h2>Payments</h2><p>Record and review customer payments</p></div>
        <div className="toolbar-actions">
          <input className="toolbar-input" value={search} onChange={(event) => setSearch(event.target.value)} placeholder="Search reference" />
          <select className="toolbar-select" value={customerFilter} onChange={(event) => setCustomerFilter(event.target.value)}>
            <option value="">All customers</option>{customers.map((customer) => <option key={customer.id} value={customer.id}>{customer.customerName}</option>)}
          </select>
          <button className="primary-button" onClick={openCreate}><Plus size={18} /> Record Payment</button>
        </div>
      </div>
      {error && <div className="alert error">{error}</div>}
      {success && <div className="alert success">{success}</div>}
      {loading ? <Loading label="Loading payments..." /> : <section className="panel"><DataTable columns={columns} rows={filtered} empty="No payments found." /></section>}

      <Modal open={modal === 'create'} title="Record Payment" size="large" onClose={() => setModal('')}
        footer={<><button className="secondary-button" onClick={() => setModal('')}>Cancel</button><button className="primary-button" onClick={submitPayment} disabled={submitting}>{submitting ? 'Recording...' : 'Record Payment'}</button></>}>
        <div className="form-grid">
          <label>Customer *<select value={form.customerId} onChange={(event) => { setForm({ ...form, customerId: event.target.value }); setAllocations([]) }}><option value="">Select customer</option>{customers.map((customer) => <option key={customer.id} value={customer.id}>{customer.customerName}</option>)}</select></label>
          <label>Payment Amount *<input type="number" min="0.01" step="0.01" value={form.amount} onChange={(event) => setForm({ ...form, amount: event.target.value })} /></label>
          <label>Payment Method *<select value={form.paymentMethod} onChange={(event) => setForm({ ...form, paymentMethod: event.target.value })}><option>CASH</option><option>UPI</option><option>BANK_TRANSFER</option><option>CHEQUE</option><option>OTHER</option></select></label>
          <label>Payment Date<input type="datetime-local" value={form.paymentDate} onChange={(event) => setForm({ ...form, paymentDate: event.target.value })} /></label>
          <label className="full-field">Notes<textarea maxLength="1000" value={form.notes} onChange={(event) => setForm({ ...form, notes: event.target.value })} /></label>
        </div>
        {form.customerId && <div className="allocation-section">
          <div className="section-heading"><h3>Manual Allocation</h3><label className="toggle-label"><input type="checkbox" checked={manualMode} onChange={(event) => { setManualMode(event.target.checked); setAllocations([]) }} /> Use manual allocations</label></div>
          {manualMode ? <>
            {customerInvoices.length === 0 ? <div className="inline-empty">No open invoices found for this customer.</div> : allocations.map((allocation, index) => (
              <div className="allocation-row" key={index}>
                <select value={allocation.invoiceId} onChange={(event) => setAllocations((current) => current.map((entry, i) => i === index ? { ...entry, invoiceId: event.target.value } : entry))}>
                  <option value="">Select invoice</option>{customerInvoices.map((invoice) => <option key={invoice.invoiceNumber} value={invoice.id || ''}>{invoice.invoiceNumber} — {formatCurrency(invoice.totalAmount)}</option>)}
                </select>
                <input type="number" min="0.01" step="0.01" value={allocation.allocatedAmount} onChange={(event) => setAllocations((current) => current.map((entry, i) => i === index ? { ...entry, allocatedAmount: event.target.value } : entry))} />
                <button className="icon-button danger" onClick={() => setAllocations((current) => current.filter((_, i) => i !== index))}>×</button>
              </div>
            ))}
            <button className="secondary-button small" disabled={allocations.length >= customerInvoices.length} onClick={() => setAllocations((current) => [...current, { invoiceId: '', allocatedAmount: '' }])}>+ Add allocation</button>
            <div className="allocation-total"><span>Allocation Total</span><strong>{formatCurrency(allocationTotal)} / {formatCurrency(form.amount)}</strong></div>
          </> : <p className="muted">No allocations supplied. The backend will allocate automatically.</p>}
        </div>}
      </Modal>

      <Modal open={modal === 'details'} title="Payment Details" size="large" onClose={() => setModal('')}>
        {selected && <>
          <div className="detail-grid">
            <div><span>Payment Reference</span><strong>{selected.paymentReference}</strong></div><div><span>Customer</span><strong>{customerName(selected.customerId)}</strong></div>
            <div><span>Payment Date</span><strong>{formatDate(selected.paymentDate)}</strong></div><div><span>Amount</span><strong>{formatCurrency(selected.amount)}</strong></div>
            <div><span>Method</span><strong>{selected.paymentMethod}</strong></div><div><span>Notes</span><strong>{selected.notes || '-'}</strong></div>
          </div>
          <h3 className="subsection-title">Allocations</h3>
          <DataTable columns={[
            { key: 'invoiceId', label: 'Invoice ID' },
            { key: 'allocatedAmount', label: 'Allocated', render: (row) => formatCurrency(row.allocatedAmount) },
            { key: 'totalPaid', label: 'Total Paid', render: (row) => formatCurrency(row.totalPaid) },
            { key: 'balanceAmount', label: 'Balance', render: (row) => formatCurrency(row.balanceAmount) },
          ]} rows={selected.allocations || []} empty="No allocation details." />
        </>}
      </Modal>
    </div>
  )
}
