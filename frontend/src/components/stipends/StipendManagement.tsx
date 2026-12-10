import { useEffect, useState } from 'react'
import { getMyInternships, type Internship } from '../../services/internshipService'
import WorkTrailDatePicker from '../ui/WorkTrailDatePicker'
import WorkTrailMonthPicker from '../ui/WorkTrailMonthPicker'

type Agreement = { id: number; internshipId: number; internId: number; monthlyAmount: number; currency: string; effectiveFrom: string; effectiveTo: string | null; expectedPaymentDay: number; notes: string | null }
type Payment = { id: number; periodStart: string; amountPaid: number; paidAt: string; paymentReference: string | null }
type DialogState =
  | { type: 'export'; month: number; year: number }
  | { type: 'payment'; agreementId: number; month: number; year: number; amount: string; paidAt: string }
  | null

async function csrf() {
  const response = await fetch('/api/csrf', { credentials: 'include', cache: 'no-store' })
  if (!response.ok) throw new Error('Unable to prepare a secure request.')
  return await response.json() as { headerName: string; token: string }
}

function todayISO() {
  const now = new Date()
  return `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')}`
}

export default function StipendManagement() {
  const [internships, setInternships] = useState<Internship[]>([])
  const [selected, setSelected] = useState('')
  const [agreements, setAgreements] = useState<Agreement[]>([])
  const [payments, setPayments] = useState<Record<number, Payment[]>>({})
  const [amount, setAmount] = useState('')
  const [from, setFrom] = useState(todayISO())
  const [to, setTo] = useState('')
  const [day, setDay] = useState('25')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [message, setMessage] = useState('')
  const [dialog, setDialog] = useState<DialogState>(null)

  async function loadAgreements(id: string) {
    if (!id) { setAgreements([]); return }
    const response = await fetch(`/api/stipends/internship/${id}`, { credentials: 'include', cache: 'no-store' })
    if (!response.ok) throw new Error('Unable to load stipend agreements.')
    const data = await response.json() as Agreement[]
    setAgreements(data)
    const next: Record<number, Payment[]> = {}
    for (const agreement of data) {
      const paymentResponse = await fetch(`/api/stipends/${agreement.id}/payments`, { credentials: 'include', cache: 'no-store' })
      if (paymentResponse.ok) next[agreement.id] = await paymentResponse.json() as Payment[]
    }
    setPayments(next)
  }

  useEffect(() => {
    void getMyInternships().then((data) => { setInternships(data); if (data[0]) setSelected(String(data[0].id)) }).catch((err) => setError(err instanceof Error ? err.message : 'Unable to load internships.'))
  }, [])

  useEffect(() => {
    void loadAgreements(selected).catch((err) => setError(err instanceof Error ? err.message : 'Unable to load stipend records.'))
  }, [selected])

  async function create() {
    setBusy(true); setError(''); setMessage('')
    try {
      const token = await csrf()
      const response = await fetch('/api/stipends', { method: 'POST', credentials: 'include', headers: { 'Content-Type': 'application/json', [token.headerName]: token.token }, body: JSON.stringify({ internshipId: Number(selected), monthlyAmount: Number(amount), effectiveFrom: from, effectiveTo: to || null, expectedPaymentDay: Number(day), notes: null }) })
      if (!response.ok) throw new Error('Unable to create stipend agreement. Check the amount and dates.')
      setAmount(''); setTo(''); setMessage('Stipend agreement saved.')
      await loadAgreements(selected)
    } catch (err) { setError(err instanceof Error ? err.message : 'Unable to save agreement.') }
    finally { setBusy(false) }
  }

  async function exportRegister() {
    if (!dialog || dialog.type !== 'export') return
    const month = `${dialog.year}-${String(dialog.month).padStart(2, '0')}`
    setBusy(true); setError('')
    try {
      const response = await fetch(`/api/stipends/payments/export?month=${encodeURIComponent(month)}`, { credentials: 'include', cache: 'no-store' })
      if (!response.ok) throw new Error('Unable to export the stipend payment register.')
      const blob = await response.blob(); const url = URL.createObjectURL(blob)
      const link = document.createElement('a'); link.href = url; link.download = `worktrail-stipend-register-${month}.csv`
      document.body.appendChild(link); link.click(); link.remove(); window.setTimeout(() => URL.revokeObjectURL(url), 1000)
      setDialog(null)
    } catch (err) { setError(err instanceof Error ? err.message : 'Unable to export register.') }
    finally { setBusy(false) }
  }

  async function recordPayment() {
    if (!dialog || dialog.type !== 'payment') return
    const period = `${dialog.year}-${String(dialog.month).padStart(2, '0')}-01`
    const amountPaid = Number(dialog.amount)
    if (!dialog.amount.trim() || !Number.isFinite(amountPaid) || amountPaid <= 0 || !dialog.paidAt) {
      setError('Enter a valid payment amount and date.')
      return
    }
    setBusy(true); setError('')
    try {
      const token = await csrf()
      const response = await fetch(`/api/stipends/${dialog.agreementId}/payments`, { method: 'POST', credentials: 'include', headers: { 'Content-Type': 'application/json', [token.headerName]: token.token }, body: JSON.stringify({ periodStart: period, amountPaid, paidAt: dialog.paidAt, paymentReference: null, notes: null }) })
      if (!response.ok) throw new Error('Unable to record payment. Check the month, amount and date.')
      setDialog(null); setMessage('Payment record saved.')
      await loadAgreements(selected)
    } catch (err) { setError(err instanceof Error ? err.message : 'Unable to record payment.') }
    finally { setBusy(false) }
  }

  return (
    <section className="admin-section">
      <div className="admin-section-heading"><h2>Stipend management</h2><p>Record stipend agreements and manually confirm payments. WorkTrail does not transfer money or decide whether a stipend is legally owed.</p></div>
      {error && <p role="alert" className="wt-error">{error}</p>}
      {message && <p role="status" className="wt-success">{message}</p>}
      <label className="form-group">Internship<select value={selected} onChange={(event) => setSelected(event.target.value)}>{internships.map((internship) => <option key={internship.id} value={internship.id}>{internship.title}</option>)}</select></label>
      {selected && <div className="admin-stat-card wt-stipend-form">
        <h3>Create stipend agreement</h3>
        <label>Monthly amount (ZAR)<input type="number" min="0.01" step="0.01" value={amount} onChange={(event) => setAmount(event.target.value)} /></label>
        <label>Effective from<WorkTrailDatePicker value={from} onChange={setFrom} ariaLabel="Effective from date" /></label>
        <label>Effective to (optional)<WorkTrailDatePicker value={to} onChange={setTo} min={from} placeholder="No end date" ariaLabel="Effective to date" /></label>
        <label>Expected payment day (1 to 28)<input type="number" min="1" max="28" value={day} onChange={(event) => setDay(event.target.value)} /></label>
        <button type="button" className="admin-primary-button" disabled={busy || !amount || !selected} onClick={() => void create()}>Save agreement</button>
      </div>}
      <div className="wt-stipend-export"><button type="button" className="wt-button-secondary" disabled={busy} onClick={() => { const now = new Date(); setDialog({ type: 'export', month: now.getMonth() + 1, year: now.getFullYear() }); setError('') }}>Export monthly payment register (CSV)</button></div>
      <div className="wt-stipend-list">{agreements.map((agreement) => <article key={agreement.id} className="admin-stat-card wt-stipend-card">
        <strong>R {Number(agreement.monthlyAmount).toFixed(2)} per month</strong><span>{agreement.effectiveFrom} to {agreement.effectiveTo ?? 'ongoing'} · expected day {agreement.expectedPaymentDay}</span>
        <div><strong>Payment history</strong>{(payments[agreement.id] ?? []).length === 0 ? <p>No payments recorded yet.</p> : <ul>{payments[agreement.id].map((payment) => <li key={payment.id}>{payment.periodStart}: R {Number(payment.amountPaid).toFixed(2)} paid {payment.paidAt}</li>)}</ul>}</div>
        <button type="button" className="wt-button-secondary" disabled={busy} onClick={() => { const now = new Date(); setDialog({ type: 'payment', agreementId: agreement.id, month: now.getMonth() + 1, year: now.getFullYear(), amount: '', paidAt: todayISO() }); setError('') }}>Record payment</button>
      </article>)}</div>

      {dialog && <div className="wt-overlay-backdrop" role="presentation" onMouseDown={(event) => { if (event.target === event.currentTarget && !busy) setDialog(null) }}>
        <section className="wt-overlay-dialog" role="dialog" aria-modal="true" aria-labelledby="wt-stipend-dialog-title">
          <div className="wt-overlay-icon">{dialog.type === 'export' ? '↧' : '₨'}</div>
          <div className="wt-overlay-heading"><span className="wt-date-eyebrow">STIPEND MANAGEMENT</span><h3 id="wt-stipend-dialog-title">{dialog.type === 'export' ? 'Export payment register' : 'Record stipend payment'}</h3><p>{dialog.type === 'export' ? 'Choose the month you want to include in the CSV report.' : 'Enter the payment period, amount and date paid.'}</p></div>
          <div className="wt-overlay-fields">
            <label>Payment month<WorkTrailMonthPicker month={dialog.month} year={dialog.year} disabled={busy} onChange={(month, year) => setDialog((current) => current ? { ...current, month, year } : current)} /></label>
            {dialog.type === 'payment' && <>
              <label>Amount paid (ZAR)<input type="number" min="0.01" step="0.01" value={dialog.amount} onChange={(event) => setDialog((current) => current?.type === 'payment' ? { ...current, amount: event.target.value } : current)} placeholder="e.g. 2500.00" /></label>
              <label>Date paid<WorkTrailDatePicker value={dialog.paidAt} onChange={(paidAt) => setDialog((current) => current?.type === 'payment' ? { ...current, paidAt } : current)} ariaLabel="Date paid" /></label>
            </>}
          </div>
          <div className="wt-overlay-actions"><button type="button" className="wt-overlay-secondary" disabled={busy} onClick={() => setDialog(null)}>Cancel</button><button type="button" className="wt-overlay-primary" disabled={busy || (dialog.type === 'payment' && (!dialog.amount.trim() || Number(dialog.amount) <= 0 || !dialog.paidAt))} onClick={() => void (dialog.type === 'export' ? exportRegister() : recordPayment())}>{busy ? 'Please wait…' : dialog.type === 'export' ? 'Download CSV' : 'Save payment'}</button></div>
        </section>
      </div>}
    </section>
  )
}
