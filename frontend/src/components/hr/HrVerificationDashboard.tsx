import { useCallback, useEffect, useState } from 'react'

type PendingEntry = { entryId: number; internshipId: number; internshipTitle: string; internId: number; internName: string; entryDate: string; activities: string; hoursWorked: number }
type ReviewDecision = 'VERIFIED' | 'REJECTED'

async function csrf() {
  const response = await fetch('/api/csrf', { credentials: 'include', cache: 'no-store' })
  if (!response.ok) throw new Error('Unable to establish a secure request.')
  return await response.json() as { headerName: string; token: string }
}

export default function HrVerificationDashboard() {
  const [entries, setEntries] = useState<PendingEntry[]>([])
  const [loading, setLoading] = useState(true)
  const [busyId, setBusyId] = useState<number | null>(null)
  const [error, setError] = useState('')
  const [message, setMessage] = useState('')
  const [feedback, setFeedback] = useState<Record<number, string>>({})

  const load = useCallback(async () => {
    setLoading(true); setError('')
    try {
      const response = await fetch('/api/hr/pending', { credentials: 'include', cache: 'no-store', headers: { Accept: 'application/json' } })
      if (!response.ok) throw new Error('Unable to load entries awaiting HR verification.')
      setEntries(await response.json() as PendingEntry[])
    } catch (err) { setError(err instanceof Error ? err.message : 'Unable to load the review queue.') }
    finally { setLoading(false) }
  }, [])

  useEffect(() => { void load() }, [load])

  async function review(entryId: number, decision: ReviewDecision) {
    const note = feedback[entryId]?.trim() ?? ''
    if (decision === 'REJECTED' && !note) { setError('Enter a reason before rejecting an entry.'); return }
    setBusyId(entryId); setError(''); setMessage('')
    try {
      const token = await csrf()
      const response = await fetch(`/api/hr/logbook-entries/${entryId}/review`, { method: 'POST', credentials: 'include', headers: { 'Content-Type': 'application/json', [token.headerName]: token.token, Accept: 'application/json' }, body: JSON.stringify({ decision, feedback: note || null }) })
      if (!response.ok) throw new Error(response.status === 409 ? 'This entry has already been verified or is no longer eligible.' : 'Unable to save the HR decision.')
      setMessage(decision === 'VERIFIED' ? 'Entry independently verified.' : 'Entry returned with your reason recorded.')
      await load()
    } catch (err) { setError(err instanceof Error ? err.message : 'Unable to save the review.') }
    finally { setBusyId(null) }
  }

  return <section className="admin-section">
    <div className="admin-section-heading"><h2>Independent HR verification</h2><p>Review logbook entries after supervisor approval. Your decision is recorded separately from the supervisor's decision.</p></div>
    {error && <p role="alert" className="wt-error">{error}</p>}
    {message && <p role="status" className="wt-success">{message}</p>}
    <div style={{ display: 'flex', justifyContent: 'flex-end', marginBottom: 16 }}><button type="button" className="admin-primary-button" onClick={() => void load()} disabled={loading}>Refresh</button></div>
    {loading ? <p>Loading entries...</p> : entries.length === 0 ? <div className="wt-empty"><h3>No entries awaiting HR verification</h3><p>Supervisor-approved entries will appear here.</p></div> : <div style={{ display: 'grid', gap: 16 }}>{entries.map(entry => <article key={entry.entryId} className="admin-stat-card" style={{ alignItems: 'stretch', gap: 12 }}><div style={{ display: 'flex', justifyContent: 'space-between', gap: 12, flexWrap: 'wrap' }}><strong>{entry.internName}</strong><span>{entry.entryDate} · {entry.hoursWorked} hours</span></div><p style={{ margin: 0, color: '#52645a' }}>{entry.internshipTitle}</p><p style={{ whiteSpace: 'pre-wrap', margin: 0 }}>{entry.activities}</p><label style={{ display: 'grid', gap: 6 }}>Review notes / rejection reason<textarea rows={3} maxLength={2000} value={feedback[entry.entryId] ?? ''} onChange={event => setFeedback(current => ({ ...current, [entry.entryId]: event.target.value }))} placeholder="Add context. A reason is required if you reject verification." /></label><div style={{ display: 'flex', gap: 10, flexWrap: 'wrap' }}><button type="button" className="admin-primary-button" disabled={busyId !== null} onClick={() => void review(entry.entryId, 'VERIFIED')}>{busyId === entry.entryId ? 'Saving...' : 'Verify entry'}</button><button type="button" className="wt-button-secondary" disabled={busyId !== null} onClick={() => void review(entry.entryId, 'REJECTED')}>Reject verification</button></div></article>)}</div>}
  </section>
}
