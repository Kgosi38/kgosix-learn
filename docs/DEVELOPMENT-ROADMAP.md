# WorkTrail Development Roadmap

## Completed in the current development copy

1. Platform dashboard metrics and platform-only internship oversight.
2. Organisation-scoped HR role, invitation support, independent HR review queue, decisions, reasons and append-only review history.
3. Private evidence upload API and intern UI, configured for Cloudflare R2 with server-side validation, permission checks and expiring signed downloads.
4. Stipend agreement and manual payment-record APIs, organisation administrator management UI, intern payment visibility and a monthly gross-payment CSV register.

## Remaining before production

1. Configure a private Cloudflare R2 bucket and backend environment variables. Storage is intentionally disabled until this is done. Add malware scanning and a retention/deletion policy.
2. Decide and implement the organisation's operational process for HR rejection follow-up and appeals. A verified HR decision is final in this first implementation.
3. Add stipend agreement amendment and payment correction/reversal workflows with audit history.
4. Define payroll scope with a qualified South African payroll/legal professional before implementing PAYE, UIF, SDL, payslips or statutory reporting. The CSV export is a payment register only. No payroll calculations or bank transfers are included.
5. Have the Terms and Conditions and Privacy Policy reviewed and approved by a suitably qualified professional. Existing demonstration-draft notices remain.
6. Run Java 25 backend tests, frontend type-check/lint/build, Flyway migration rehearsal, security tests and staged deployment.

## Deployment safety

- The new Flyway migrations are `V17__add_hr_reviews_evidence_and_stipends.sql` and `V18__support_hr_rejected_logbook_entries.sql`. Do not deploy until both have been rehearsed against a restored copy of the production database.
- Do not enable R2 until the bucket is private and the required credentials are configured directly in the hosting provider's environment settings. Never commit credentials.
- Deploy through a reviewed feature branch and pull request. Do not replace the production application with this archive without build and migration verification.
