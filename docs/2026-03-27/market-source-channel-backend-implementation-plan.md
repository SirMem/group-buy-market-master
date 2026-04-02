# Market Source/Channel Homepage Query — Backend Implementation Plan

Related documents:

- PRD: `docs/2026-03-27/market-source-channel-homepage-query-prd.md`
- Issue breakdown: `docs/2026-03-27/market-source-channel-homepage-query-issues.md`

This document is the backend-only execution plan. It intentionally excludes frontend implementation work. The goal is to complete and stabilize the backend contracts first, then hand frontend teams a clear technical integration document.

---

## 1. Backend-only delivery strategy

This feature must be implemented in two phases.

### Phase A — Backend only

Complete the following before any frontend work starts:

1. Add source/channel option query APIs.
2. Fix and clarify batch market query source/channel semantics.
3. Ensure batch market query results are binding-driven and market-valid.
4. Align paged market goods query with the same semantics.
5. Add controller-level/integration-style tests.
6. Produce a frontend-facing technical handoff document.

### Phase B — Frontend later

Frontend-user and frontend-merchant integration must not begin until Phase A is complete and the backend handoff document is available.

---

## 2. Locked business rules

The following rules are considered fixed for backend implementation.

### 2.1 Source of truth

- `source` and `channel` filtering is defined only by `sc_sku_activity`.
- Do not use SKU-side `source/channel` columns as the filtering source of truth.
- Do not introduce a source/channel dictionary table in this version.

### 2.2 New option-list APIs

Expose two read-only APIs from the market index surface:

- `querySourceList()`
- `queryChannelListBySource(source)`

Behavior:

- both are read-only query APIs
- both are available from the market index query surface
- `querySourceList()` returns distinct non-blank source values from `sc_sku_activity`
- `queryChannelListBySource(source)` returns distinct non-blank channel values for the selected source from `sc_sku_activity`
- `source` must be trimmed before validation
- blank `source` in `queryChannelListBySource(source)` is an illegal parameter
- returned values must be distinct and stably ordered

### 2.3 Batch query request rules

For `queryGroupBuyMarketConfigBatch(...)`:

- `source` empty + `channel` empty → legal
- `source` present + `channel` empty → legal
- `source` present + `channel` present → legal
- `source` empty + `channel` present → illegal parameter

Inputs must be trimmed before blank/non-blank rule evaluation.

### 2.4 Page query request rules

For `queryMarketGoodsPage(...)`:

- `source` empty + `channel` empty → legal
- `source` present + `channel` empty → legal
- `source` present + `channel` present → legal
- `source` empty + `channel` present → illegal parameter

Inputs must be trimmed before blank/non-blank rule evaluation.

### 2.5 Market-visible goods rules

For both batch and page query flows:

- goods must be binding-valid under `sc_sku_activity`
- goods must resolve through the existing market-trial flow
- goods must resolve to a valid activity-discount result to be returned
- goods that fail binding or trial resolution must not appear in the marketed goods list
- invalid goods in batch mode must not break the entire batch response

### 2.6 Out of scope for backend phase

- frontend page integration
- merchant-side UI integration
- source/channel master-data redesign
- new schema/table design for source/channel governance
- merchant CRUD changes

---

## 3. Code areas expected to change

The following backend modules are expected to be touched.

### 3.1 Public API and controller layer

- Market index public API interface
- Market index controller

### 3.2 Domain service layer

- index market service interface
- index market service implementation

### 3.3 Domain repository contract

- activity repository interface

### 3.4 Infrastructure repository layer

- activity repository implementation

### 3.5 DAO and mapper layer

- `ISCSkuActivityDao`
- `sc_sku_activity` mapper XML

### 3.6 Tests

- market index controller tests
- any additional integration-style tests that are strictly necessary to cover externally visible behavior

### 3.7 Docs

- final frontend technical handoff doc

---

## 4. Execution sequence

Implement the backend work in the following order.

---

## Step 1 — Add source/channel option query APIs

### Goal

Provide two stable, read-only query APIs for frontend dropdown population.

### Required changes

1. Extend the market index public API with:
   - `querySourceList()`
   - `queryChannelListBySource(String source)`
2. Add controller endpoints in the market index controller.
3. Extend the index market domain service with plain-list methods for these queries.
4. Extend the activity repository contract with plain-list methods for these queries.
5. Implement repository queries through `sc_sku_activity`.
6. Add DAO methods and mapper SQL.
7. Filter null/blank values and return stable order.
8. Validate blank `source` in `queryChannelListBySource(source)` as illegal.
9. Add controller-level tests.

### Acceptance criteria

- API contract exists
- controller endpoints work
- source list returns distinct, non-blank, ordered sources
- channel list returns distinct, non-blank, ordered channels for a source
- blank source is rejected
- tests cover success and validation cases

### Notes

Keep this step narrow. Do not mix it with batch/page query behavior changes.

---

## Step 2 — Fix batch query parameter semantics

### Goal

Make `queryGroupBuyMarketConfigBatch(...)` follow the agreed source/channel request rules.

### Required changes

1. Remove the current requirement that both `source` and `channel` must be non-blank.
2. Trim `source` and `channel` before validation.
3. Implement the four allowed/illegal combinations exactly.
4. Preserve current `goodsIdList` protections.
5. Preserve current non-fatal handling for invalid goods.
6. Add or update controller tests for all request combinations.

### Acceptance criteria

- empty/empty works
- source-only works
- source+channel works
- channel-only is rejected
- goodsIdList safeguards remain intact
- invalid goods remain isolated

### Notes

This step is about request rules only. Do not yet assume the result-set behavior is fully correct.

---

## Step 3 — Make batch query results binding-driven and market-valid

### Goal

Ensure batch query results match the real business meaning of the PRD.

### Required changes

1. Review the current batch-query implementation path end to end.
2. Confirm how `indexMarketTrial(...)` behaves when source/channel are optional under the new rules.
3. Ensure the effective source/channel filter is applied through `sc_sku_activity`.
4. Ensure “all goods” means all eligible bound goods, not all SKU goods.
5. Ensure source-only means eligible bound goods under that source.
6. Ensure source+channel means eligible bound goods under that exact combination.
7. Exclude goods that cannot resolve to a valid market-trial result.
8. Preserve batch fault tolerance.
9. Add tests proving the returned marketed goods are binding-valid and trial-valid.

### Acceptance criteria

- result set is binding-driven
- result set is market-valid
- unbound goods do not appear
- non-marketable goods do not appear
- batch response remains resilient to partially invalid input

### Notes

If the implementation is currently SKU-first, correctness matters more than preserving that shortcut. Favor a readable, explicit internal path.

---

## Step 4 — Align paged market goods query semantics

### Goal

Make `queryMarketGoodsPage(...)` consistent with the batch query rules and business meaning.

### Required changes

1. Apply the same four source/channel request rules as the batch query.
2. Trim source/channel before validation.
3. Reject channel-only requests.
4. Ensure source/channel semantics are binding-driven.
5. Ensure returned goods remain market-valid.
6. Preserve existing optional inventory/team-statistics/team-list behavior unless correctness requires targeted adjustment.
7. Add controller-level tests.

### Acceptance criteria

- page query follows the same legal/illegal combinations as batch query
- page query result set is binding-valid and market-valid
- page query remains compatible with existing auxiliary response fields

### Notes

Do not invent a second interpretation for source/channel in the paged path.

---

## Step 5 — Complete backend tests

### Goal

Lock the backend behavior before any frontend integration starts.

### Minimum test focus

#### Option query APIs

- `querySourceList()` success case
- `querySourceList()` excludes blank values
- `queryChannelListBySource(source)` success case
- `queryChannelListBySource(source)` rejects blank source
- returned values are distinct from an external observer’s perspective

#### Batch query API

- empty/empty legal
- source-only legal
- source+channel legal
- channel-only illegal
- partially invalid goods do not break the whole batch
- returned goods are valid marketed goods only

#### Paged query API

- same request-rule coverage as batch query
- returned goods follow binding-valid and market-valid semantics

### Acceptance criteria

- controller-level tests cover all critical request rules
- controller-level tests cover externally visible result semantics
- tests avoid internal implementation coupling

---

## Step 6 — Produce frontend technical handoff document

### Goal

After backend behavior is stable, provide a consumer-facing integration document so frontend work can begin without guessing backend semantics.

### Required contents

1. endpoint list
2. request methods
3. request parameters
4. legal source/channel combinations
5. illegal source/channel combinations
6. success response structures
7. error response semantics
8. option-list sorting/blank filtering behavior
9. explanation of what “all goods” means
10. explanation that marketed goods are binding-driven and market-valid
11. recommended frontend call order

### Recommended frontend call order to document

1. load `querySourceList()` on page initialization
2. load `queryChannelListBySource(source)` after source selection
3. refresh goods after source/channel selection using the stabilized market query APIs

### Acceptance criteria

- frontend can integrate without reading backend source code
- backend semantics are documented unambiguously
- document is stored in the backend docs area

---

## 5. Rules for resuming this work after context clear

If the conversation context is cleared, restart from these documents only:

1. `docs/2026-03-27/market-source-channel-homepage-query-prd.md`
2. `docs/2026-03-27/market-source-channel-homepage-query-issues.md`
3. `docs/2026-03-27/market-source-channel-backend-implementation-plan.md`

Then continue with this exact instruction:

> We are in backend-only phase. Do not work on frontend. Follow the backend implementation plan document in docs/2026-03-27/market-source-channel-backend-implementation-plan.md and execute Step 1 first.

If Step 1 is already done, continue with:

> We are in backend-only phase. Do not work on frontend. Step 1 is complete. Continue from Step 2 in docs/2026-03-27/market-source-channel-backend-implementation-plan.md.

If you want the next assistant to first verify the current code state before editing, use:

> We are in backend-only phase. Do not work on frontend. Read the PRD, issue doc, and backend implementation plan under docs/2026-03-27, inspect the current backend code state, then continue from the next unfinished step.

---

## 6. Recommended operator workflow after context clear

Use the following workflow each time.

### If nothing has been implemented yet

Send:

> Read these three docs:
> - docs/2026-03-27/market-source-channel-homepage-query-prd.md
> - docs/2026-03-27/market-source-channel-homepage-query-issues.md
> - docs/2026-03-27/market-source-channel-backend-implementation-plan.md
> We are in backend-only phase. Do not touch frontend. Start Step 1 and implement only the source/channel option query APIs.

### If Step 1 has been implemented

Send:

> Read these three docs:
> - docs/2026-03-27/market-source-channel-homepage-query-prd.md
> - docs/2026-03-27/market-source-channel-homepage-query-issues.md
> - docs/2026-03-27/market-source-channel-backend-implementation-plan.md
> We are in backend-only phase. Do not touch frontend. Verify Step 1, then implement Step 2 only.

### If Step 2 has been implemented

Send:

> Read these three docs:
> - docs/2026-03-27/market-source-channel-homepage-query-prd.md
> - docs/2026-03-27/market-source-channel-homepage-query-issues.md
> - docs/2026-03-27/market-source-channel-backend-implementation-plan.md
> We are in backend-only phase. Do not touch frontend. Verify Steps 1 and 2, then implement Step 3 only.

### If Step 3 has been implemented

Send:

> Read these three docs:
> - docs/2026-03-27/market-source-channel-homepage-query-prd.md
> - docs/2026-03-27/market-source-channel-homepage-query-issues.md
> - docs/2026-03-27/market-source-channel-backend-implementation-plan.md
> We are in backend-only phase. Do not touch frontend. Verify Steps 1–3, then implement Step 4 only.

### If backend coding is complete and only docs remain

Send:

> Read these three docs:
> - docs/2026-03-27/market-source-channel-homepage-query-prd.md
> - docs/2026-03-27/market-source-channel-homepage-query-issues.md
> - docs/2026-03-27/market-source-channel-backend-implementation-plan.md
> We are in backend-only phase. Do not touch frontend. Verify backend implementation and produce the frontend technical handoff document described in Step 6.

---

## 7. Final rule

Do not start frontend implementation until all backend steps in this document are complete.
