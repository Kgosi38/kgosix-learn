import { useEffect, useState, type FormEvent } from 'react'

type InternshipStatus = 'ACTIVE' | 'COMPLETED' | 'CANCELLED'
type PlatformInternship = {
  id: number
  organisationId: number
  organisationName: string
  internId: number
  internName: string
  supervisorId: number
  supervisorName: string
  title: string
  startDate: string
  endDate: string | null
  requiredHours: number | null
  status: InternshipStatus
  createdAt: string | null
}

type PageResponse<T> = {
  content: T[]
  totalElements: number
  totalPages: number
  number: number
  size: number
  first: boolean
  last: boolean
}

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

export default function PlatformInternshipManagement() {
  const [records, setRecords] = useState<PlatformInternship[]>([])
  const [searchInput, setSearchInput] = useState('')
  const [search, setSearch] = useState('')
  const [statusFilter, setStatusFilter] = useState<'' | InternshipStatus>('')
  const [page, setPage] = useState(0)
  const [totalPages, setTotalPages] = useState(0)
  const [totalElements, setTotalElements] = useState(0)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    const controller = new AbortController()

    async function loadRecords() {
      setLoading(true)
      setError('')

      const params = new URLSearchParams({
        page: String(page),
        size: '20',
        sort: 'createdAt,desc',
      })
      if (search) params.set('search', search)
      if (statusFilter) params.set('status', statusFilter)

      try {
        const response = await fetch(
          `/api/platform/internships?${params.toString()}`,
          {
            method: 'GET',
            credentials: 'include',
            cache: 'no-store',
            headers: { Accept: 'application/json' },
            signal: controller.signal,
          },
        )

        if (response.status === 401) {
          throw new Error('Your session has expired. Please sign in again.')
        }
        if (response.status === 403) {
          throw new Error('You do not have permission to view platform internships.')
        }
        if (!response.ok) {
          throw new Error('Unable to load internship records. Please try again.')
        }

        const result = (await response.json()) as PageResponse<PlatformInternship>
        if (!controller.signal.aborted) {
          setRecords(result.content)
          setTotalPages(result.totalPages)
          setTotalElements(result.totalElements)
        }
      } catch (err) {
        if (!controller.signal.aborted) {
          setError(err instanceof Error ? err.message : 'Unable to load internships.')
        }
      } finally {
        if (!controller.signal.aborted) setLoading(false)
      }
    }

    void loadRecords()
    return () => controller.abort()
  }, [page, search, statusFilter])

  function submitSearch(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setPage(0)
    setSearch(searchInput.trim())
  }

  function changeStatus(value: string) {
    setPage(0)
    setStatusFilter(value as '' | InternshipStatus)
  }

  return (
    <section className="wt-platform-internships" aria-labelledby="wt-platform-internships-title">
      <style>{`
        .wt-platform-internships { width: 100%; color: #284633; }
        .wt-platform-internships * { box-sizing: border-box; }
        .wt-pi-heading { display:flex; align-items:flex-end; justify-content:space-between; gap:16px; flex-wrap:wrap; margin-bottom:20px; }
        .wt-pi-heading h2 { margin:0 0 7px; color:#284c37; font-size:clamp(23px,3vw,30px); letter-spacing:-.7px; }
        .wt-pi-heading p { margin:0; color:#718078; font-size:14px; }
        .wt-pi-count { color:#55705f; font-size:13px; font-weight:700; }
        .wt-pi-filters { display:flex; gap:10px; flex-wrap:wrap; margin-bottom:18px; }
        .wt-pi-filters input, .wt-pi-filters select { min-height:42px; border:1px solid #dce6df; border-radius:9px; padding:9px 12px; background:#fff; color:#284633; }
        .wt-pi-filters input { flex:1 1 240px; min-width:180px; }
        .wt-pi-filters select { min-width:155px; }
        .wt-pi-filters button, .wt-pi-pagination button { min-height:42px; border:0; border-radius:9px; padding:9px 15px; background:#285d3e; color:white; font-weight:700; cursor:pointer; }
        .wt-pi-filters button:disabled, .wt-pi-pagination button:disabled { opacity:.45; cursor:not-allowed; }
        .wt-pi-table-wrap { overflow-x:auto; border:1px solid #e2eae4; border-radius:12px; background:white; }
        .wt-pi-table { width:100%; border-collapse:collapse; min-width:850px; }
        .wt-pi-table th { padding:13px 14px; background:#f5f8f5; color:#64766a; text-align:left; font-size:11px; text-transform:uppercase; letter-spacing:.6px; white-space:nowrap; }
        .wt-pi-table td { padding:14px; border-top:1px solid #edf1ee; color:#385243; font-size:13px; vertical-align:top; }
        .wt-pi-table td strong { display:block; color:#284c37; font-size:13px; }
        .wt-pi-muted { display:block; margin-top:4px; color:#839087; font-size:12px; }
        .wt-pi-status { display:inline-flex; border-radius:999px; padding:5px 9px; background:#edf5ef; color:#356448; font-size:11px; font-weight:800; }
        .wt-pi-status.completed { background:#eef1f7; color:#4f607e; }
        .wt-pi-status.cancelled { background:#f9eeee; color:#9a4d4d; }
        .wt-pi-message { padding:18px; border-radius:10px; background:#f5f8f5; color:#63756a; }
        .wt-pi-error { padding:14px 16px; border-radius:9px; background:#fff1f0; color:#a13e37; }
        .wt-pi-pagination { display:flex; align-items:center; justify-content:flex-end; gap:12px; margin-top:16px; }
        .wt-pi-pagination span { color:#718078; font-size:13px; }
        @media(max-width:600px) { .wt-pi-pagination { justify-content:space-between; } }
      `}</style>

      <div className="wt-pi-heading">
        <div>
          <h2 id="wt-platform-internships-title">Platform internship oversight</h2>
          <p>Read-only view of internship records across WorkTrail.</p>
        </div>
        <span className="wt-pi-count">{totalElements.toLocaleString('en-ZA')} records</span>
      </div>

      <form className="wt-pi-filters" onSubmit={submitSearch}>
        <input
          aria-label="Search internships"
          placeholder="Search title, organisation, intern or supervisor"
          value={searchInput}
          onChange={(event) => setSearchInput(event.target.value)}
        />
        <select
          aria-label="Filter by internship status"
          value={statusFilter}
          onChange={(event) => changeStatus(event.target.value)}
        >
          <option value="">All statuses</option>
          <option value="ACTIVE">Active</option>
          <option value="COMPLETED">Completed</option>
          <option value="CANCELLED">Cancelled</option>
        </select>
        <button type="submit">Search</button>
      </form>

      {error && <p className="wt-pi-error" role="alert">{error}</p>}
      {loading ? (
        <p className="wt-pi-message" role="status">Loading internship records…</p>
      ) : records.length === 0 ? (
        <p className="wt-pi-message">No internship records match your search.</p>
      ) : (
        <div className="wt-pi-table-wrap">
          <table className="wt-pi-table">
            <thead>
              <tr>
                <th>Internship</th>
                <th>Organisation</th>
                <th>Intern</th>
                <th>Supervisor</th>
                <th>Period</th>
                <th>Status</th>
              </tr>
            </thead>
            <tbody>
              {records.map((record) => (
                <tr key={record.id}>
                  <td>
                    <strong>{record.title}</strong>
                    <span className="wt-pi-muted">#{record.id} · {record.requiredHours == null ? 'Hours not set' : `${record.requiredHours} required hours`}</span>
                  </td>
                  <td>
                    <strong>{record.organisationName}</strong>
                    <span className="wt-pi-muted">Organisation #{record.organisationId}</span>
                  </td>
                  <td>
                    <strong>{record.internName}</strong>
                    <span className="wt-pi-muted">Intern #{record.internId}</span>
                  </td>
                  <td>
                    <strong>{record.supervisorName}</strong>
                    <span className="wt-pi-muted">Supervisor #{record.supervisorId}</span>
                  </td>
                  <td>
                    <strong>{formatDate(record.startDate)}</strong>
                    <span className="wt-pi-muted">to {formatDate(record.endDate)}</span>
                  </td>
                  <td>
                    <span className={`wt-pi-status ${record.status.toLowerCase()}`}>
                      {statusLabels[record.status]}
                    </span>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      <div className="wt-pi-pagination">
        <button type="button" disabled={loading || page <= 0} onClick={() => setPage((value) => Math.max(0, value - 1))}>Previous</button>
        <span>Page {totalPages === 0 ? 0 : page + 1} of {totalPages}</span>
        <button type="button" disabled={loading || page + 1 >= totalPages} onClick={() => setPage((value) => value + 1)}>Next</button>
      </div>
    </section>
  )
}
