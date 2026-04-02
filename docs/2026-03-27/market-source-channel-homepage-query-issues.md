# PRD Breakdown into Detailed Text Issues

Parent PRD: `docs/2026-03-27/market-source-channel-homepage-query-prd.md`

This document breaks the PRD into backend-first text issues and follow-up frontend text issues. The execution strategy is intentionally staged:

1. complete the backend query contracts, validation rules, market-query behavior, tests, and a frontend-facing technical integration document
2. only after the backend contracts are stable, start frontend integration work

These are text issues only and are intentionally written in a GitHub-issue-friendly style, but they are not tied to GitHub operations.

---

## Backend-first delivery strategy

The agreed delivery approach for this feature is:

- do not implement backend and frontend in parallel
- first stabilize all backend read-only query APIs, request semantics, result semantics, and controller-level tests
- then produce a dedicated technical handoff document for frontend consumers
- only after that handoff is complete should frontend-user or frontend-merchant integration begin

This means Issues 1 through 5 below are the active backend-phase issues. The final frontend issue is intentionally deferred until the backend is complete and documented.

---

## Issue 1 — Establish market index source/channel option query APIs

**Type**: AFK
**Status**: Completed
**Blocked by**: None - can start immediately

### Parent PRD

`docs/2026-03-27/market-source-channel-homepage-query-prd.md`

### What to build

Add two new read-only query capabilities to the market index public API so frontend-user and frontend-merchant can both fetch filter options from the same backend surface:

1. `querySourceList()`
2. `queryChannelListBySource(source)`

This issue delivers the end-to-end path for option-list discovery:

- public API contract available on the market index service
- controller endpoints exposed from the market index controller
- domain service methods returning plain lists
- repository methods sourcing data from `sc_sku_activity`
- MyBatis support for distinct source and distinct channel queries
- integration-style controller tests validating observable behavior

The first version must intentionally treat `sc_sku_activity` as the option-discovery source of truth. Do not introduce a source/channel dictionary table, enum taxonomy, new management UI, or cross-table “smart” enrichment.

The returned values are intended for dropdown display and homepage filtering only. They are not canonical master-data definitions.

### Scope boundaries

Included in this issue:

- add the two query methods to the market index public service interface
- expose read-only HTTP endpoints from the market index controller
- add domain service interfaces and implementations for source and channel lookup
- add repository interfaces and implementations for source and channel lookup
- add DAO methods and mapper SQL for distinct source and distinct channel lookup from `sc_sku_activity`
- filter out null and blank values
- ensure results are distinct
- ensure results are stably ordered for UI use
- trim incoming `source` for the channel lookup API
- reject blank `source` in `queryChannelListBySource(source)` with an illegal-parameter response
- add controller-level tests for success and validation cases

Not included in this issue:

- homepage product refresh behavior in frontend-user
- batch query behavior changes for empty/source-only/channel-only combinations
- market goods page behavior changes
- refactoring the homepage main query path
- adding any new data tables

### Acceptance criteria

- [ ] The market index API exposes a read-only `querySourceList()` contract that returns `Response<List<String>>`.
- [ ] The market index API exposes a read-only `queryChannelListBySource(source)` contract that returns `Response<List<String>>`.
- [ ] Both APIs are publicly queryable from the market index surface and do not expose any merchant CRUD behavior.
- [ ] `querySourceList()` returns only distinct, non-blank source values found in `sc_sku_activity`.
- [ ] `queryChannelListBySource(source)` returns only distinct, non-blank channel values found in `sc_sku_activity` for the given source.
- [ ] Returned values are ordered predictably for frontend dropdown rendering.
- [ ] The `source` input for `queryChannelListBySource(source)` is trimmed before validation.
- [ ] If `source` is null, empty, or blank after trimming, `queryChannelListBySource(source)` returns an illegal-parameter response rather than an empty success response.
- [ ] Domain service and repository interfaces return plain `List<String>` values rather than HTTP response wrappers.
- [ ] The implementation reads source/channel options only from `sc_sku_activity` and does not rely on SKU-side source/channel columns.
- [ ] Controller-level tests cover successful source lookup, successful channel lookup by source, blank-source validation failure, distinctness, and blank-value exclusion from observable API output.

### Detailed implementation notes

- Keep the controller contract read-only and suitable for both frontend-user and frontend-merchant.
- Keep all business rules minimal: the option list should reflect what exists in bindings, not what is theoretically allowed.
- Do not perform activity-status, discount-status, or inventory-status filtering inside the source/channel option queries in this first version.
- Do not silently coerce invalid `source` input into “all channels”; invalid `source` should be rejected.
- Avoid returning duplicate values caused by repeated bindings.
- Avoid leaking SQL-layer concerns into the controller.

### User stories addressed

- User story 1
- User story 2
- User story 10
- User story 11
- User story 13
- User story 14
- User story 15
- User story 17
- User story 18
- User story 20
- User story 21
- User story 22
- User story 23
- User story 26
- User story 30
- User story 31
- User story 32
- User story 36
- User story 39

---

## Issue 2 — Clarify and implement batch market query filter semantics

**Type**: AFK
**Status**: Completed
**Blocked by**: Issue 1 is not strictly required, but completing Issue 1 first is recommended because both belong to the same filter-discovery/query contract family.

### Parent PRD

`docs/2026-03-27/market-source-channel-homepage-query-prd.md`

### What to build

Update `queryGroupBuyMarketConfigBatch(...)` so its request semantics fully match the PRD and no longer require both `source` and `channel` up front.

This issue is specifically about the batch query contract and validation rules. It must define and enforce the four supported parameter combinations exactly as follows:

1. `source` empty + `channel` empty → query all eligible bound goods
2. `source` present + `channel` empty → query all eligible bound goods under that source
3. `source` present + `channel` present → query all eligible bound goods under that exact source-channel combination
4. `source` empty + `channel` present → reject as illegal parameter

This issue should keep the endpoint read-only, preserve batch-query fault tolerance, and ensure that invalid goods do not break the entire batch.

### Scope boundaries

Included in this issue:

- relax the current request validation that requires both `source` and `channel`
- define and implement the accepted request combinations
- reject channel-only requests clearly and consistently
- normalize `source` and `channel` inputs minimally before rule evaluation
- preserve the existing `goodsIdList` size protection and non-fatal handling of invalid goods
- update tests to cover all parameter combinations and response semantics

Not included in this issue:

- refactoring the internal batch-query orchestration to change its primary data source
- changing frontend-user integration code
- changing `queryMarketGoodsPage(...)`
- introducing a new API contract unrelated to the existing batch endpoint

### Acceptance criteria

- [ ] `queryGroupBuyMarketConfigBatch(...)` no longer rejects requests solely because `source` and `channel` are both empty.
- [ ] `queryGroupBuyMarketConfigBatch(...)` accepts requests with source present and channel empty.
- [ ] `queryGroupBuyMarketConfigBatch(...)` accepts requests with both source and channel present.
- [ ] `queryGroupBuyMarketConfigBatch(...)` rejects requests where channel is present but source is empty.
- [ ] Rejected channel-only requests return an illegal-parameter response rather than a silent success or empty fallback.
- [ ] Input values are trimmed before blank/non-blank rule evaluation.
- [ ] Existing protections on `goodsIdList` size remain intact.
- [ ] Existing behavior where invalid goods do not fail the whole batch remains intact.
- [ ] Controller-level tests cover all four source/channel combination rules.
- [ ] Controller-level tests verify that a partially invalid batch still returns success with invalid goods isolated, consistent with current batch fault-tolerance semantics.

### Detailed implementation notes

- Keep this issue focused on endpoint semantics and request behavior.
- Do not silently reinterpret a channel-only request as “all sources”; that would violate the PRD.
- Do not force frontend clients to supply placeholder channel values.
- Preserve the current batch contract style and existing response shape as much as possible.
- If the current implementation loops goods IDs and performs per-goods trial evaluation, keep that pattern unless a change is required to satisfy the new filter semantics.

### User stories addressed

- User story 3
- User story 4
- User story 5
- User story 6
- User story 7
- User story 12
- User story 19
- User story 20
- User story 24
- User story 29
- User story 33
- User story 34

---

## Issue 3 — Make batch market query results binding-driven and market-valid

**Type**: AFK
**Status**: Completed
**Blocked by**: Issue 2

### Parent PRD

`docs/2026-03-27/market-source-channel-homepage-query-prd.md`

### What to build

Ensure that the batch market query returns only goods that are truly eligible for homepage display according to the PRD’s business meaning:

- goods must be bound through `sc_sku_activity`
- source/channel filtering must apply only through `sc_sku_activity`
- goods must resolve through the existing market-trial process to a valid activity-discount result
- goods that cannot resolve to a valid market-trial result must not be included in the success list

This issue is the business-correctness slice for batch query behavior. The goal is not merely to relax request validation, but to ensure the resulting goods set actually aligns with operational activity binding.

### Scope boundaries

Included in this issue:

- verify and, if necessary, adjust the batch-query implementation so the effective source/channel filter is binding-driven rather than SKU-metadata-driven
- ensure all-bound-goods behavior really means “all eligible bound goods” rather than “all SKU records”
- ensure source-only behavior means “all eligible bound goods under that source”
- ensure source-plus-channel behavior means “all eligible bound goods under that exact binding combination”
- ensure goods with no valid binding or no valid market-trial result are excluded from the returned marketed-goods list
- preserve non-fatal handling for invalid goods IDs in batch mode
- add controller/integration-style tests covering the externally visible behavior

Not included in this issue:

- frontend dropdown integration
- pagination-path behavior in `queryMarketGoodsPage(...)`
- adding a source/channel dictionary model

### Acceptance criteria

- [ ] When both source and channel are empty, the batch query returns only goods that are actually eligible through existing source-channel-activity bindings and valid market-trial resolution.
- [ ] When source is present and channel is empty, the batch query returns only goods eligible under that source.
- [ ] When both source and channel are present, the batch query returns only goods eligible under that exact binding combination.
- [ ] The effective filter logic for source/channel is based on `sc_sku_activity`, not SKU-side source/channel columns.
- [ ] Goods without a valid binding relationship for the applicable filter scope do not appear in the marketed-goods list.
- [ ] Goods that cannot resolve to a valid activity-discount result through the existing market-trial path do not appear in the marketed-goods list.
- [ ] Invalid or non-marketable goods remain isolated so that they do not break the batch response for valid goods.
- [ ] Controller-level tests verify that the marketed-goods list contains only binding-valid, trial-valid goods.

### Detailed implementation notes

- The PRD explicitly says homepage-visible goods must be bound and market-valid; this is the heart of the feature.
- If the current implementation is SKU-first, it may need focused adjustment to ensure the final observable result is still binding-correct.
- Do not add unrelated business filters outside the PRD, such as inventory gating rules or extra merchandising rules, unless required to preserve current valid-trial semantics.
- Keep the implementation readable: if the current path is difficult to reason about, prefer introducing a clear internal query path rather than layering ad hoc conditionals.

### User stories addressed

- User story 4
- User story 5
- User story 6
- User story 8
- User story 9
- User story 16
- User story 18
- User story 24
- User story 25
- User story 26
- User story 35
- User story 37
- User story 38

---

## Issue 4 — Align paged market goods query with the same source/channel rules

**Type**: AFK
**Status**: Completed
**Blocked by**: Issue 1 and Issue 3

### Parent PRD

`docs/2026-03-27/market-source-channel-homepage-query-prd.md`

### What to build

Bring `queryMarketGoodsPage(...)` into alignment with the same source/channel semantics and eligibility rules used by the batch market query, so the homepage has one coherent query model regardless of whether it uses page-style aggregation or batch-style aggregation.

This issue exists because the codebase already has both a batch query and a paged market-goods query. If only one of them is updated, the system will still contain inconsistent behavior.

The paged query should adopt the same high-level contract:

- both source and channel empty → allowed, interpreted as all eligible bound goods
- source present and channel empty → allowed, interpreted as all eligible bound goods under that source
- source present and channel present → allowed
- source empty and channel present → illegal parameter
- source/channel filtering applies only through binding semantics
- returned goods must be market-valid through the existing trial flow

### Scope boundaries

Included in this issue:

- update `queryMarketGoodsPage(...)` request validation to match the same source/channel combination rules as the batch endpoint
- ensure the paged endpoint’s observable result set follows binding-driven filtering semantics
- ensure goods that fail trial resolution or are not effectively marketable are excluded per current page-query semantics
- update tests to cover the paged endpoint’s revised request rules and observable result behavior

Not included in this issue:

- frontend-user UI wiring
- introducing new response shapes for the paged endpoint
- changing unrelated page-query flags like team-statistic inclusion beyond what is necessary for correctness

### Acceptance criteria

- [ ] `queryMarketGoodsPage(...)` no longer requires both source and channel to be non-blank up front.
- [ ] `queryMarketGoodsPage(...)` accepts the same three valid source/channel combinations as the batch query.
- [ ] `queryMarketGoodsPage(...)` rejects channel-only requests as illegal parameters.
- [ ] The paged marketed-goods result aligns with binding-driven source/channel semantics rather than SKU-side source/channel semantics.
- [ ] The paged marketed-goods result excludes goods that fail valid market-trial resolution.
- [ ] The paged marketed-goods result remains compatible with existing team-statistic, team-list, and inventory options unless the PRD explicitly requires otherwise.
- [ ] Controller-level tests cover request validation and core observable result behavior for the paged endpoint.

### Detailed implementation notes

- This issue should reuse the same internal source/channel semantics established for the batch path rather than inventing a second interpretation.
- Consistency matters more than preserving every existing shortcut in the paged path.
- If both batch and page queries need the same internal filter-resolution logic, prefer a reusable domain service method over duplicating controller logic.

### User stories addressed

- User story 3
- User story 4
- User story 5
- User story 6
- User story 7
- User story 8
- User story 9
- User story 12
- User story 19
- User story 23
- User story 25
- User story 29
- User story 33
- User story 35
- User story 38

---

## Issue 5 — Produce frontend integration technical handoff for the stabilized backend APIs

**Type**: AFK
**Blocked by**: Issue 1, Issue 2, Issue 3, and Issue 4

### Parent PRD

`docs/2026-03-27/market-source-channel-homepage-query-prd.md`

### What to build

Create a backend-owned technical handoff document for frontend consumers after the backend contracts are stabilized.

This document is the formal output of the backend phase. It must explain exactly how frontend-user and frontend-merchant should consume the read-only market index APIs without forcing frontend teams to reverse-engineer backend code or infer business rules from controller behavior.

The handoff document must cover:

- the final endpoint list
- request methods
- request parameters
- legal and illegal source/channel combinations
- success response structures
- error response semantics
- sorting and blank-filtering behavior for option-list APIs
- the meaning of “all goods” in backend responses
- the fact that visible goods are binding-driven and market-valid rather than generic SKU listings
- recommended frontend interaction order: load source list, then load channel list by source, then query goods

### Scope boundaries

Included in this issue:

- produce a technical document under the backend docs area
- describe the final backend contracts after Issues 1–4 are complete
- clearly explain the supported request combinations for batch and paged queries
- clearly explain the difference between option-list queries and marketed-goods queries
- clearly explain that frontend-user and frontend-merchant may consume the same read-only APIs
- include at least one example flow for dropdown loading and goods refresh orchestration

Not included in this issue:

- changing frontend code
- redesigning frontend screens
- adding new backend behaviors beyond the already approved backend scope

### Acceptance criteria

- [ ] A backend technical handoff document exists in the docs area.
- [ ] The handoff document explains `querySourceList()` clearly enough for frontend use without reading backend code.
- [ ] The handoff document explains `queryChannelListBySource(source)` clearly enough for frontend use without reading backend code.
- [ ] The handoff document explains the legal and illegal source/channel combinations for `queryGroupBuyMarketConfigBatch(...)`.
- [ ] The handoff document explains the legal and illegal source/channel combinations for `queryMarketGoodsPage(...)` if that endpoint remains part of frontend consumption.
- [ ] The handoff document states clearly that source/channel filtering is binding-driven via `sc_sku_activity`.
- [ ] The handoff document states clearly that returned goods are market-valid goods, not arbitrary SKU inventory results.
- [ ] The handoff document is written for frontend implementers rather than backend maintainers.

### Detailed implementation notes

- This issue is the deliberate stopping point before frontend coding begins.
- The goal is to reduce coordination chaos by replacing guesswork with a stable backend contract description.
- Keep the document concrete and operational: frontend teams should be able to implement directly from it.
- Do not dump raw backend internals; explain behavior in consumer-facing terms.

### User stories addressed

- User story 3
- User story 10
- User story 12
- User story 21
- User story 23
- User story 31
- User story 32
- User story 33
- User story 34
- User story 39
- User story 40

---

## Issue 6 — Frontend integration phase (deferred until backend completion)

**Type**: AFK
**Blocked by**: Issue 5

### Parent PRD

`docs/2026-03-27/market-source-channel-homepage-query-prd.md`

### What to build

After the backend phase is complete and the technical handoff document is published, begin frontend integration work. This issue intentionally groups frontend-user homepage integration and any necessary frontend-merchant read-only reuse into a later phase so the frontend team can work against stable backend contracts.

The frontend phase should consume the completed backend APIs rather than co-designing them during implementation.

### Scope boundaries

Included in this issue:

- frontend-user homepage integration with the new read-only source/channel APIs
- frontend-user source-first dropdown behavior and automatic goods refresh flow
- frontend-merchant reuse of the same read-only query APIs where appropriate
- frontend tests for the adopted interaction flow

Not included in this issue:

- reopening backend contract semantics unless a real backend defect is found
- creating merchant CRUD features through the shared query surface

### Acceptance criteria

- [ ] Frontend work starts only after backend APIs and handoff docs are complete.
- [ ] Frontend-user consumes the stabilized backend contracts rather than provisional ones.
- [ ] Any frontend-merchant reuse of the read-only query APIs follows the same backend contract semantics.
- [ ] Frontend changes do not require redefining the backend source/channel rules established in the backend phase.

### Detailed implementation notes

- This issue is intentionally deferred.
- It exists here only so the overall program still has an explicit frontend phase, but it is not part of the immediate execution sequence.

### User stories addressed

- User story 1
- User story 2
- User story 3
- User story 4
- User story 5
- User story 6
- User story 7
- User story 10
- User story 11
- User story 12
- User story 13
- User story 14
- User story 15
- User story 31
- User story 32
- User story 33
- User story 34
- User story 36

---

## Suggested execution order

### Active backend phase

1. Issue 1 — Establish market index source/channel option query APIs
2. Issue 2 — Clarify and implement batch market query filter semantics
3. Issue 3 — Make batch market query results binding-driven and market-valid
4. Issue 4 — Align paged market goods query with the same source/channel rules
5. Issue 5 — Produce frontend integration technical handoff for the stabilized backend APIs

### Deferred frontend phase

6. Issue 6 — Frontend integration phase (deferred until backend completion)

---

## Dependency summary

- Issue 1: no blockers
- Issue 2: recommended after Issue 1
- Issue 3: blocked by Issue 2
- Issue 4: blocked by Issue 1 and Issue 3
- Issue 5: blocked by Issue 1, Issue 2, Issue 3, and Issue 4
- Issue 6: blocked by Issue 5

---

## Notes

- These issues are written as vertical slices, not horizontal layer-only tasks.
- The execution plan is backend first, frontend later.
- The split intentionally separates “option-list discovery,” “batch-query semantics,” “business-correct result set,” “paged-query alignment,” and “frontend handoff,” so the backend can be stabilized before any frontend coding begins.
- The frontend issue is deliberately deferred so backend and frontend do not evolve in parallel on unstable contracts.
