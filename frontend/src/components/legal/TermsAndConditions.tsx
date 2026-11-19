import RegistrationLayout from '../registration/RegistrationLayout'

export default function TermsAndConditions() {
  return (
    <RegistrationLayout>
      <div className="wt-registration-intro">
        <span className="wt-registration-eyebrow">
          WorkTrail legal
        </span>

        <h1>Terms and Conditions</h1>

        <p>Version 1.1 | Demonstration draft</p>
      </div>

      <article className="wt-registration-card wt-legal-content">

        <div className="wt-registration-message info">
          WorkTrail is currently under development.
          These terms apply to demonstration and evaluation
          use and require review before commercial operation.
        </div>

        <h2>1. About WorkTrail</h2>

        <p>
          WorkTrail is a digital workplace learning and
          internship management platform developed by
          Kgosi Mogogole in South Africa.
        </p>

        <p>
          The platform assists organisations with digital
          logbooks, internship hours, supervisor approvals,
          workplace learning records and administrative
          reporting.
        </p>

        <h2>2. Acceptance of these terms</h2>

        <p>
          By accepting these Terms and Conditions during
          registration, you agree to comply with them
          when accessing and using WorkTrail.
        </p>

        <p>
          Representatives registering an organisation
          must have appropriate authority to act on
          behalf of that organisation.
        </p>

        <h2>3. Organisation registration</h2>

        <p>
          Organisations must provide accurate, complete
          and current registration information.
        </p>

        <p>
          WorkTrail provides a self-service registration
          process for eligible new organisations.
        </p>

        <p>The registration process includes:</p>

        <ol>
          <li>Submitting organisation information.</li>
          <li>Accepting the required legal declarations.</li>
          <li>Verifying the representative's email address.</li>
          <li>Receiving account activation instructions.</li>
          <li>Creating a secure administrator password.</li>
          <li>Activating the organisation workspace.</li>
        </ol>

        <p>
          Eligible new registrations do not require
          routine manual approval.
        </p>

        <p>
          Email verification confirms access to the
          submitted email address. It does not independently
          establish company ownership, legal registration
          status or representative authority.
        </p>

        <p>
          WorkTrail may reject unactivated registrations
          where reasonably necessary to address suspected
          fraud, misuse, inaccurate information or security
          concerns.
        </p>

        <h2>4. User accounts and security</h2>

        <ul>
          <li>
            Users must protect their passwords and
            authentication credentials.
          </li>

          <li>
            Verification and activation links must not
            be shared with unauthorised individuals.
          </li>

          <li>
            Accounts must not be shared with unauthorised
            users.
          </li>

          <li>
            Users must report suspected unauthorised
            access to their organisation administrator.
          </li>

          <li>
            Organisation administrators are responsible
            for managing appropriate user permissions.
          </li>
        </ul>

        <h2>5. Acceptable use</h2>

        <p>Users must not:</p>

        <ul>
          <li>
            Impersonate another business or individual.
          </li>

          <li>
            Register an organisation without appropriate
            authority.
          </li>

          <li>
            Submit fraudulent or deliberately inaccurate
            internship records.
          </li>

          <li>
            Attempt to access another organisation's
            confidential information.
          </li>

          <li>
            Circumvent authentication or security controls.
          </li>

          <li>
            Abuse automated registration or email
            delivery functionality.
          </li>

          <li>
            Introduce malicious software or interfere
            with platform operations.
          </li>

          <li>
            Use WorkTrail for unlawful purposes.
          </li>
        </ul>

        <h2>6. Internship records and responsibilities</h2>

        <p>
          Organisations, interns and supervisors are
          responsible for the accuracy of information
          they submit, review and approve.
        </p>

        <p>
          WorkTrail facilitates workplace learning record
          management but does not independently certify
          internship hours, qualifications, accreditation
          or regulatory compliance.
        </p>

        <p>
          Organisations remain responsible for satisfying
          applicable workplace learning, reporting and
          regulatory requirements.
        </p>

        <h2>7. Intellectual property</h2>

        <p>
          WorkTrail's original software, branding,
          interface and documentation remain the property
          of their respective rights holders.
        </p>

        <p>
          Organisations and users retain their applicable
          rights in information submitted to WorkTrail.
        </p>

        <p>
          WorkTrail may process submitted information
          for authorised and lawful purposes associated
          with operating the platform.
        </p>

        <h2>8. Privacy and personal information</h2>

        <p>
          Personal information must be handled in
          accordance with applicable South African data
          protection requirements, including the
          Protection of Personal Information Act 4 of
          2013, where applicable.
        </p>

        <p>
          Additional information is available in the{' '}
          <a
            href="/privacy"
            className="wt-registration-link"
          >
            Privacy Policy
          </a>.
        </p>

        <h2>9. Service availability</h2>

        <p>
          WorkTrail is under active development.
          Features may change or become temporarily
          unavailable because of maintenance, technical
          issues or security requirements.
        </p>

        <p>
          Demonstration users must use fictional or
          appropriately anonymised information rather
          than confidential production records.
        </p>

        <h2>10. Registration rejection and access restrictions</h2>

        <p>
          WorkTrail may reject unactivated registrations
          to investigate suspected misuse, protect
          information or address security concerns.
        </p>

        <p>
          Before commercial operation, appropriate
          account restriction, suspension and review
          procedures must be established.
        </p>

        <h2>11. Liability</h2>

        <p>
          WorkTrail is currently provided for demonstration
          and evaluation purposes.
        </p>

        <p>
          Nothing in these terms excludes liability or
          restricts rights where such exclusion or
          restriction is prohibited by applicable law.
        </p>

        <h2>12. Changes to these terms</h2>

        <p>
          These terms may be updated as WorkTrail develops.
          Material changes will be identified through
          updated document versions and communicated
          where appropriate.
        </p>

        <h2>13. Governing law</h2>

        <p>
          These terms are intended to be governed by
          the applicable laws of the Republic of
          South Africa.
        </p>

        <h2>14. Contact information</h2>

        <p>
          Developer: Kgosi Mogogole
          <br />
          Platform: WorkTrail
          <br />
          Jurisdiction: South Africa
        </p>

        <p>
          Official support contact details must be
          established before commercial launch.
        </p>

        <div className="wt-registration-actions">
          <a
            href="/register-business"
            className="wt-registration-button"
          >
            Business registration
          </a>

          <a
            href="/"
            className="wt-registration-button secondary"
          >
            Back to sign in
          </a>
        </div>

      </article>
    </RegistrationLayout>
  )
}