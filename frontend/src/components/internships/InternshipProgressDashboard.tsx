import { useEffect, useMemo, useState, type ReactNode } from 'react'
import {
  getInternshipProgressDashboard,
  type InternshipProgress,
  type InternshipProgressStatus,
} from '../../services/internshipProgressService'

type StatusFilter = InternshipProgressStatus | 'ALL'
type SortBy = 'name' | 'progress' | 'hours'
type IconName = 'briefcase' | 'activity' | 'check' | 'clock' | 'refresh' | 'chevron' | 'search'

const statusLabels: Record<InternshipProgressStatus, string> = {
  NOT_CONFIGURED: 'Not configured',
  NOT_STARTED: 'Not started',
  IN_PROGRESS: 'In progress',
  COMPLETED: 'Completed',
}

const statusOptions: { value: StatusFilter; label: string }[] = [
  { value: 'ALL', label: 'All internships' },
  { value: 'IN_PROGRESS', label: 'In progress' },
  { value: 'COMPLETED', label: 'Completed' },
  { value: 'NOT_STARTED', label: 'Not started' },
  { value: 'NOT_CONFIGURED', label: 'Not configured' },
]
const sortOptions: { value: SortBy; label: string }[] = [
  { value: 'name', label: 'Sort by intern name' },
  { value: 'progress', label: 'Highest progress' },
  { value: 'hours', label: 'Most approved hours' },
]

function Icon({ name, size = 20 }: { name: IconName; size?: number }): ReactNode {
  const paths: Record<IconName, ReactNode> = {
    briefcase: <><rect x="3" y="7" width="18" height="14" rx="2" /><path d="M8 7V5a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2M3 12h18M10 12v2h4v-2" /></>,
    activity: <><circle cx="12" cy="12" r="9" /><path d="M12 7v5l3 2" /></>,
    check: <><circle cx="12" cy="12" r="9" /><path d="m8 12 2.5 2.5L16 9" /></>,
    clock: <><rect x="4" y="3" width="16" height="18" rx="2" /><path d="M8 8h8M8 12h8M8 16h5" /></>,
    refresh: <><path d="M20 11a8 8 0 0 0-14-5L4 8M4 4v4h4M4 13a8 8 0 0 0 14 5l2-2M20 20v-4h-4" /></>,
    chevron: <path d="m6 9 6 6 6-6" />,
    search: <><circle cx="11" cy="11" r="7" /><path d="m16 16 5 5" /></>,
  }
  return <svg width={size} height={size} viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">{paths[name]}</svg>
}

function formatHours(value: number | null): string {
  if (value === null || !Number.isFinite(Number(value))) return 'Not configured'
  return `${Number(value).toLocaleString('en-ZA', { maximumFractionDigits: 2 })} hrs`
}
function formatPercentage(value: number | null): string {
  if (value === null || !Number.isFinite(Number(value))) return 'N/A'
  return `${Number(value).toLocaleString('en-ZA', { maximumFractionDigits: 2 })}%`
}
function formatDate(value: string | null): string {
  if (!value) return 'Ongoing'
  const date = new Date(`${value}T12:00:00`)
  return Number.isNaN(date.getTime()) ? value : date.toLocaleDateString('en-ZA', { day: 'numeric', month: 'short', year: 'numeric' })
}
function progressWidth(value: number | null): number {
  return value === null || !Number.isFinite(Number(value)) ? 0 : Math.min(100, Math.max(0, Number(value)))
}

function Dropdown<T extends string>({ label, value, options, onChange }: {
  label: string
  value: T
  options: { value: T; label: string }[]
  onChange: (value: T) => void
}) {
  return <label className="wtp-field wtp-select-field">
    <span>{label}</span>
    <span className="wtp-select-wrap">
      <select value={value} onChange={(event) => onChange(event.target.value as T)} aria-label={label}>
        {options.map((option) => <option key={option.value} value={option.value}>{option.label}</option>)}
      </select>
      <Icon name="chevron" size={17} />
    </span>
  </label>
}

export default function InternshipProgressDashboard() {
  const [internships, setInternships] = useState<InternshipProgress[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [refreshKey, setRefreshKey] = useState(0)
  const [search, setSearch] = useState('')
  const [statusFilter, setStatusFilter] = useState<StatusFilter>('ALL')
  const [sortBy, setSortBy] = useState<SortBy>('name')

  useEffect(() => {
    const controller = new AbortController()
    async function loadDashboard() {
      setLoading(true)
      setError('')
      try {
        const data = await getInternshipProgressDashboard(controller.signal)
        if (!controller.signal.aborted) setInternships(data)
      } catch (err) {
        if (!controller.signal.aborted) {
          setError(err instanceof Error ? err.message : 'Unable to load internship progress.')
        }
      } finally {
        if (!controller.signal.aborted) setLoading(false)
      }
    }
    void loadDashboard()
    return () => controller.abort()
  }, [refreshKey])

  const totalInternships = internships.length
  const completedInternships = internships.filter((item) => item.progressStatus === 'COMPLETED').length
  const inProgressInternships = internships.filter((item) => item.progressStatus === 'IN_PROGRESS').length
  const approvedHours = internships.reduce((total, item) => total + (Number(item.approvedHours) || 0), 0)
  const pendingHours = internships.reduce((total, item) => total + (Number(item.pendingHours) || 0), 0)

  const filteredInternships = useMemo(() => {
    const query = search.trim().toLowerCase()
    return internships.filter((item) => {
      const matchesSearch = !query || [item.internName, item.supervisorName, item.internshipTitle]
        .some((value) => String(value ?? '').toLowerCase().includes(query))
      return matchesSearch && (statusFilter === 'ALL' || item.progressStatus === statusFilter)
    }).sort((a, b) => {
      if (sortBy === 'progress') return (b.completionPercentage ?? -1) - (a.completionPercentage ?? -1)
      if (sortBy === 'hours') return b.approvedHours - a.approvedHours
      return a.internName.localeCompare(b.internName)
    })
  }, [internships, search, statusFilter, sortBy])

  const stats: { label: string; value: string; note: string; icon: IconName }[] = [
    { label: 'Total internships', value: String(totalInternships), note: 'Registered internships', icon: 'briefcase' },
    { label: 'In progress', value: String(inProgressInternships), note: 'Working toward required hours', icon: 'activity' },
    { label: 'Completed', value: String(completedInternships), note: 'Required hours reached', icon: 'check' },
    { label: 'Approved hours', value: formatHours(approvedHours), note: `${formatHours(pendingHours)} awaiting review`, icon: 'clock' },
  ]
  const refreshDashboard = () => setRefreshKey((key) => key + 1)

  return <div className="wtp-dashboard">
    <style>{`
      .wtp-dashboard,.wtp-dashboard *{box-sizing:border-box}
      .wtp-dashboard{width:100%;color:#284633}
      .wtp-dashboard button,.wtp-dashboard input,.wtp-dashboard select{font:inherit}
      .wtp-header{display:flex;justify-content:space-between;align-items:center;gap:20px;flex-wrap:wrap;margin-bottom:26px}
      .wtp-eyebrow{display:block;margin-bottom:9px;color:#518867;font-size:11px;font-weight:800;letter-spacing:1.4px}
      .wtp-header h2{margin:0;color:#284c37;font-size:clamp(23px,3vw,30px);letter-spacing:-.7px}
      .wtp-header p{margin:9px 0 0;color:#819187;font-size:13px;line-height:1.6}
      .wtp-refresh{display:inline-flex;align-items:center;gap:9px;justify-content:center;min-height:43px;padding:10px 16px;border:1px solid #d9e7dd;border-radius:11px;background:white;color:#316b47;font-size:13px;font-weight:700;cursor:pointer}
      .wtp-refresh:hover:not(:disabled){background:#f1f8f3}.wtp-refresh:disabled{opacity:.6;cursor:not-allowed}
      .wtp-dashboard :is(button,input,select):focus-visible{outline:3px solid #9bd5ae;outline-offset:2px}
      .wtp-stats{display:grid;grid-template-columns:repeat(4,minmax(0,1fr));gap:16px;margin-bottom:26px}
      .wtp-stat{display:flex;flex-direction:column;min-width:0;min-height:187px;padding:22px;border:1px solid #e1eae3;border-radius:16px;background:white;box-shadow:0 3px 14px rgba(24,69,41,.035)}
      .wtp-stat-top{display:flex;justify-content:space-between;align-items:flex-start;gap:12px;margin-bottom:20px}
      .wtp-stat-label{color:#687e70;font-size:13px;font-weight:650;line-height:1.5}
      .wtp-stat-icon{display:flex;flex:0 0 42px;align-items:center;justify-content:center;width:42px;height:42px;border-radius:12px;background:#edf6ef;color:#368354}
      .wtp-stat-value{display:block;color:#204e33;font-size:clamp(22px,2.1vw,29px);font-weight:800;line-height:1.25;letter-spacing:-.6px;overflow-wrap:anywhere;font-variant-numeric:tabular-nums}
      .wtp-stat-note{margin:auto 0 0;padding-top:13px;color:#89998e;font-size:12px;line-height:1.55}
      .wtp-panel{padding:24px;border:1px solid #e1eae3;border-radius:16px;background:white}
      .wtp-panel-header{margin-bottom:22px}.wtp-panel-header h3{margin:0;color:#294d38;font-size:18px}.wtp-panel-header p{margin:7px 0 0;color:#89988e;font-size:13px;line-height:1.5}
      .wtp-tools{display:grid;grid-template-columns:minmax(220px,1fr) minmax(170px,220px) minmax(170px,220px);gap:12px;align-items:end;margin-bottom:19px}
      .wtp-field{display:flex;flex-direction:column;min-width:0;gap:8px;color:#62786a;font-size:12px;font-weight:650}
      .wtp-input-wrap,.wtp-select-wrap{position:relative;display:flex;align-items:center;min-width:0}
      .wtp-input-wrap svg{position:absolute;left:13px;color:#799383;pointer-events:none}
      .wtp-input-wrap input,.wtp-select-wrap select{width:100%;height:45px;min-width:0;border:1px solid #d6e5da;border-radius:11px;background:#f9fcfa;color:#375442;font-size:13px;outline:none;box-shadow:0 1px 3px rgba(22,69,39,.04)}
      .wtp-input-wrap input{padding:0 12px 0 40px}.wtp-input-wrap input::placeholder{color:#91a297}
      .wtp-select-wrap select{appearance:none;-webkit-appearance:none;padding:0 37px 0 14px;cursor:pointer}
      .wtp-select-wrap svg{position:absolute;right:12px;pointer-events:none;color:#3c7650}
      .wtp-input-wrap input:hover,.wtp-select-wrap select:hover{border-color:#9ac6a7;background:#f3f9f4}
      .wtp-input-wrap input:focus,.wtp-select-wrap select:focus{border-color:#6ba47c;box-shadow:0 0 0 3px rgba(70,140,90,.1)}
      .wtp-results{margin-bottom:16px;color:#829387;font-size:12px}
      .wtp-list{display:grid;gap:15px}
      .wtp-record{padding:23px;border:1px solid #e5ece7;border-radius:14px;background:#fff}
      .wtp-record-top{display:flex;align-items:flex-start;justify-content:space-between;flex-wrap:wrap;gap:14px;margin-bottom:22px}
      .wtp-record h4{margin:0 0 7px;color:#284c37;font-size:16px}.wtp-record-subtitle{margin:0;color:#85958a;font-size:12px}
      .wtp-status{display:inline-block;padding:7px 12px;border-radius:30px;font-size:11px;font-weight:750}
      .wtp-status.in_progress,.wtp-status.completed{background:#e5f3e8;color:#2c7845}
      .wtp-status.not_started{background:#fff4df;color:#a36e19}.wtp-status.not_configured{background:#eef1f0;color:#718077}
      .wtp-details{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:18px;padding-bottom:20px;margin-bottom:20px;border-bottom:1px solid #edf1ed}
      .wtp-detail span,.wtp-metric span{display:block;color:#738a7a;font-size:12px;line-height:1.45}
      .wtp-detail strong{display:block;margin-top:7px;color:#3c5745;font-size:13px;line-height:1.5;overflow-wrap:anywhere}
      .wtp-metrics{display:grid;grid-template-columns:repeat(4,minmax(0,1fr));gap:12px;margin-bottom:24px}
      .wtp-metric{display:flex;flex-direction:column;gap:12px;min-width:0;min-height:100px;padding:17px;border:1px solid #e3eee6;border-radius:12px;background:#f8fbf9}
      .wtp-metric strong{display:block;color:#245238;font-size:clamp(17px,1.7vw,22px);font-weight:800;line-height:1.3;letter-spacing:-.3px;font-variant-numeric:tabular-nums;overflow-wrap:anywhere}
      .wtp-bar-top{display:flex;justify-content:space-between;gap:10px;align-items:center;margin-bottom:10px}.wtp-bar-top span{color:#718678;font-size:12px}.wtp-bar-top strong{color:#2c6d45;font-size:13px}
      .wtp-track{height:10px;width:100%;border-radius:99px;overflow:hidden;background:#e8eee9}.wtp-fill{height:100%;border-radius:99px;background:linear-gradient(90deg,#368354,#51a36c);transition:width .25s ease}
      .wtp-note{margin:10px 0 0;color:#91a096;font-size:12px}
      .wtp-empty{text-align:center;padding:45px 20px;background:#fafcfa;border:1px dashed #dce8df;border-radius:12px}.wtp-empty h4{margin:0 0 8px;color:#335740}.wtp-empty p{margin:0;color:#89988e;font-size:13px;line-height:1.6}
      .wtp-error{padding:18px;border:1px solid #f0d1d1;border-radius:12px;background:#fff5f5;color:#a43a3a;font-size:13px}.wtp-error button{display:block;margin-top:12px;padding:10px 15px;background:white;border:1px solid #efcaca;border-radius:8px;color:#a43a3a;cursor:pointer}
      @media(max-width:1100px){.wtp-stats,.wtp-metrics{grid-template-columns:repeat(2,minmax(0,1fr))}.wtp-tools{grid-template-columns:repeat(2,minmax(0,1fr))}.wtp-search-field{grid-column:1/-1}}
      @media(max-width:620px){.wtp-stats,.wtp-metrics,.wtp-details,.wtp-tools{grid-template-columns:1fr}.wtp-search-field{grid-column:auto}.wtp-panel,.wtp-record{padding:17px}.wtp-stat{min-height:0}.wtp-header{align-items:flex-start}}
      @media(prefers-reduced-motion:reduce){.wtp-fill{transition:none}}
    `}</style>

    <header className="wtp-header">
      <div><span className="wtp-eyebrow">ORGANISATION WORKSPACE</span><h2>Internship progress</h2><p>Track internship activity, approved hours and completion across your organisation.</p></div>
      <button type="button" className="wtp-refresh" onClick={refreshDashboard} disabled={loading}><Icon name="refresh" size={17} />{loading ? 'Refreshing...' : 'Refresh dashboard'}</button>
    </header>

    {loading && <div className="wtp-panel" role="status">Loading internship progress...</div>}
    {!loading && error && <div className="wtp-error" role="alert">{error}<button type="button" onClick={refreshDashboard}>Try again</button></div>}
    {!loading && !error && <>
      <div className="wtp-stats">
        {stats.map((stat) => <div className="wtp-stat" key={stat.label}>
          <div className="wtp-stat-top"><span className="wtp-stat-label">{stat.label}</span><span className="wtp-stat-icon"><Icon name={stat.icon} size={21} /></span></div>
          <strong className="wtp-stat-value">{stat.value}</strong><p className="wtp-stat-note">{stat.note}</p>
        </div>)}
      </div>
      <section className="wtp-panel">
        <div className="wtp-panel-header"><h3>Internship records</h3><p>View progress, supervisors and recorded hours.</p></div>
        <div className="wtp-tools">
          <label className="wtp-field wtp-search-field"><span>Search internships</span><span className="wtp-input-wrap"><Icon name="search" size={17} /><input type="search" placeholder="Intern, supervisor or internship..." value={search} onChange={(event) => setSearch(event.target.value)} /></span></label>
          <Dropdown label="Status" value={statusFilter} options={statusOptions} onChange={setStatusFilter} />
          <Dropdown label="Sort by" value={sortBy} options={sortOptions} onChange={setSortBy} />
        </div>
        <div className="wtp-results" role="status">Showing {filteredInternships.length} of {totalInternships} internships</div>
        {filteredInternships.length === 0 ? <div className="wtp-empty"><h4>{totalInternships === 0 ? 'No internships registered' : 'No matching internships'}</h4><p>{totalInternships === 0 ? 'Registered internships will appear here.' : 'Try another search term or status filter.'}</p></div> :
          <div className="wtp-list">{filteredInternships.map((internship) => {
            const percentage = internship.completionPercentage
            const width = progressWidth(percentage)
            const recordMetrics = [
              { label: 'Required hours', value: formatHours(internship.requiredHours) },
              { label: 'Approved hours', value: formatHours(internship.approvedHours) },
              { label: 'Pending hours', value: formatHours(internship.pendingHours) },
              { label: 'Remaining hours', value: formatHours(internship.remainingHours) },
            ]
            return <article className="wtp-record" key={internship.internshipId}>
              <div className="wtp-record-top"><div><h4>{internship.internName}</h4><p className="wtp-record-subtitle">{internship.internshipTitle}</p></div><span className={`wtp-status ${internship.progressStatus.toLowerCase()}`}>{statusLabels[internship.progressStatus]}</span></div>
              <div className="wtp-details"><div className="wtp-detail"><span>Supervisor</span><strong>{internship.supervisorName}</strong></div><div className="wtp-detail"><span>Internship period</span><strong>{formatDate(internship.startDate)} to {formatDate(internship.endDate)}</strong></div></div>
              <div className="wtp-metrics">{recordMetrics.map((metric) => <div className="wtp-metric" key={metric.label}><span>{metric.label}</span><strong>{metric.value}</strong></div>)}</div>
              <div className="wtp-bar-top"><span>Completion progress</span><strong>{formatPercentage(percentage)}</strong></div>
              <div className="wtp-track" role="progressbar" aria-label={`${internship.internName} internship completion`} aria-valuemin={0} aria-valuemax={100} aria-valuenow={percentage === null || !Number.isFinite(Number(percentage)) ? undefined : width} aria-valuetext={formatPercentage(percentage)}><div className="wtp-fill" style={{ width: `${width}%` }} /></div>
              {percentage === null && <p className="wtp-note">Configure required hours to calculate completion progress.</p>}
            </article>
          })}</div>}
      </section>
    </>}
  </div>
}
