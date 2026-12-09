# WorkTrail implementation status

This document describes the supplied development copy only. It is not a production deployment report.

## Existing platform work retained

- Platform dashboard metrics and platform-admin-only internship oversight.
- Existing organisation registration, email verification, activation, invitations, logbooks, supervisor decisions, notifications, reports and tenant-scoped access.
- Existing health endpoint branding correction and project documentation.

## Added in this development copy

### Independent HR verification

- Added the organisation-scoped `HR` role. Organisation administrators can invite HR reviewers using the existing expiring invitation workflow.
- HR reviewers see supervisor-approved entries in their own organisation and can verify or reject them. A rejection requires a reason, returns the entry to the intern for correction, and triggers an in-app notification.
- HR reviewers cannot verify entries for which they are the intern or assigned supervisor.
- HR decisions are stored separately from supervisor approval, include reviewer identity and timestamp, and are append-only at the database layer. An HR-rejected entry can be edited by the intern, resubmitted to the supervisor and reviewed again by HR. A verified decision is final in this first release.
- Added an HR review workspace and expanded the organisation user directory to include HR accounts.

### Private logbook photo evidence

- Added evidence metadata records, maximum five images per entry, 5 MB per image, JPEG and PNG only, plus server-side image decoding and dimension checks (maximum 4,000 pixels per side).
- Files are stored in a private S3-compatible bucket. The implementation is configured for Cloudflare R2 and uses five-minute signed download URLs after checking the user's organisation/internship access.
- The intern can attach images only while an entry is a draft or rejected. HR, supervisors, organisation administrators, the intern and platform administrators can view evidence only when they have access to the related internship.
- Storage is disabled by default. It will return HTTP 503 until the owner creates a private R2 bucket and configures `R2_ENABLED`, `R2_ENDPOINT`, `R2_ACCESS_KEY`, `R2_SECRET_KEY` and `R2_BUCKET` in the backend environment. No credentials are included in this archive.
- No malware scanning service is integrated. This must be addressed before production use with untrusted uploads.

### Stipend records

- Added organisation-scoped stipend agreements with ZAR monthly amounts, effective dates and expected payment day.
- Organisation administrators can create agreements and manually record one payment per agreement per month. The application has no payment edit/delete endpoint; a correction or reversal workflow still needs to be designed.
- Interns can view their own agreements and recorded payment history. HR can view agreements and payments in its organisation.
- Added a monthly CSV payment register export scoped to the organisation administrator. It contains recorded gross stipend amounts only.
- WorkTrail does not initiate bank transfers, calculate statutory payroll deductions or decide whether a stipend is legally owed.

## Still requiring external decisions or professional review

1. Payroll: PAYE, UIF, SDL, tax treatment, payslip requirements, worker classification, reporting and any applicable learnership/internship rules require a properly scoped South African payroll and legal review. This copy does not calculate payroll or submit statutory returns.
2. Terms and Privacy Policy: both remain demonstration drafts. They must be reviewed and approved by a suitably qualified South African legal/privacy professional before being represented as final.
3. Evidence retention, deletion, malware scanning, R2 bucket setup, access-key rotation and incident response need owner configuration and operational policy.
4. Stipend agreement amendments and payment corrections/reversals need a controlled, audited workflow before organisations rely on the records as their accounting source.
5. Run the full Java 25 test suite, frontend type-check/lint/build, migration rehearsal and security review before any production deployment.

## Verification status

- Backend tests: 333 passed, 0 failures, 0 errors, using Java 26 on the development machine. The project targets Java 25, so Java 25 verification remains outstanding.
- Frontend TypeScript compilation and Vite production build completed successfully.
- Production database migration rehearsal and a full security review remain outstanding.
- No production database, environment variables, object-storage bucket, hosting configuration or live service was modified during this verification.
