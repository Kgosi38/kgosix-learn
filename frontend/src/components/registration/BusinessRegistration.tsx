import { useEffect, useState, type FormEvent } from 'react'
import RegistrationLayout from './RegistrationLayout'

import informationTechnologyImage from '../../assets/industries/information-technology.webp'
import educationTrainingImage from '../../assets/industries/education-training.webp'
import financialServicesImage from '../../assets/industries/financial-services.webp'
import healthcareImage from '../../assets/industries/healthcare.webp'
import hospitalityTourismImage from '../../assets/industries/hospitality-tourism.webp'
import constructionImage from '../../assets/industries/construction.webp'
import manufacturingImage from '../../assets/industries/manufacturing.webp'
import retailWholesaleImage from '../../assets/industries/retail-wholesale.webp'
import transportLogisticsImage from '../../assets/industries/transport-logistics.webp'
import governmentPublicSectorImage from '../../assets/industries/government-public-sector.webp'
import professionalServicesImage from '../../assets/industries/professional-services.webp'
import agricultureImage from '../../assets/industries/agriculture.webp'
import otherIndustryImage from '../../assets/industries/other.webp'

import {
  getLegalVersions,
  registerBusiness,
  type LegalVersions,
} from '../../services/businessRegistrationService'

const industries = [
  'Information Technology',
  'Education and Training',
  'Financial Services',
  'Healthcare',
  'Hospitality and Tourism',
  'Construction',
  'Manufacturing',
  'Retail and Wholesale',
  'Transport and Logistics',
  'Government and Public Sector',
  'Professional Services',
  'Agriculture',
  'Other',
]

const industryVisuals: Record<string, { image: string; description: string }> = {
  'Information Technology': {
    image: informationTechnologyImage,
    description: 'Technology professionals developing software and digital solutions.',
  },
  'Education and Training': {
    image: educationTrainingImage,
    description: 'Educators supporting learners in a modern training environment.',
  },
  'Financial Services': {
    image: financialServicesImage,
    description: 'Financial professionals reviewing business information and reports.',
  },
  Healthcare: {
    image: healthcareImage,
    description: 'Healthcare professionals working together to support patients.',
  },
  'Hospitality and Tourism': {
    image: hospitalityTourismImage,
    description: 'Hospitality staff welcoming and assisting guests.',
  },
  Construction: {
    image: constructionImage,
    description: 'Construction professionals planning and coordinating a building project.',
  },
  Manufacturing: {
    image: manufacturingImage,
    description: 'Skilled workers operating equipment in a production facility.',
  },
  'Retail and Wholesale': {
    image: retailWholesaleImage,
    description: 'Retail teams assisting customers and managing store operations.',
  },
  'Transport and Logistics': {
    image: transportLogisticsImage,
    description: 'Logistics teams coordinating goods, warehousing and transport.',
  },
  'Government and Public Sector': {
    image: governmentPublicSectorImage,
    description: 'Public-sector professionals working together on community services.',
  },
  'Professional Services': {
    image: professionalServicesImage,
    description: 'Professional consultants meeting with clients and colleagues.',
  },
  Agriculture: {
    image: agricultureImage,
    description: 'Agricultural workers caring for crops and working on the land.',
  },
  Other: {
    image: otherIndustryImage,
    description: 'A flexible workspace for organisations across other industries.',
  },
}

export default function BusinessRegistration() {
  const [organisationName, setOrganisationName] = useState('')
  const [registrationNumber, setRegistrationNumber] = useState('')
  const [industry, setIndustry] = useState('')
  const [contactNumber, setContactNumber] = useState('')
  const [estimatedInterns, setEstimatedInterns] = useState('')
  const [representativeName, setRepresentativeName] = useState('')
  const [email, setEmail] = useState('')

  const [termsAccepted, setTermsAccepted] = useState(false)
  const [privacyAcknowledged, setPrivacyAcknowledged] =
    useState(false)

  const [representativeAuthorised, setRepresentativeAuthorised] =
    useState(false)

  const [legalVersions, setLegalVersions] =
    useState<LegalVersions | null>(null)

  const [legalLoading, setLegalLoading] = useState(true)
  const [legalError, setLegalError] = useState('')
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState('')
  const [submitted, setSubmitted] = useState(false)

  useEffect(() => {
    let cancelled = false

    async function loadLegalVersions() {
      try {
        const versions = await getLegalVersions()

        if (cancelled) return

        if (
          versions.termsVersion !== '1.1' ||
          versions.privacyPolicyVersion !== '1.1'
        ) {
          throw new Error(
            'Our legal documents are being updated. Please try again later.',
          )
        }

        setLegalVersions(versions)
      } catch (err) {
        if (!cancelled) {
          setLegalError(
            err instanceof Error
              ? err.message
              : 'Unable to load legal documents.',
          )
        }
      } finally {
        if (!cancelled) {
          setLegalLoading(false)
        }
      }
    }

    void loadLegalVersions()

    return () => {
      cancelled = true
    }
  }, [])

  async function handleSubmit(
    event: FormEvent<HTMLFormElement>,
  ) {
    event.preventDefault()

    if (submitting || !legalVersions) return

    setError('')

    if (
      !organisationName.trim() ||
      !registrationNumber.trim() ||
      !industry.trim() ||
      !contactNumber.trim() ||
      !representativeName.trim() ||
      !email.trim()
    ) {
      setError('Please complete all required fields.')
      return
    }

    const interns = Number(estimatedInterns)

    if (
      !estimatedInterns.trim() ||
      !Number.isInteger(interns) ||
      interns < 0 ||
      interns > 100000
    ) {
      setError('Enter a valid estimated number of interns.')
      return
    }

    if (
      !termsAccepted ||
      !privacyAcknowledged ||
      !representativeAuthorised
    ) {
      setError('Please complete all required declarations.')
      return
    }

    setSubmitting(true)

    try {
      await registerBusiness({
        organisationName: organisationName.trim(),
        registrationNumber: registrationNumber.trim(),
        industry: industry.trim(),
        contactNumber: contactNumber.trim(),
        estimatedInterns: interns,
        representativeName: representativeName.trim(),
        email: email.trim().toLowerCase(),
        termsAccepted,
        privacyAcknowledged,
        representativeAuthorised,
        termsVersion: legalVersions.termsVersion,
        privacyPolicyVersion:
          legalVersions.privacyPolicyVersion,
      })

      setSubmitted(true)
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message
          : 'Unable to complete your registration.',
      )
    } finally {
      setSubmitting(false)
    }
  }

  if (submitted) {
    return (
      <RegistrationLayout narrow>
        <div className="wt-registration-card wt-registration-centred">

          <div className="wt-registration-result-icon">
            <svg
              viewBox="0 0 24 24"
              fill="none"
              stroke="currentColor"
              strokeWidth="1.8"
              strokeLinecap="round"
              strokeLinejoin="round"
              aria-hidden="true"
            >
              <rect x="3" y="5" width="18" height="14" rx="2" />
              <path d="m3 6 9 7 9-7" />
            </svg>
          </div>

          <h1>Check your email</h1>

          <p className="wt-registration-description">
            If your registration is eligible, a secure
            verification email will be sent to:
          </p>

          <p style={{ fontWeight: 600, overflowWrap: 'anywhere' }}>
            {email.trim().toLowerCase()}
          </p>

          <div
            className="wt-registration-message info"
            style={{ textAlign: 'left' }}
          >
            <strong>Complete your account setup</strong>

            <ol style={{ paddingLeft: 22, lineHeight: 1.9 }}>
              <li>Verify your email address.</li>
              <li>Open your account activation email.</li>
              <li>Create your secure password.</li>
              <li>Sign in to your organisation workspace.</li>
            </ol>

            No manual approval is required.
          </div>

          <p className="wt-registration-description">
            Cannot find the email? Check your spam or junk
            folder, or request another email below.
          </p>

          <a
            href="/resend-business-email"
            className="wt-registration-button secondary full"
          >
            Request another email
          </a>

          <div className="wt-registration-actions">
            <a href="/" className="wt-registration-link">
              Return to sign in
            </a>
          </div>
        </div>
      </RegistrationLayout>
    )
  }

  return (
    <RegistrationLayout>
      <div className="wt-registration-intro">
        <span className="wt-registration-eyebrow">
          WorkTrail for businesses
        </span>

        <h1>Register your organisation</h1>

        <p>
          Simplify internship management, track workplace
          learning and manage digital logbooks in one secure
          workspace.
        </p>
      </div>

      <form
        className="wt-registration-card"
        onSubmit={(event) => void handleSubmit(event)}
      >
        <fieldset
          disabled={submitting}
          style={{
            border: 0,
            padding: 0,
            margin: 0,
            minWidth: 0,
          }}
        >
          <section className="wt-registration-section">
            <h2>Organisation information</h2>

            <p className="wt-registration-description">
              Provide the registered details of your
              organisation.
            </p>

            <div className="wt-registration-grid">
              <div className="wt-registration-field full">
                <label htmlFor="organisation-name">
                  Registered organisation name
                </label>

                <input
                  id="organisation-name"
                  value={organisationName}
                  onChange={(e) =>
                    setOrganisationName(e.target.value)
                  }
                  autoComplete="organization"
                  placeholder="e.g. Example Technologies"
                  maxLength={150}
                  required
                />
              </div>

              <div className="wt-registration-field">
                <label htmlFor="registration-number">
                  Business registration number
                </label>

                <input
                  id="registration-number"
                  value={registrationNumber}
                  onChange={(e) =>
                    setRegistrationNumber(e.target.value)
                  }
                  placeholder="e.g. 2026/123456/07"
                  maxLength={50}
                  required
                />
              </div>

              <div className="wt-registration-field full">
                <span className="wt-industry-label" id="industry-label">
                  Choose your industry
                </span>
                <p className="wt-industry-help">
                  Select the option that best describes your organisation.
                </p>

                <div
                  className="wt-industry-grid"
                  role="radiogroup"
                  aria-labelledby="industry-label"
                >
                  {industries.map((item) => {
                    const visual = industryVisuals[item]
                    const selected = industry === item

                    return (
                      <button
                        key={item}
                        type="button"
                        className={
                          selected
                            ? 'wt-industry-option selected'
                            : 'wt-industry-option'
                        }
                        role="radio"
                        aria-checked={selected}
                        onClick={() => setIndustry(item)}
                      >
                        <img
                          src={visual.image}
                          alt=""
                          loading="eager"
                          decoding="async"
                        />
                        <span>{item}</span>
                        <span className="wt-industry-selection" aria-hidden="true">
                          {selected ? 'Selected' : 'Choose'}
                        </span>
                      </button>
                    )
                  })}
                </div>
                {!industry && (
                  <p className="wt-industry-required">
                    Please choose an industry to continue.
                  </p>
                )}
              </div>

              <div className="wt-registration-field">
                <label htmlFor="contact-number">
                  Organisation contact number
                </label>

                <input
                  id="contact-number"
                  type="tel"
                  autoComplete="tel"
                  value={contactNumber}
                  onChange={(e) =>
                    setContactNumber(e.target.value)
                  }
                  placeholder="+27"
                  maxLength={30}
                  required
                />
              </div>

              <div className="wt-registration-field">
                <label htmlFor="estimated-interns">
                  Estimated number of interns
                </label>

                <input
                  id="estimated-interns"
                  type="number"
                  min={0}
                  max={100000}
                  step={1}
                  value={estimatedInterns}
                  onChange={(e) =>
                    setEstimatedInterns(e.target.value)
                  }
                  placeholder="e.g. 25"
                  required
                />
              </div>
            </div>
          </section>

          <section className="wt-registration-section">
            <h2>Authorised representative</h2>

            <p className="wt-registration-description">
              This person will become the organisation
              administrator after email verification and
              account activation.
            </p>

            <div className="wt-registration-grid">
              <div className="wt-registration-field">
                <label htmlFor="representative-name">
                  Full name
                </label>

                <input
                  id="representative-name"
                  autoComplete="name"
                  value={representativeName}
                  onChange={(e) =>
                    setRepresentativeName(e.target.value)
                  }
                  placeholder="Enter your full name"
                  maxLength={150}
                  required
                />
              </div>

              <div className="wt-registration-field">
                <label htmlFor="representative-email">
                  Work email address
                </label>

                <input
                  id="representative-email"
                  type="email"
                  autoComplete="email"
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  placeholder="you@company.co.za"
                  maxLength={255}
                  required
                />
              </div>
            </div>
          </section>

          <section className="wt-registration-section">
            <h2>Legal declarations</h2>

            <p className="wt-registration-description">
              Please review the documents and confirm your
              authority to register this organisation.
            </p>

            {legalLoading && (
              <p role="status">
                Loading legal documents...
              </p>
            )}

            {legalError && (
              <div
                className="wt-registration-message error"
                role="alert"
              >
                {legalError}
              </div>
            )}

            <label className="wt-registration-check">
              <input
                type="checkbox"
                checked={termsAccepted}
                onChange={(e) =>
                  setTermsAccepted(e.target.checked)
                }
                disabled={!legalVersions}
                required
              />

              <span>
                I have read and agree to the{' '}

                <a
                  href="/terms"
                  target="_blank"
                  rel="noopener noreferrer"
                  className="wt-registration-link"
                >
                  Terms and Conditions
                </a>

                {legalVersions &&
                  ` (v${legalVersions.termsVersion})`}.
              </span>
            </label>

            <label className="wt-registration-check">
              <input
                type="checkbox"
                checked={privacyAcknowledged}
                onChange={(e) =>
                  setPrivacyAcknowledged(e.target.checked)
                }
                disabled={!legalVersions}
                required
              />

              <span>
                I have read and acknowledge the{' '}

                <a
                  href="/privacy"
                  target="_blank"
                  rel="noopener noreferrer"
                  className="wt-registration-link"
                >
                  Privacy Policy
                </a>

                {legalVersions &&
                  ` (v${legalVersions.privacyPolicyVersion})`}.
              </span>
            </label>

            <label className="wt-registration-check">
              <input
                type="checkbox"
                checked={representativeAuthorised}
                onChange={(e) =>
                  setRepresentativeAuthorised(e.target.checked)
                }
                required
              />

              <span>
                I confirm that I am authorised to register
                this organisation and that the information
                provided is accurate.
              </span>
            </label>
          </section>

          <div className="wt-registration-message info">
            <strong>Self-service registration</strong>

            <p>
              Verify your email address and create your
              password to activate your organisation account.
              No manual approval is required for eligible
              new registrations.
            </p>

            <p>
              Email verification does not independently
              confirm the legal identity of an organisation.
            </p>
          </div>

          {error && (
            <div
              className="wt-registration-message error"
              role="alert"
            >
              {error}
            </div>
          )}

          <div className="wt-registration-actions">
            <a
              href="/"
              className="wt-registration-button secondary"
            >
              Back to sign in
            </a>

            <button
              type="submit"
              className="wt-registration-button"
              disabled={
                submitting ||
                legalLoading ||
                !legalVersions ||
                !termsAccepted ||
                !privacyAcknowledged ||
                !representativeAuthorised
              }
            >
              {submitting
                ? 'Registering organisation...'
                : 'Register organisation'}
            </button>
          </div>
        </fieldset>
      </form>
    </RegistrationLayout>
  )
}