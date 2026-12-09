export type MonthlyReportFormat = 'pdf' | 'docx' | 'xlsx' | 'csv'

const API_URL = '/api/reports'

const MIME_TYPES: Record<MonthlyReportFormat, string[]> = {
  pdf: ['application/pdf'],
  docx: ['application/vnd.openxmlformats-officedocument.wordprocessingml.document'],
  xlsx: ['application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'],
  csv: ['text/csv', 'application/csv', 'application/octet-stream'],
}

export async function downloadMonthlyReport(
  internshipId: number,
  year: number,
  month: number,
  format: MonthlyReportFormat = 'pdf',
): Promise<void> {
  if (!Number.isSafeInteger(internshipId) || internshipId <= 0) {
    throw new Error('Invalid internship ID.')
  }
  if (!Number.isInteger(year) || year < 2000 || year > 2100 ||
      !Number.isInteger(month) || month < 1 || month > 12) {
    throw new Error('Select a valid report month and year.')
  }

  const response = await fetch(
    `${API_URL}/internships/${internshipId}/monthly?year=${year}&month=${month}&format=${format}`,
    { method: 'GET', credentials: 'include', cache: 'no-store',
      headers: { Accept: MIME_TYPES[format].join(', ') } },
  )

  if (response.status === 401) throw new Error('Your session has expired. Please sign in again.')
  if (response.status === 403) throw new Error('You do not have permission to download this report.')
  if (response.status === 404) throw new Error('Internship not found.')
  if (!response.ok) throw new Error(`Report download failed (HTTP ${response.status}).`)

  const blob = await response.blob()
  if (blob.size === 0 || !MIME_TYPES[format].some((type) => blob.type.toLowerCase().includes(type))) {
    throw new Error(`The server did not return a valid ${format.toUpperCase()} response.`)
  }

  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = `WorkTrail-Monthly-Report-${internshipId}-${year}-${String(month).padStart(2, '0')}.${format}`
  document.body.appendChild(link)
  try {
    link.click()
  } finally {
    link.remove()
    window.setTimeout(() => URL.revokeObjectURL(url), 60000)
  }
}
