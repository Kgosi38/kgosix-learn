import { useEffect, useRef, useState } from 'react'

type Props = { month: number; year: number; onChange: (month: number, year: number) => void; disabled?: boolean }
const months = ['January', 'February', 'March', 'April', 'May', 'June', 'July', 'August', 'September', 'October', 'November', 'December']

export default function WorkTrailMonthPicker({ month, year, onChange, disabled }: Props) {
  const [open, setOpen] = useState(false)
  const [visibleYear, setVisibleYear] = useState(year)
  const root = useRef<HTMLDivElement>(null)
  useEffect(() => { setVisibleYear(year) }, [year])
  useEffect(() => {
    if (!open) return
    const close = (event: MouseEvent) => { if (!root.current?.contains(event.target as Node)) setOpen(false) }
    const key = (event: KeyboardEvent) => { if (event.key === 'Escape') setOpen(false) }
    document.addEventListener('mousedown', close); document.addEventListener('keydown', key)
    return () => { document.removeEventListener('mousedown', close); document.removeEventListener('keydown', key) }
  }, [open])
  return <div className="wt-month-picker" ref={root}>
    <button type="button" className="wt-date-trigger" disabled={disabled} aria-expanded={open} onClick={() => setOpen((current) => !current)}>
      <span>{months[month - 1]} {year}</span><svg viewBox="0 0 24 24" aria-hidden="true"><rect x="3.5" y="5" width="17" height="16" rx="2.5"/><path d="M7.5 3.5v3M16.5 3.5v3M3.5 9.5h17M8 13h.01M12 13h.01M16 13h.01"/></svg>
    </button>
    {open && <div className="wt-month-popover" role="dialog" aria-label="Choose report month">
      <div className="wt-date-popover-header"><div><span className="wt-date-eyebrow">REPORT PERIOD</span><strong>Choose a month</strong></div><div className="wt-date-nav"><button type="button" aria-label="Previous year" onClick={() => setVisibleYear((current) => Math.max(2000, current - 1))}>‹</button><button type="button" aria-label="Next year" onClick={() => setVisibleYear((current) => Math.min(2100, current + 1))}>›</button></div></div>
      <div className="wt-month-year">{visibleYear}</div>
      <div className="wt-month-grid">{months.map((name, index) => <button type="button" key={name} className={month === index + 1 && year === visibleYear ? 'is-selected' : ''} onClick={() => { onChange(index + 1, visibleYear); setOpen(false) }}>{name.slice(0, 3)}</button>)}</div>
      <div className="wt-date-footer"><button type="button" onClick={() => { onChange(new Date().getMonth() + 1, new Date().getFullYear()); setOpen(false) }}>Current month</button><button type="button" onClick={() => setOpen(false)}>Close</button></div>
    </div>}
  </div>
}
