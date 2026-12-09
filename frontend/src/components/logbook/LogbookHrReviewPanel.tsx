import { useEffect, useState } from 'react'

type Review = {
  id: number
  logbookEntryId: number
  reviewerUserId: number
  decision: 'VERIFIED' | 'REJECTED'
  feedback: string | null
  supersedesReviewId: number | null
  createdAt: string
}

export default function LogbookHrReviewPanel({ entryId }: { entryId: number }) {
  const [open, setOpen] = useState(false)
  const [reviews, setReviews] = useState<Review[]>([])
  const [loaded, setLoaded] = useState(false)
  const [error, setError] = useState('')

  useEffect(() => {
    if (!open || loaded) return
    let active = true
    async function load() {
      try {
        const response = await fetch(`/api/hr/logbook-entries/${entryId}/history`, {
          credentials: 'include',
          cache: 'no-store',
          headers: { Accept: 'application/json' },
        })
        if (!response.ok) throw new Error('HR review history is unavailable.')
        const data = await response.json() as Review[]
        if (active) {
          setReviews(data)
          setLoaded(true)
        }
      } catch (err) {
        if (active) setError(err instanceof Error ? err.message : 'Unable to load HR history.')
      }
    }
    void load()
    return () => { active = false }
  }, [entryId, loaded, open])

  return (
    <div style={{ marginTop: 8 }}>
      <button type="button" className="wt-text-link" onClick={() => setOpen(value => !value)}>
        {open ? 'Hide HR verification' : 'View HR verification'}
      </button>
      {open && (
        <div style={{ marginTop: 8, fontSize: 12 }}>
          {error && <p role="alert" style={{ color: '#b42318' }}>{error}</p>}
          {!loaded && !error && <p>Loading HR review history...</p>}
          {loaded && reviews.length === 0 && <p>Not yet reviewed by HR.</p>}
          {reviews.map(review => (
            <div key={review.id} style={{ padding: '8px 0', borderTop: '1px solid #e5ece8' }}>
              <strong>{review.decision === 'VERIFIED' ? 'HR verified' : 'HR requested changes'}</strong>
              <span> · {new Date(review.createdAt).toLocaleString()}</span>
              {review.feedback && <p style={{ margin: '4px 0 0' }}>{review.feedback}</p>}
            </div>
          ))}
        </div>
      )}
    </div>
  )
}
