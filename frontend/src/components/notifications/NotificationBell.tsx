
import { useCallback, useEffect, useRef, useState } from 'react'
import './NotificationBell.css'

import {
  getNotifications,
  getUnreadNotificationCount,
  markAllNotificationsAsRead,
  markNotificationAsRead,
  type WorkTrailNotification,
} from '../../services/notificationService'

type NotificationBellProps = {
  userId: number
  onOpenLogbookEntry?: (entryId: number) => void
}

export default function NotificationBell({
  userId,
  onOpenLogbookEntry,
}: NotificationBellProps) {
  const [open, setOpen] = useState(false)
  const [notifications, setNotifications] = useState<
    WorkTrailNotification[]
  >([])
  const [unreadCount, setUnreadCount] = useState(0)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  const containerRef = useRef<HTMLDivElement>(null)

  const loadUnreadCount = useCallback(async () => {
    try {
      const count = await getUnreadNotificationCount()
      setUnreadCount(count)
    } catch {
      // A temporary connection failure should not
      // interrupt the rest of the dashboard.
    }
  }, [])

  const loadNotifications = useCallback(async () => {
    setLoading(true)
    setError('')

    try {
      const page = await getNotifications(0, 20)
      setNotifications(page.content)
    } catch {
      setError('Unable to load notifications.')
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    setOpen(false)
    setNotifications([])
    setUnreadCount(0)

    void loadUnreadCount()

    const interval = window.setInterval(() => {
      void loadUnreadCount()
    }, 30000)

    return () => window.clearInterval(interval)
  }, [userId, loadUnreadCount])

  useEffect(() => {
    if (open) {
      void loadNotifications()
    }
  }, [open, loadNotifications])

  useEffect(() => {
    if (!open) return

    function handleOutsideClick(event: MouseEvent) {
      if (
        containerRef.current &&
        !containerRef.current.contains(event.target as Node)
      ) {
        setOpen(false)
      }
    }

    function handleEscape(event: KeyboardEvent) {
      if (event.key === 'Escape') {
        setOpen(false)
      }
    }

    document.addEventListener('mousedown', handleOutsideClick)
    document.addEventListener('keydown', handleEscape)

    return () => {
      document.removeEventListener('mousedown', handleOutsideClick)
      document.removeEventListener('keydown', handleEscape)
    }
  }, [open])

  async function handleMarkAsRead(
    notification: WorkTrailNotification,
  ) {
    if (busy) return

    setBusy(true)
    setError('')

    try {
      if (!notification.read) {
        await markNotificationAsRead(notification.id)

        setNotifications((previous) =>
          previous.map((item) =>
            item.id === notification.id
              ? { ...item, read: true }
              : item,
          ),
        )

        await loadUnreadCount()
      }

      if (
        notification.relatedLogbookEntryId != null &&
        onOpenLogbookEntry
      ) {
        onOpenLogbookEntry(notification.relatedLogbookEntryId)
        setOpen(false)
      }
    } catch {
      setError('Unable to update this notification.')
    } finally {
      setBusy(false)
    }
  }

  async function handleMarkAllAsRead() {
    if (busy) return

    setBusy(true)
    setError('')

    try {
      await markAllNotificationsAsRead()

      setNotifications((previous) =>
        previous.map((item) => ({
          ...item,
          read: true,
        })),
      )

      await loadUnreadCount()
    } catch {
      setError('Unable to mark notifications as read.')
    } finally {
      setBusy(false)
    }
  }

  function formatDate(date: string | null) {
    if (!date) return ''

    const parsed = new Date(date)

    if (Number.isNaN(parsed.getTime())) {
      return ''
    }

    return parsed.toLocaleString('en-ZA', {
      dateStyle: 'medium',
      timeStyle: 'short',
    })
  }

  return (
    <div
      ref={containerRef}
      className="wt-notification-container"
    >
      <button
        type="button"
        className="wt-notification-trigger"
        aria-label={`Notifications, ${unreadCount} unread`}
        aria-expanded={open}
        aria-haspopup="dialog"
        onClick={() => setOpen((previous) => !previous)}
      >
        <svg
          width="22"
          height="22"
          viewBox="0 0 24 24"
          fill="none"
          stroke="currentColor"
          strokeWidth="1.8"
          strokeLinecap="round"
          strokeLinejoin="round"
          aria-hidden="true"
        >
          <path d="M18 8a6 6 0 0 0-12 0c0 7-3 7-3 9h18c0-2-3-2-3-9" />
          <path d="M10 21h4" />
        </svg>

        {unreadCount > 0 && (
          <span className="wt-notification-badge">
            {unreadCount > 99 ? '99+' : unreadCount}
          </span>
        )}
      </button>

      {open && (
        <section
          className="wt-notification-panel"
          role="dialog"
          aria-label="Notifications"
        >
          <div className="wt-notification-header">
            <div>
              <h2>Notifications</h2>
              <p>
                {unreadCount === 0
                  ? 'You are all caught up'
                  : `${unreadCount} unread notification${
                      unreadCount === 1 ? '' : 's'
                    }`}
              </p>
            </div>

            <button
              type="button"
              onClick={() => void handleMarkAllAsRead()}
              disabled={busy || unreadCount === 0}
            >
              Mark all read
            </button>
          </div>

          {error && (
            <p className="wt-notification-error" role="alert">
              {error}
            </p>
          )}

          <div className="wt-notification-list">
            {loading ? (
              <p className="wt-notification-empty">
                Loading notifications...
              </p>
            ) : notifications.length === 0 ? (
              <p className="wt-notification-empty">
                No notifications yet.
              </p>
            ) : (
              notifications.map((notification) => (
                <button
                  key={notification.id}
                  type="button"
                  className={`wt-notification-item ${
                    notification.read ? 'read' : 'unread'
                  }`}
                  disabled={busy}
                  onClick={() =>
                    void handleMarkAsRead(notification)
                  }
                >
                  <span className="wt-notification-item-title">
                    {!notification.read && (
                      <span
                        className="wt-notification-unread-dot"
                        aria-hidden="true"
                      />
                    )}
                    {notification.title}
                  </span>

                  <span className="wt-notification-message">
                    {notification.message}
                  </span>

                  <span className="wt-notification-date">
                    {formatDate(notification.createdAt)}
                  </span>
                </button>
              ))
            )}
          </div>
        </section>
      )}
    </div>
  )
}
