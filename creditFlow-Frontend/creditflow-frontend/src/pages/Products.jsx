import { useEffect, useState } from 'react'
import { Plus, PackagePlus, IndianRupee, Trash2, Eye } from 'lucide-react'
import DataTable from '../components/DataTable'
import Modal from '../components/Modal'
import Loading from '../components/Loading'
import { productApi, getApiError } from '../services/api'
import { formatCurrency } from '../utils'

export default function Products() {
  const [products, setProducts] = useState([])
  const [loading, setLoading] = useState(true)
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')
  const [modal, setModal] = useState('')
  const [selected, setSelected] = useState(null)
  const [search, setSearch] = useState('')
  const [form, setForm] = useState({ productName: '', quantity: '', unitPrice: '' })

  const load = async () => {
    setLoading(true)
    setError('')
    try {
      const response = await productApi.get('')
      setProducts(response.data || [])
    } catch (requestError) {
      setError(getApiError(requestError))
    } finally {
      setLoading(false)
    }
  }
  useEffect(() => { load() }, [])

  const openModal = (type, product = null) => {
    setSelected(product)
    setModal(type)
    setForm(type === 'add'
      ? { productName: '', quantity: '', unitPrice: '' }
      : type === 'price'
        ? { productName: '', quantity: '', unitPrice: product?.unitPrice || '' }
        : { productName: '', quantity: '', unitPrice: '' })
  }
  const submit = async () => {
    setSubmitting(true)
    setError('')
    setSuccess('')
    try {
      if (modal === 'add') {
        await productApi.post('', { productName: form.productName.trim(), quantity: Number(form.quantity), unitPrice: Number(form.unitPrice) })
        setSuccess('Product created successfully.')
      } else if (modal === 'stock') {
        await productApi.patch(`/${selected.productCode}/quantity`, { quantity: Number(form.quantity) })
        setSuccess('Stock updated successfully.')
      } else if (modal === 'price') {
        await productApi.put(`/${selected.productCode}/price`, { unitPrice: Number(form.unitPrice) })
        setSuccess('Price updated successfully.')
      } else if (modal === 'delete') {
        await productApi.delete(`/${selected.productCode}`)
        setSuccess('Product deleted successfully.')
      }
      setModal('')
      await load()
    } catch (requestError) {
      setError(getApiError(requestError))
    } finally {
      setSubmitting(false)
    }
  }

  const filtered = products.filter((product) => `${product.productCode} ${product.productName}`.toLowerCase().includes(search.toLowerCase()))
  const columns = [
    { key: 'productCode', label: 'Product Code' },
    { key: 'productName', label: 'Product Name' },
    { key: 'quantity', label: 'Available Quantity', render: (row) => Number(row.quantity).toLocaleString('en-IN') },
    { key: 'unitPrice', label: 'Unit Price', render: (row) => formatCurrency(row.unitPrice) },
    { key: 'isActive', label: 'Status', render: (row) => <span className={`status ${row.isActive ? 'paid' : 'inactive'}`}>{row.isActive ? 'Active' : 'Inactive'}</span> },
    { key: 'actions', label: 'Actions', render: (row) => (
      <div className="action-group">
        <button className="table-action" title="Add stock" onClick={() => openModal('stock', row)}><PackagePlus size={15} /></button>
        <button className="table-action" title="Update price" onClick={() => openModal('price', row)}><IndianRupee size={15} /></button>
        <button className="table-action" title="Product details" onClick={() => openModal('details', row)}><Eye size={15} /></button>
        <button className="table-action danger" title="Soft delete" onClick={() => openModal('delete', row)}><Trash2 size={15} /></button>
      </div>
    ) },
  ]

  return (
    <div className="page-stack">
      <div className="page-toolbar">
        <div><h2>Product & Inventory</h2><p>Manage products, stock and prices</p></div>
        <div className="toolbar-actions">
          <label className="compact-search"><input value={search} onChange={(event) => setSearch(event.target.value)} placeholder="Search products" /></label>
          <button className="primary-button" onClick={() => openModal('add')}><Plus size={18} /> Add Product</button>
        </div>
      </div>
      {error && <div className="alert error">{error}</div>}
      {success && <div className="alert success">{success}</div>}
      {loading ? <Loading label="Loading products..." /> : <section className="panel"><DataTable columns={columns} rows={filtered} empty="No active products found." /></section>}

      <Modal open={modal === 'add'} title="Add Product" onClose={() => setModal('')}
        footer={<><button className="secondary-button" onClick={() => setModal('')}>Cancel</button><button className="primary-button" onClick={submit} disabled={submitting}>Create Product</button></>}>
        <div className="form-grid">
          <label className="full-field">Product Name *<input value={form.productName} onChange={(event) => setForm({ ...form, productName: event.target.value })} /></label>
          <label>Initial Quantity *<input type="number" min="0" step="0.001" value={form.quantity} onChange={(event) => setForm({ ...form, quantity: event.target.value })} /></label>
          <label>Unit Price *<input type="number" min="0.01" step="0.01" value={form.unitPrice} onChange={(event) => setForm({ ...form, unitPrice: event.target.value })} /></label>
        </div>
      </Modal>
      <Modal open={modal === 'stock'} title={`Add Stock — ${selected?.productCode || ''}`} onClose={() => setModal('')}
        footer={<><button className="secondary-button" onClick={() => setModal('')}>Cancel</button><button className="primary-button" onClick={submit} disabled={submitting}>Add Quantity</button></>}>
        <label className="full-field">Quantity to Add *<input type="number" min="0.000000001" step="0.001" value={form.quantity} onChange={(event) => setForm({ ...form, quantity: event.target.value })} /></label>
      </Modal>
      <Modal open={modal === 'price'} title={`Update Price — ${selected?.productCode || ''}`} onClose={() => setModal('')}
        footer={<><button className="secondary-button" onClick={() => setModal('')}>Cancel</button><button className="primary-button" onClick={submit} disabled={submitting}>Update Price</button></>}>
        <label className="full-field">Unit Price *<input type="number" min="0.01" step="0.01" value={form.unitPrice} onChange={(event) => setForm({ ...form, unitPrice: event.target.value })} /></label>
      </Modal>
      <Modal open={modal === 'details'} title="Product Details" onClose={() => setModal('')}>
        {selected && <div className="detail-grid">
          <div><span>Product Code</span><strong>{selected.productCode}</strong></div><div><span>Product Name</span><strong>{selected.productName}</strong></div>
          <div><span>Quantity</span><strong>{selected.quantity}</strong></div><div><span>Unit Price</span><strong>{formatCurrency(selected.unitPrice)}</strong></div>
        </div>}
      </Modal>
      <Modal open={modal === 'delete'} title="Soft-delete Product" onClose={() => setModal('')}
        footer={<><button className="secondary-button" onClick={() => setModal('')}>Cancel</button><button className="danger-button" onClick={submit} disabled={submitting}>Delete Product</button></>}>
        <p>Are you sure you want to deactivate <strong>{selected?.productName}</strong>?</p>
      </Modal>
    </div>
  )
}
