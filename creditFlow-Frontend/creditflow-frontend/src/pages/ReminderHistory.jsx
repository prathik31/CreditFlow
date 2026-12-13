import { useEffect, useMemo, useRef, useState } from 'react'
import { CheckCircle2, Clock3, RefreshCw, RotateCcw, Send, XCircle } from 'lucide-react'
import Loading from '../components/Loading'
import Modal from '../components/Modal'
import StatCard from '../components/StatCard'
import { getApiError, reminderApi } from '../services/api'
import { formatDate } from '../utils'

const knownFields = ['id', 'invoiceId', 'customerId', 'reminderType', 'scheduledAt', 'sentAt', 'status', 'attempts', 'lastError', 'idempotencyKey', 'createdAt', 'updatedAt']

const formatValue = (key, value) => {
  if (value === null || value === undefined || value === '') return '-'
  if (/(At|Date|Time)$/.test(key) && typeof value === 'string') return formatDate(value)
  if (typeof value === 'object') return JSON.stringify(value)
  return String(value)
}

const formatLabel = (key) => key.replace(/([A-Z])/g, ' $1').replace(/^./, (letter) => letter.toUpperCase())

export default function ReminderHistory() {
  const [reminders, setReminders] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [statusFilter, setStatusFilter] = useState('')
  const [typeFilter, setTypeFilter] = useState('')
  const [invoiceSearch, setInvoiceSearch] = useState('')
  const [customerSearch, setCustomerSearch] = useState('')
  const [selected, setSelected] = useState(null)
  const [detailLoading, setDetailLoading] = useState(false)
  const [detailError, setDetailError] = useState('')
  const detailRequest = useRef(0)

  const fetchReminders = async () => {
    const response = await reminderApi.get('')
    if (!Array.isArray(response.data)) throw new Error('The reminder service returned an unexpected response.')
    return response.data
  }

  const loadReminders = async () => {
    setLoading(true)
    setError('')
    try {
      setReminders(await fetchReminders())
    } catch (requestError) {
      setError(getApiError(requestError, requestError.message || 'Unable to load reminder history.'))
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    let active = true
    fetchReminders()
      .then((records) => { if (active) setReminders(records) })
      .catch((requestError) => {
        if (active) setError(getApiError(requestError, requestError.message || 'Unable to load reminder history.'))
      })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [])

  const counts = useMemo(() => ({
    total: reminders.length,
    sent: reminders.filter((reminder) => reminder.status === 'SENT').length,
    pending: reminders.filter((reminder) => reminder.status === 'PENDING').length,
    failed: reminders.filter((reminder) => reminder.status === 'FAILED').length,
  }), [reminders])

  const filteredReminders = reminders.filter((reminder) => (
    (!statusFilter || reminder.status === statusFilter)
    && (!typeFilter || reminder.reminderType === typeFilter)
    && String(reminder.invoiceId ?? '').toLowerCase().includes(invoiceSearch.trim().toLowerCase())
    && String(reminder.customerId ?? '').toLowerCase().includes(customerSearch.trim().toLowerCase())
  ))

  const clearFilters = () => {
    setStatusFilter('')
    setTypeFilter('')
    setInvoiceSearch('')
    setCustomerSearch('')
  }

  const openDetails = async (reminder) => {
    const requestId = detailRequest.current + 1
    detailRequest.current = requestId
    setSelected(reminder)
    setDetailError('')
    setDetailLoading(true)
    if (reminder.id === null || reminder.id === undefined) {
      setDetailLoading(false)
      setDetailError('This reminder record does not include an ID for loading its details.')
      return
    }
    try {
      const response = await reminderApi.get(`/${encodeURIComponent(reminder.id)}`)
      if (detailRequest.current === requestId) setSelected(response.data)
    } catch (requestError) {
      if (detailRequest.current === requestId) setDetailError(getApiError(requestError, 'Unable to load reminder details.'))
    } finally {
      if (detailRequest.current === requestId) setDetailLoading(false)
    }
  }

  const closeDetails = () => {
    detailRequest.current += 1
    setSelected(null)
    setDetailError('')
    setDetailLoading(false)
  }

  const detailEntries = selected
    ? [...knownFields.filter((key) => key in selected), ...Object.keys(selected).filter((key) => !knownFields.includes(key))]
    : []

  return (
    <div className="page-stack">
      <div className="page-toolbar">
        <div><h2>Reminder History</h2><p>Review reminder email delivery and status</p></div>
        <div className="toolbar-actions">
          <button className="secondary-button" onClick={loadReminders} disabled={loading}><RefreshCw size={17} /> Refresh</button>
        </div>
      </div>

      {error && <div className="alert error" role="alert">{error}</div>}

      <div className="stats-grid">
        <StatCard title="Total Reminders" value={counts.total} icon={Send} tone="blue" />
        <StatCard title="Successfully Sent" value={counts.sent} icon={CheckCircle2} tone="teal" />
        <StatCard title="Pending" value={counts.pending} icon={Clock3} tone="orange" />
        <StatCard title="Failed" value={counts.failed} icon={XCircle} tone="purple" />
      </div>

      <section className="panel reminder-panel">
        <div className="reminder-filters">
          <label>Invoice ID<input value={invoiceSearch} onChange={(event) => setInvoiceSearch(event.target.value)} placeholder="Search invoice ID" /></label>
          <label>Customer ID<input value={customerSearch} onChange={(event) => setCustomerSearch(event.target.value)} placeholder="Search customer ID" /></label>
          <label>Status<select value={statusFilter} onChange={(event) => setStatusFilter(event.target.value)}>
            <option value="">All statuses</option><option value="SENT">Sent</option><option value="PENDING">Pending</option><option value="FAILED">Failed</option><option value="CANCELLED">Cancelled</option>
          </select></label>
          <label>Reminder Type<select value={typeFilter} onChange={(event) => setTypeFilter(event.target.value)}>
            <option value="">All types</option><option value="FIRST_REMINDER">First reminder</option><option value="FOLLOW_UP">Follow-up</option>
          </select></label>
          <button className="secondary-button clear-filters" onClick={clearFilters}><RotateCcw size={16} /> Clear Filters</button>
        </div>
        {loading ? <Loading label="Loading reminder history..." /> : (
          <div className="table-wrap">
            <table className="reminder-table">
              <thead><tr>
                <th>Reminder ID</th><th>Invoice ID</th><th>Customer ID</th><th>Reminder Type</th>
                <th>Scheduled At</th><th>Sent At</th><th>Status</th><th>Attempts</th>
              </tr></thead>
              <tbody>
                {filteredReminders.length === 0 ? (
                  <tr><td className="empty-cell" colSpan="8">{reminders.length === 0 ? 'No reminder history found.' : 'No reminders match these filters.'}</td></tr>
                ) : filteredReminders.map((reminder, index) => (
                  <tr key={reminder.id ?? index} className="reminder-row" tabIndex={0} role="button" aria-label={`View reminder ${reminder.id ?? ''}`}
                    onClick={() => openDetails(reminder)}
                    onKeyDown={(event) => {
                      if (event.key === 'Enter' || event.key === ' ') {
                        event.preventDefault()
                        openDetails(reminder)
                      }
                    }}>
                    <td>{reminder.id ?? '-'}</td><td>{reminder.invoiceId ?? '-'}</td><td>{reminder.customerId ?? '-'}</td>
                    <td>{reminder.reminderType ?? '-'}</td><td>{formatDate(reminder.scheduledAt)}</td><td>{formatDate(reminder.sentAt)}</td>
                    <td><span className={`status reminder-status ${String(reminder.status || '').toLowerCase()}`}>{reminder.status ?? '-'}</span></td>
                    <td>{reminder.attempts ?? '-'}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>

      <Modal open={Boolean(selected)} title={`Reminder ${selected?.id ?? 'Details'}`} size="large" onClose={closeDetails}>
        {detailLoading && <Loading label="Loading reminder details..." />}
        {detailError && <div className="alert error" role="alert">{detailError}</div>}
        {selected && <div className="detail-grid reminder-detail-grid">
          {detailEntries.map((key) => (
            <div key={key} className={key === 'lastError' || key === 'idempotencyKey' ? 'reminder-detail-wide' : ''}>
              <span>{formatLabel(key)}</span><strong>{formatValue(key, selected[key])}</strong>
            </div>
          ))}
        </div>}
      </Modal>
    </div>
  )
}
