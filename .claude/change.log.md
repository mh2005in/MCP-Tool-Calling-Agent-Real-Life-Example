# Change Log

> **What changed, when, and why — including decisions, not just code.**
> Requirement IDs reference [Requirements.md](Requirements.md). Status effects land in
> [status dashboard.md](status%20dashboard.md). Per-change records live in
> [`progress/`](progress/); decision reasoning in [`design/`](design/).

**Conventions**

- Newest first. Dates are absolute (`YYYY-MM-DD`), never relative.
- Every entry names the **requirement IDs** it moves and the **files** it touched.
- **Decisions get entries too.** A choice not to build something is as consequential as building it.
- Entries are appended in the same change that ships the work — not reconstructed later.

**Change types:** `FEATURE` · `FIX` · `SECURITY` · `REFACTOR` · `DOCS` · `INFRA` · `DECISION` · `AUDIT`

---

## Unreleased

### 2026-12-23 · `SECURITY` `FIX` · Client checklist needs a link, not a case ID

**Requirements moved:** `GAP-06` stays `PARTIAL` (no authenticated client account yet).

- **Exposure closed.** `GET /v1/checklist/client/{caseId}` returned the whole checklist, consultant review notes included, to anyone who knew a case ID. The route is removed. **Client links sent before this change stop working.**
- **Client links.** Staff create, replace, and revoke one link per case from the Checklist tab, with the same rules as party links (`PortalLink`, `PORTAL_LINK_VALIDITY_DAYS`).
- **Uploads.** Clients can now upload without a staff login, against an item or through the general drop zone. They cannot replace an accepted document. A failed upload no longer hides the checklist.
- **Decision.** Consultant review notes are not sent to clients. The party portal still shows them.
- **Residual risk.** Client and party links are still bearer credentials: anyone holding one has access until it expires or is revoked. There is no rate limiting (`SEC-06`) or malware scanning (`SEC-08`) on these public uploads. The authenticated portal (`GAP-06`) is the permanent answer.
- **Database.** `V11` adds three columns to `immigration_cases`. **Apply it by hand to an existing database, after `V10`.**
- **Tests.** `ClientPortalServiceTest`, plus client routes in `CaseRouteSecurityTest`.

### 2026-12-23 · `SECURITY` `FIX` · Party portal links work for outside parties

**Requirements moved:** `DR-04` → `VERIFIED`; `DR-05` → `VERIFIED`; `GAP-06` stays `PARTIAL`.

- **Links.** Staff create, replace, and revoke a party's link from the Parties tab. A link lasts 30 days (`PORTAL_LINK_VALIDITY_DAYS`), is shown once, and is stored only as a SHA-256 hash. Unknown, expired, revoked, and switched-off links all get the same 403.
- **Public surface.** Only `GET /v1/portal/{token}` and `POST /v1/portal/{token}/items/{itemId}/documents` work without a login. A party sees and uploads to only the checklist items for their role, and cannot replace an accepted document. An upload is now linked to its checklist item.
- **Categories.** The role filter moved from the browser to `PartyPortalService` and now matches the seeded category names; sponsors previously matched none.
- **Routing (`DR-04`).** The party, workflow, and automation controllers moved from `/api/api/…` to `/v1/…`. The party endpoints and three automation checks also gained the case-access check they lacked.
- **Logs.** nginx no longer writes portal URLs to its access log, because the URL contains the link token.
- **Database.** `V10` drops `party_profiles.access_token` and adds the hash, expiry, and revocation columns. **Apply it by hand to an existing database.** Links created before `V10` stop being valid.
- **Tests.** `PartyPortalServiceTest` and `CaseRouteSecurityTest`. Surefire now sets `net.bytebuddy.experimental` so Mockito can mock classes on JDK 24.

### 2026-12-23 · `FIX` `DOCS` · UI design and wording pass

**Requirements moved:** `DR-15` → `VERIFIED`; `F41-13` stays `PARTIAL` (entry point added; tabbed shell and status card remain); `DR-14` stays `OPEN` (first two frontend test files, utilities only).

- **Navigation.** Case detail links to Forms & Package, and the admin sidebar links to the Form Catalogue; nothing linked to either page before. The external party portal no longer shows the staff sidebar. "Manage Templates" is hidden from non-admins.
- **Wording.** "Sign Off & Submit" is now "Sign Off & Mark as Submitted", with a note that ImmiAuto does not file applications. Enum codes, service types, and expiry counts are formatted in one place, `core/util/label.util.ts`. Checklist items can now show and be set to all 11 document statuses.
- **Visual.** Muted text, warning, and primary-button colours now meet 4.5:1 contrast. The four forms screens use the shared theme. Icon-only buttons are labelled, and clickable rows and cards work from the keyboard.
- **Uploads.** nginx now accepts request bodies up to 50 MB. Its 1 MB default was rejecting larger documents before they reached the backend's 20 MB check.
- **Stale comments.** Java and TypeScript comments that described Microsoft Entra now describe Keycloak ([ADR-001](design/ADR-001-keycloak-over-entra.md)).

**Not verified:** the signed-in screens were built and deployed but not checked in a browser.

**Files:** `frontend/src/**`, `frontend/nginx.conf`, `frontend/package.json`; comments in `backend/` and `MCPServer/`.

### 2026-08-24 · `AUDIT` `DOCS` · Re-verification and rewrite of the tracking documents

**Requirements moved:** `BL-03` → `VERIFIED`; `F41-03`…`F41-11` → `VERIFIED` (9); `F41-01`, `F41-13` → `PARTIAL`; `DR-01` → `SUPERSEDED`; `DR-12`…`DR-15` created. **No application code was touched.**

A second verification pass, checking each status against the code rather than against the requirement
corpus. The 2026-08-21 pass established that documents **overstate** completeness. This one found they
**understate** it too.

**The correction that reshaped the plan.** The register recorded `F41-03`…`F41-11` as `OPEN` while
simultaneously describing Milestone 5 as "code-complete" — a contradiction sitting in adjacent rows of
the same table, inherited from a backlog document that listed the M5 tasks as remaining. Reading
`CasePackageService` settled it: `persistIssues()` :249, `approvePackage()` :157 with the unresolved-error
gate and acknowledgement requirement, `buildZip()` :272 with size enforcement, `buildIndex()` :204,
`resolveIssue()` :135, and `getPackageForDownload()` :189 all exist, with the matching endpoints and the
`package-approval` Angular component. **Nine delivered items were being tracked as unstarted work.**

- **Phase 1 shrinks from thirteen items to five** — `F41-01`, `F41-02`, `F41-12`, `F41-13`, `GAP-09` — and from months 2–5 to months 2–4.
- **`DR-01` closed as an accepted deviation.** The `TriggerQuestion` entity was never built, but the capability is delivered as `IntakeQuestionTemplate.isTriggerQuestion` + `ConditionalRule.triggerQuestionKey` with repository finders and full evaluation in `ChecklistGeneratorService`. It was raised by grepping for a *filename*; searching for the *concept* found it. `BL-03` promoted. → [ADR-003](design/ADR-003-trigger-question-as-flag.md)
- **Inventory was understated by roughly a third** — 32 entities not 22, 37 services not 30, 26 `@PreAuthorize` not 22. Architecture.md §5.1's tenant-retrofit cost argument depends on those numbers, so it was restated against counted values.
- **`GAP-*` tallies were arithmetically wrong** — 7 partial / 10 open, not 6 / 11.

**Four new drift items**

| ID | Finding |
| --- | --- |
| `DR-12` | `application.properties` :68-70 still documents per-consultant MCP API keys; `V5` dropped that column |
| `DR-13` | The insecure DB-password fallback is in `application-dev.properties` :5 as well — a `DR-09` fix touching one file leaves it live |
| `DR-14` | **Zero frontend test files.** `DR-10` counted backend and MCP only, so the gap was invisible |
| `DR-15` | `app.routes.ts` claims `FormsPackageWorkspaceComponent` replaced the route; it does not exist |

**Portfolio:** 70 → **74 requirements**; 10 → **20 verified**, 13 → **15 partial**, 45 → **36 open**,
1 blocked, 1 → **2 superseded**. None of that movement is work completed — it is the difference
between trusting a backlog document and reading the code.

**Two habits recorded so this does not recur** ([Delivery approach.md](Delivery%20approach.md) §10a):
reconcile contradictions when you write them, and count rather than estimate. Also added: a **step 0**
to the vertical slice — grep for the symbol before implementing it — and a **two-grade `VERIFIED`**
distinction, since twenty requirements now carry that status with six test files behind them.

**Files**

| File | Change |
| --- | --- |
| [Requirements.md](Requirements.md) | Rewritten — delivered/partial/open split per group, acceptance criteria on every open drift item, `BR-*` enforcement mapped to code, portfolio summary up front |
| [status dashboard.md](status%20dashboard.md) | Rewritten — movement table, corrected inventory with deltas, `F41` delivered-vs-outstanding split |
| [Plan.md](Plan.md) | Phase 1 re-scoped and shortened; Phase 0.5 extended to 5 weeks; risks and critical path restated |
| [Architecture.md](Architecture.md) | Counts corrected; §2.2 "what the security layer does not do"; §3 forms domain as-built with the M5 lifecycle; §5.2 what the forms domain still needs; §7 ADR index; debt register re-ranked |
| [Delivery approach.md](Delivery%20approach.md) | §2.1 step 0; §3.1 two grades of `VERIFIED`; §5 pattern D (verification pass); §8 rewritten with real counts and a priority order; §10a what two passes taught |
| `progress/2026-08-24-verification-run.md` | **New** — the evidence, with `file:line` for every claim, and a section on what the run did *not* verify |
| `design/ADR-001…004` | **New** — Keycloak over Entra; XFA engine deferred; trigger-question deviation; PostgreSQL-only (proposed, needs `D-4`) |
| `requirements/F41-01.md`, `F41-13.md` | **New** — the two contested `PARTIAL` items, with acceptance criteria and current-state evidence |
| `plan/phase-0.5-drift.md` | **New** — 8 slices, week map, phase risks, exit checklist |
| `qa/DR-10-test-foundation.md` | **New** — test plan in priority order, characterisation tests for the nine promoted items first |
| [README.md](README.md) | Status block refreshed |

---

### 2026-08-21 · `DOCS` · Broaden §14 from README-only to all documentation

**Requirement:** working-convention change; no application code touched.

`CLAUDE.md` §14 governed only `README.md`, so nothing in the always-on rules obliged a change to
update the `.claude/` tracking docs. The obligation existed per-artifact (each agent and skill has a
"Recording your work" section) but not as a project-wide rule — which is precisely the kind of gap
that lets documentation drift while every individual instruction is followed.

- **§14 retitled** "Documentation (README)" → "Documentation", with the lead rule: *every change
  updates every document it affects, in the same change*. Split into **§14a** (which docs move with
  which change — an eleven-row change-type→document map) and **§14b** (the original README guidance,
  unchanged).
- **§14a carries the four rules that keep the structure honest:** statuses are verified against code
  and never copied from a document; a summary and its detail must not disagree; `.claude/input/` is
  read-only; don't duplicate across documents — link.
- **§3 gains a one-line pointer** to §14a, connecting the change workflow to the obligation.
- Execution stays delegated to the [`docs-sync`](agents/docs-sync.md) agent and
  [`status-sync`](skills/status-sync/SKILL.md) skill — §14 states the duty, they perform it.

**Classified per §16** as a CLAUDE.md rule rather than a hook: whether the *right* docs were updated
*correctly* needs judgment, and a hook can only check that some file changed. A warn-only pre-commit
check was considered and declined — a nagging hook gets bypassed until it is noise.

**Files:** [CLAUDE.md](../CLAUDE.md)

---

## Released

### Merged as [PR #8](https://github.com/mh2005in/MCP-Tool-Calling-Agent-Real-Life-Example/pull/8) — 2026-08-21 (`05472a9`)

The five entries below shipped together in that pull request.

### 2026-08-21 · `DOCS` `FIX` · Document the development harness; correct stale structure blocks

Documented the Claude Code harness in the two entry-point files, and fixed a documentation defect
found while doing it.

**Harness documentation**

- **[README.md](../README.md)** — new "Development harness" section: one-time setup on a fresh clone (`core.hooksPath`, gitleaks), what the harness contains, and a link to [`.claude/README.md`](README.md) for detail. Deliberately short — README is the onboarding doc, and CLAUDE.md §16 remains the deep reference per §14's split. It also states plainly that the harness is **not** needed to build or run the application.
- **[CLAUDE.md](../CLAUDE.md) §16** — new "How the harness runs" and "Harness setup" subsections: how agents, skills, and hooks are each invoked and when to prefer one over another; the parallelism rule; the report-only constraint; and the fact that **no `.claude/settings.json` or `.mcp.json` exists** in this repo. Each agent row now carries its model, making the §16 model policy checkable at a glance.

**Fixes**

- Both [README.md](../README.md) and [CLAUDE.md](../CLAUDE.md) §2 showed a **`docs/` folder that does not exist** in the repository, and omitted `.claude/` and `.githooks/` entirely. Corrected in both, with an explicit note in CLAUDE.md §2 that documentation lives in README (how to run it), CLAUDE.md (how we work on it), and `.claude/` (what we're building).
- Consolidated the duplicated hook-setup instructions in CLAUDE.md §16 into one place. The §8 cross-reference to §16 is retained — it is a pointer, not a duplicate.

**Files:** [README.md](../README.md), [CLAUDE.md](../CLAUDE.md)

---

### 2026-08-21 · `DOCS` · Establish the planning and automation baseline

Created the six governance documents and the agent/skill roster in `.claude/`, derived from the
requirement corpus in `C:\Users\mh200\Downloads\SoftwareForImmigrationConsultants\`,
[README.md](../README.md), and [CLAUDE.md](../CLAUDE.md).

**Requirements:** establishes `BL-*`, `DR-*`, `F41-*`, `SEC-*`, `GAP-*` — 70 tracked items.

**Files**

| File | Purpose |
| --- | --- |
| `.claude/Requirements.md` | Normalized requirement register; product boundary; buy-vs-build; measurement framework; open decisions |
| `.claude/Architecture.md` | As-built topology and layering; forms domain; XFA constraint; target architecture; architectural debt |
| `.claude/Plan.md` | Five-phase plan with a Phase 0.5 inserted for drift; critical path; risks; first 90 days |
| `.claude/Delivery approach.md` | Vertical-slice procedure; definition of done; automation roster; orchestration patterns |
| `.claude/status dashboard.md` | Per-requirement status from the code audit; codebase inventory |
| `.claude/change.log.md` | This file |
| `.claude/agents/*.md` | 7 new agents (`requirements-analyst`, `backend-feature`, `frontend-feature`, `db-migration`, `test-author`, `security-reviewer`, `docs-sync`) |
| `.claude/skills/*/SKILL.md` | 5 new skills (`requirement-intake`, `feature-slice`, `release-gate`, `content-governance`, `status-sync`) |

---

### 2026-08-21 · `AUDIT` · Re-verification of the Completed requirement corpus

Every capability claimed by `HighLevelRequirement Completed/` was checked against the code rather
than taken on the document's word.

**Confirmed delivered** — `BL-01`, `BL-02`, `BL-04`, `BL-06`, `BL-07`, `BL-08`, `BL-09`, `BL-10`, `BL-11`, `BL-12`.

Notably, the prior audits' most serious findings are genuinely closed:

- **All four P0 defects from doc 2.3** — citizenship physical-presence now uses `MIN_PR_DAYS=730` and `PRE_PR_CAP_DAYS=365`; police-certificate logic evaluates *continuous* stays with a 10-year window after age 18; intake resolves questions server-side from templates and rejects unknown keys; the LMIA calculator returns `preliminaryReviewStatus`, not "requirements met".
- **All five Critical findings from doc 3.0** — the API is an authenticated OAuth2 resource server, identity derives from the principal rather than a path variable, `mcpApiKey` is gone from both code and schema (`V5`), and `logAudit` has 18 call sites where the audit found zero.

**Found still open — 11 drift items** (`DR-01`…`DR-11`), four of them High severity:

| ID | Finding |
| --- | --- |
| `DR-04` | Three controllers — not one, as the backlog recorded — map `/api` under context-path `/api`, resolving to `/api/api/…`: `AutomationController`, `PartyPortalController`, `WorkflowController` |
| `DR-05` | `PartyProfile.accessToken` has no expiry, revocation, or rotation |
| `DR-08` | `show-sql=true` in the **main** profile logs bound PII in every environment |
| `DR-10` | 6 test files for ~30 services and 17 controllers |

Medium and low: `DR-02` (PNP checklist seed near-empty), `DR-03` (`@Column(length = 15)` violating
CLAUDE.md §7), `DR-06` (CORS defined twice), `DR-07` (zero pagination), `DR-09` (insecure DB-password
fallback), `DR-01` (`TriggerQuestion` never built).

**Method:** entity/service/controller enumeration; targeted `grep` per documented claim; migration and
seed inspection; test-file count. No source files were changed.

**Effect:** created Phase 0.5 in [Plan.md](Plan.md) to clear drift before new feature work.

---

### 2026-08-21 · `DECISION` · `D-5` — Keycloak is the identity provider; Entra is superseded

**Status:** Accepted.

**Context.** `HighLevelRequirement Completed/3.1 microsoft_entra_external_id_backend_frontend_mcp_plan.pdf`,
the Phase-4 Hardening Plan, and all three `Runbooks/` files describe a Microsoft Entra External ID
architecture. The repository ships self-hosted **Keycloak**: `docker-compose.yml` runs it,
[README.md](../README.md) documents it, the SPA uses `keycloak-angular`, and the backend validates
Keycloak-issued JWTs.

**Decision.** Keycloak is the production identity provider. The Entra documents are historical.

**Consequences**

- `SEC-01`…`SEC-05` restated in Keycloak terms in [Requirements.md](Requirements.md) §6. **Control intent is unchanged** — MFA, step-up auth, refresh handling, secret management, and consent branding are required regardless of provider.
- The three `Runbooks/` PDFs do not apply. `SEC-16` calls for a Keycloak-based revocation runbook to replace them.
- Azure-specific items map to provider-neutral equivalents: Key Vault → any secret store; Conditional Access → Keycloak required actions and flows; Application Insights → any OpenTelemetry backend.
- **Reversible.** The app-to-IdP boundary is a clean OIDC seam; reversing this changes `SEC-01`…`SEC-05` wording and revives the runbooks, and nothing else.

**Recorded as:** `DR-11` (`SUPERSEDED`), [Architecture.md](Architecture.md) §7.

---

### 2026-08-21 · `DECISION` · `D-1` deferred — automated XFA autofill stays blocked

**Status:** Open — **blocks `F41-14`**.

**Context.** The 2026-06-29 proof of concept injected values into IMM 5257's `xfa:data` node and
verified them headlessly in both full-save and incremental-save outputs. **Both then failed to open in
Adobe.** IRCC forms are encrypted, certified (DocMDP), and Reader-Extended; PDFBox has open defects
writing encrypted incremental updates ([PDFBOX-3188](https://issues.apache.org/jira/browse/PDFBOX-3188),
[PDFBOX-4286](https://issues.apache.org/jira/browse/PDFBOX-4286)), and a full save decrypts and
rewrites, breaking certification and dynamic XFA.

**Finding.** Pure PDFBox **cannot** produce an Adobe-valid filled IRCC form. This is a licensing
question, not an engineering one.

**Already ruled out**

| Option | Ruling | Reason |
| --- | --- | --- |
| SaaS form-fill APIs (Anvil, PDF.co) | Rejected | PII egress violates **BR-5**; AcroForm-only anyway |
| iText 7 under AGPL | Rejected | Would force open-sourcing a commercial SaaS |

**Interim position.** Ship `F41-01` (classify and `BLOCK` honestly) and `F41-02` (data-sheet fallback).
`F41-14` remains unscheduled until `D-1` resolves.

---


### 2026-07-31 · `REFACTOR` `FIX` — GUID primary keys and error-status correctness

- **`583ca56`** Migrated every table's primary key from sequences to database-generated GUIDs. `id` is now `uuid NOT NULL DEFAULT gen_random_uuid()`; the id lives on `BaseEntity` mapped read-only as DB-generated. Human-facing identifiers (`client_number`, `consultant_number`, `case_number`) derive from the UUID via `GENERATED ALWAYS AS (...) STORED` columns, replacing the `String.format("%013d", id)` `@PrePersist`. *Established CLAUDE.md §7.*
- **`3a68303`** Return 404 for unmatched routes and 403 for authorization denials instead of 500. *Closes doc 3.0 Medium-11 (internal-detail leakage).*
- Merged as [#7](https://github.com/mh2005in/Immigration-Consultation/pull/7).

### 2026-07-30 · `DOCS` `INFRA` — Development tooling and guidelines

- **`6a48633`** Added CLAUDE.md §16 (automation — agents, skills, hooks) and deduped hook setup. Merged as [#6](https://github.com/mh2005in/Immigration-Consultation/pull/6).
- **`a8c42a8`** Trimmed project guidelines; added the `deploy-verify` agent, the `worktree` skill, and the `pre-commit` / `commit-msg` / `post-merge` hooks. Merged as [#5](https://github.com/mh2005in/Immigration-Consultation/pull/5).

### 2026-07-29 · `FEATURE` — Local LLM tier and MCP dynamic client registration

- **`0079d1a`** Added the Ollama + LibreChat chat tier with MCP tool calling. Keeps inference on-box, satisfying **BR-5** (no PII egress). Merged as [#4](https://github.com/mh2005in/Immigration-Consultation/pull/4).
- **`d7e14ce`** MCP Dynamic Client Registration ([RFC 7591](https://www.rfc-editor.org/rfc/rfc7591)). Provisioning lives in `docker/keycloak/configure-dcr.sh`, not the realm import. *Anonymous DCR is a **development** posture — re-enable the removed policies for production.* Merged as [#3](https://github.com/mh2005in/Immigration-Consultation/pull/3).

### 2026-07-28 · `INFRA` `FIX` — Environment-driven configuration

- **`637009e`** Drove every host, port, and URL from environment variables. Composite values (OIDC issuer, JWKS URI, token endpoint, CORS origin, MCP audit URL) derive in `docker-compose.yml` from base vars; the SPA reads `window.__env` rendered by nginx via `envsubst`, so host and API changes need no rebuild. *Established CLAUDE.md §15.* Merged as [#2](https://github.com/mh2005in/Immigration-Consultation/pull/2).
- **`d14f679`** Fixed Docker deployment: CORS origin, expiry-alerts routing, recreation hardening. Merged as [#1](https://github.com/mh2005in/Immigration-Consultation/pull/1).

### 2026-07-27 · `FEATURE` — Initial platform

- **`cb34113`** Initial commit. Spring Boot backend, Angular 18 SPA, MCP server, Keycloak, PostgreSQL, Docker Compose. Delivers the `BL-*` baseline: 11 application types, intake templates, checklist generation, document management, Canadian workflow modules, AI boundary and masking, forms & package automation M1–M4 plus manual upload.

---

## Pre-repository history

Work predating `cb34113`, reconstructed from the requirement corpus. Dates are the source documents'.

| Date | Stage | Outcome |
| --- | --- | --- |
| 2026-06-06 | Stage 1 — Business domain | Established the product boundary: intake and document automation **with consultant approval**, never immigration advice. The `BR-1`…`BR-5` rules descend from here |
| 2026-06-11 | Stage 2.0 — Application-type deep dive | Mapped 11 application types by volume, complexity, automation value, and risk; set the compliance principle and MVP priority order |
| 2026-06-12 → 06-14 | Stage 2.1 — TODO register | ~100 items across compliance, type expansion, intake, checklists, automation, portals, workflows, frontend, and lead-to-client |
| 2026-06-14 | Stage 2.2 — MCP/AI + access control | Specified `SensitiveFieldRegistry`, `DataMaskingService`, `DocumentMetadataSanitizer`, and the `McpApiController` masking boundary — all subsequently built (`BL-07`, `BL-08`) |
| 2026-06-15 | Stage 2.3 — Validation compliance review | 4 P0 + 4 P1 findings. **7 of 8 now closed** (`BL-10`, `BL-11`); upload security remains partial |
| 2026-06-19 | Stage 3.0 — Security & standards audit | 5 Critical, 4 High, 6 Medium. **All Critical closed** (`BL-12`); 8 remain open as `DR-*` and `SEC-*` |
| 2026-06-19 | Stage 3.1 — Entra External ID plan | **Superseded 2026-08-21** by `D-5` — the stack runs Keycloak |
| 2026-06-21 | Phase-4 Hardening Plan | 16 production-readiness items → `SEC-01`…`SEC-16` |
| 2026-06-22 | Phase 5 Gap Analysis | 17 product domains → `GAP-01`…`GAP-17`; 18-month roadmap; measurement framework |
| 2026-06-26 | Section 4.1 implementation plan | Domain model and milestone plan for IRCC form and package automation |
| 2026-06-29 | Section 4.1 XFA PoC | **Save-step wall found.** PDFBox cannot re-save encrypted + certified IRCC forms into an Adobe-valid file. Drives `F41-14` `BLOCKED` and the `F41-02` fallback |
| 2026-07-01 | Section 4.1 backlog | M1–M4 complete, manual upload complete, M5 code-complete, M6 core complete → `F41-01`…`F41-14` |

---

## Maintaining this log

- **Append in the same change that ships the work.** A log reconstructed at release time loses the reasoning, which is the part worth keeping.
- **Record decisions, including the ones that defer or reject.** `D-1` above is more useful than most feature entries.
- **Name the requirement IDs.** The `status-sync` skill checks that every `VERIFIED` requirement has a corresponding entry here.
- **Never put a secret or real PII in an entry** (CLAUDE.md §8) — that includes example payloads.
- **Never reference Claude or CLAUDE.md in a commit message** (CLAUDE.md §11). This file is documentation and may reference CLAUDE.md freely; commit messages may not.
