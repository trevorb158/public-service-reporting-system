# Frontend design guide

## Product feel

Build a clear service-reporting platform for residents and authority staff. Put the task first: submit a report, follow a report, or process an assigned report. Use the existing Angular screens and Spring API contract.

## Previous visual direction — 14 December 2026

The current direction is the 15 December update below. Earlier palette and motion notes are retained as history.

**Palette 1:** Cream `#F3EEE3`, Ink Black `#111111`, and Burnt Orange `#D9541E`.

- Use Cream for the page canvas and warm near-white surfaces; use Ink Black for headings, body copy, navigation, and key structure.
- Use Burnt Orange for primary action fills, active marks, and a few emphasis details. Put Ink Black text on the base orange (`#111111` on `#D9541E` is 5.24:1). For small orange text or white text on an orange action, use the darker derived shade `#A93A12` (5.51:1 against Cream and about 6.76:1 for white text on the shade).
- Do not use the base Burnt Orange for small text on Cream; its contrast is about 3.47:1. Keep error, success, and report-status colors semantically distinct.
- Use simple dividers and restrained shadows to separate work areas. Prefer a readable list or queue over a grid of generic metric cards.

**Template inspiration:** the Mesa operations landing/dashboard shown in Trevor’s 12 December screenshot. Borrow its strong type hierarchy, compact navigation, and clear operational activity panel. Adapt those ideas to the resident report form/history and authority queue. Do not copy its wording, logos, images, fake metrics, social proof, or startup marketing hero.

The screen structure remains task-first: resident reporting and history, staff-assigned queue and status work, and a tightly scoped local superadmin account panel for service-desk staff setup. The superadmin has no report or photo access. The authority queue displays each report’s confirmed coordinates and location source because staff need that information to identify the reported issue. Optional resident photo upload uses a local preview and clear retry feedback; authority photo previews are shown only for reports in that staff member's authority. Keep image previews at their natural aspect ratio and avoid stretching a narrow portrait to fill a wide blank frame. Queue pagination and result counts use API response metadata; never imply a visible page is the full authority workload. Keep counts tied to real API data. Do not add unsupported maps, notifications, or agency connections to make a screen look complete.

For authority report review, use the supplied Fawn product-detail screenshot as a layout reference: show a large evidence image in one column and the report title, description, landmark, coordinates, history, and staff actions in the adjacent column on wide screens. Center all signed-in workspaces with responsive side gutters and a maximum width of 1560px. Keep the signed-out layout centered within 1280px. Show dismissible feedback in compact notices near the bottom of the screen. Stack image and details at tablet and phone widths; never crop evidence or introduce horizontal page scrolling. The global top bar stays at the top and gently reduces in height while scrolling, with a light translucent surface and shadow. Respect reduced-motion preferences and keep the workspace tabs in normal document flow.

## Current visual direction — 15 December 2026

Use the supplied redesign brief: warm ivory surfaces, deep emerald, burnt orange accents and readable dark text. Use Fraunces for prominent editorial headings and Plus Jakarta Sans for interface text. The signed-out screen has an integrated system name, an illustrated example carousel and a distinct sign-in form, without a top navigation bar. Show sign-out feedback as a compact dismissible notice near the bottom. The signed-in workspace retains its navigation and task focused layout.

The shared logo combines a location pin and road lines in the project palette. The login carousel displays published announcements managed by the superadmin. When none are published it uses credited, openly licensed Tanzanian infrastructure photographs as examples. Keep announcements separate from resident evidence. The slideshow advances every seven seconds, offers pause and play controls, and starts paused when reduced motion is requested. Bundled photo credits are in `frontend/public/preview/CREDITS.md`. See `docs/ANNOUNCEMENTS.md` for publishing and storage instructions.

Keep location previews schematic and local; they do not represent a live map. Use the existing API and authorization rules. Respect reduced motion, visible focus, responsive layouts and meaningful loading states.

## Interaction and accessibility

- Use visible labels, plain language, and useful loading, validation, empty, permission-denied, and error states.
- Explain why location and sharing consent are requested. Browser location follows an explicit user action; manual coordinates remain available.
- Keep keyboard focus visible, controls usable by touch, and forms readable on narrow screens.
- Preserve text labels for statuses; color must not be the only cue.
- Motion direction — 14 December 2026: use brief eased hover/focus feedback on controls, a slight button press/lift, a small success-mark response, and a short notice entrance. Keep state changes readable and immediate. Respect `prefers-reduced-motion`. Avoid magnetic controls, cursor effects, tilt, scroll-triggered reveals, confetti, shimmers, and motion that delays task completion.
- UI polish review — 14 December 2026: use labels and status chips only when they carry real meaning; retain readable status labels. Prefer sentence case over all-caps micro-headings, normal letter spacing, and concise page copy. Keep the reference code readable but do not spread monospace styling elsewhere. Remove redundant dividers and let surface color and spacing group content. Use borders where they help identify form controls; avoid gradients and decorative containers. No decorative icons, fake figures, ASCII art, or periods at the end of page titles.
- The final AI-slop review is a later project stage. Meanwhile, avoid generic marketing copy, fake statistics, decorative emoji, and repeated layouts.
- The previous Arial stack and ink-to-brown login treatment are superseded by the current visual direction above.

## Review before a visual change is complete

Review sign-in/register, resident form, report list/history, and staff queue at desktop and narrow mobile widths. Confirm the text matches current backend behavior and the correct account can see only its own records. A successful build checks compilation; it does not replace a visual, keyboard, or workflow review.

## Language selection

Kiswahili is the initial interface language. A language selector is available on
the sign-in screen and in every signed-in workspace. The choice is saved in the
browser when local storage is available. The document language, page title,
interface labels, status names, category labels and dates follow the selection.
Report descriptions, staff names and published announcement content remain as
entered. Review the Kiswahili wording with a fluent speaker before submission.
