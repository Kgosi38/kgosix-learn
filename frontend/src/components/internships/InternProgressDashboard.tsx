
import { useEffect, useState } from 'react'

import {
  getInternshipHoursSummary,
  type InternshipHoursSummary,
} from '../../services/internshipService'

type Props = {
  internshipId: number
}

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

export default function InternProgressDashboard({
  internshipId,
}: Props) {
  const [summary, setSummary] =
    useState<InternshipHoursSummary | null>(null)

  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [refreshKey, setRefreshKey] = useState(0)

  useEffect(() => {
    let cancelled = false

    async function loadProgress() {
      setLoading(true)
      setError('')
      setSummary(null)

      try {
        const data = await getInternshipHoursSummary(internshipId)

        if (!cancelled) {
          setSummary(data)
        }
      } catch (err) {
        if (!cancelled) {
          setError(
            err instanceof Error
              ? err.message
              : 'Unable to load internship progress.',
          )
        }
      } finally {
        if (!cancelled) {
          setLoading(false)
        }
      }
    }

    void loadProgress()

    return () => {
      cancelled = true
    }
  }, [internshipId, refreshKey])

  const percentage = summary?.completionPercentage ?? null

  const progressWidth =
    percentage === null || !Number.isFinite(percentage)
      ? 0
      : Math.min(100, Math.max(0, percentage))

  return (
    <section className="admin-section">
      <div className="admin-section-heading">
        <h2>My internship progress</h2>

        <p>
          Track your approved hours and progress toward completing
          your internship.
        </p>
      </div>

      <button
        type="button"
        className="admin-primary-button"
        onClick={() => setRefreshKey((key) => key + 1)}
        disabled={loading}
      >
        {loading ? 'Loading...' : 'Refresh progress'}
      </button>

      {loading && (
        <p role="status" aria-live="polite">
          Loading your internship progress...
        </p>
      )}

      {error && !loading && (
        <p role="alert" style={{ color: '#dc2626' }}>
          {error}
        </p>
      )}

      {!loading && !error && summary && (
        <>
          <div
            className="admin-stats"
            style={{ marginTop: '20px' }}
          >
            <div className="admin-stat-card">
              <span>Required hours</span>

              <strong>
                {formatHours(summary.requiredHours)}
              </strong>

              <p>Your internship hours target.</p>
            </div>

            <div className="admin-stat-card">
              <span>Approved hours</span>

              <strong>
                {formatHours(summary.approvedHours)}
              </strong>

              <p>Hours approved by your supervisor.</p>
            </div>

            <div className="admin-stat-card">
              <span>Pending hours</span>

              <strong>
                {formatHours(summary.pendingHours)}
              </strong>

              <p>Hours awaiting supervisor review.</p>
            </div>

            <div className="admin-stat-card">
              <span>Remaining hours</span>

              <strong>
                {formatHours(summary.remainingHours)}
              </strong>

              <p>Hours remaining to reach your target.</p>
            </div>
          </div>

          <div
            className="admin-account-card"
            style={{
              display: 'block',
              marginTop: '20px',
            }}
          >
            <h3>Completion progress</h3>

            <p>
              <strong>
                {formatPercentage(percentage)}
              </strong>
              {' completed'}
            </p>

            {/* PROGRESS BAR */}
            <div
              role="progressbar"
              aria-label="Internship completion"
              aria-valuemin={0}
              aria-valuemax={100}
              aria-valuenow={
                percentage === null ||
                !Number.isFinite(percentage)
                  ? undefined
                  : progressWidth
              }
              style={{
                display: 'block',
                width: '100%',
                height: '12px',
                padding: 0,
                marginTop: '12px',
                border: 'none',
                borderBottom: 'none',
                boxSizing: 'border-box',
                backgroundColor: '#e5e7eb',
                borderRadius: '999px',
                overflow: 'hidden',
              }}
            >
              <div
                style={{
                  display: 'block',
                  width: `${progressWidth}%`,
                  height: '100%',
                  padding: 0,
                  margin: 0,
                  border: 'none',
                  backgroundColor: '#2563eb',
                  borderRadius: '999px',
                }}
              />
            </div>

            <p style={{ marginTop: '16px' }}>
              <strong>Status:</strong>{' '}
              {summary.progressStatus.replaceAll('_', ' ')}
            </p>

            <p>
              <strong>Draft hours:</strong>{' '}
              {formatHours(summary.draftHours)}
            </p>

            <p>
              <strong>Rejected hours:</strong>{' '}
              {formatHours(summary.rejectedHours)}
            </p>
          </div>
        </>
      )}
    </section>
  )
}
