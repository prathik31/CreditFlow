import { LayoutDashboard, Users, Package, ReceiptText, WalletCards, History, Landmark, LogOut, X } from 'lucide-react'
import { NavLink } from 'react-router-dom'

const links = [
  { to: '/dashboard', label: 'Dashboard', icon: LayoutDashboard },
  { to: '/customers', label: 'Customers', icon: Users },
  { to: '/products', label: 'Products', icon: Package },
  { to: '/invoices', label: 'Invoices', icon: ReceiptText },
  { to: '/payments', label: 'Payments', icon: WalletCards },
  { to: '/reminder-history', label: 'Reminder History', icon: History },
  { to: '/customer-summary', label: 'Customer Summary', icon: Landmark },
]

export default function Sidebar({ open, onClose, onLogout }) {
  return (
    <>
      {open && <button className="sidebar-backdrop" aria-label="Close menu" onClick={onClose} />}
      <aside className={`sidebar ${open ? 'sidebar-open' : ''}`}>
        <div className="brand">
          <div className="brand-mark">C</div>
          <div><strong>CreditFlow</strong><span>Wholesale Credit</span></div>
          <button className="sidebar-close" onClick={onClose}><X size={20} /></button>
        </div>
        <nav className="sidebar-nav">
          {links.map(({ to, label, icon: Icon }) => (
            <NavLink key={to} to={to} onClick={onClose} className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}>
              <Icon size={19} /><span>{label}</span>
            </NavLink>
          ))}
        </nav>
        <button className="logout-link" onClick={onLogout}><LogOut size={19} /><span>Logout</span></button>
      </aside>
    </>
  )
}
