# Public Service Reporting System — requirements and design review

Review date: 15 December 2026

## Basis and limits

The working scope is PROJECT_BLUEPRINT.md and the reporting proposal. The repository's
RequirementsSpecification.docx describes an unrelated social media scheduler. Replace
or clearly archive it after confirming the intended submission documents with the
supervisor. The e-GA samples are document templates, not a list of features every
application must implement. This project runs locally for coursework. No official
agency connection or production certification has been established.

Sources

- [e-GA samples and templates](https://www.ega.go.tz/standard/3), including the
  [SRS sample](https://www.ega.go.tz/uploads/standarddocuments/sw-1773261694-Final_Software%20Requirement%20Specifications%20%28SRS%29%20Sample%20-%2018.02.2026%20%281%29.docx)
  and [SDD sample](https://www.ega.go.tz/uploads/standarddocuments/sw-1773261274-Final_Software%20Design%20Document%20%28SDD%29%20Sample%20-%2018.02.2026%20%281%29.docx).
- [e-Government General Regulations, 2020](https://www.ega.go.tz/uploads/publications/sw-1581504659-THE%20e-GOVERNMENT%20GENERAL%20REGULATIONS%2C%202020.pdf),
  regulations 39–43 on reliability, languages, access, support and interoperability.
  Regulation 40(a) specifies Kiswahili as the default and a switch to English for
  e-Government services. These duties apply to public institutions. This local
  coursework is using them as a design reference.
- [e-GA development and maintenance standards, version 3, February 2026](https://www.ega.go.tz/uploads/standarddocuments/sw-1773258298-FINAL%20Reviewed%20Standards%20and%20Guidelines%20for%20Development%20Acqusition%20Operation%20and%20Maintanence%20of%20Government%20Applications%20-%2018%20-2-2026.pdf).
  Requirements, design, security, testing, documentation and review are addressed
  separately.
- [e-GA quality assurance checklist](https://www.ega.go.tz/pdf-viewer?file=https%3A%2F%2Fwww.ega.go.tz%2Fuploads%2Fstandarddocuments%2Fsw-1717407529-FINAL+GOVERNMENT+SOFTWARE+APPLICATIONS+QUALITY+ASSURANCE+GUIDELINES+AND+CHECKLIST-REVIEWED+24.05.2024.pdf).

The SRS sample covers scope, users, interfaces, functional and non-functional
requirements, business rules, backup and security. The SDD sample covers context,
architecture, component/data/UI design, workflows, security/privacy, integration,
performance, deployment, maintenance and document control.

## Current implementation

- Resident registration, session login/logout, role checks and CSRF protection.
- Resident report submission with category, description, landmark, confirmed
  coordinates and consent; browser location or manual entry.
- Optional JPEG/PNG evidence with server-side image processing and protected access.
- Category-to-service-desk routing, resident report list/history, officer queue,
  filters, pagination, status transitions and response notes.
- Superadmin staff provisioning and announcement publishing with photo attribution.
- Responsive layouts and visible focus styles. A full accessibility and device
  audit remains to be done.
- Flyway migrations and automated backend tests exist. Passing builds alone do
  not establish that every workflow or denial has been verified.

## Recommended implementation order

| Order | Work | Basis and acceptance |
|---|---|---|
| 1 | Kiswahili and English | Regulation 40(a) reference. Default to Kiswahili, allow switching and remember the choice. Translate all roles, validation, status labels and notices. Keep stored codes stable. Set the document language. Review translations with a fluent speaker. |
| 2 | Accessibility and phone review | Regulations 40–41. Test keyboard navigation, focus, screen readers, contrast, touch targets, zoom, reduced motion and narrow screens. Verify all forms and dialogs. |
| 3 | Light and dark appearance | User preference and system setting, with persisted selection and accessible contrast. This is a useful design choice, not a universal legal requirement identified in the sources. |
| 4 | Account security | Review password policy, login throttling, session expiry, password change/reset and staff deactivation. Define recovery and permissions before implementing. Test role and authority boundaries. |
| 5 | Administrative audit | Status history exists. Add protected audit records for staff provisioning and announcement changes, including actor and time. Avoid passwords and sensitive report content in logs. |
| 6 | Report reliability | Current report creation and photo upload are separate requests. Preserve clear saved/failed states, test retries, duplicate submissions and interrupted uploads. Add automated cross-resident and cross-authority access checks including photos. |
| 7 | Support and privacy | Add help, privacy/consent information, accessible contact guidance and a retention/deletion policy. Confirm what data may be collected and who may access it. |
| 8 | Operational readiness | Document and rehearse backup/restore for MySQL and photo files together, migration recovery, disk limits, monitoring and safe error logs. Define measurable performance targets and test them locally. |
| 9 | Reporting and workflow refinements | Consider officer assignment within a desk, response history, dashboard summaries based on real counts and announcement editing. Confirm scope with the supervisor first. |
| 10 | Submission documentation | Produce a reporting-specific SRS and SDD with requirement IDs, acceptance tests, architecture, ERD, data dictionary, access rules, workflows, deployment and limitations. Keep decisions and test evidence traceable. |

## Language implementation

The interface now defaults to Kiswahili and provides an English selector on
the sign-in screen and in each workspace. The browser remembers the preference.
System labels, status and category names, notices and dates follow the selection.
User-entered content remains unchanged. Unknown server errors use a general
localized message in Kiswahili. Browser-native validation may follow the browser's
own language. Fluent-speaker review and authenticated workflow testing remain
useful before submission.

## Deferred decisions

Confirm the Arusha pilot boundary and actual authority mapping with the supervisor.
External agency integrations, national routing, SMS/email delivery, public maps
and public hosting remain outside the current scope.
Use synthetic records for coursework. A real deployment would require institutional
approval, privacy/security review and applicable operational arrangements.

## Appearance implementation

The sign-in screen and all three workspaces offer System, Light and Dark
appearance settings. System follows the device preference, including changes
made while the app is open. The browser remembers explicit selections.
Appearance and language preferences are independent. Dark mode uses the same
green and orange palette with adjusted foreground and surface colors.
Check contrast and keyboard use on real phones and desktops during the
remaining accessibility review.

## Optional photo location

Residents can request GPS coordinates from a selected JPEG or PNG. The app
sends the original image to the authenticated backend only when requested.
The location-reading endpoint validates the image and returns coordinates when
available without saving the upload. Residents review the coordinates and must
confirm the incident location before submitting. Changing or removing the photo
clears coordinates taken from it. Normal photo storage still re-encodes pixels
and strips embedded metadata. Photos without GPS can use device location or
manual entry. Photo coordinates can be inaccurate or altered and require review.

## Implementation review

Account password changes, one-use recovery codes, login throttling, staff
deactivation and session invalidation are implemented. Administrative changes
are audited. Report creation supports a request key for safe retries. Help and
privacy guidance, scoped queue counts and announcement editing are available.

See SRS.md and SDD.md for the current requirements and design, and
OPERATIONS.md for local backup and recovery. Remaining acceptance work includes
a real MySQL restore rehearsal, manual accessibility and translation review,
measured performance targets and supervisor decisions on retention, pilot
boundaries and individual officer assignment.
