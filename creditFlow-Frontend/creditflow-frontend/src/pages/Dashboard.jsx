import { useEffect, useState } from 'react'
import { Users, Package, ReceiptText, WalletCards, ArrowRight } from 'lucide-react'
import { Link } from 'react-router-dom'
import StatCard from '../components/StatCard'
import DataTable from '../components/DataTable'
import Loading from '../components/Loading'
import { customerApi, invoiceApi, productApi, paymentApi, getApiError } from '../services/api'
import { formatCurrency, formatDate, statusClass } from '../utils'

export default function Dashboard() {
  const [customers, setCustomers] = useState([])
  const [products, setProducts] = useState([])
  const [invoices, setInvoices] = useState([])
  const [payments, setPayments] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    let active = true
    const load = async () => {
      setLoading(true)
      setError('')
      try {
        const results = await Promise.allSettled([
          customerApi.get('/get-all'),
          productApi.get(''),
          invoiceApi.get(''),
          paymentApi.get(''),
        ])
        if (!active) return
        const [customerResult, productResult, invoiceResult, paymentResult] = results
        if (customerResult.status === 'fulfilled') setCustomers(customerResult.value.data || [])
        if (productResult.status === 'fulfilled') setProducts(productResult.value.data || [])
        if (invoiceResult.status === 'fulfilled') setInvoices(invoiceResult.value.data || [])
        if (paymentResult.status === 'fulfilled') setPayments(paymentResult.value.data || [])

        const failed = results.find((result) => result.status === 'rejected')
        if (failed) setError(getApiError(failed.reason, 'One or more dashboard services are unavailable.'))
      } finally {
        if (active) setLoading(false)
      }
    }
    load()
    return () => { active = false }
  }, [])

  const totalInvoiced = invoices.reduce((sum, invoice) => sum + Number(invoice.totalAmount || 0), 0)
  const totalPaid = payments.reduce((sum, payment) => sum + Number(payment.amount || 0), 0)
  const outstanding = Math.max(totalInvoiced - totalPaid, 0)

  const recentInvoices = [...invoices].sort((a, b) => new Date(b.invoiceDate) - new Date(a.invoiceDate)).slice(0, 5)
  const recentPayments = [...payments].sort((a, b) => new Date(b.paymentDate) - new Date(a.paymentDate)).slice(0, 5)

  const invoiceColumns = [
    { key: 'invoiceNumber', label: 'Invoice Number' },
    { key: 'customerName', label: 'Customer' },
    { key: 'invoiceDate', label: 'Invoice Date', render: (row) => formatDate(row.invoiceDate) },
    { key: 'totalAmount', label: 'Total Amount', render: (row) => formatCurrency(row.totalAmount) },
    { key: 'status', label: 'Status', render: (row) => <span className={`status ${statusClass(row.status)}`}>{row.status}</span> },
  ]
  const paymentColumns = [
    { key: 'paymentReference', label: 'Payment Reference' },
    { key: 'customerId', label: 'Customer', render: (row) => row.customerId },
    { key: 'paymentDate', label: 'Payment Date', render: (row) => formatDate(row.paymentDate) },
    { key: 'amount', label: 'Amount', render: (row) => formatCurrency(row.amount) },
    { key: 'paymentMethod', label: 'Payment Method' },
  ]

  if (loading) return <Loading label="Loading dashboard..." />

  return (
    <div className="page-stack">
      {error && <div className="alert error">{error}</div>}
      <section className="stats-grid">
        <StatCard title="Total Customers" value={customers.length} icon={Users} tone="blue" />
        <StatCard title="Active Products" value={products.length} icon={Package} tone="teal" />
        <StatCard title="Total Invoiced" value={formatCurrency(invoices.reduce((sum, item) => sum + Number(item.totalAmount || 0), 0))} icon={ReceiptText} tone="purple" />
        <StatCard title="Total Outstanding" value={formatCurrency(outstanding)} icon={WalletCards} tone="orange" />
      </section>
      <section className="dashboard-grid">
        <article className="panel">
          <header className="panel-header"><div><span>Latest activity</span><h2>Recent Invoices</h2></div><Link className="text-button" to="/invoices">View all <ArrowRight size={16} /></Link></header>
          <DataTable columns={invoiceColumns} rows={recentInvoices} empty="No invoices available." />
        </article>
        <article className="panel">
          <header className="panel-header"><div><span>Latest activity</span><h2>Recent Payments</h2></div><Link className="text-button" to="/payments">View all <ArrowRight size={16} /></Link></header>
          <DataTable columns={paymentColumns} rows={recentPayments} empty="No payments available." />
        </article>
      </section>
    </div>
  )
}
