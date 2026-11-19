import type { ReactNode } from 'react'
import './BusinessRegistration.css'

type RegistrationLayoutProps = {
  children: ReactNode
  narrow?: boolean
}

export default function RegistrationLayout({
  children,
  narrow = false,
}: RegistrationLayoutProps) {
  return (
    <div className="wt-registration-page">
      <header className="wt-registration-header">
        <a
          href="/"
          className="wt-registration-brand"
          aria-label="WorkTrail home"
        >
          <span className="wt-registration-brand-icon">
            <svg
              viewBox="0 0 24 24"
              fill="none"
              stroke="currentColor"
              strokeWidth="1.7"
              strokeLinecap="round"
              strokeLinejoin="round"
              aria-hidden="true"
            >
              <rect
                x="5"
                y="3"
                width="14"
                height="18"
                rx="2"
              />
              <path d="M9 7h6M9 11h6M9 15h3" />
              <path d="m13 17 2 2 4-4" />
            </svg>
          </span>

          <span>
            worktrail
            <span style={{ color: '#258658' }}>.</span>
          </span>
        </a>

        <a
          href="/"
          className="wt-registration-button secondary"
        >
          Sign in
        </a>
      </header>

      <main
        className={
          narrow
            ? 'wt-registration-container narrow'
            : 'wt-registration-container'
        }
      >
        {children}
      </main>

      <footer className="wt-registration-footer">
        <p>
          © {new Date().getFullYear()} WorkTrail.
          All rights reserved.
        </p>

        <a
          href="/terms"
          className="wt-registration-link"
        >
          Terms and Conditions
        </a>

        <a
          href="/privacy"
          className="wt-registration-link"
        >
          Privacy Policy
        </a>
      </footer>
    </div>
  )
}