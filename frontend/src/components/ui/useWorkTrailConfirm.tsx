import { useCallback, useRef, useState } from 'react'

type Request = { title: string; message: string; confirmLabel: string; danger: boolean }

export default function useWorkTrailConfirm() {
  const [request, setRequest] = useState<Request | null>(null)
  const resolver = useRef<((value: boolean) => void) | null>(null)

  const confirm = useCallback((message: string, options?: { title?: string; confirmLabel?: string; danger?: boolean }) => new Promise<boolean>((resolve) => {
    resolver.current = resolve
    setRequest({ title: options?.title ?? 'Please confirm', message, confirmLabel: options?.confirmLabel ?? 'Continue', danger: options?.danger ?? false })
  }), [])

  const finish = (result: boolean) => {
    resolver.current?.(result)
    resolver.current = null
    setRequest(null)
  }

  const dialog = request ? (
    <div className="wt-overlay-backdrop" role="presentation" onMouseDown={(event) => { if (event.target === event.currentTarget) finish(false) }}>
      <section className="wt-overlay-dialog wt-confirm-dialog" role="alertdialog" aria-modal="true" aria-labelledby="wt-confirm-title" aria-describedby="wt-confirm-message">
        <div className={`wt-overlay-icon ${request.danger ? 'is-danger' : ''}`}>{request.danger ? '!' : '?'}</div>
        <div className="wt-overlay-heading"><span className="wt-date-eyebrow">WORKTRAIL CONFIRMATION</span><h3 id="wt-confirm-title">{request.title}</h3><p id="wt-confirm-message">{request.message}</p></div>
        <div className="wt-overlay-actions"><button type="button" className="wt-overlay-secondary" onClick={() => finish(false)}>Cancel</button><button type="button" className={request.danger ? 'wt-overlay-danger' : 'wt-overlay-primary'} onClick={() => finish(true)}>{request.confirmLabel}</button></div>
      </section>
    </div>
  ) : null

  return { confirm, dialog }
}
