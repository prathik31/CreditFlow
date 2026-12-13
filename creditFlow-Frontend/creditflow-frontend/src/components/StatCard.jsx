export default function StatCard({ title, value, icon: Icon, tone = 'blue', detail }) {
  return (
    <article className="stat-card">
      <div className={`stat-icon ${tone}`}>{Icon && <Icon size={22} />}</div>
      <div><p>{title}</p><strong>{value}</strong>{detail && <span>{detail}</span>}</div>
    </article>
  )
}
