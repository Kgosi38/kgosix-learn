
import { useCallback, useEffect, useState } from 'react'
import type { FormEvent } from 'react'

import InternProgressDashboard from '../internships/InternProgressDashboard'
import './InternDigitalLogbook.css'
import LogbookEvidencePanel from './LogbookEvidencePanel'
import MyStipendSummary from '../stipends/MyStipendSummary'
import LogbookHrReviewPanel from './LogbookHrReviewPanel'

import {
  getMyInternships,
  type Internship,
} from '../../services/internshipService'

import {
  createLogbookEntry,
  getLogbookEntries,
  updateLogbookEntry,
  submitLogbookEntry,
  type LogbookEntry,
  type LogbookStatus,
} from '../../services/logbookService'

import {
  downloadMonthlyReport,
  type MonthlyReportFormat,
} from '../../services/monthlyReportService'

type InternPage = 'overview' | 'logbook' | 'reports'

type Props = {
  page: InternPage
  onNavigate: (page: InternPage) => void
  firstName: string
}

const MONTHS = [
  'January', 'February', 'March', 'April',
  'May', 'June', 'July', 'August',
  'September', 'October', 'November', 'December',
]

function getLocalDate(): string {
  const now = new Date()
  const year = now.getFullYear()
  const month = String(now.getMonth() + 1).padStart(2, '0')
  const day = String(now.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

function getErrorMessage(error: unknown): string {
  return error instanceof Error
    ? error.message
    : 'Something went wrong. Please try again.'
}

function formatStatus(status: LogbookStatus): string {
  if (status === 'HR_REJECTED') return 'HR changes requested'
  return status.replaceAll('_', ' ').toLowerCase().replace(/\b\w/g, (letter) => letter.toUpperCase())
}

function validateHours(value: string): number | null {
  const trimmed = value.trim()

  if (!/^\d+(?:\.\d{1,2})?$/.test(trimmed)) {
    return null
  }

  const hours = Number(trimmed)

  if (
    !Number.isFinite(hours) ||
    hours <= 0 ||
    hours > 24
  ) {
    return null
  }

  return hours
}

export default function InternDigitalLogbook({
  page,
  onNavigate,
  firstName,
}: Props) {
  const [internships, setInternships] =
    useState<Internship[]>([])

  const [selectedInternshipId, setSelectedInternshipId] =
    useState<number | null>(null)

  const [entries, setEntries] =
    useState<LogbookEntry[]>([])

  const [search, setSearch] = useState('')
  const [statusFilter, setStatusFilter] = useState('ALL')

  const [entryDate, setEntryDate] =
    useState(getLocalDate())

  const [activities, setActivities] = useState('')
  const [hoursWorked, setHoursWorked] = useState('')

  const [editingEntry, setEditingEntry] =
    useState<LogbookEntry | null>(null)

  const [loadingInternships, setLoadingInternships] =
    useState(true)

  const [loadingEntries, setLoadingEntries] =
    useState(false)

  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')

  const [progressRefreshKey, setProgressRefreshKey] =
    useState(0)

  const [reportMonth, setReportMonth] =
    useState(() => new Date().getMonth() + 1)

  const [reportYear, setReportYear] =
    useState(() => new Date().getFullYear())

  const [downloadingReport, setDownloadingReport] =
    useState(false)

  const [reportError, setReportError] = useState('')

  const [reportFormat, setReportFormat] = useState<MonthlyReportFormat>('pdf')

  const selectedInternship =
    internships.find(
      (internship) =>
        internship.id === selectedInternshipId,
    ) ?? null

  const loadInternships = useCallback(async () => {
    try {
      setLoadingInternships(true)
      setError('')

      const data = await getMyInternships()

      setInternships(data)

      setSelectedInternshipId((current) => {
        if (
          current !== null &&
          data.some((item) => item.id === current)
        ) {
          return current
        }

        return data[0]?.id ?? null
      })
    } catch (err) {
      setError(getErrorMessage(err))
    } finally {
      setLoadingInternships(false)
    }
  }, [])

  const loadEntries = useCallback(
    async (internshipId: number) => {
      try {
        setLoadingEntries(true)
        setError('')

        const data = await getLogbookEntries(internshipId)

        setEntries(
          [...data].sort((a, b) =>
            b.entryDate.localeCompare(a.entryDate),
          ),
        )
      } catch (err) {
        setError(getErrorMessage(err))
      } finally {
        setLoadingEntries(false)
      }
    },
    [],
  )

  useEffect(() => {
    void loadInternships()
  }, [loadInternships])

  useEffect(() => {
    if (selectedInternshipId === null) {
      setEntries([])
      return
    }

    setEntries([])
    void loadEntries(selectedInternshipId)
  }, [selectedInternshipId, loadEntries])

  function resetForm() {
    setEditingEntry(null)
    setEntryDate(getLocalDate())
    setActivities('')
    setHoursWorked('')
  }

  function selectInternship(value: string) {
    const id = Number(value)

    if (!Number.isSafeInteger(id) || id <= 0) {
      return
    }

    setSelectedInternshipId(id)
    setEntries([])
    setError('')
    setSuccess('')
    setReportError('')
    resetForm()
  }

  function startEditing(entry: LogbookEntry) {
    if (
      entry.status !== 'DRAFT' &&
      entry.status !== 'REJECTED' &&
      entry.status !== 'HR_REJECTED'
    ) {
      return
    }

    setEditingEntry(entry)
    setEntryDate(entry.entryDate)
    setActivities(entry.activities)
    setHoursWorked(String(entry.hoursWorked))

    setError('')
    setSuccess('')

    onNavigate('logbook')

    window.scrollTo({
      top: 0,
      behavior: 'smooth',
    })
  }

  function validateForm(): number | null {
    if (!selectedInternship) {
      setError('Please select an internship.')
      return null
    }

    if (selectedInternship.status !== 'ACTIVE') {
      setError('This internship is not active.')
      return null
    }

    if (!entryDate) {
      setError('Please select an entry date.')
      return null
    }

    const today = getLocalDate()

    if (
      entryDate < selectedInternship.startDate ||
      entryDate > today ||
      (
        selectedInternship.endDate !== null &&
        entryDate > selectedInternship.endDate
      )
    ) {
      setError(
        'The entry date must be within the internship period and cannot be in the future.',
      )
      return null
    }

    if (!activities.trim()) {
      setError('Please describe your daily activities.')
      return null
    }

    if (activities.trim().length > 10000) {
      setError('Activities cannot exceed 10,000 characters.')
      return null
    }

    const hours = validateHours(hoursWorked)

    if (hours === null) {
      setError(
        'Enter valid hours greater than 0 and up to 24, with at most two decimal places.',
      )
      return null
    }

    return hours
  }

  async function handleSave(
    event: FormEvent<HTMLFormElement>,
  ) {
    event.preventDefault()

    const hours = validateForm()

    if (hours === null || !selectedInternship) {
      return
    }

    try {
      setSaving(true)
      setError('')
      setSuccess('')

      if (editingEntry) {
        await updateLogbookEntry(editingEntry.id, {
          activities: activities.trim(),
          hoursWorked: hours,
          version: editingEntry.version,
        })

        setSuccess(
          'Logbook entry updated and saved as a draft.',
        )
      } else {
        await createLogbookEntry({
          internshipId: selectedInternship.id,
          entryDate,
          activities: activities.trim(),
          hoursWorked: hours,
        })

        setSuccess(
          'Daily logbook entry saved as a draft.',
        )
      }

      resetForm()
      await loadEntries(selectedInternship.id)

      setProgressRefreshKey((key) => key + 1)
    } catch (err) {
      setError(getErrorMessage(err))
    } finally {
      setSaving(false)
    }
  }

  async function handleSubmit(entry: LogbookEntry) {
    if (
      !window.confirm(
        'Submit this entry to your supervisor for approval?',
      )
    ) {
      return
    }

    try {
      setSaving(true)
      setError('')
      setSuccess('')

      await submitLogbookEntry(entry.id)

      setSuccess(
        'Entry submitted to your supervisor.',
      )

      if (selectedInternshipId !== null) {
        await loadEntries(selectedInternshipId)
        setProgressRefreshKey((key) => key + 1)
      }
    } catch (err) {
      setError(getErrorMessage(err))
    } finally {
      setSaving(false)
    }
  }

  async function handleDownloadReport() {
    if (
      selectedInternshipId === null ||
      downloadingReport
    ) {
      return
    }

    if (
      !Number.isInteger(reportYear) ||
      reportYear < 2000 ||
      reportYear > 2100
    ) {
      setReportError('Please enter a valid report year.')
      return
    }

    try {
      setDownloadingReport(true)
      setReportError('')

      await downloadMonthlyReport(
        selectedInternshipId,
        reportYear,
        reportMonth,
        reportFormat,
      )
    } catch (err) {
      setReportError(getErrorMessage(err))
    } finally {
      setDownloadingReport(false)
    }
  }

  const today = getLocalDate()

  const canCreateEntry =
    selectedInternship !== null &&
    selectedInternship.status === 'ACTIVE' &&
    selectedInternship.startDate <= today &&
    (
      selectedInternship.endDate === null ||
      selectedInternship.endDate >= today
    )

  const totalHours = entries.reduce(
    (sum, entry) => sum + Number(entry.hoursWorked),
    0,
  )

  const approvedHours = entries
    .filter((entry) => entry.status === 'APPROVED')
    .reduce(
      (sum, entry) => sum + Number(entry.hoursWorked),
      0,
    )

  const pendingHours = entries
    .filter((entry) => entry.status === 'SUBMITTED')
    .reduce(
      (sum, entry) => sum + Number(entry.hoursWorked),
      0,
    )

  const filteredEntries = entries.filter((entry) => {
    const matchesStatus =
      statusFilter === 'ALL' ||
      entry.status === statusFilter

    const matchesSearch =
      `${entry.activities} ${entry.entryDate}`
        .toLowerCase()
        .includes(search.toLowerCase())

    return matchesStatus && matchesSearch
  })

  const shownEntries =
    page === 'overview'
      ? filteredEntries.slice(0, 5)
      : filteredEntries

  return (
    <section className="wt-intern-workspace">
      <div className="wt-page-heading">
        <div>
          <span className="wt-eyebrow">
            YOUR WORKSPACE
          </span>

          <h2>
            {page === 'overview'
              ? 'Make every day count.'
              : page === 'logbook'
                ? 'Your work, documented.'
                : 'The bigger picture.'}
          </h2>

          <p>
            {page === 'overview'
              ? `Welcome back, ${firstName}. A little progress today. A stronger story tomorrow.`
              : page === 'logbook'
                ? 'Every entry tells the story of what you have learned.'
                : 'See your progress and download your monthly experience report.'}
          </p>
        </div>

        {page === 'overview' && (
          <button
            className="wt-button"
            type="button"
            onClick={() => {
              resetForm()
              onNavigate('logbook')
            }}
          >
            + New entry
          </button>
        )}
      </div>

      {error && (
        <div
          className="wt-alert wt-alert-error"
          role="alert"
        >
          {error}
        </div>
      )}

      {success && (
        <div
          className="wt-alert wt-alert-success"
          role="status"
        >
          {success}
        </div>
      )}

      <div className="wt-internship-picker wt-panel wt-modern-internship-picker">
        <div className="wt-picker-heading">
          <div className="wt-picker-heading-icon" aria-hidden="true">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round">
              <rect x="3" y="7" width="18" height="14" rx="2" />
              <path d="M8 7V5a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2M3 12a22 22 0 0 0 18 0" />
            </svg>
          </div>
          <div>
            <label htmlFor="internship-select" className="wt-picker-title">
              Assigned internship
            </label>
            <p className="wt-picker-description">
              Select the internship you want to manage
            </p>
          </div>
        </div>

        {loadingInternships ? (
          <p className="wt-picker-message" role="status">Loading your internships...</p>
        ) : internships.length === 0 ? (
          <p className="wt-picker-message">
            No internships assigned yet. Contact your organisation administrator.
          </p>
        ) : (
          <div className="wt-picker-select-wrap">
            <select
              id="internship-select"
              className="wt-picker-select"
              value={selectedInternshipId ?? ''}
              disabled={saving}
              onChange={(event) => selectInternship(event.target.value)}
            >
              {internships.map((internship) => (
                <option key={internship.id} value={internship.id}>
                  {internship.title}
                </option>
              ))}
            </select>
            <svg className="wt-picker-chevron" aria-hidden="true" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
              <path d="m6 9 6 6 6-6" />
            </svg>
          </div>
        )}

        {selectedInternship && (
          <div className="wt-picker-meta">
            <span className={`wt-picker-status wt-picker-status-${selectedInternship.status.toLowerCase()}`}>
              <span className="wt-picker-status-dot" aria-hidden="true" />
              {selectedInternship.status.charAt(0) + selectedInternship.status.slice(1).toLowerCase().replaceAll('_', ' ')}
            </span>
            <span className="wt-picker-dates">
              {selectedInternship.startDate} to {selectedInternship.endDate ?? 'ongoing'}
            </span>
          </div>
        )}
      </div>

      {page === 'overview' && (
        <>
          <div className="wt-metric-grid">
            <div className="wt-metric">
              <span>Total hours logged</span>
              <strong>{totalHours.toFixed(2)}</strong>
              <small>Across all entry statuses</small>
            </div>

            <div className="wt-metric">
              <span>Approved hours</span>
              <strong>{approvedHours.toFixed(2)}</strong>
              <small>Confirmed by your supervisor</small>
            </div>

            <div className="wt-metric">
              <span>Awaiting approval</span>
              <strong>{pendingHours.toFixed(2)}</strong>
              <small>Submitted hours</small>
            </div>

            <div className="wt-metric">
              <span>Your logbook</span>
              <strong>{entries.length}</strong>
              <small>Total entries recorded</small>
            </div>
          </div>

          <div className="wt-encouragement">
            <div>
              <span>KEEP BUILDING YOUR STORY</span>

              <h3>
                Your next chapter starts with today's entry.
              </h3>

              <p>
                Capture the work you did and the skills
                you gained.
              </p>
            </div>

            <button
              type="button"
              onClick={() => onNavigate('logbook')}
            >
              Document your day →
            </button>
          </div>

          {selectedInternship && (
            <div className="wt-progress-panel">
              <InternProgressDashboard
                key={
                  `${selectedInternship.id}-${progressRefreshKey}`
                }
                internshipId={selectedInternship.id}
              />
              <MyStipendSummary internshipId={selectedInternship.id} />
            </div>
          )}
        </>
      )}

      {page === 'reports' && (
        <section className="wt-panel wt-report-panel">
          <span className="wt-eyebrow">
            MONTHLY EXPERIENCE REPORT
          </span>

          <h3>Download your monthly logbook</h3>

          <p>
            Download your monthly logbook report in PDF, Word, Excel or CSV format.
            Each format includes recorded hours, entry statuses and supervisor feedback.
          </p>

          {selectedInternship ? (
            <>
              <div className="wt-report-controls">
                <label>
                  File format
                  <select
                    value={reportFormat}
                    disabled={downloadingReport}
                    onChange={(event) => {
                      setReportFormat(event.target.value as MonthlyReportFormat)
                      setReportError('')
                    }}
                  >
                    <option value="pdf">PDF (.pdf)</option>
                    <option value="docx">Microsoft Word (.docx)</option>
                    <option value="xlsx">Microsoft Excel (.xlsx)</option>
                    <option value="csv">CSV (.csv)</option>
                  </select>
                </label>

                <label>
                  Month
                  <select
                    value={reportMonth}
                    disabled={downloadingReport}
                    onChange={(event) => {
                      setReportMonth(
                        Number(event.target.value),
                      )
                      setReportError('')
                    }}
                  >
                    {MONTHS.map((month, index) => (
                      <option
                        key={month}
                        value={index + 1}
                      >
                        {month}
                      </option>
                    ))}
                  </select>
                </label>

                <label>
                  Year
                  <input
                    type="number"
                    min="2000"
                    max="2100"
                    step="1"
                    value={reportYear}
                    disabled={downloadingReport}
                    onChange={(event) => {
                      setReportYear(
                        Number(event.target.value),
                      )
                      setReportError('')
                    }}
                  />
                </label>
              </div>

              {reportError && (
                <p role="alert" className="wt-error">
                  {reportError}
                </p>
              )}

              <button
                className="wt-button"
                type="button"
                disabled={
                  downloadingReport ||
                  !Number.isInteger(reportYear) ||
                  reportYear < 2000 ||
                  reportYear > 2100
                }
                onClick={() =>
                  void handleDownloadReport()
                }
              >
                {downloadingReport
                  ? 'Generating report...'
                  : `Download monthly ${reportFormat.toUpperCase()}`}
              </button>

              <div className="wt-report-note">
                Your report is generated from your real
                logbook records. Approval status is shown
                separately.
              </div>
            </>
          ) : (
            <p>
              Select an assigned internship to generate
              a report.
            </p>
          )}
        </section>
      )}

      {page === 'logbook' && selectedInternship && (
        <section
          className="wt-panel wt-entry-form"
          id="new-entry"
        >
          <div className="wt-section-heading">
            <div>
              <span className="wt-eyebrow">
                DAILY RECORD
              </span>

              <h3>
                {editingEntry
                  ? 'Edit daily entry'
                  : 'New daily entry'}
              </h3>
            </div>
          </div>

          {!canCreateEntry && (
            <p className="wt-warning">
              This internship is outside its active date
              range. New entries cannot be recorded.
            </p>
          )}

          <form
            onSubmit={(event) =>
              void handleSave(event)
            }
          >
            <div className="wt-form-grid">
              <label>
                Entry date
                <input
                  type="date"
                  value={entryDate}
                  min={selectedInternship.startDate}
                  max={
                    selectedInternship.endDate &&
                    selectedInternship.endDate < today
                      ? selectedInternship.endDate
                      : today
                  }
                  disabled={
                    saving || editingEntry !== null
                  }
                  onChange={(event) =>
                    setEntryDate(event.target.value)
                  }
                  required
                />
              </label>

              <label>
                Hours worked
                <input
                  type="number"
                  min="0.01"
                  max="24"
                  step="0.01"
                  value={hoursWorked}
                  disabled={saving}
                  onChange={(event) =>
                    setHoursWorked(event.target.value)
                  }
                  placeholder="e.g. 8.00"
                  required
                />
              </label>
            </div>

            <label>
              Daily activities
              <textarea
                rows={5}
                maxLength={10000}
                value={activities}
                disabled={saving}
                onChange={(event) =>
                  setActivities(event.target.value)
                }
                placeholder="Describe your tasks, what you learned and the work you performed."
                required
              />
            </label>

            <small className="wt-character-count">
              {activities.length} / 10,000 characters
            </small>

            <div className="wt-actions">
              <button
                className="wt-button"
                type="submit"
                disabled={
                  saving || !canCreateEntry
                }
              >
                {saving
                  ? 'Saving...'
                  : editingEntry
                    ? 'Update draft'
                    : 'Save draft'}
              </button>

              {editingEntry && (
                <button
                  className="wt-button-secondary"
                  type="button"
                  disabled={saving}
                  onClick={resetForm}
                >
                  Cancel editing
                </button>
              )}
            </div>
          </form>
        </section>
      )}

      {(page === 'overview' || page === 'logbook') && (
        <section className="wt-panel wt-entries-panel">
          <div className="wt-section-heading">
            <div>
              <span className="wt-eyebrow">
                YOUR RECORDS
              </span>

              <h3>
                {page === 'overview'
                  ? 'Recent entries'
                  : 'All logbook entries'}
              </h3>
            </div>

            {page === 'overview' && (
              <button
                className="wt-text-link"
                type="button"
                onClick={() =>
                  onNavigate('logbook')
                }
              >
                View all entries →
              </button>
            )}
          </div>

          <div className="wt-entry-filters">
            <input
              aria-label="Search entries"
              placeholder="Search activities or dates..."
              value={search}
              onChange={(event) =>
                setSearch(event.target.value)
              }
            />

            <select
              aria-label="Filter by status"
              value={statusFilter}
              onChange={(event) =>
                setStatusFilter(event.target.value)
              }
            >
              <option value="ALL">
                All statuses
              </option>
              <option value="DRAFT">Draft</option>
              <option value="SUBMITTED">
                Submitted
              </option>
              <option value="APPROVED">
                Approved
              </option>
              <option value="REJECTED">
                Supervisor rejected
              </option>
              <option value="HR_REJECTED">
                HR changes requested
              </option>
            </select>
          </div>

          {loadingEntries ? (
            <p>Loading entries...</p>
          ) : shownEntries.length === 0 ? (
            <div className="wt-empty">
              <span>▤</span>

              <h4>No entries to show</h4>

              <p>
                Your recorded work will appear here.
                Create your first entry to get started.
              </p>
            </div>
          ) : (
            <div className="wt-table-wrap">
              <table className="wt-entry-table">
                <thead>
                  <tr>
                    <th>Date</th>
                    <th>Activity</th>
                    <th>Hours</th>
                    <th>Status</th>
                    {page === 'logbook' && (
                      <th>Actions</th>
                    )}
                  </tr>
                </thead>

                <tbody>
                  {shownEntries.map((entry) => (
                    <tr key={entry.id}>
                      <td>{entry.entryDate}</td>

                      <td>
                        <div className="wt-activity">
                          {entry.activities}
                        </div>

                        {entry.supervisorFeedback && (
                          <div className="wt-feedback">
                            <strong>
                              Supervisor feedback:
                            </strong>{' '}
                            {entry.supervisorFeedback}
                          </div>
                        )}
                        <LogbookEvidencePanel
                          entryId={entry.id}
                          editable={entry.status === 'DRAFT' || entry.status === 'REJECTED' || entry.status === 'HR_REJECTED'}
                        />
                        <LogbookHrReviewPanel entryId={entry.id} />
                      </td>

                      <td>{entry.hoursWorked}</td>

                      <td>
                        <span
                          className={
                            `wt-status wt-status-${entry.status.toLowerCase()}`
                          }
                        >
                          {formatStatus(entry.status)}
                        </span>
                      </td>

                      {page === 'logbook' && (
                        <td>
                          <div className="wt-actions">
                            {(
                              entry.status === 'DRAFT' ||
                              entry.status === 'REJECTED' ||
                              entry.status === 'HR_REJECTED'
                            ) && (
                              <button
                                type="button"
                                className="wt-button-secondary"
                                disabled={
                                  saving ||
                                  !canCreateEntry
                                }
                                onClick={() =>
                                  startEditing(entry)
                                }
                              >
                                Edit
                              </button>
                            )}

                            {entry.status === 'DRAFT' && (
                              <button
                                type="button"
                                className="wt-button-small"
                                disabled={
                                  saving ||
                                  !canCreateEntry
                                }
                                onClick={() =>
                                  void handleSubmit(entry)
                                }
                              >
                                Submit
                              </button>
                            )}
                          </div>
                        </td>
                      )}
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </section>
      )}
    </section>
  )
}
