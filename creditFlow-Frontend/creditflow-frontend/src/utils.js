export const formatCurrency = (value) =>
  new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 2 }).format(Number(value || 0))

export const formatDate = (value) => {
  if (!value) return '-'
  const date = new Date(value)
  return Number.isNaN(date.getTime()) ? value : date.toLocaleString('en-IN', { dateStyle: 'medium', timeStyle: 'short' })
}

export const statusClass = (status) => String(status || '').toLowerCase().replaceAll('_', '-')

export const getAllocationMap = (payments = []) => {
  const map = {}
  payments.forEach((payment) => {
    ;(payment.allocations || []).forEach((allocation) => {
      const invoiceId = allocation.invoiceId
      map[invoiceId] = map[invoiceId] || { totalPaid: 0, balance: null }
      map[invoiceId].totalPaid += Number(allocation.allocatedAmount || 0)
      if (allocation.balanceAmount !== undefined && allocation.balanceAmount !== null) {
        map[invoiceId].balance = Number(allocation.balanceAmount)
      }
    })
  })
  return map
}
