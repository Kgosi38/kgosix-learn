import { useEffect, useMemo, useRef, useState } from 'react'

type Props = {
  value: string
  onChange: (value: string) => void
  min?: string
  max?: string
  disabled?: boolean
  placeholder?: string
  ariaLabel?: string
  id?: string
}

const pad = (value: number) => String(value).padStart(2, '0')
const toISO = (date: Date) => `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`
const fromISO = (value: string) => {
  const [year, month, day] = value.split('-').map(Number)
  return new Date(year, month - 1, day)
}

export default function WorkTrailDatePicker({ value, onChange, min, max, disabled, placeholder = 'Choose a date', ariaLabel = 'Choose date', id }: Props) {
  const selected = value ? fromISO(value) : null
  const [open, setOpen] = useState(false)
  const [visible, setVisible] = useState(() => selected ?? new Date())
  const root = useRef<HTMLDivElement>(null)

  useEffect(() => {
    if (selected) setVisible(selected)
  }, [value])

  useEffect(() => {
    if (!open) return
    const close = (event: MouseEvent) => {
      if (!root.current?.contains(event.target as Node)) setOpen(false)
    }
    const key = (event: KeyboardEvent) => {
      if (event.key === 'Escape') setOpen(false)
    }
    document.addEventListener('mousedown', close)
    document.addEventListener('keydown', key)
    return () => {
      document.removeEventListener('mousedown', close)
      document.removeEventListener('keydown', key)
    }
  }, [open])

  const days = useMemo(() => {
    const first = new Date(visible.getFullYear(), visible.getMonth(), 1)
    const mondayOffset = (first.getDay() + 6) % 7
    const start = new Date(first.getFullYear(), first.getMonth(), 1 - mondayOffset)
    return Array.from({ length: 42 }, (_, index) => new Date(start.getFullYear(), start.getMonth(), start.getDate() + index))
  }, [visible])

  const display = selected
    ? selected.toLocaleDateString('en-ZA', { day: 'numeric', month: 'long', year: 'numeric' })
    : placeholder

  return (
    <div className="wt-date-picker" ref={root}>
      <button id={id} type="button" className="wt-date-trigger" aria-label={ariaLabel} aria-expanded={open} disabled={disabled} onClick={() => setOpen((current) => !current)}>
        <span className={selected ? '' : 'is-placeholder'}>{display}</span>
        <svg viewBox="0 0 24 24" aria-hidden="true"><rect x="3.5" y="5" width="17" height="16" rx="2.5"/><path d="M7.5 3.5v3M16.5 3.5v3M3.5 9.5h17M8 13h.01M12 13h.01M16 13h.01M8 17h.01M12 17h.01"/></svg>
      </button>
      {open && (
        <div className="wt-date-popover" role="dialog" aria-label="Choose a date">
          <div className="wt-date-popover-header">
            <div><span className="wt-date-eyebrow">SELECT DATE</span><strong>{visible.toLocaleDateString('en-ZA', { month: 'long', year: 'numeric' })}</strong></div>
            <div className="wt-date-nav">
              <button type="button" aria-label="Previous month" onClick={() => setVisible(new Date(visible.getFullYear(), visible.getMonth() - 1, 1))}>‹</button>
              <button type="button" aria-label="Next month" onClick={() => setVisible(new Date(visible.getFullYear(), visible.getMonth() + 1, 1))}>›</button>
            </div>
          </div>
          <div className="wt-date-grid wt-date-weekdays">{['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun'].map((day) => <span key={day}>{day}</span>)}</div>
          <div className="wt-date-grid">
            {days.map((day) => {
              const iso = toISO(day)
              const outside = day.getMonth() !== visible.getMonth()
              const unavailable = (!!min && iso < min) || (!!max && iso > max)
              const active = value === iso
              return <button key={iso} type="button" disabled={unavailable} className={[outside ? 'is-outside' : '', active ? 'is-selected' : '', iso === toISO(new Date()) ? 'is-today' : ''].filter(Boolean).join(' ')} onClick={() => { onChange(iso); setOpen(false) }}>{day.getDate()}</button>
            })}
          </div>
          <div className="wt-date-footer"><button type="button" onClick={() => { onChange(''); setOpen(false) }} disabled={!value}>Clear date</button><button type="button" onClick={() => { const today = toISO(new Date()); if ((!min || today >= min) && (!max || today <= max)) onChange(today); setVisible(new Date()); setOpen(false) }}>Today</button></div>
        </div>
      )}
    </div>
  )
}
