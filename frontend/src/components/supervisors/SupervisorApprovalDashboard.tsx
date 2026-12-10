
import { useCallback, useEffect, useState } from 'react'
import useWorkTrailConfirm from '../ui/useWorkTrailConfirm'

import {
  getMyInternships,
  type Internship,
} from '../../services/internshipService'

import {
  getLogbookEntries,
  approveLogbookEntry,
  rejectLogbookEntry,
  type LogbookEntry,
} from '../../services/logbookService'

type SupervisorInternship = {
  internshipId: number
  internId: number
  internName: string
  internshipTitle: string
}

type ReviewItem = {
  internship: Internship
  internName: string
  entry: LogbookEntry
}

type Page = 'overview' | 'pending' | 'interns' | 'history'

const pages: { id: Page; label: string; icon: string }[] = [
  { id: 'overview', label: 'Overview', icon: '▦' },
  { id: 'pending', label: 'Pending approvals', icon: '◷' },
  { id: 'interns', label: 'Assigned interns', icon: '♙' },
  { id: 'history', label: 'Review history', icon: '▤' },
]

async function getSupervisorInternships(): Promise<
  SupervisorInternship[]
> {
  const response = await fetch(
    '/api/internships/supervisor-dashboard',
    {
      credentials: 'include',
      cache: 'no-store',
    },
  )

  if (!response.ok) {
    throw new Error(
      `Unable to load intern names (HTTP ${response.status}).`,
    )
  }

  return (await response.json()) as SupervisorInternship[]
}

function getErrorMessage(error: unknown): string {
  return error instanceof Error
    ? error.message
    : 'Something went wrong. Please try again.'
}

function formatDate(value: string): string {
  const date = new Date(`${value}T12:00:00`)

  if (Number.isNaN(date.getTime())) return value

  return date.toLocaleDateString('en-ZA', {
    day: 'numeric',
    month: 'short',
    year: 'numeric',
  })
}

function formatHours(value: number): string {
  return Number.isFinite(value)
    ? `${Math.round(value * 100) / 100} hrs`
    : '0 hrs'
}

export default function SupervisorApprovalDashboard() {
  const { confirm, dialog: confirmDialog } = useWorkTrailConfirm()
  const [page, setPage] = useState<Page>('overview')
  const [internships, setInternships] = useState<Internship[]>([])
  const [reviewItems, setReviewItems] = useState<ReviewItem[]>([])
  const [supervisorInternships, setSupervisorInternships] =
    useState<SupervisorInternship[]>([])

  const [loading, setLoading] = useState(true)
  const [processingId, setProcessingId] = useState<number | null>(
    null,
  )
  const [rejectingId, setRejectingId] = useState<number | null>(
    null,
  )
  const [feedback, setFeedback] = useState('')
  const [search, setSearch] = useState('')
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')

  const loadDashboard = useCallback(
    async (showLoading = true) => {
      try {
        if (showLoading) setLoading(true)
        setError('')

        const [assigned, supervisorData] = await Promise.all([
          getMyInternships(),
          getSupervisorInternships(),
        ])

        const names = new Map(
          supervisorData.map((item) => [
            item.internshipId,
            item.internName,
          ]),
        )

        const results = await Promise.all(
          assigned.map(async (internship) => {
            const entries = await getLogbookEntries(internship.id)

            return entries.map((entry) => ({
              internship,
              internName:
                names.get(internship.id) ?? 'Unknown intern',
              entry,
            }))
          }),
        )

        const items = results.flat()

        items.sort((a, b) =>
          b.entry.entryDate.localeCompare(a.entry.entryDate),
        )

        setInternships(assigned)
        setSupervisorInternships(supervisorData)
        setReviewItems(items)
      } catch (err) {
        setError(getErrorMessage(err))
      } finally {
        if (showLoading) setLoading(false)
      }
    },
    [],
  )

  useEffect(() => {
    void loadDashboard()
  }, [loadDashboard])

  const pending = reviewItems.filter(
    (item) => item.entry.status === 'SUBMITTED',
  )

  const approved = reviewItems.filter(
    (item) => item.entry.status === 'APPROVED',
  )

  const rejected = reviewItems.filter(
    (item) => item.entry.status === 'REJECTED',
  )

  const reviewed = [...approved, ...rejected].sort((a, b) =>
    b.entry.entryDate.localeCompare(a.entry.entryDate),
  )

  const approvedHours = approved.reduce(
    (total, item) =>
      total + (Number(item.entry.hoursWorked) || 0),
    0,
  )

  const filteredPending = pending.filter((item) =>
    `${item.internName} ${item.internship.title} ${item.entry.activities}`
      .toLowerCase()
      .includes(search.toLowerCase()),
  )

  const filteredHistory = reviewed.filter((item) =>
    `${item.internName} ${item.internship.title} ${item.entry.status}`
      .toLowerCase()
      .includes(search.toLowerCase()),
  )

  async function handleApprove(entryId: number) {
    const confirmed = await confirm(
      'Are you sure you want to approve this logbook entry?',
      { title: 'Approve logbook entry', confirmLabel: 'Approve entry' },
    )
    if (!confirmed) return

    try {
      setProcessingId(entryId)
      setError('')
      setSuccess('')

      await approveLogbookEntry(entryId)
      await loadDashboard(false)

      setSuccess('Logbook entry approved successfully.')
    } catch (err) {
      setError(getErrorMessage(err))
    } finally {
      setProcessingId(null)
    }
  }

  async function handleReject(entryId: number) {
    const reason = feedback.trim()

    if (!reason) {
      setError('Please provide a reason for rejection.')
      return
    }

    if (reason.length > 10000) {
      setError('Feedback cannot exceed 10,000 characters.')
      return
    }

    try {
      setProcessingId(entryId)
      setError('')
      setSuccess('')

      await rejectLogbookEntry(entryId, reason)
      await loadDashboard(false)

      setRejectingId(null)
      setFeedback('')
      setSuccess('Entry rejected and feedback recorded.')
    } catch (err) {
      setError(getErrorMessage(err))
    } finally {
      setProcessingId(null)
    }
  }

  function renderEntry(item: ReviewItem) {
    const { entry, internship, internName } = item
    const isPending = entry.status === 'SUBMITTED'

    return (
      <article className="wt-supervisor-entry" key={entry.id}>
        <div className="wt-supervisor-entry-top">
          <div className="wt-supervisor-person">
            <div className="wt-supervisor-avatar">
              {internName.charAt(0).toUpperCase()}
            </div>

            <div>
              <h3>{internName}</h3>
              <p>{internship.title}</p>
            </div>
          </div>

          <span
            className={`wt-supervisor-status ${entry.status.toLowerCase()}`}
          >
            {entry.status === 'SUBMITTED'
              ? 'Pending review'
              : entry.status === 'APPROVED'
                ? 'Approved'
                : 'Rejected'}
          </span>
        </div>

        <div className="wt-supervisor-entry-meta">
          <span>◷ {formatDate(entry.entryDate)}</span>
          <span>
            ⏱ {formatHours(Number(entry.hoursWorked))}
          </span>
        </div>

        <div className="wt-supervisor-activities">
          <span className="wt-supervisor-label">
            WORK COMPLETED
          </span>
          <p>{entry.activities}</p>
        </div>

        {entry.supervisorFeedback && (
          <div className="wt-supervisor-feedback">
            <strong>Supervisor feedback</strong>
            <p>{entry.supervisorFeedback}</p>
          </div>
        )}

        {isPending && (
          <div className="wt-supervisor-actions">
            <button
              type="button"
              className="wt-supervisor-approve"
              disabled={processingId !== null}
              onClick={() => void handleApprove(entry.id)}
            >
              {processingId === entry.id
                ? 'Processing...'
                : '✓ Approve entry'}
            </button>

            <button
              type="button"
              className="wt-supervisor-reject"
              disabled={processingId !== null}
              onClick={() => {
                setRejectingId(
                  rejectingId === entry.id ? null : entry.id,
                )
                setFeedback('')
                setError('')
              }}
            >
              Reject entry
            </button>
          </div>
        )}

        {isPending && rejectingId === entry.id && (
          <div className="wt-supervisor-rejection-form">
            <label htmlFor={`feedback-${entry.id}`}>
              Reason for rejection
            </label>

            <textarea
              id={`feedback-${entry.id}`}
              rows={4}
              maxLength={10000}
              value={feedback}
              onChange={(event) =>
                setFeedback(event.target.value)
              }
              disabled={processingId !== null}
              placeholder="Explain what the intern should correct..."
            />

            <span className="wt-supervisor-character-count">
              {feedback.length} / 10,000 characters
            </span>

            <div className="wt-supervisor-actions">
              <button
                type="button"
                className="wt-supervisor-confirm-reject"
                disabled={
                  processingId !== null || !feedback.trim()
                }
                onClick={() => void handleReject(entry.id)}
              >
                Confirm rejection
              </button>

              <button
                type="button"
                className="wt-supervisor-secondary"
                disabled={processingId !== null}
                onClick={() => {
                  setRejectingId(null)
                  setFeedback('')
                }}
              >
                Cancel
              </button>
            </div>
          </div>
        )}
      </article>
    )
  }

  function renderEntries(items: ReviewItem[], empty: string) {
    if (items.length === 0) {
      return (
        <div className="wt-supervisor-empty">
          <div className="wt-supervisor-empty-icon">✓</div>
          <h3>All caught up</h3>
          <p>{empty}</p>
        </div>
      )
    }

    return (
      <div className="wt-supervisor-entry-list">
        {items.map(renderEntry)}
      </div>
    )
  }

  function renderSearch() {
    return (
      <div className="wt-supervisor-search">
        <span aria-hidden="true">⌕</span>
        <input
          type="search"
          value={search}
          onChange={(event) => setSearch(event.target.value)}
          placeholder="Search interns or entries..."
          aria-label="Search logbook entries"
        />
      </div>
    )
  }

  return (
    <div className="wt-supervisor">
      <style>{`
        .wt-supervisor {
          max-width: 1220px;
          margin: 0 auto;
          color: #263e2e;
          font-family: inherit;
        }

        .wt-supervisor * {
          box-sizing: border-box;
        }

        .wt-supervisor-header {
          display: flex;
          justify-content: space-between;
          align-items: center;
          gap: 18px;
          margin-bottom: 28px;
          flex-wrap: wrap;
        }

        .wt-supervisor-eyebrow {
          display: block;
          color: #57946c;
          font-size: 11px;
          font-weight: 800;
          letter-spacing: 1.7px;
          margin-bottom: 10px;
        }

        .wt-supervisor-header h2 {
          margin: 0;
          font-size: clamp(25px, 3vw, 34px);
          letter-spacing: -1px;
          color: #254a35;
        }

        .wt-supervisor-header p {
          margin: 10px 0 0;
          color: #839187;
          font-size: 14px;
          line-height: 1.6;
        }

        .wt-supervisor-refresh,
        .wt-supervisor-secondary {
          padding: 11px 17px;
          border: 1px solid #dce7de;
          background: white;
          border-radius: 9px;
          color: #356147;
          font-size: 13px;
          font-weight: 700;
          cursor: pointer;
        }

        .wt-supervisor-tabs {
          display: flex;
          flex-wrap: wrap;
          gap: 8px;
          margin-bottom: 26px;
          padding-bottom: 14px;
          border-bottom: 1px solid #e3eae4;
        }

        .wt-supervisor-tab {
          padding: 12px 16px;
          border: none;
          background: transparent;
          color: #718477;
          font-size: 13px;
          font-weight: 700;
          border-radius: 9px;
          cursor: pointer;
        }

        .wt-supervisor-tab.active {
          background: #e7f1e9;
          color: #28573d;
        }

        .wt-supervisor-tab-count {
          display: inline-block;
          margin-left: 7px;
          padding: 2px 7px;
          border-radius: 6px;
          background: #d7e8db;
          color: #28573d;
          font-size: 11px;
        }

        .wt-supervisor-stats {
          display: grid;
          grid-template-columns: repeat(4, minmax(0, 1fr));
          gap: 17px;
          margin-bottom: 30px;
        }

        .wt-supervisor-stat,
        .wt-supervisor-entry,
        .wt-supervisor-empty,
        .wt-supervisor-intern-card {
          background: #fff;
          border: 1px solid #e3ebe5;
          border-radius: 13px;
        }

        .wt-supervisor-stat {
          padding: 22px;
        }

        .wt-supervisor-stat-icon {
          display: flex;
          align-items: center;
          justify-content: center;
          width: 36px;
          height: 36px;
          border-radius: 10px;
          background: #eaf3ec;
          color: #36714a;
          margin-bottom: 19px;
          font-size: 19px;
        }

        .wt-supervisor-stat p {
          margin: 0 0 9px;
          color: #87958b;
          font-size: 12px;
        }

        .wt-supervisor-stat strong {
          font-size: 29px;
          letter-spacing: -1px;
          color: #294d38;
        }

        .wt-supervisor-section-heading {
          display: flex;
          justify-content: space-between;
          align-items: center;
          flex-wrap: wrap;
          gap: 15px;
          margin: 0 0 19px;
        }

        .wt-supervisor-section-heading h3 {
          margin: 0;
          color: #294d38;
          font-size: 19px;
        }

        .wt-supervisor-section-heading p {
          margin: 7px 0 0;
          color: #87958b;
          font-size: 13px;
        }

        .wt-supervisor-text-button {
          border: none;
          background: transparent;
          color: #397b50;
          font-weight: 800;
          cursor: pointer;
        }

        .wt-supervisor-entry-list {
          display: grid;
          gap: 16px;
        }

        .wt-supervisor-entry {
          padding: 23px;
        }

        .wt-supervisor-entry-top,
        .wt-supervisor-person,
        .wt-supervisor-entry-meta,
        .wt-supervisor-actions {
          display: flex;
          align-items: center;
          gap: 12px;
        }

        .wt-supervisor-entry-top {
          justify-content: space-between;
          flex-wrap: wrap;
        }

        .wt-supervisor-avatar {
          width: 43px;
          height: 43px;
          border-radius: 12px;
          display: flex;
          align-items: center;
          justify-content: center;
          background: #e5f0e8;
          color: #306847;
          font-weight: 800;
          flex-shrink: 0;
        }

        .wt-supervisor-person h3 {
          margin: 0 0 5px;
          font-size: 15px;
          color: #294d38;
        }

        .wt-supervisor-person p {
          margin: 0;
          font-size: 12px;
          color: #89978d;
        }

        .wt-supervisor-status {
          border-radius: 20px;
          padding: 7px 12px;
          font-size: 11px;
          font-weight: 800;
          white-space: nowrap;
        }

        .wt-supervisor-status.submitted {
          background: #fff4dc;
          color: #a46b15;
        }

        .wt-supervisor-status.approved {
          background: #e6f5e9;
          color: #287844;
        }

        .wt-supervisor-status.rejected {
          background: #fdecec;
          color: #b64040;
        }

        .wt-supervisor-entry-meta {
          margin: 20px 0;
          flex-wrap: wrap;
          gap: 20px;
          color: #819187;
          font-size: 12px;
        }

        .wt-supervisor-activities {
          padding: 17px;
          border-radius: 10px;
          background: #f7faf7;
        }

        .wt-supervisor-label {
          color: #8b9a8e;
          font-size: 10px;
          font-weight: 800;
          letter-spacing: 1.2px;
        }

        .wt-supervisor-activities p,
        .wt-supervisor-feedback p {
          margin: 10px 0 0;
          font-size: 13px;
          line-height: 1.8;
          white-space: pre-wrap;
          overflow-wrap: anywhere;
        }

        .wt-supervisor-feedback {
          margin-top: 15px;
          padding: 17px;
          border-radius: 10px;
          background: #fff8eb;
          color: #806021;
          font-size: 13px;
        }

        .wt-supervisor-actions {
          margin-top: 20px;
          flex-wrap: wrap;
        }

        .wt-supervisor-approve,
        .wt-supervisor-reject,
        .wt-supervisor-confirm-reject {
          padding: 12px 19px;
          border-radius: 8px;
          border: none;
          font-size: 12px;
          font-weight: 800;
          cursor: pointer;
        }

        .wt-supervisor-approve {
          background: #2c7547;
          color: white;
        }

        .wt-supervisor-reject {
          background: #fceced;
          color: #b54242;
        }

        .wt-supervisor-confirm-reject {
          background: #bd4242;
          color: white;
        }

        .wt-supervisor button:disabled {
          opacity: .55;
          cursor: not-allowed;
        }

        .wt-supervisor-rejection-form {
          margin-top: 20px;
          padding: 20px;
          border: 1px solid #f2d9d9;
          background: #fffafa;
          border-radius: 10px;
        }

        .wt-supervisor-rejection-form label {
          display: block;
          margin-bottom: 10px;
          font-size: 13px;
          font-weight: 800;
        }

        .wt-supervisor-rejection-form textarea {
          width: 100%;
          padding: 13px;
          border: 1px solid #e0d6d6;
          border-radius: 8px;
          resize: vertical;
          font: inherit;
          font-size: 13px;
        }

        .wt-supervisor-character-count {
          display: block;
          text-align: right;
          margin-top: 6px;
          color: #9b9999;
          font-size: 11px;
        }

        .wt-supervisor-empty {
          padding: 55px 20px;
          text-align: center;
        }

        .wt-supervisor-empty-icon {
          width: 50px;
          height: 50px;
          margin: 0 auto 15px;
          border-radius: 50%;
          display: flex;
          align-items: center;
          justify-content: center;
          background: #e7f2e9;
          color: #367a4b;
          font-size: 23px;
        }

        .wt-supervisor-empty h3 {
          margin: 0 0 8px;
          font-size: 17px;
        }

        .wt-supervisor-empty p {
          color: #89978d;
          font-size: 13px;
        }

        .wt-supervisor-search {
          display: flex;
          align-items: center;
          gap: 10px;
          border: 1px solid #dce7de;
          background: white;
          border-radius: 9px;
          padding: 0 13px;
          min-width: 240px;
        }

        .wt-supervisor-search input {
          height: 42px;
          width: 100%;
          border: none;
          outline: none;
          background: transparent;
          font-size: 13px;
        }

        .wt-supervisor-intern-grid {
          display: grid;
          grid-template-columns: repeat(2, minmax(0, 1fr));
          gap: 16px;
        }

        .wt-supervisor-intern-card {
          padding: 22px;
        }

        .wt-supervisor-intern-card h3 {
          margin: 0 0 6px;
          font-size: 16px;
        }

        .wt-supervisor-intern-card > p {
          margin: 0 0 20px;
          color: #849388;
          font-size: 12px;
        }

        .wt-supervisor-intern-metrics {
          display: grid;
          grid-template-columns: repeat(3, 1fr);
          gap: 12px;
          padding-top: 17px;
          border-top: 1px solid #edf1ed;
        }

        .wt-supervisor-intern-metrics div {
          display: flex;
          flex-direction: column;
          gap: 6px;
        }

        .wt-supervisor-intern-metrics span {
          color: #89978d;
          font-size: 11px;
        }

        .wt-supervisor-intern-metrics strong {
          color: #2b563b;
          font-size: 17px;
        }

        .wt-supervisor-alert {
          padding: 14px 17px;
          border-radius: 9px;
          margin-bottom: 18px;
          font-size: 13px;
        }

        .wt-supervisor-alert.error {
          background: #fff0f0;
          color: #a53030;
        }

        .wt-supervisor-alert.success {
          background: #eaf5eb;
          color: #2b7545;
        }

        @media (max-width: 1000px) {
          .wt-supervisor-stats {
            grid-template-columns: repeat(2, minmax(0, 1fr));
          }
        }

        @media (max-width: 650px) {
          .wt-supervisor-stats,
          .wt-supervisor-intern-grid {
            grid-template-columns: 1fr;
          }

          .wt-supervisor-entry {
            padding: 16px;
          }

          .wt-supervisor-tab {
            padding: 10px;
            font-size: 12px;
          }

          .wt-supervisor-search {
            min-width: 0;
            width: 100%;
          }
        }
      `}</style>

      <header className="wt-supervisor-header">
        <div>
          <span className="wt-supervisor-eyebrow">
            SUPERVISOR WORKSPACE
          </span>
          <h2>Welcome to your workspace.</h2>
          <p>
            Review submissions, support interns and keep
            workplace learning on track.
          </p>
        </div>

        <button
          type="button"
          className="wt-supervisor-refresh"
          disabled={loading || processingId !== null}
          onClick={() => void loadDashboard()}
        >
          ↻ Refresh dashboard
        </button>
      </header>

      {error && (
        <div className="wt-supervisor-alert error" role="alert">
          {error}
        </div>
      )}

      {success && (
        <div className="wt-supervisor-alert success" role="status">
          {success}
        </div>
      )}

      <nav
        className="wt-supervisor-tabs"
        aria-label="Supervisor dashboard sections"
      >
        {pages.map((item) => (
          <button
            key={item.id}
            type="button"
            className={`wt-supervisor-tab ${
              page === item.id ? 'active' : ''
            }`}
            aria-current={
              page === item.id ? 'page' : undefined
            }
            onClick={() => {
              setPage(item.id)
              setSearch('')
            }}
          >
            <span aria-hidden="true">{item.icon} </span>
            {item.label}
            {item.id === 'pending' && pending.length > 0 && (
              <span className="wt-supervisor-tab-count">
                {pending.length}
              </span>
            )}
          </button>
        ))}
      </nav>

      {loading ? (
        <div className="wt-supervisor-empty" role="status">
          Loading supervisor dashboard...
        </div>
      ) : (
        <>
          {page === 'overview' && (
            <>
              <div className="wt-supervisor-stats">
                <div className="wt-supervisor-stat">
                  <div className="wt-supervisor-stat-icon">♙</div>
                  <p>Assigned internships</p>
                  <strong>{internships.length}</strong>
                </div>

                <div className="wt-supervisor-stat">
                  <div className="wt-supervisor-stat-icon">◷</div>
                  <p>Pending approvals</p>
                  <strong>{pending.length}</strong>
                </div>

                <div className="wt-supervisor-stat">
                  <div className="wt-supervisor-stat-icon">✓</div>
                  <p>Approved entries</p>
                  <strong>{approved.length}</strong>
                </div>

                <div className="wt-supervisor-stat">
                  <div className="wt-supervisor-stat-icon">⏱</div>
                  <p>Approved hours</p>
                  <strong>{formatHours(approvedHours)}</strong>
                </div>
              </div>

              <div className="wt-supervisor-section-heading">
                <div>
                  <h3>Awaiting your review</h3>
                  <p>
                    Recent submissions that need your attention.
                  </p>
                </div>

                {pending.length > 3 && (
                  <button
                    type="button"
                    className="wt-supervisor-text-button"
                    onClick={() => setPage('pending')}
                  >
                    View all {pending.length} →
                  </button>
                )}
              </div>

              {renderEntries(
                pending.slice(0, 3),
                'No logbook entries need approval right now.',
              )}
            </>
          )}

          {page === 'pending' && (
            <>
              <div className="wt-supervisor-section-heading">
                <div>
                  <h3>Pending approvals</h3>
                  <p>
                    Review the work submitted by your interns.
                  </p>
                </div>
                {renderSearch()}
              </div>

              {renderEntries(
                filteredPending,
                search
                  ? 'No entries match your search.'
                  : 'All submitted entries have been reviewed.',
              )}
            </>
          )}

          {page === 'interns' && (
            <>
              <div className="wt-supervisor-section-heading">
                <div>
                  <h3>Assigned interns</h3>
                  <p>
                    Internship activity and approved hours.
                  </p>
                </div>
              </div>

              {internships.length === 0 ? (
                <div className="wt-supervisor-empty">
                  <h3>No assigned internships</h3>
                  <p>
                    Your assigned internships will appear here.
                  </p>
                </div>
              ) : (
                <div className="wt-supervisor-intern-grid">
                  {internships.map((internship) => {
                    const items = reviewItems.filter(
                      (item) =>
                        item.internship.id === internship.id,
                    )

                    const hours = items
                      .filter(
                        (item) =>
                          item.entry.status === 'APPROVED',
                      )
                      .reduce(
                        (total, item) =>
                          total +
                          (Number(item.entry.hoursWorked) || 0),
                        0,
                      )

                    const internName =
                      supervisorInternships.find(
                        (item) =>
                          item.internshipId === internship.id,
                      )?.internName ?? 'Unknown intern'

                    return (
                      <article
                        key={internship.id}
                        className="wt-supervisor-intern-card"
                      >
                        <h3>{internName}</h3>
                        <p>{internship.title}</p>

                        <div className="wt-supervisor-intern-metrics">
                          <div>
                            <span>Approved hours</span>
                            <strong>{formatHours(hours)}</strong>
                          </div>

                          <div>
                            <span>Entries</span>
                            <strong>{items.length}</strong>
                          </div>

                          <div>
                            <span>Pending</span>
                            <strong>
                              {
                                items.filter(
                                  (item) =>
                                    item.entry.status ===
                                    'SUBMITTED',
                                ).length
                              }
                            </strong>
                          </div>
                        </div>
                      </article>
                    )
                  })}
                </div>
              )}
            </>
          )}

          {page === 'history' && (
            <>
              <div className="wt-supervisor-section-heading">
                <div>
                  <h3>Review history</h3>
                  <p>
                    {approved.length} approved and{' '}
                    {rejected.length} rejected entries.
                  </p>
                </div>
                {renderSearch()}
              </div>

              {renderEntries(
                filteredHistory,
                search
                  ? 'No reviewed entries match your search.'
                  : 'No entries have been reviewed yet.',
              )}
            </>
          )}
        </>
      )}
      {confirmDialog}
    </div>
  )
}
