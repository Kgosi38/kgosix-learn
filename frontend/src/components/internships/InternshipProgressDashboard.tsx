
import { useEffect, useMemo, useState } from 'react'

import {
  getInternshipProgressDashboard,
  type InternshipProgress,
  type InternshipProgressStatus,
} from '../../services/internshipProgressService'

type StatusFilter = InternshipProgressStatus | 'ALL'

const statusLabels: Record<InternshipProgressStatus, string> = {
  NOT_CONFIGURED: 'Not configured',
  NOT_STARTED: 'Not started',
  IN_PROGRESS: 'In progress',
  COMPLETED: 'Completed',
}

const filters: { value: StatusFilter; label: string }[] = [
  { value: 'ALL', label: 'All internships' },
  { value: 'IN_PROGRESS', label: 'In progress' },
  { value: 'COMPLETED', label: 'Completed' },
  { value: 'NOT_STARTED', label: 'Not started' },
  { value: 'NOT_CONFIGURED', label: 'Not configured' },
]

function formatHours(value: number | null): string {
  if (value === null || !Number.isFinite(value)) {
    return 'Not configured'
  }

  return `${value.toLocaleString('en-ZA', {
    maximumFractionDigits: 2,
  })} hrs`
}

function formatPercentage(value: number | null): string {
  if (value === null || !Number.isFinite(value)) {
    return 'N/A'
  }

  return `${value.toLocaleString('en-ZA', {
    maximumFractionDigits: 2,
  })}%`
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

function progressWidth(value: number | null): number {
  if (value === null || !Number.isFinite(value)) return 0
  return Math.min(100, Math.max(0, value))
}

export default function InternshipProgressDashboard() {
  const [internships, setInternships] = useState<InternshipProgress[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [refreshKey, setRefreshKey] = useState(0)
  const [search, setSearch] = useState('')
  const [statusFilter, setStatusFilter] = useState<StatusFilter>('ALL')
  const [sortBy, setSortBy] = useState('name')

  useEffect(() => {
    const controller = new AbortController()

    async function loadDashboard() {
      setLoading(true)
      setError('')

      try {
        const data = await getInternshipProgressDashboard(
          controller.signal,
        )

        if (!controller.signal.aborted) {
          setInternships(data)
        }
      } catch (err) {
        if (!controller.signal.aborted) {
          setError(
            err instanceof Error
              ? err.message
              : 'Unable to load internship progress.',
          )
        }
      } finally {
        if (!controller.signal.aborted) {
          setLoading(false)
        }
      }
    }

    void loadDashboard()

    return () => controller.abort()
  }, [refreshKey])

  const totalInternships = internships.length

  const completedInternships = internships.filter(
    (item) => item.progressStatus === 'COMPLETED',
  ).length

  const inProgressInternships = internships.filter(
    (item) => item.progressStatus === 'IN_PROGRESS',
  ).length

  const approvedHours = internships.reduce(
    (total, item) =>
      total + (Number(item.approvedHours) || 0),
    0,
  )

  const pendingHours = internships.reduce(
    (total, item) =>
      total + (Number(item.pendingHours) || 0),
    0,
  )

  const filteredInternships = useMemo(() => {
    const query = search.trim().toLowerCase()

    const results = internships.filter((item) => {
      const matchesSearch =
        !query ||
        [
          item.internName,
          item.supervisorName,
          item.internshipTitle,
        ].some((value) =>
          String(value ?? '').toLowerCase().includes(query),
        )

      const matchesStatus =
        statusFilter === 'ALL' ||
        item.progressStatus === statusFilter

      return matchesSearch && matchesStatus
    })

    return results.sort((a, b) => {
      if (sortBy === 'progress') {
        return (
          (b.completionPercentage ?? -1) -
          (a.completionPercentage ?? -1)
        )
      }

      if (sortBy === 'hours') {
        return b.approvedHours - a.approvedHours
      }

      return a.internName.localeCompare(b.internName)
    })
  }, [internships, search, statusFilter, sortBy])

  function refreshDashboard() {
    setRefreshKey((key) => key + 1)
  }

  return (
    <div className="wt-org-progress">
      <style>{`
        .wt-org-progress {
          width: 100%;
          color: #284633;
        }

        .wt-org-progress * {
          box-sizing: border-box;
        }

        .wt-org-progress button,
        .wt-org-progress input,
        .wt-org-progress select {
          font: inherit;
        }

        .wt-org-progress-header {
          display: flex;
          align-items: center;
          justify-content: space-between;
          flex-wrap: wrap;
          gap: 18px;
          margin-bottom: 26px;
        }

        .wt-org-progress-eyebrow {
          display: block;
          margin-bottom: 10px;
          color: #518867;
          font-size: 11px;
          font-weight: 800;
          letter-spacing: 1.5px;
        }

        .wt-org-progress-header h2 {
          margin: 0;
          color: #284c37;
          font-size: clamp(23px, 3vw, 30px);
          letter-spacing: -1px;
        }

        .wt-org-progress-header p {
          margin: 9px 0 0;
          color: #819187;
          font-size: 13px;
          line-height: 1.6;
        }

        .wt-org-progress-refresh {
          padding: 12px 18px;
          border: 1px solid #dce8df;
          border-radius: 9px;
          background: white;
          color: #316b47;
          font-size: 12px;
          font-weight: 800;
          cursor: pointer;
        }

        .wt-org-progress-refresh:disabled {
          opacity: .5;
          cursor: not-allowed;
        }

        .wt-org-progress-stats {
          display: grid;
          grid-template-columns: repeat(4, minmax(0, 1fr));
          gap: 16px;
          margin-bottom: 28px;
        }

        .wt-org-progress-stat {
          padding: 22px;
          border: 1px solid #e1eae3;
          border-radius: 13px;
          background: white;
        }

        .wt-org-progress-stat-icon {
          display: flex;
          align-items: center;
          justify-content: center;
          width: 37px;
          height: 37px;
          margin-bottom: 20px;
          border-radius: 10px;
          background: #e8f2ea;
          color: #34734b;
          font-size: 19px;
        }

        .wt-org-progress-stat span {
          display: block;
          color: #84948a;
          font-size: 12px;
          margin-bottom: 9px;
        }

        .wt-org-progress-stat strong {
          display: block;
          font-size: 27px;
          letter-spacing: -.7px;
          color: #284d37;
        }

        .wt-org-progress-stat p {
          margin: 10px 0 0;
          font-size: 11px;
          line-height: 1.6;
          color: #97a49a;
        }

        .wt-org-progress-panel {
          padding: 24px;
          background: white;
          border: 1px solid #e1eae3;
          border-radius: 13px;
          margin-bottom: 20px;
        }

        .wt-org-progress-panel-header {
          display: flex;
          align-items: center;
          justify-content: space-between;
          gap: 15px;
          flex-wrap: wrap;
          margin-bottom: 20px;
        }

        .wt-org-progress-panel-header h3 {
          margin: 0;
          font-size: 18px;
          color: #294d38;
        }

        .wt-org-progress-panel-header p {
          margin: 7px 0 0;
          color: #89988e;
          font-size: 12px;
        }

        .wt-org-progress-tools {
          display: flex;
          flex-wrap: wrap;
          gap: 10px;
          margin-bottom: 20px;
        }

        .wt-org-progress-search,
        .wt-org-progress-select {
          height: 43px;
          border: 1px solid #dfe8e1;
          border-radius: 9px;
          background: #fff;
          color: #375442;
          font-size: 12px;
          outline: none;
        }

        .wt-org-progress-search {
          flex: 1;
          min-width: 190px;
          padding: 0 14px;
        }

        .wt-org-progress-select {
          padding: 0 12px;
          min-width: 150px;
        }

        .wt-org-progress-search:focus,
        .wt-org-progress-select:focus {
          border-color: #6ba47c;
          box-shadow: 0 0 0 3px rgba(70,140,90,.1);
        }

        .wt-org-progress-results {
          color: #8c9b90;
          font-size: 12px;
          margin-bottom: 15px;
        }

        .wt-org-progress-list {
          display: grid;
          gap: 14px;
        }

        .wt-org-progress-record {
          padding: 22px;
          border: 1px solid #e7ede8;
          border-radius: 11px;
          background: #fff;
        }

        .wt-org-progress-record-top {
          display: flex;
          justify-content: space-between;
          align-items: flex-start;
          gap: 15px;
          flex-wrap: wrap;
          margin-bottom: 20px;
        }

        .wt-org-progress-record h4 {
          margin: 0 0 7px;
          font-size: 16px;
          color: #284c37;
        }

        .wt-org-progress-record-subtitle {
          color: #85958a;
          font-size: 12px;
          margin: 0;
        }

        .wt-org-progress-status {
          display: inline-block;
          padding: 7px 12px;
          border-radius: 30px;
          font-size: 11px;
          font-weight: 800;
        }

        .wt-org-progress-status.in_progress {
          background: #e5f3e8;
          color: #2c7845;
        }

        .wt-org-progress-status.completed {
          background: #d9f0df;
          color: #216d3d;
        }

        .wt-org-progress-status.not_started {
          background: #fff4df;
          color: #a36e19;
        }

        .wt-org-progress-status.not_configured {
          background: #eef1f0;
          color: #718077;
        }

        .wt-org-progress-details {
          display: grid;
          grid-template-columns: repeat(2, minmax(0, 1fr));
          gap: 14px;
          margin-bottom: 22px;
          padding-bottom: 20px;
          border-bottom: 1px solid #edf1ed;
        }

        .wt-org-progress-detail span {
          display: block;
          color: #8d9a90;
          font-size: 11px;
          margin-bottom: 6px;
        }

        .wt-org-progress-detail strong {
          display: block;
          color: #3c5745;
          font-size: 12px;
          font-weight: 700;
        }

        .wt-org-progress-metrics {
          display: grid;
          grid-template-columns: repeat(4, minmax(0, 1fr));
          gap: 15px;
          margin-bottom: 24px;
        }

        .wt-org-progress-metric {
          min-width: 0;
        }

        .wt-org-progress-metric span {
          display: block;
          color: #8a988d;
          font-size: 11px;
          margin-bottom: 8px;
        }

        .wt-org-progress-metric strong {
          color: #2c563d;
          font-size: 14px;
          overflow-wrap: anywhere;
        }

        .wt-org-progress-bar-top {
          display: flex;
          align-items: center;
          justify-content: space-between;
          gap: 10px;
          margin-bottom: 10px;
        }

        .wt-org-progress-bar-top span {
          color: #718678;
          font-size: 12px;
        }

        .wt-org-progress-bar-top strong {
          color: #2c6d45;
          font-size: 13px;
        }

        .wt-org-progress-track {
          width: 100%;
          height: 10px;
          border-radius: 99px;
          overflow: hidden;
          background: #e8eee9;
        }

        .wt-org-progress-fill {
          height: 100%;
          background: #418c59;
          border-radius: 99px;
          transition: width .25s ease;
        }

        .wt-org-progress-note {
          margin: 10px 0 0;
          color: #91a096;
          font-size: 11px;
        }

        .wt-org-progress-empty {
          text-align: center;
          padding: 48px 20px;
          background: #fafcfa;
          border: 1px dashed #dce8df;
          border-radius: 11px;
        }

        .wt-org-progress-empty h4 {
          margin: 0 0 8px;
          color: #335740;
          font-size: 16px;
        }

        .wt-org-progress-empty p {
          margin: 0;
          color: #89988e;
          font-size: 12px;
          line-height: 1.7;
        }

        .wt-org-progress-error {
          padding: 18px;
          border: 1px solid #f0d1d1;
          border-radius: 10px;
          background: #fff5f5;
          color: #a43a3a;
          margin-bottom: 20px;
          font-size: 13px;
        }

        .wt-org-progress-error button {
          display: block;
          margin-top: 12px;
          padding: 10px 15px;
          background: #fff;
          border: 1px solid #efcaca;
          border-radius: 7px;
          color: #a43a3a;
          cursor: pointer;
        }

        @media (max-width: 1100px) {
          .wt-org-progress-stats {
            grid-template-columns: repeat(2, minmax(0, 1fr));
          }
        }

        @media (max-width: 650px) {
          .wt-org-progress-stats,
          .wt-org-progress-details,
          .wt-org-progress-metrics {
            grid-template-columns: repeat(2, minmax(0, 1fr));
          }

          .wt-org-progress-panel {
            padding: 16px;
          }

          .wt-org-progress-record {
            padding: 16px;
          }

          .wt-org-progress-search,
          .wt-org-progress-select {
            width: 100%;
          }
        }

        @media (max-width: 380px) {
          .wt-org-progress-stats {
            grid-template-columns: 1fr;
          }
        }
      `}</style>

      <header className="wt-org-progress-header">
        <div>
          <span className="wt-org-progress-eyebrow">
            ORGANISATION WORKSPACE
          </span>

          <h2>Internship progress</h2>

          <p>
            Track internship activity, approved hours and
            completion across your organisation.
          </p>
        </div>

        <button
          type="button"
          className="wt-org-progress-refresh"
          onClick={refreshDashboard}
          disabled={loading}
        >
          ↻ {loading ? 'Refreshing...' : 'Refresh dashboard'}
        </button>
      </header>

      {loading && (
        <div className="wt-org-progress-panel" role="status">
          Loading internship progress...
        </div>
      )}

      {!loading && error && (
        <div className="wt-org-progress-error" role="alert">
          {error}

          <button type="button" onClick={refreshDashboard}>
            Try again
          </button>
        </div>
      )}

      {!loading && !error && (
        <>
          <div className="wt-org-progress-stats">
            <div className="wt-org-progress-stat">
              <div className="wt-org-progress-stat-icon">▦</div>
              <span>Total internships</span>
              <strong>{totalInternships}</strong>
              <p>Registered internships</p>
            </div>

            <div className="wt-org-progress-stat">
              <div className="wt-org-progress-stat-icon">◷</div>
              <span>In progress</span>
              <strong>{inProgressInternships}</strong>
              <p>Working toward required hours</p>
            </div>

            <div className="wt-org-progress-stat">
              <div className="wt-org-progress-stat-icon">✓</div>
              <span>Completed</span>
              <strong>{completedInternships}</strong>
              <p>Required hours reached</p>
            </div>

            <div className="wt-org-progress-stat">
              <div className="wt-org-progress-stat-icon">⏱</div>
              <span>Approved hours</span>
              <strong>{formatHours(approvedHours)}</strong>
              <p>
                {formatHours(pendingHours)} awaiting review
              </p>
            </div>
          </div>

          <section className="wt-org-progress-panel">
            <div className="wt-org-progress-panel-header">
              <div>
                <h3>Internship records</h3>
                <p>
                  View progress, supervisors and recorded hours.
                </p>
              </div>
            </div>

            <div className="wt-org-progress-tools">
              <input
                className="wt-org-progress-search"
                type="search"
                placeholder="Search interns, supervisors or internships..."
                aria-label="Search internship records"
                value={search}
                onChange={(event) =>
                  setSearch(event.target.value)
                }
              />

              <select
                className="wt-org-progress-select"
                aria-label="Filter internship status"
                value={statusFilter}
                onChange={(event) =>
                  setStatusFilter(
                    event.target.value as StatusFilter,
                  )
                }
              >
                {filters.map((filter) => (
                  <option
                    key={filter.value}
                    value={filter.value}
                  >
                    {filter.label}
                  </option>
                ))}
              </select>

              <select
                className="wt-org-progress-select"
                aria-label="Sort internship records"
                value={sortBy}
                onChange={(event) =>
                  setSortBy(event.target.value)
                }
              >
                <option value="name">Sort by intern name</option>
                <option value="progress">Highest progress</option>
                <option value="hours">Most approved hours</option>
              </select>
            </div>

            <div
              className="wt-org-progress-results"
              role="status"
            >
              Showing {filteredInternships.length} of{' '}
              {totalInternships} internships
            </div>

            {filteredInternships.length === 0 ? (
              <div className="wt-org-progress-empty">
                <h4>
                  {totalInternships === 0
                    ? 'No internships registered'
                    : 'No matching internships'}
                </h4>

                <p>
                  {totalInternships === 0
                    ? 'Registered internships will appear here.'
                    : 'Try another search term or status filter.'}
                </p>
              </div>
            ) : (
              <div className="wt-org-progress-list">
                {filteredInternships.map((internship) => {
                  const percentage =
                    internship.completionPercentage

                  const width = progressWidth(percentage)

                  return (
                    <article
                      key={internship.internshipId}
                      className="wt-org-progress-record"
                    >
                      <div className="wt-org-progress-record-top">
                        <div>
                          <h4>{internship.internName}</h4>

                          <p className="wt-org-progress-record-subtitle">
                            {internship.internshipTitle}
                          </p>
                        </div>

                        <span
                          className={`wt-org-progress-status ${internship.progressStatus.toLowerCase()}`}
                        >
                          {statusLabels[internship.progressStatus]}
                        </span>
                      </div>

                      <div className="wt-org-progress-details">
                        <div className="wt-org-progress-detail">
                          <span>Supervisor</span>
                          <strong>
                            {internship.supervisorName}
                          </strong>
                        </div>

                        <div className="wt-org-progress-detail">
                          <span>Internship period</span>
                          <strong>
                            {formatDate(internship.startDate)}
                            {' to '}
                            {formatDate(internship.endDate)}
                          </strong>
                        </div>
                      </div>

                      <div className="wt-org-progress-metrics">
                        <div className="wt-org-progress-metric">
                          <span>Required hours</span>
                          <strong>
                            {formatHours(internship.requiredHours)}
                          </strong>
                        </div>

                        <div className="wt-org-progress-metric">
                          <span>Approved hours</span>
                          <strong>
                            {formatHours(internship.approvedHours)}
                          </strong>
                        </div>

                        <div className="wt-org-progress-metric">
                          <span>Pending hours</span>
                          <strong>
                            {formatHours(internship.pendingHours)}
                          </strong>
                        </div>

                        <div className="wt-org-progress-metric">
                          <span>Remaining hours</span>
                          <strong>
                            {formatHours(internship.remainingHours)}
                          </strong>
                        </div>
                      </div>

                      <div className="wt-org-progress-bar-top">
                        <span>Completion progress</span>
                        <strong>
                          {formatPercentage(percentage)}
                        </strong>
                      </div>

                      <div
                        className="wt-org-progress-track"
                        role="progressbar"
                        aria-label={`${internship.internName} internship completion`}
                        aria-valuemin={0}
                        aria-valuemax={100}
                        aria-valuenow={
                          percentage === null ||
                          !Number.isFinite(percentage)
                            ? undefined
                            : width
                        }
                        aria-valuetext={
                          formatPercentage(percentage)
                        }
                      >
                        <div
                          className="wt-org-progress-fill"
                          style={{ width: `${width}%` }}
                        />
                      </div>

                      {percentage === null && (
                        <p className="wt-org-progress-note">
                          Configure required hours to calculate
                          completion progress.
                        </p>
                      )}
                    </article>
                  )
                })}
              </div>
            )}
          </section>
        </>
      )}
    </div>
  )
}
