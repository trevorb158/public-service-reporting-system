# Public Service Reporting System — Software Requirements Specification

## Purpose and scope

This coursework system lets residents report local service issues and lets
assigned service desks review and update them. The local system has no live
government agency connection. The pilot boundary and authority mapping require
supervisor confirmation. External notifications, national routing and public
hosting are outside the current scope.

## Users

- Residents register, sign in, submit reports and view their own report history.
- Authority staff review reports assigned to their service desk and record
  permitted status changes with response notes.
- System administrators manage staff accounts and publish announcements.
  Administrative access does not confer unrestricted access to resident reports.

## Functional requirements and acceptance

| ID | Requirement | Acceptance |
|---|---|---|
| FR01 | Authenticate each role using a session. | Sign in with valid credentials, sign out and confirm protected routes reject access. |
| FR02 | Accept a categorized report with description, landmark, confirmed coordinates and sharing consent. | Submit valid data and find the reference in the resident list and assigned desk queue. |
| FR03 | Support optional photo evidence. | Upload a valid image, verify protected preview and removal of embedded metadata. Reject invalid files. |
| FR04 | Offer device, manual or optional photo GPS location. | Review and confirm the coordinates before submission; allow manual entry when GPS is absent. |
| FR05 | Restrict report access by resident or authority. | A different resident or service desk cannot retrieve the report or its photo. |
| FR06 | Track status changes and notes. | An authorized officer changes an allowed status and the resident can view the history. |
| FR07 | Manage staff accounts. | An administrator creates or deactivates staff; deactivated sessions lose access. |
| FR08 | Publish announcements and credited photos. | An administrator edits and publishes an announcement; the sign-in preview displays published content. |
| FR09 | Support language and appearance preferences. | Switch Kiswahili/English and system/light/dark, reload and verify preferences persist. |
| FR10 | Provide account recovery and password changes. | Issue a recovery code after password verification, use it once and reject reuse. |
| FR11 | Record administrative changes. | Authorized administrators can review actor, action, target and time without exposing passwords. |
| FR12 | Handle repeated report submissions safely. | Retry the same request key and payload and receive the existing report. |

## Non-functional requirements

- The interface adapts to phone and desktop widths and supports keyboard focus
  and reduced motion. Manual assistive-technology and device verification remains
  an acceptance activity.
- Protect state-changing requests with CSRF protection and enforce permissions
  on the server. Store password and recovery-code hashes.
- Keep evidence files private and strip embedded metadata from stored images.
- Provide local backup and restoration instructions for the database and files.
- Preserve user-entered text across language changes. Translation quality needs
  fluent-speaker review.
- Performance targets and data retention periods require supervisor agreement
  and measured validation.

## Business rules and limitations

Reports are routed by service category to a service desk. Residents confirm
location and consent to sharing before submission. Photo upload is a separate
step after report creation and can be retried. Coordinates from photos may be
missing or inaccurate. Account recovery requires a previously saved code.
No official government certification or integration is claimed.

## Acceptance record

Automated backend tests and the frontend production build provide development
evidence. Real-device accessibility testing, load testing and a MySQL restore
rehearsal remain open. See OPERATIONS.md for the rehearsal procedure.
