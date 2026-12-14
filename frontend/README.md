# Frontend: Public Service Reporting System

This Angular application provides the resident and authority-staff workspaces. Residents can register or sign in, submit reports, and follow their own reports. Authority staff use a separate role-based account to review their assigned queue and record status updates.

The app calls the Spring Boot REST API through a local development proxy. Current capabilities use accounts and service desks inside the application; connections to official agency systems are a possible future phase, not part of the current implementation.

On 9 December, the resident registration/login and report-submission path had been tried through the interface. Postman also confirmed report creation, listing, and owner history, plus selected resident ownership and role-denial cases. Staff provisioning has been confirmed against MySQL; staff login and the authority queue/status workflow still need live verification. The latest recorded Angular production build succeeded before the 9 December visual changes; no build has been run after those changes.

## Current scope

- Resident registration and sign-in.
- Report submission with category, title, description, landmark, confirmed coordinates, and a provisional sharing acknowledgement.
- Optional device geolocation after the resident presses the location button; manual coordinate entry is also available.
- Resident report list and expandable status history.
- Authority queue with status/category filters, status changes, and history.
- Photo upload, EXIF processing, and maps are not implemented in this version.

Routing, consent text, pilot area, and status rules remain subject to teacher review. See [`UX_GUIDE.md`](UX_GUIDE.md) for visual and interaction direction. Swahili and a language toggle are planned for consideration after teacher feedback.

## Start the frontend

Ensure the backend is running as described in [`../backend/README.md`](../backend/README.md). Review any pending database migration before backend startup.

From this directory:

```bash
npm install
npm start
```

Open `http://localhost:4200`. The development server forwards relative `/api` requests to `http://localhost:8080` using `proxy.conf.json`. Angular's XSRF support reads the `XSRF-TOKEN` cookie and sends `X-XSRF-TOKEN` on state-changing same-origin requests. The API client obtains a CSRF token before login, registration, report submission, status updates, and logout.

Stop the development server with Ctrl+C.

## Manual review path

Use synthetic details only.

1. Register or sign in as a resident.
2. Submit a report with a configured service category, a clear description, a landmark, confirmed coordinates, and the sharing acknowledgement.
3. Open **My reports** and check the report reference and current status.
4. After staff login is verified, sign in with the separately provisioned roads staff account, review its assigned queue, and update a report status.
5. Return to the resident account and check the status history.

Resident sign-in, report submission, list/history, selected resident privacy checks, and the resident-to-authority route denial have been manually confirmed as recorded in [`../docs/PROGRESS.md`](../docs/PROGRESS.md). Staff login and workflow remain pending. A health response or successful production build does not prove report privacy or staff authority scoping.

## Build

```bash
npm run build
```

Build success checks compilation. Review the resident form, report list, staff queue, keyboard focus, and a narrow phone layout visually before calling the interface ready.
