# UI design research and approved direction

**Reviewed:** 9 December 2026; updated 14 December 2026
**Project:** Public Service Reporting System
**Purpose:** Record inspiration for the Angular resident and authority interfaces. All references are for ideas only; no template code, assets, logos, or component library are adopted.

## Current approved direction — 14 December 2026

Trevor selected **Palette 1** from the three 12 December concepts: Cream `#F3EEE3`, Ink Black `#111111`, and Burnt Orange `#D9541E`. This supersedes the Riviera Blue palette selected on 9 December. The Burnt Orange fill uses Ink Black text; its small-text contrast on Cream is only about 3.47:1. Use the darker derived shade `#A93A12` for small orange text or when white text is needed on orange.

Trevor also selected the **Mesa operations template** as structural inspiration. Use its clear hierarchy and operational activity-panel idea for the report workflow and staff queue. Keep the interface focused on resident reporting, report history, and authority work. Do not copy the template's logo, text, imagery, sales metrics, social proof, or marketing sections.

The new palette and design direction are applied in `frontend/src/styles.css`, `frontend/src/app/app.css`, and `frontend/UX_GUIDE.md`. Trevor supplied motion references on 14 December. The selected implementation is intentionally restrained: quick control feedback, a subtle notice entrance, and a small success-mark response, with reduced-motion support. Cursor/magnetic effects, tilt, scroll reveals, confetti, and shimmer were excluded. The final AI-slop review is planned after this motion pass.

## Previous palette recommendation — superseded 14 December 2026

**Previous pick (9 December): Image 2 — Riviera Blue, Terracotta, Soft Ivory, and Sand Linen. This palette was replaced by Palette 1 on 14 December.** The deep blue gives the tool a steady public-service identity; terracotta adds warmth for primary actions; ivory and sand keep work screens calm and readable. The palette has a clear primary, a single accent, and two supporting neutrals.

| Role | Color | Use |
|---|---|---|
| Primary brand | Riviera Blue #183451 | Brand mark, headings, navigation, selected controls, and focus/active accents. Use white text on filled blue controls. |
| Action accent | Terracotta #A9501C | Primary action buttons and a few intentional emphasis marks. Use white text on filled terracotta; do not use it to mean an error or rejection. |
| Page canvas | Soft Ivory #F3ECDE | Main page background. |
| Supporting surface | Sand Linen #D4AF83 | Use sparingly as a secondary fill or small non-text highlight, with Riviera Blue text. Do not use it for small labels. |
| Clean surface | White #FFFFFF | Form surfaces and content areas that need separation from the ivory canvas. |
| Dividers | A low-opacity Riviera Blue | Subtle separators; avoid heavy panel outlines. |

Contrast ratios calculated from the proposed colors: white on Riviera Blue 12.74:1, Riviera Blue on Soft Ivory 10.83:1, Riviera Blue on Sand Linen 6.22:1, Terracotta on Soft Ivory 4.64:1, and white on Terracotta 5.45:1. These text pairs meet the 4.5:1 WCAG AA target for normal text. Use a visible label with every report status and keep status colors separate from the brand palette so a brand color is not mistaken for an error state.

Image 1's Bordeaux/Green/Cream palette is strong, but its second deep brand color (Bordeaux) could compete with the separate red meaning used for rejected reports and errors. Image 3's dark travel-registration screen includes lavender/navy colors and a scenic photo; its subject and layout do not fit a public-service reporting workspace. The selected palette is from Image 2 only.

This 9 December palette was briefly applied, then superseded by the 14 December choice above. Its contrast calculations remain as historical research only; they no longer describe the active UI.

### Typography proposal

The stylesheet currently uses Arial/Helvetica. For a little more local character without adding a dependency, try Ubuntu as the interface font with Noto Sans and sans-serif fallbacks. Fontconfig on the development environment resolves Ubuntu. Use clear, distinct heading sizes and weights; keep normal paragraphs comfortable to read and reserve monospace for report references or coordinates. Do not fetch a font from a third party or add an npm font package as part of this recommendation. The font switch is proposed and has not been applied to the UI.

## How the references map to this project

| Project area | Use this idea | Project-specific treatment |
|---|---|---|
| Public header and access page | e-GA's plain public-service naming and direct navigation | Use the real project name, a concise purpose line, and a clear sign-in/register path. Avoid a marketing hero or unsupported claims of official government operation. |
| Resident reporting | Task-first service flow | Put report title, category, description, place name, confirmed coordinates, and consent in the order a resident needs to complete them. Explain why location and sharing consent are requested, using wording that matches the current workflow. |
| Resident follow-up | Clear service status and report details | Show only the signed-in resident's reports, readable references, actual status labels, and a simple history. Do not show a public feed or other residents' data. |
| Authority workspace | Justinmind's list/view/detail separation | Make the assigned-report queue the main work surface. Filter by real status/category values; open a report detail view with location, description, available evidence, status history, and the permitted update form. |
| Staff summaries | Uizard's information hierarchy, only where data supports it | A small queue count can help if it comes from the API. Do not create sales-style charts, fabricated totals, or a row of generic KPI cards. |
| Responsive behavior | Mobile-first task completion | Keep resident reporting single-column on a narrow phone. Let the authority queue become readable stacked rows/cards on a phone, with filters and actions still reachable. |

The front end should continue to call the existing Spring Boot JSON API using the same-origin Angular development proxy. The visual layer does not decide role access or ownership: the backend remains authoritative. The current app does not include photo upload, maps, or agency connections; do not design fake controls for them. If a future approved screen includes a feature not yet built, label it as planned rather than making it appear functional.

## Guardrails against generic or AI-looking UI

- No purple-to-blue gradients, glow blobs, glass panels, decorative gradients, or animated entrances.
- No emoji as icons. Use a familiar icon only when it has a clear meaning and an accessible text label; otherwise use words.
- No repeated three-column feature cards, pricing section, promotional CTA banner, or generic startup copy.
- Do not put every piece of information into a floating card. Use headings, whitespace, dividers, lists, and tables when each fits the task.
- No default four-card dashboard row (Users, Revenue, Growth, Active) or fake percentage changes. Any count or chart must come from the backend and answer a real staff question.
- No fake testimonials, named residents, government seals/logos, real authority claims, or invented usage statistics. Use clearly identified synthetic demo records only.
- Avoid identical spacing/radius on every element. Give forms, queue rows, case details, and status history their own appropriate grouping.
- Use specific copy that matches implemented behavior. Avoid repeated prototype disclaimers, and do not claim an outside integration that is not implemented.
- Provide visible labels, inline validation, loading and disabled states, useful empty/error states with recovery guidance, keyboard focus, and narrow-screen behavior.
- Do not start a dark mode or add a new Angular UI library for visual polish.

## Review checklist for any future visual implementation

1. The resident can tell what to do first and why coordinates and sharing consent are requested.
2. The staff member sees assigned reports first; all counts and report fields are real API results.
3. Status is readable in words and remains understandable without color.
4. Empty, loading, validation, permission-denied, and API-error states have useful messages.
5. The resident interface works at a narrow phone width; the staff queue does not overflow.
6. Keyboard focus and all form labels are visible.
7. The UI copy matches current capabilities without implying an integration or feature that is not implemented.
8. A successful Angular build is recorded separately from visual and workflow checks.

## Reference review notes

| Reference | What was accessible | Finding / limit |
|---|---|---|
| Trevor’s Mesa operations reference (12 December 2026) | Screenshot supplied in chat. | Selected for its operational hierarchy and activity-panel idea; use inspiration only, not its brand, copy, imagery, metrics, or marketing layout. |
| [e-GA Products](https://www.ega.go.tz/products/) | The requested route could not be read by the research browser. The official [G2C service directory](https://www.ega.go.tz/pages/government-to-citizen-g2c) and [e-GA services brochure](https://ega.go.tz/uploads/publications/sw-1759837669-Binder1-compressed.pdf) were accessible. | Use public-service terminology and clear destinations as context. Do not copy official logos or claim this student project is an e-GA product. |
| [Figma Community website templates](https://www.figma.com/community/website-templates?resource_type=files) | The community template listing was blocked to the research browser. Figma's [Community guide](https://help.figma.com/hc/en-us/articles/360038510693-Guide-to-the-Figma-Community) confirms it hosts website templates, UI kits, and wireframes. | No individual Figma template was evaluated or selected. |
| [Uizard web-app templates](https://uizard.io/templates/web-app-templates/) and [BI dashboard template](https://uizard.io/templates/web-app-templates/bi-dashboards-web-app/) | The web-app template catalogue and BI template page text were accessible. | The BI template lists dashboard, marketing, revenue, and finance pages. Borrow only data hierarchy; its business analytics scope is not the project's workflow. |
| [Dribbble web-app gallery](https://dribbble.com/tags/webapp) | The gallery was accessible and showed many independent visual shots. | Useful for collecting small visual ideas, but a gallery shot does not show validation, access rules, empty states, or a complete task flow. |
| [Justinmind design templates](https://www.justinmind.com/design-templates) and [Dashboard wireframe template](https://cloud.justinmind.com/usernote/prototype/f06c5491cb5f2a35e48966e88e2bda25385c373f8d908bfe1e56237e2e6d3018/index.html) | Template listing and screen names were accessible. The public prototype reports that the project has changed. | Best structural fit from the requested template links: a multi-screen dashboard/list/detail pattern. Use the structure only; the preview could not be fully inspected. |
| [Pinterest UI-template search](https://www.pinterest.com/search/pins/?q=UI%20templates&rs=typed) | Search results were not accessible to the research browser. | No individual Pin was evaluated. |
| [ThemeForest Angular results](https://themeforest.net/search/angular) | Search results and broad categories/filters were accessible; results are commercial and vary in framework version and license. | Not selecting a paid template. A listing must be checked for current Angular compatibility, support, license, dependencies, and included assets before any future use. |
| [Creative Tim Angular templates](https://www.creative-tim.com/templates/angular) and [Material Dashboard Angular](https://www.creative-tim.com/product/material-dashboard-angular2) | Catalogue and official product page were accessible. The featured Material Dashboard Angular product is described as Angular 14 and Bootstrap 4. | The sample design's sales metrics and four-card analytics row conflict with this app's real case workflow; its framework version is old relative to the project's Angular setup. Inspiration only; do not adopt the code. |
| [AngularTemplates.com](https://angulartemplates.com/) | The catalogue lists free and paid Angular dashboards such as Modernize, MaterialPro, Spike, and ngx-admin. | Treat it as a discovery catalogue. Verify the original maintainer, supported Angular version, license, and dependency age before considering code; no template is adopted. |

## Copilot handoff

Before visual code work, read frontend/UX_GUIDE.md and this document. Use the references only for broad information architecture and interaction ideas; do not copy template code, screenshots, branding, or demo data. Work on one named UI task at a time, preserve the existing Angular/Spring API contract, avoid new packages, and do not add features outside the blueprint. Report changed files and the exact manual/build checks; never call a screen verified just because it compiles. Keep teacher-pending design choices marked provisional until Trevor confirms them.

## UI polish review — 14 December 2026

Reviewed the supplied slop-indicator checklist against the actual Angular screens. Applied sentence-case section labels, removed redundant welcome copy and its ruled list, removed extra card/status outlines and selected dividers, retained meaningful report-status labels and strong form-field boundaries, removed negative heading tracking, and removed the period from the main page title. No gradients, ASCII art, decorative icon sets, or fake figures were present.
