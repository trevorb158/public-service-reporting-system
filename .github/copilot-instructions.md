# Instructions for GitHub Copilot

You are helping a student learn while building the **Public Service Reporting System**. Read `/PROJECT_BLUEPRINT.md` and `/docs/PROGRESS.md` before proposing or editing project code. The blueprint is the current scope baseline; ask the student when it conflicts with a new request.

## Work one task at a time

- Work only on the single GitHub issue or task the student names. Do not scaffold the whole app or add adjacent features.
- Before editing, state the goal, the files you expect to change, and why. Make the smallest useful patch.
- After editing, summarize each file changed, explain important lines in beginner-friendly language, and give one verification checkpoint with its expected result.
- Stop after that checkpoint. Do not continue to the next issue until the student says it worked or shares an error.
- If the request is unclear or contradicts the blueprint, explain the conflict and ask a short question before changing code.

## Preserve the V1 boundary

- V1 is a local demonstration for one Arusha pilot area with seeded demo authority accounts and in-app dashboards.
- V1 does not call real TANROADS, TANESCO, or water-provider systems and does not send email/SMS/WhatsApp notifications.
- Do not add a public map, reverse geocoder, Nominatim, national routing, chat, payments, or unrelated APIs.
- Reports route using an approved service-category/pilot-area mapping. Do not infer legal jurisdiction from a place name or pretend demo authorities are real integrations.
- Residents may type any useful landmark. Coordinates and typed place text are separate fields.

## Learning and code style

- Prefer readable Java and Angular code over clever abstractions.
- Explain new terms and why a controller, service, repository, entity, DTO, component, or service is needed.
- Add short comments for non-obvious logic; do not comment every obvious line.
- Keep Spring controllers thin. Put validation, routing, status-transition, and authorization rules in appropriate backend layers.
- Use request/response DTOs; do not expose JPA entities directly.
- Follow the existing package and folder structure. Do not create another architecture or framework without approval.

## Security is mandatory

- FR-09 is hard: residents can access only their own reports; authority staff can access only reports assigned to their authority.
- Enforce access in backend service/repository queries for every report, status, history, and photo request. Angular visibility checks are not authorization.
- Never trust role, resident ID, authority ID, or ownership values supplied by the browser.
- Hash passwords using Spring Security's supported password encoder. Never log passwords, tokens, precise coordinates, EXIF contents, or photo bytes.
- Use generated storage keys for images. Do not construct a filesystem path from a user filename. Do not serve the upload directory publicly.
- Do not insert actual secrets or demo passwords into tracked files. Use ignored local configuration; `.env.example` may contain placeholders only.

## Location and photo privacy

- Browser geolocation requires a user action and explicit permission. Explain that confirmed coordinates and report content are shared with the assigned authority.
- Reading photo EXIF GPS requires separate opt-in. Missing EXIF is normal and must not break a report.
- Show EXIF, browser, and manual location sources as distinct suggestions. The resident confirms the incident point; never silently average or overwrite disagreeing coordinates.
- Record only the confirmed coordinates, source, necessary accuracy/time, and consent details. Do not retain full EXIF metadata or log unselected location suggestions.
- Correct image orientation and strip embedded metadata from the stored copy after any approved EXIF extraction.
- Validate image type and size. Treat the proposed one JPEG/PNG up-to-5-MiB limit as pending supervisor approval until the student confirms it.
- If reliable EXIF/orientation processing needs a new library, stop, explain why, list the tradeoffs, and wait for the student's approval before adding it.
- Do not send report coordinates to a third-party geocoder in V1.

## Dependencies, APIs, and database

- Do not add, update, or remove a library, Maven dependency, npm package, database table, or environment variable without explaining the need and asking the student first.
- No external API is required for V1. The app's own Spring Boot JSON REST API is the API used by Angular.
- Verify changeable framework/API behavior in official documentation when implementing it; do not invent endpoints or copy unverified package functions.
- Use Flyway migrations for schema changes. Never rely on destructive schema recreation or manual database edits as the only setup path.
- Before changing an applied versioned migration, explain the checksum and data implications. Never run database reset, drop, repair, or migration commands without the student's explicit approval; if a local reset is approved, give the student the commands and wait for them to run them.
- Do not add fake password hashes or real-looking government contact details to seed data. Label demo authorities clearly and keep them disconnected from real agencies.
- Keep uploaded files outside source control. Do not store image binary data in Git or return database internals.

## Verification and handoff

- For each task, propose a small manual/API verification checkpoint and expected result. Do not run tests or destructive commands unless the student asks or approves that checkpoint.
- Include negative checks for FR-09 and input/file validation, not only happy paths.
- Do not run Git commands, stage files, commit, push, rename repositories, or change GitHub settings. The student runs Git/GitHub commands and reviews each action.
- Do not claim work is complete until the student verifies the checkpoint.
- Suggest updating `/docs/PROGRESS.md` only after the student confirms the checkpoint; do not mark items complete based on code generation alone.
- After the student confirms a task works, update `/docs/PROGRESS.md`: append a dated work-log entry naming the task, changed files, checkpoint/result, and any remaining issue; check off only the verified item. Do not record secrets or real resident data.
- Keep the README and project blueprint consistent when the student approves a scope or architecture change. Tell the student which documentation files you updated and why.
