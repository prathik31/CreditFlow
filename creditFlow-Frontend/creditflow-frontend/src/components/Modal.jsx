import { X } from 'lucide-react'

export default function Modal({ open, title, onClose, children, footer, size = '' }) {
  if (!open) return null
  return (
    <div className="modal-backdrop" role="presentation" onMouseDown={(event) => event.target === event.currentTarget && onClose()}>
      <section className={`modal ${size}`} role="dialog" aria-modal="true">
        <header className="modal-header"><h2>{title}</h2><button className="icon-button" onClick={onClose}><X size={20} /></button></header>
        <div className="modal-body">{children}</div>
        {footer && <footer className="modal-footer">{footer}</footer>}
      </section>
    </div>
  )
}
