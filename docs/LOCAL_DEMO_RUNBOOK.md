# Local demonstration runbook

This guide follows the main resident-to-authority workflow in the local app. Use demo accounts and synthetic report details only. Keep passwords private.

## 1. Start the application

1. Start MySQL.
2. In a terminal at the project root, run `bash backend/quickstart.sh`. Startup applies any pending Flyway migration. Do not edit applied migrations or run `flyway repair` if startup reports a checksum or validation problem; stop and review the message first.
3. In a second terminal, run `cd frontend && npm start` from the project root.
4. Open `http://localhost:4200`. The backend health endpoint is `http://localhost:8080/api/health`.

The local credentials and superadmin provisioning steps are in [backend/README.md](../backend/README.md). V4 is confirmed applied to the current local MySQL database and one superadmin row exists. Use that account; do not create an extra account for the demonstration.

## 2. Resident demonstration

1. Register a demo resident with a unique Tanzania phone number and sign in.
2. In **New report**, choose a service category and enter a short title, description, and a nearby landmark.
3. Request device location or enter coordinates manually. Check the coordinates, confirm they mark the issue, and provide the required sharing consent.
4. Optionally choose one JPEG or PNG image no larger than 10 MiB. Review its local preview and remove it if it is the wrong image.
5. Submit the report. Open **My reports** and refresh if needed; confirm the report and status-history area appear.

If the report is saved but the photo upload fails, the app should keep the report and offer a photo retry. Do not submit another report just to retry its photo.

## 3. Authority demonstration

1. Sign out and sign in with staff credentials assigned to the report's service category.
2. Open **Assigned queue** and refresh. The report should appear only in that desk's queue.
3. Review the report description, landmark, coordinates, location source, and photo preview if a photo was attached.
4. Choose a permitted next status and enter the response note where required, then save. Rejected reports require a reason; completed and rejected reports are terminal in the current provisional status policy.
5. Sign back in as the resident and confirm the updated status/history appears under **My reports**.

## 4. Optional account-administration demonstration

Sign in with the local superadmin and open **Account administration**. The panel lists configured demo service desks and creates or lists authority staff accounts. It must not show resident reports, locations, status history, or photos.

## Verification record and limits

- On 14 December, Trevor confirmed in the browser that an authority queue displayed an uploaded photo preview and the metadata-removal notice. Earlier browser screenshots showed authority sign-in, the assigned queue, and a status change.
- The backend suite passed 56 tests; the Angular production build passed after the login background adjustment. On 15 December, Flyway validated four migrations against MySQL and reported schema version 4 up to date; Hibernate validation passed and the health endpoint returned OK. The H2 tests themselves do not verify Flyway or MySQL.
- This is not yet a fresh-install rehearsal. Superadmin sign-in/admin panel, resident photo reads, upload retry and invalid-file handling, camera EXIF fixtures, mobile layout, and cross-authority denial still require their own checks.
- Do not present an unverified check as demonstrated. Do not use real resident identities, photos, or credentials in a classroom demo.
