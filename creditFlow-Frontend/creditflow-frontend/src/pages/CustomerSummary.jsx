import { useEffect, useState } from 'react'
import { Landmark, ReceiptText, WalletCards, CircleDollarSign } from 'lucide-react'
import StatCard from '../components/StatCard'
import DataTable from '../components/DataTable'
import Loading from '../components/Loading'
import { customerApi, invoiceApi, paymentApi, getApiError } from '../services/api'
import { formatCurrency, formatDate, statusClass } from '../utils'

export default function CustomerSummary() {
  const [customers, setCustomers] = useState([])
  const [customerId, setCustomerId] = useState('')
  const [invoices, setInvoices] = useState([])
  const [payments, setPayments] = useState([])
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')

  useEffect(() => {
    customerApi.get('/get-all').then((response) => setCustomers(response.data || [])).catch((requestError) => setError(getApiError(requestError)))
  }, [])

  const loadSummary = async () => {
    if (!customerId) { setError('Select a customer first.'); return }
    setLoading(true)
    setError('')
    try {
      const [invoiceResult, paymentResult] = await Promise.allSettled([
        invoiceApi.get(`/customer/${customerId}`),
        paymentApi.get(`/customer/${customerId}`),
      ])
      if (invoiceResult.status === 'rejected') throw invoiceResult.reason
      if (paymentResult.status === 'rejected') throw paymentResult.reason
      setInvoices(invoiceResult.value.data || [])
      setPayments(paymentResult.value.data || [])
    } catch (requestError) {
      setError(getApiError(requestError))
    } finally {
      setLoading(false)
    }
  }

  const totalBill = invoices.reduce((sum, invoice) => sum + Number(invoice.totalAmount || 0), 0)
  const totalPaid = payments.reduce((sum, payment) => sum + Number(payment.amount || 0), 0)
  const outstanding = Math.max(totalBill - totalPaid, 0)
  const paidCount = invoices.filter((invoice) => invoice.status === 'PAID').length
  const partialCount = invoices.filter((invoice) => invoice.status === 'PARTIALLY_PAID').length
  const unpaidCount = invoices.filter((invoice) => invoice.status === 'UNPAID').length
  const selectedCustomer = customers.find((customer) => String(customer.id) === String(customerId))

  const invoiceColumns = [
    { key: 'invoiceNumber', label: 'Invoice Number' },
    { key: 'invoiceDate', label: 'Invoice Date', render: (row) => formatDate(row.invoiceDate) },
    { key: 'dueDate', label: 'Due Date', render: (row) => formatDate(row.dueDate) },
    { key: 'totalAmount', label: 'Total Amount', render: (row) => formatCurrency(row.totalAmount) },
    { key: 'totalPaid', label: 'Total Paid', render: (row) => row.status === 'PAID' ? formatCurrency(row.totalAmount) : row.status === 'UNPAID' ? formatCurrency(0) : 'Unavailable' },
    { key: 'balanceAmount', label: 'Balance Amount', render: (row) => row.status === 'PAID' ? formatCurrency(0) : row.status === 'UNPAID' ? formatCurrency(row.totalAmount) : 'Unavailable' },
    { key: 'status', label: 'Status', render: (row) => <span className={`status ${statusClass(row.status)}`}>{row.status}</span> },
  ]

  return (
    <div className="page-stack">
      <div className="summary-toolbar">
        <label>Customer<select value={customerId} onChange={(event) => setCustomerId(event.target.value)}><option value="">Select customer</option>{customers.map((customer) => <option key={customer.id} value={customer.id}>{customer.customerName} ({customer.customerCode})</option>)}</select></label>
        <button className="primary-button" onClick={loadSummary} disabled={loading}>{loading ? 'Loading...' : 'View Summary'}</button>
      </div>
      {error && <div className="alert error">{error}</div>}
      {customerId && !loading && <div className="customer-summary-content">
        <div className="selected-customer"><div className="avatar large">{selectedCustomer?.customerName?.charAt(0) || 'C'}</div><div><span>Financial summary</span><h2>{selectedCustomer?.customerName || 'Customer'}</h2></div></div>
        <section className="stats-grid">
          <StatCard title="Total Invoices" value={invoices.length} icon={ReceiptText} tone="blue" />
          <StatCard title="Total Bill Amount" value={formatCurrency(totalBill)} icon={Landmark} tone="purple" />
          <StatCard title="Total Paid Amount" value={formatCurrency(totalPaid)} icon={CircleDollarSign} tone="teal" />
          <StatCard title="Total Outstanding" value={formatCurrency(outstanding)} icon={WalletCards} tone="orange" />
        </section>
        <div className="invoice-status-counts">
          <div><span>Paid</span><strong>{paidCount}</strong></div><div><span>Partially Paid</span><strong>{partialCount}</strong></div><div><span>Unpaid</span><strong>{unpaidCount}</strong></div>
        </div>
        <section className="panel">
          <header className="panel-header"><div><span>Invoice history</span><h2>Customer Invoices</h2></div></header>
          <DataTable columns={invoiceColumns} rows={invoices} empty="No invoices found for this customer." />
        </section>
      </div>}
    </div>
  )
}
