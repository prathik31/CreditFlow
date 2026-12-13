import { useEffect, useState } from 'react'
import { Plus, Pencil } from 'lucide-react'
import DataTable from '../components/DataTable'
import Modal from '../components/Modal'
import Loading from '../components/Loading'
import { customerApi, getApiError } from '../services/api'
import { formatDate } from '../utils'

const emptyForm = { customerName: '', email: '', phone: '', address: '' }

export default function Customers() {
  const [customers, setCustomers] = useState([])
  const [loading, setLoading] = useState(true)
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')
  const [search, setSearch] = useState('')
  const [modalOpen, setModalOpen] = useState(false)
  const [editing, setEditing] = useState(null)
  const [form, setForm] = useState(emptyForm)

  const load = async () => {
    setLoading(true)
    setError('')
    try {
      const response = await customerApi.get('/get-all')
      setCustomers(response.data || [])
    } catch (requestError) {
      setError(getApiError(requestError))
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => { load() }, [])

  const openAdd = () => {
    setEditing(null)
    setForm(emptyForm)
    setModalOpen(true)
  }
  const openEdit = (customer) => {
    setEditing(customer)
    setForm({
      customerName: customer.customerName || '',
      email: customer.email || '',
      phone: customer.phone || '',
      address: customer.address || '',
    })
    setModalOpen(true)
  }
  const handleSubmit = async (event) => {
    event?.preventDefault()
    if (!form.customerName.trim()) {
      setError('Customer name is required.')
      return
    }
    setSubmitting(true)
    setError('')
    setSuccess('')
    try {
      if (editing) await customerApi.put(`/update/${editing.id}`, form)
      else await customerApi.post('/register', form)
      setSuccess(editing ? 'Customer updated successfully.' : 'Customer created successfully.')
      setModalOpen(false)
      await load()
    } catch (requestError) {
      setError(getApiError(requestError))
    } finally {
      setSubmitting(false)
    }
  }

  const filtered = search.trim()
    ? customers.filter((customer) => customer.customerName?.toLowerCase().includes(search.trim().toLowerCase()))
    : customers

  const columns = [
    { key: 'customerCode', label: 'Customer Code' },
    { key: 'customerName', label: 'Customer Name' },
    { key: 'email', label: 'Email', render: (row) => row.email || '-' },
    { key: 'phone', label: 'Phone', render: (row) => row.phone || '-' },
    { key: 'address', label: 'Address', render: (row) => row.address || '-' },
    { key: 'actions', label: 'Actions', render: (row) => <button className="table-action" onClick={() => openEdit(row)}><Pencil size={15} /> Edit</button> },
  ]

  return (
    <>
      <div className="page-stack inner-page">
        <div className="page-toolbar">
          <div><h2>Customer Directory</h2><p>Manage customer contact and account details</p></div>
          <div className="toolbar-actions">
            <input className="toolbar-input" value={search} onChange={(event) => setSearch(event.target.value)} placeholder="Search customers" />
            <button className="primary-button" onClick={openAdd}><Plus size={18} /> Add Customer</button>
          </div>
        </div>
        {error && <div className="alert error">{error}</div>}
        {success && <div className="alert success">{success}</div>}
        {loading ? <Loading label="Loading customers..." /> : (
          <section className="panel"><DataTable columns={columns} rows={filtered} empty="No customers found." rowKey="id" /></section>
        )}
      </div>
      <Modal open={modalOpen} title={editing ? 'Edit Customer' : 'Add Customer'} onClose={() => setModalOpen(false)}
        footer={<><button className="secondary-button" onClick={() => setModalOpen(false)}>Cancel</button><button className="primary-button" onClick={handleSubmit} disabled={submitting}>{submitting ? 'Saving...' : editing ? 'Update Customer' : 'Create Customer'}</button></>}>
        <div className="form-grid">
          <label className="full-field">Customer Name *<input value={form.customerName} onChange={(event) => setForm({ ...form, customerName: event.target.value })} placeholder="Acme Traders" /></label>
          <label>Email<input type="email" value={form.email} onChange={(event) => setForm({ ...form, email: event.target.value })} placeholder="billing@example.com" /></label>
          <label>Phone<input value={form.phone} onChange={(event) => setForm({ ...form, phone: event.target.value })} placeholder="9876543210" /></label>
          <label className="full-field">Address<textarea value={form.address} onChange={(event) => setForm({ ...form, address: event.target.value })} placeholder="Chennai" /></label>
        </div>
      </Modal>
    </>
  )
}
