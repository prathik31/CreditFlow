import { Menu, Search, Bell } from 'lucide-react'
import { useLocation } from 'react-router-dom'

const titles = {
  '/dashboard': 'Dashboard',
  '/customers': 'Customers',
  '/products': 'Products',
  '/invoices': 'Invoices',
  '/payments': 'Payments',
  '/customer-summary': 'Customer Financial Summary',
}

export default function Navbar({ onMenu, search, onSearch }) {
  const location = useLocation()
  return (
    <header className="topbar">
      <div className="topbar-left">
        <button className="icon-button menu-button" onClick={onMenu}><Menu size={21} /></button>
        <h1>{titles[location.pathname] || 'CreditFlow'}</h1>
      </div>
      {onSearch !== undefined && (
        <label className="search-box">
          <Search size={17} />
          <input value={search} onChange={(event) => onSearch(event.target.value)} placeholder="Search..." />
        </label>
      )}
      <div className="profile-actions">
        <button className="icon-button"><Bell size={19} /></button>
        <div className="avatar">A</div>
        <div className="profile-copy"><strong>Admin</strong><span>Administrator</span></div>
      </div>
    </header>
  )
}
