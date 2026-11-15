const API_URL = '/api/reports'

export async function downloadMonthlyReport(
  internshipId: number,
  year: number,
  month: number,
): Promise<void> {
  if (!Number.isSafeInteger(internshipId) || internshipId <= 0) {
    throw new Error('Invalid internship ID.')
  }
  if (!Number.isInteger(year) || year < 2000 || year > 2100 ||
      !Number.isInteger(month) || month < 1 || month > 12) {
    throw new Error('Select a valid report month and year.')
  }

  const response = await fetch(
    `${API_URL}/internships/${internshipId}/monthly?year=${year}&month=${month}`,
    { method: 'GET', credentials: 'include', cache: 'no-store',
      headers: { Accept: 'application/pdf' } },
  )

  if (response.status === 401) throw new Error('Your session has expired. Please sign in again.')
  if (response.status === 403) throw new Error('You do not have permission to download this report.')
  if (response.status === 404) throw new Error('Internship not found.')
  if (!response.ok) throw new Error(`Report download failed (HTTP ${response.status}).`)

  const blob = await response.blob()
  if (blob.size === 0 || !blob.type.toLowerCase().includes('pdf')) {
    throw new Error('The server did not return a valid PDF response.')
  }

  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = `WorkTrail-Monthly-Report-${internshipId}-${year}-${String(month).padStart(2, '0')}.pdf`
  document.body.appendChild(link)
  try {
    link.click()
  } finally {
    link.remove()
    window.setTimeout(() => URL.revokeObjectURL(url), 60000)
  }
}
