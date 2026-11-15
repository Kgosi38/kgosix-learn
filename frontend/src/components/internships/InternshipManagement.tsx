
import { useEffect, useMemo, useState } from 'react'

import {
  changeInternshipStatus,
  getMyInternships,
  type Internship,
  type InternshipStatus,
} from '../../services/internshipService'

type StatusFilter = InternshipStatus | 'ALL'
type FinalStatus = 'COMPLETED' | 'CANCELLED'

const statusLabels: Record<InternshipStatus, string> = {
  ACTIVE: 'Active',
  COMPLETED: 'Completed',
  CANCELLED: 'Cancelled',
}

function formatDate(value: string | null): string {
  if (!value) return 'Ongoing'

  const date = new Date(`${value}T12:00:00`)

  if (Number.isNaN(date.getTime())) return value

  return date.toLocaleDateString('en-ZA', {
    day: 'numeric',
    month: 'short',
    year: 'numeric',
  })
}

function formatHours(value: number | null): string {
  if (value === null || !Number.isFinite(value)) {
    return 'Not configured'
  }

  return `${value.toLocaleString('en-ZA', {
    maximumFractionDigits: 2,
  })} hrs`
}

export default function InternshipManagement() {
  const [internships, setInternships] = useState<Internship[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [refreshKey, setRefreshKey] = useState(0)

  const [search, setSearch] = useState('')
  const [filter, setFilter] = useState<StatusFilter>('ALL')

  const [selected, setSelected] = useState<Internship | null>(null)
  const [requestedStatus, setRequestedStatus] =
    useState<FinalStatus | null>(null)
  const [saving, setSaving] = useState(false)

  useEffect(() => {
    let cancelled = false

    async function loadInternships() {
      setLoading(true)
      setError('')

      try {
        const data = await getMyInternships()

        if (!cancelled) {
          setInternships(data)
        }
      } catch (err) {
        if (!cancelled) {
          setError(
            err instanceof Error
              ? err.message
              : 'Unable to load internships.',
          )
        }
      } finally {
        if (!cancelled) {
          setLoading(false)
        }
      }
    }

    void loadInternships()

    return () => {
      cancelled = true
    }
  }, [refreshKey])

  const counts = useMemo(() => ({
    total: internships.length,
    active: internships.filter(
      (item) => item.status === 'ACTIVE',
    ).length,
    completed: internships.filter(
      (item) => item.status === 'COMPLETED',
    ).length,
    cancelled: internships.filter(
      (item) => item.status === 'CANCELLED',
    ).length,
  }), [internships])

  const filtered = useMemo(() => {
    const query = search.trim().toLowerCase()

    return internships
      .filter((item) => {
        const matchesStatus =
          filter === 'ALL' || item.status === filter

        const matchesSearch =
          !query ||
          item.title.toLowerCase().includes(query) ||
          String(item.id).includes(query) ||
          String(item.internId).includes(query) ||
          String(item.supervisorId).includes(query)

        return matchesStatus && matchesSearch
      })
      .sort((a, b) => b.id - a.id)
  }, [internships, search, filter])

  function refresh() {
    setNotice('')
    setRefreshKey((value) => value + 1)
  }

  function openConfirmation(
    internship: Internship,
    status: FinalStatus,
  ) {
    setError('')
    setNotice('')
    setSelected(internship)
    setRequestedStatus(status)
  }

  function closeConfirmation() {
    if (saving) return

    setSelected(null)
    setRequestedStatus(null)
  }

  async function confirmStatusChange() {
    if (!selected || !requestedStatus || saving) return

    const internshipId = selected.id
    const newStatus = requestedStatus

    setSaving(true)
    setError('')
    setNotice('')

    try {
      const updated = await changeInternshipStatus(
        internshipId,
        newStatus,
      )

      setInternships((current) =>
        current.map((item) =>
          item.id === updated.id ? updated : item,
        ),
      )

      setSelected(null)
      setRequestedStatus(null)

      setNotice(
        `Internship #${internshipId} was ${
          newStatus === 'COMPLETED'
            ? 'completed'
            : 'cancelled'
        } successfully.`,
      )
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message
          : 'Unable to update internship status.',
      )

      setSelected(null)
      setRequestedStatus(null)

      // Refresh the list after a conflict so the administrator
      // does not continue working with outdated information.
      setRefreshKey((value) => value + 1)
    } finally {
      setSaving(false)
    }
  }

  return (
    <div className="wt-internship-management">
      <style>{`
        .wt-internship-management {
          width: 100%;
          color: #284633;
        }

        .wt-internship-management * {
          box-sizing: border-box;
        }

        .wt-internship-management button,
        .wt-internship-management input,
        .wt-internship-management select {
          font: inherit;
        }

        .wt-im-header {
          display: flex;
          align-items: center;
          justify-content: space-between;
          flex-wrap: wrap;
          gap: 18px;
          margin-bottom: 26px;
        }

        .wt-im-eyebrow {
          display: block;
          margin-bottom: 10px;
          color: #518867;
          font-size: 11px;
          font-weight: 800;
          letter-spacing: 1.5px;
        }

        .wt-im-header h2 {
          margin: 0;
          color: #284c37;
          font-size: clamp(23px, 3vw, 30px);
          letter-spacing: -1px;
        }

        .wt-im-header p {
          margin: 9px 0 0;
          color: #819187;
          font-size: 13px;
          line-height: 1.6;
        }

        .wt-im-refresh {
          padding: 12px 18px;
          border: 1px solid #dce8df;
          border-radius: 9px;
          background: white;
          color: #316b47;
          font-size: 12px;
          font-weight: 800;
          cursor: pointer;
        }

        .wt-im-refresh:disabled,
        .wt-im-action:disabled {
          opacity: .5;
          cursor: not-allowed;
        }

        .wt-im-stats {
          display: grid;
          grid-template-columns: repeat(4, minmax(0, 1fr));
          gap: 16px;
          margin-bottom: 28px;
        }

        .wt-im-stat {
          padding: 22px;
          border: 1px solid #e1eae3;
          border-radius: 13px;
          background: white;
        }

        .wt-im-stat span {
          display: block;
          color: #84948a;
          font-size: 12px;
          margin-bottom: 12px;
        }

        .wt-im-stat strong {
          display: block;
          font-size: 28px;
          color: #284d37;
        }

        .wt-im-panel {
          padding: 24px;
          background: white;
          border: 1px solid #e1eae3;
          border-radius: 13px;
        }

        .wt-im-panel h3 {
          margin: 0 0 8px;
          color: #294d38;
          font-size: 18px;
        }

        .wt-im-panel-description {
          margin: 0 0 22px;
          color: #89988e;
          font-size: 12px;
        }

        .wt-im-tools {
          display: flex;
          flex-wrap: wrap;
          gap: 10px;
          margin-bottom: 20px;
        }

        .wt-im-search,
        .wt-im-select {
          height: 43px;
          border: 1px solid #dfe8e1;
          border-radius: 9px;
          background: white;
          color: #375442;
          font-size: 12px;
          outline: none;
        }

        .wt-im-search {
          flex: 1;
          min-width: 190px;
          padding: 0 14px;
        }

        .wt-im-select {
          min-width: 160px;
          padding: 0 12px;
        }

        .wt-im-search:focus,
        .wt-im-select:focus {
          border-color: #6ba47c;
          box-shadow: 0 0 0 3px rgba(70,140,90,.1);
        }

        .wt-im-results {
          margin-bottom: 15px;
          color: #8c9b90;
          font-size: 12px;
        }

        .wt-im-list {
          display: grid;
          gap: 14px;
        }

        .wt-im-record {
          padding: 22px;
          border: 1px solid #e7ede8;
          border-radius: 11px;
          background: white;
        }

        .wt-im-record-top {
          display: flex;
          justify-content: space-between;
          align-items: flex-start;
          flex-wrap: wrap;
          gap: 15px;
          margin-bottom: 20px;
        }

        .wt-im-record h4 {
          margin: 0 0 7px;
          color: #284c37;
          font-size: 16px;
        }

        .wt-im-subtitle {
          margin: 0;
          color: #85958a;
          font-size: 12px;
        }

        .wt-im-status {
          display: inline-block;
          padding: 7px 12px;
          border-radius: 30px;
          font-size: 11px;
          font-weight: 800;
        }

        .wt-im-status.active {
          background: #e5f3e8;
          color: #2c7845;
        }

        .wt-im-status.completed {
          background: #d9f0df;
          color: #216d3d;
        }

        .wt-im-status.cancelled {
          background: #fbe8e8;
          color: #a43a3a;
        }

        .wt-im-details {
          display: grid;
          grid-template-columns: repeat(3, minmax(0, 1fr));
          gap: 18px;
          margin-bottom: 20px;
        }

        .wt-im-detail span {
          display: block;
          color: #8d9a90;
          font-size: 11px;
          margin-bottom: 6px;
        }

        .wt-im-detail strong {
          display: block;
          color: #3c5745;
          font-size: 12px;
          overflow-wrap: anywhere;
        }

        .wt-im-actions {
          display: flex;
          gap: 10px;
          flex-wrap: wrap;
          padding-top: 18px;
          border-top: 1px solid #edf1ed;
        }

        .wt-im-action {
          padding: 11px 16px;
          border-radius: 8px;
          font-size: 12px;
          font-weight: 800;
          cursor: pointer;
        }

        .wt-im-complete {
          border: 1px solid #34734b;
          background: #34734b;
          color: white;
        }

        .wt-im-cancel {
          border: 1px solid #efcaca;
          background: white;
          color: #a43a3a;
        }

        .wt-im-message {
          padding: 16px;
          border-radius: 10px;
          margin-bottom: 20px;
          font-size: 13px;
          line-height: 1.6;
        }

        .wt-im-error {
          border: 1px solid #f0d1d1;
          background: #fff5f5;
          color: #a43a3a;
        }

        .wt-im-success {
          border: 1px solid #cce8d3;
          background: #f0faf2;
          color: #286c40;
        }

        .wt-im-empty {
          padding: 48px 20px;
          text-align: center;
          background: #fafcfa;
          border: 1px dashed #dce8df;
          border-radius: 11px;
          color: #89988e;
          font-size: 13px;
        }

        .wt-im-dialog-backdrop {
          position: fixed;
          inset: 0;
          z-index: 1000;
          display: flex;
          justify-content: center;
          align-items: center;
          padding: 20px;
          background: rgba(15, 35, 25, .55);
        }

        .wt-im-dialog {
          width: 100%;
          max-width: 440px;
          padding: 28px;
          border-radius: 15px;
          background: white;
          box-shadow: 0 20px 60px rgba(0,0,0,.2);
        }

        .wt-im-dialog h3 {
          margin: 0 0 12px;
          color: #284c37;
          font-size: 20px;
        }

        .wt-im-dialog p {
          color: #718678;
          font-size: 13px;
          line-height: 1.7;
        }

        .wt-im-dialog-actions {
          display: flex;
          justify-content: flex-end;
          flex-wrap: wrap;
          gap: 10px;
          margin-top: 24px;
        }

        @media (max-width: 900px) {
          .wt-im-stats {
            grid-template-columns: repeat(2, minmax(0, 1fr));
          }
        }

        @media (max-width: 650px) {
          .wt-im-panel,
          .wt-im-record {
            padding: 16px;
          }

          .wt-im-details {
            grid-template-columns: repeat(2, minmax(0, 1fr));
          }

          .wt-im-search,
          .wt-im-select {
            width: 100%;
          }
        }

        @media (max-width: 380px) {
          .wt-im-stats,
          .wt-im-details {
            grid-template-columns: 1fr;
          }
        }
      `}</style>

      <header className="wt-im-header">
        <div>
          <span className="wt-im-eyebrow">
            ORGANISATION WORKSPACE
          </span>

          <h2>Internship management</h2>

          <p>
            Manage internship records, completion and cancellation.
          </p>
        </div>

        <button
          type="button"
          className="wt-im-refresh"
          onClick={refresh}
          disabled={loading || saving}
        >
          {loading ? 'Refreshing...' : '↻ Refresh internships'}
        </button>
      </header>

      {error && (
        <div className="wt-im-message wt-im-error" role="alert">
          {error}
        </div>
      )}

      {notice && (
        <div className="wt-im-message wt-im-success" role="status">
          {notice}
        </div>
      )}

      {loading ? (
        <div className="wt-im-panel" role="status">
          Loading internships...
        </div>
      ) : (
        <>
          <div className="wt-im-stats">
            <div className="wt-im-stat">
              <span>Total internships</span>
              <strong>{counts.total}</strong>
            </div>

            <div className="wt-im-stat">
              <span>Active</span>
              <strong>{counts.active}</strong>
            </div>

            <div className="wt-im-stat">
              <span>Completed</span>
              <strong>{counts.completed}</strong>
            </div>

            <div className="wt-im-stat">
              <span>Cancelled</span>
              <strong>{counts.cancelled}</strong>
            </div>
          </div>

          <section className="wt-im-panel">
            <h3>Internship records</h3>

            <p className="wt-im-panel-description">
              View and manage internships registered in your organisation.
            </p>

            <div className="wt-im-tools">
              <input
                type="search"
                className="wt-im-search"
                placeholder="Search by title or ID..."
                aria-label="Search internships"
                value={search}
                onChange={(event) => setSearch(event.target.value)}
              />

              <select
                className="wt-im-select"
                aria-label="Filter by internship status"
                value={filter}
                onChange={(event) =>
                  setFilter(event.target.value as StatusFilter)
                }
              >
                <option value="ALL">All statuses</option>
                <option value="ACTIVE">Active</option>
                <option value="COMPLETED">Completed</option>
                <option value="CANCELLED">Cancelled</option>
              </select>
            </div>

            <div className="wt-im-results" role="status">
              Showing {filtered.length} of {internships.length} internships
            </div>

            {filtered.length === 0 ? (
              <div className="wt-im-empty">
                {internships.length === 0
                  ? 'No internships registered yet.'
                  : 'No internships match your search.'}
              </div>
            ) : (
              <div className="wt-im-list">
                {filtered.map((internship) => (
                  <article
                    key={internship.id}
                    className="wt-im-record"
                  >
                    <div className="wt-im-record-top">
                      <div>
                        <h4>{internship.title}</h4>

                        <p className="wt-im-subtitle">
                          Internship #{internship.id}
                        </p>
                      </div>

                      <span
                        className={`wt-im-status ${internship.status.toLowerCase()}`}
                      >
                        {statusLabels[internship.status]}
                      </span>
                    </div>

                    <div className="wt-im-details">
                      <div className="wt-im-detail">
                        <span>Intern ID</span>
                        <strong>#{internship.internId}</strong>
                      </div>

                      <div className="wt-im-detail">
                        <span>Supervisor ID</span>
                        <strong>#{internship.supervisorId}</strong>
                      </div>

                      <div className="wt-im-detail">
                        <span>Required hours</span>
                        <strong>
                          {formatHours(internship.requiredHours)}
                        </strong>
                      </div>

                      <div className="wt-im-detail">
                        <span>Start date</span>
                        <strong>
                          {formatDate(internship.startDate)}
                        </strong>
                      </div>

                      <div className="wt-im-detail">
                        <span>End date</span>
                        <strong>
                          {formatDate(internship.endDate)}
                        </strong>
                      </div>

                      <div className="wt-im-detail">
                        <span>Created</span>
                        <strong>
                          {internship.createdAt
                            ? new Date(
                                internship.createdAt,
                              ).toLocaleDateString('en-ZA')
                            : 'Not available'}
                        </strong>
                      </div>
                    </div>

                    {internship.status === 'ACTIVE' && (
                      <div className="wt-im-actions">
                        <button
                          type="button"
                          className="wt-im-action wt-im-complete"
                          onClick={() =>
                            openConfirmation(
                              internship,
                              'COMPLETED',
                            )
                          }
                          disabled={saving}
                        >
                          Complete internship
                        </button>

                        <button
                          type="button"
                          className="wt-im-action wt-im-cancel"
                          onClick={() =>
                            openConfirmation(
                              internship,
                              'CANCELLED',
                            )
                          }
                          disabled={saving}
                        >
                          Cancel internship
                        </button>
                      </div>
                    )}
                  </article>
                ))}
              </div>
            )}
          </section>
        </>
      )}

      {selected && requestedStatus && (
        <div
          className="wt-im-dialog-backdrop"
          onMouseDown={(event) => {
            if (event.target === event.currentTarget) {
              closeConfirmation()
            }
          }}
        >
          <div
            className="wt-im-dialog"
            role="dialog"
            aria-modal="true"
            aria-labelledby="wt-im-dialog-title"
          >
            <h3 id="wt-im-dialog-title">
              {requestedStatus === 'COMPLETED'
                ? 'Complete internship?'
                : 'Cancel internship?'}
            </h3>

            <p>
              You are about to change the status of{' '}
              <strong>{selected.title}</strong> (#{selected.id}).
            </p>

            <p>
              {requestedStatus === 'COMPLETED'
                ? 'All submitted logbook entries must be reviewed before completion. This action cannot be reversed through the normal interface.'
                : 'Cancellation will stop the intern from creating, editing or submitting logbook entries. Existing records will be preserved. This action cannot be reversed through the normal interface.'}
            </p>

            <div className="wt-im-dialog-actions">
              <button
                type="button"
                className="wt-im-action wt-im-refresh"
                onClick={closeConfirmation}
                disabled={saving}
              >
                Go back
              </button>

              <button
                type="button"
                className={`wt-im-action ${
                  requestedStatus === 'COMPLETED'
                    ? 'wt-im-complete'
                    : 'wt-im-cancel'
                }`}
                onClick={() => void confirmStatusChange()}
                disabled={saving}
              >
                {saving
                  ? 'Saving...'
                  : requestedStatus === 'COMPLETED'
                    ? 'Confirm completion'
                    : 'Confirm cancellation'}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  )
}
