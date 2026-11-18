
import { useEffect, useState, type ReactNode } from 'react'

import {
  getInternshipHoursSummary,
  type InternshipHoursSummary,
} from '../../services/internshipService'

type Props = {
  internshipId: number
}

type MetricIcon = 'target' | 'check' | 'clock' | 'remaining'

type Metric = {
  label: string
  value: string
  description: string
  icon: MetricIcon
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

function MetricIconView({
  icon,
}: {
  icon: MetricIcon
}): ReactNode {
  const common = {
    width: 22,
    height: 22,
    viewBox: '0 0 24 24',
    fill: 'none',
    stroke: 'currentColor',
    strokeWidth: 1.8,
    strokeLinecap: 'round' as const,
    strokeLinejoin: 'round' as const,
    'aria-hidden': true as const,
  }

  switch (icon) {
    case 'target':
      return (
        <svg {...common}>
          <circle cx="12" cy="12" r="9" />
          <circle cx="12" cy="12" r="5" />
          <circle cx="12" cy="12" r="1" />
        </svg>
      )

    case 'check':
      return (
        <svg {...common}>
          <circle cx="12" cy="12" r="9" />
          <path d="m8 12 2.5 2.5L16 9" />
        </svg>
      )

    case 'clock':
      return (
        <svg {...common}>
          <circle cx="12" cy="12" r="9" />
          <path d="M12 7v5l3.5 2" />
        </svg>
      )

    case 'remaining':
      return (
        <svg {...common}>
          <path d="M12 3a9 9 0 1 1-9 9" />
          <path d="M3 4v5h5" />
          <path d="M12 7v5l4 2" />
        </svg>
      )
  }
}

function formatStatus(status: string): string {
  return status
    .toLowerCase()
    .replaceAll('_', ' ')
    .replace(/\b\w/g, (letter) => letter.toUpperCase())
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

  const metrics: Metric[] = summary
    ? [
        {
          label: 'Required hours',
          value: formatHours(summary.requiredHours),
          description: 'Your internship hours target.',
          icon: 'target',
        },
        {
          label: 'Approved hours',
          value: formatHours(summary.approvedHours),
          description: 'Hours approved by your supervisor.',
          icon: 'check',
        },
        {
          label: 'Pending hours',
          value: formatHours(summary.pendingHours),
          description: 'Hours awaiting supervisor review.',
          icon: 'clock',
        },
        {
          label: 'Remaining hours',
          value: formatHours(summary.remainingHours),
          description: 'Hours remaining to reach your target.',
          icon: 'remaining',
        },
      ]
    : []

  return (
    <section className="admin-section wt-intern-progress">
      <style>{`
        .wt-intern-progress,
        .wt-intern-progress * {
          box-sizing: border-box;
        }

        .wt-intern-progress {
          color: #233b2c;
        }

        .wt-intern-progress .wt-progress-toolbar {
          display: flex;
          justify-content: flex-end;
          margin-top: 18px;
        }

        .wt-intern-progress .wt-progress-refresh {
          display: inline-flex;
          align-items: center;
          justify-content: center;
          gap: 9px;
          min-height: 42px;
          padding: 10px 17px;
          border: 1px solid #d8e6dc;
          border-radius: 10px;
          background: #fff;
          color: #286442;
          font: inherit;
          font-size: 13px;
          font-weight: 700;
          cursor: pointer;
          transition: background 150ms ease, border-color 150ms ease;
        }

        .wt-intern-progress .wt-progress-refresh:hover:not(:disabled) {
          background: #f1f8f3;
          border-color: #b8d4c0;
        }

        .wt-intern-progress .wt-progress-refresh:disabled {
          opacity: 0.6;
          cursor: not-allowed;
        }

        .wt-intern-progress .wt-progress-refresh:focus-visible {
          outline: 3px solid #9ad5ad;
          outline-offset: 2px;
        }

        .wt-intern-progress .wt-intern-progress-grid {
          display: grid !important;
          grid-template-columns: repeat(4, minmax(0, 1fr)) !important;
          gap: 16px !important;
          width: 100%;
          margin-top: 22px !important;
        }

        .wt-intern-progress .wt-intern-progress-card {
          display: flex !important;
          flex-direction: column !important;
          align-items: stretch !important;
          justify-content: flex-start !important;
          min-width: 0;
          min-height: 195px;
          padding: 22px 20px !important;
          border: 1px solid #e0eae2 !important;
          border-radius: 16px !important;
          background: #ffffff !important;
          box-shadow: 0 3px 14px rgba(24, 69, 41, 0.035);
          text-align: left !important;
          gap: 0 !important;
        }

        .wt-intern-progress .wt-progress-card-header {
          display: flex;
          align-items: center;
          justify-content: space-between;
          gap: 12px;
          margin-bottom: 20px;
        }

        .wt-intern-progress .wt-intern-progress-label {
          display: block !important;
          min-width: 0;
          margin: 0 !important;
          color: #62786a !important;
          font-size: 13px !important;
          line-height: 1.5 !important;
          font-weight: 650 !important;
        }

        .wt-intern-progress .wt-progress-icon {
          display: inline-flex;
          align-items: center;
          justify-content: center;
          flex: 0 0 42px;
          width: 42px;
          height: 42px;
          border-radius: 12px;
          background: #edf6ef;
          color: #368354;
        }

        .wt-intern-progress .wt-intern-progress-value {
          display: block !important;
          width: 100%;
          margin: 0 0 13px !important;
          color: #204e33 !important;
          font-size: clamp(21px, 2.2vw, 29px) !important;
          line-height: 1.25 !important;
          font-weight: 800 !important;
          letter-spacing: -0.7px;
          overflow-wrap: anywhere;
          font-variant-numeric: tabular-nums;
        }

        .wt-intern-progress .wt-intern-progress-description {
          display: block !important;
          width: 100%;
          margin: auto 0 0 !important;
          color: #849489 !important;
          font-size: 12px !important;
          line-height: 1.6 !important;
        }

        .wt-intern-progress .wt-intern-progress-completion {
          display: block !important;
          margin-top: 20px !important;
          padding: 26px !important;
          border: 1px solid #e0eae2 !important;
          border-radius: 16px !important;
          background: #ffffff !important;
          box-shadow: 0 3px 14px rgba(24, 69, 41, 0.025);
        }

        .wt-intern-progress .wt-completion-heading {
          display: flex;
          justify-content: space-between;
          align-items: flex-start;
          flex-wrap: wrap;
          gap: 16px;
          margin-bottom: 22px;
        }

        .wt-intern-progress .wt-completion-heading h3 {
          margin: 0 0 7px !important;
          color: #204e33 !important;
          font-size: 17px !important;
          font-weight: 750 !important;
        }

        .wt-intern-progress .wt-completion-heading p {
          margin: 0 !important;
          color: #849489 !important;
          font-size: 13px !important;
          line-height: 1.5 !important;
        }

        .wt-intern-progress .wt-completion-percentage {
          color: #287347;
          font-size: 27px;
          line-height: 1.2;
          font-weight: 800;
          letter-spacing: -0.6px;
          font-variant-numeric: tabular-nums;
        }

        .wt-intern-progress .wt-intern-progress-track {
          display: block !important;
          width: 100% !important;
          height: 12px !important;
          padding: 0 !important;
          margin: 0 !important;
          border: 0 !important;
          border-radius: 999px !important;
          overflow: hidden !important;
          background: #e5eee7 !important;
        }

        .wt-intern-progress .wt-intern-progress-fill {
          display: block;
          height: 100%;
          border-radius: 999px;
          background: linear-gradient(90deg, #368354, #51a36c);
          transition: width 250ms ease;
        }

        .wt-intern-progress .wt-completion-details {
          display: grid;
          grid-template-columns: repeat(3, minmax(0, 1fr));
          gap: 12px;
          margin-top: 24px;
        }

        .wt-intern-progress .wt-completion-detail {
          display: flex;
          flex-direction: column;
          gap: 9px;
          min-width: 0;
          padding: 16px;
          border: 1px solid #e9efe9;
          border-radius: 12px;
          background: #f8fbf8;
        }

        .wt-intern-progress .wt-completion-detail-label {
          color: #718678;
          font-size: 12px;
          font-weight: 600;
        }

        .wt-intern-progress .wt-completion-detail-value {
          color: #28583b;
          font-size: 15px;
          line-height: 1.45;
          font-weight: 750;
          overflow-wrap: anywhere;
          font-variant-numeric: tabular-nums;
        }

        .wt-intern-progress .wt-progress-error {
          margin-top: 18px;
          padding: 14px 16px;
          border: 1px solid #fecaca;
          border-radius: 10px;
          background: #fef2f2;
          color: #b91c1c;
          font-size: 13px;
          line-height: 1.6;
        }

        .wt-intern-progress .wt-progress-loading {
          margin-top: 20px;
          color: #718678;
          font-size: 13px;
        }

        @media (max-width: 1100px) {
          .wt-intern-progress .wt-intern-progress-grid {
            grid-template-columns: repeat(2, minmax(0, 1fr)) !important;
          }
        }

        @media (max-width: 620px) {
          .wt-intern-progress .wt-intern-progress-grid {
            grid-template-columns: 1fr !important;
          }

          .wt-intern-progress .wt-intern-progress-card {
            min-height: 0;
            padding: 20px !important;
          }

          .wt-intern-progress .wt-intern-progress-value {
            font-size: 27px !important;
          }

          .wt-intern-progress .wt-intern-progress-completion {
            padding: 20px !important;
          }

          .wt-intern-progress .wt-completion-details {
            grid-template-columns: 1fr;
          }
        }

        @media (prefers-reduced-motion: reduce) {
          .wt-intern-progress .wt-intern-progress-fill,
          .wt-intern-progress .wt-progress-refresh {
            transition: none;
          }
        }
      `}</style>

      <div className="admin-section-heading">
        <h2>My internship progress</h2>
        <p>
          Track your approved hours and progress toward completing
          your internship.
        </p>
      </div>

      <div className="wt-progress-toolbar">
        <button
          type="button"
          className="wt-progress-refresh"
          onClick={() => setRefreshKey((key) => key + 1)}
          disabled={loading}
        >
          <svg
            width="16"
            height="16"
            viewBox="0 0 24 24"
            fill="none"
            stroke="currentColor"
            strokeWidth="2"
            strokeLinecap="round"
            strokeLinejoin="round"
            aria-hidden="true"
          >
            <path d="M20 11a8 8 0 0 0-14-5L4 8" />
            <path d="M4 4v4h4" />
            <path d="M4 13a8 8 0 0 0 14 5l2-2" />
            <path d="M20 20v-4h-4" />
          </svg>

          {loading ? 'Loading...' : 'Refresh progress'}
        </button>
      </div>

      {loading && (
        <p
          className="wt-progress-loading"
          role="status"
          aria-live="polite"
        >
          Loading your internship progress...
        </p>
      )}

      {error && !loading && (
        <div className="wt-progress-error" role="alert">
          {error}
        </div>
      )}

      {!loading && !error && summary && (
        <>
          <div className="wt-intern-progress-grid">
            {metrics.map((metric) => (
              <div
                className="wt-intern-progress-card"
                key={metric.label}
              >
                <div className="wt-progress-card-header">
                  <span className="wt-intern-progress-label">
                    {metric.label}
                  </span>

                  <span className="wt-progress-icon">
                    <MetricIconView icon={metric.icon} />
                  </span>
                </div>

                <strong className="wt-intern-progress-value">
                  {metric.value}
                </strong>

                <p className="wt-intern-progress-description">
                  {metric.description}
                </p>
              </div>
            ))}
          </div>

          <div className="wt-intern-progress-completion">
            <div className="wt-completion-heading">
              <div>
                <h3>Completion progress</h3>
                <p>
                  Progress is calculated using supervisor-approved hours.
                </p>
              </div>

              <strong className="wt-completion-percentage">
                {formatPercentage(percentage)}
              </strong>
            </div>

            <div
              className="wt-intern-progress-track"
              role="progressbar"
              aria-label="Internship completion"
              aria-valuemin={0}
              aria-valuemax={100}
              aria-valuenow={
                percentage === null || !Number.isFinite(percentage)
                  ? undefined
                  : progressWidth
              }
              aria-valuetext={formatPercentage(percentage)}
            >
              <div
                className="wt-intern-progress-fill"
                style={{ width: `${progressWidth}%` }}
              />
            </div>

            <div className="wt-completion-details">
              <div className="wt-completion-detail">
                <span className="wt-completion-detail-label">
                  Progress status
                </span>
                <strong className="wt-completion-detail-value">
                  {formatStatus(summary.progressStatus)}
                </strong>
              </div>

              <div className="wt-completion-detail">
                <span className="wt-completion-detail-label">
                  Draft hours
                </span>
                <strong className="wt-completion-detail-value">
                  {formatHours(summary.draftHours)}
                </strong>
              </div>

              <div className="wt-completion-detail">
                <span className="wt-completion-detail-label">
                  Rejected hours
                </span>
                <strong className="wt-completion-detail-value">
                  {formatHours(summary.rejectedHours)}
                </strong>
              </div>
            </div>
          </div>
        </>
      )}
    </section>
  )
}
