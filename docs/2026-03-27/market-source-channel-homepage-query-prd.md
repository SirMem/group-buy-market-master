## Problem Statement

The group-buy market currently exposes user-facing market queries that require both `source` and `channel` to be provided up front, but the frontend homepage experience needs to discover those values dynamically from existing activity bindings before the user can choose them. At the same time, the current homepage query flow mixes SKU pagination with per-goods trial evaluation, which makes the filtering behavior harder to reason about and does not explicitly define the expected behavior for empty `source` / `channel` combinations.

From the product perspective, the homepage should only show goods that are actually eligible for group-buy display: they must already be bound through the source-channel-to-goods activity binding relationship and must resolve to a valid activity and discount during market trial. Users should be able to load available `source` options, load available `channel` options for a chosen `source`, and then refresh the homepage automatically based on those selections.

The current backend already stores source-channel-goods-to-activity bindings in `sc_sku_activity`, and the homepage market-trial logic already depends on that binding table when resolving an activity for a goods record. However, there is no dedicated public query contract for retrieving source and channel filter options from those existing bindings, and the homepage filtering behavior is not yet formally specified for the following cases:

- both `source` and `channel` are empty
- `source` is present and `channel` is empty
- both are present
- `channel` is present while `source` is empty

This creates ambiguity for both frontend-user and frontend-merchant consumers, even though both sides only need query access and not activity CRUD.

## Solution

Add public market query support under the market index API surface so both frontend-user and frontend-merchant can reuse the same read-only query contracts.

The solution will introduce two lightweight filter-option APIs on the market index service:

- `querySourceList()` to return distinct non-blank sources that appear in `sc_sku_activity`
- `queryChannelListBySource(source)` to return distinct non-blank channels for the selected source from `sc_sku_activity`

The existing homepage-oriented `queryGroupBuyMarketConfigBatch(...)` flow will be clarified and enhanced so that `source` and `channel` filtering is defined only by `sc_sku_activity`, not by SKU-side source/channel fields. The request behavior will be:

- `source` empty and `channel` empty: query all goods that are bound through `sc_sku_activity` and can resolve to a valid market-trial result
- `source` present and `channel` empty: query all bound goods for that source
- `source` present and `channel` present: query all bound goods for that exact source-channel combination
- `source` empty and `channel` present: reject as an illegal parameter combination

The list semantics will remain intentionally simple in the first version:

- source/channel filter values are discovered from `sc_sku_activity`
- any distinct non-blank value appearing in that table is considered eligible for the option list
- no new source/channel dictionary table will be introduced
- filtering will only apply to `sc_sku_activity`
- a goods item is queryable only if it is bound to an activity and market trial can resolve a valid activity-discount result

To keep the architecture clean, controller/API methods will return `Response<...>`, while the domain service and repository layers will expose plain collection-oriented query methods for source and channel lists. The market index controller remains the public entry point for both frontend-user and frontend-merchant read-only query needs.

## User Stories

1. As a homepage user, I want the app to load available source options automatically, so that I do not need hardcoded filter values.
2. As a homepage user, I want the app to load channel options only after I choose a source, so that the channel list stays valid for the selected source.
3. As a homepage user, I want the homepage to refresh goods automatically after I choose source and channel filters, so that I can immediately see the matching products.
4. As a homepage user, I want the homepage to show all eligible bound goods when I have not selected any source or channel, so that I can browse the full group-buy catalog.
5. As a homepage user, I want the homepage to show all eligible goods under a selected source when I have not chosen a channel yet, so that I can narrow the catalog gradually.
6. As a homepage user, I want the homepage to show only goods under the exact selected source and channel combination, so that my results match the filter state.
7. As a homepage user, I want invalid source/channel combinations to be prevented by the interface design, so that I do not get confusing empty results.
8. As a homepage user, I want only goods with valid bound activity and discount information to appear, so that every displayed card can actually be marketed and purchased.
9. As a homepage user, I want goods without valid market-trial results to be excluded, so that I never see products that cannot participate in the group-buy flow.
10. As a homepage user, I want filter-option APIs to return stable sorted values, so that the dropdown experience feels predictable.
11. As a homepage user, I want blank or malformed source/channel values to be hidden from dropdowns, so that I only see meaningful options.
12. As a homepage user, I want the API to reject channel-only filtering, so that the request contract remains consistent with the UI’s source-first interaction.
13. As a merchant-side operator, I want the same read-only source/channel query interfaces to be reusable from merchant tools, so that both apps can rely on one backend query contract.
14. As a merchant-side operator, I want the source list to reflect what has already been configured through activity binding, so that I can inspect real deployed combinations rather than hypothetical values.
15. As a merchant-side operator, I want the channel list for a source to reflect existing bindings, so that I can quickly verify which channels have live configuration.
16. As a merchant-side operator, I want homepage market queries to be driven by the binding table, so that the visible goods set aligns with actual activity-binding relationships.
17. As a backend developer, I want source/channel list queries to live behind simple service and repository interfaces, so that the controllers do not need SQL-specific logic.
18. As a backend developer, I want filter discovery to be based on `sc_sku_activity`, so that source/channel ownership is aligned with the existing binding model.
19. As a backend developer, I want `queryGroupBuyMarketConfigBatch` behavior to be explicitly defined for missing source/channel inputs, so that implementation and frontend expectations stay aligned.
20. As a backend developer, I want source/channel normalization to be minimal and explicit, so that first-version behavior stays simple while still avoiding obvious dirty data.
21. As a backend developer, I want the market index API to stay read-only, so that exposing it to frontend-user does not grant any activity-management capability.
22. As a backend developer, I want repository methods to return plain lists instead of transport wrappers, so that domain logic remains independent of HTTP response structures.
23. As a backend developer, I want the option-list query logic to be reusable by multiple controllers if needed later, so that user-side and merchant-side query surfaces can share the same backend behavior.
24. As a backend developer, I want the batch market query to treat invalid goods as non-fatal and continue the rest of the batch, so that one bad goods binding does not break the entire homepage response.
25. As a product owner, I want the homepage to expose only bound and market-valid goods, so that displayed products always correspond to configured promotional activity.
26. As a product owner, I want source/channel filters to come from real configured data, so that frontend options cannot drift away from what the business has actually enabled.
27. As a product owner, I want the first release to avoid introducing a separate source/channel master-data model, so that the feature can ship with limited scope and minimal schema change.
28. As a product owner, I want the PRD to preserve the option of future refinement around activity status, discount validity, and data hygiene, so that later versions can evolve without rethinking the whole design.
29. As a tester, I want parameter validation rules to be explicit for empty and partial filter combinations, so that the success and failure cases are testable.
30. As a tester, I want distinct source and channel results to be derived from observable external behavior, so that tests can validate contracts rather than internal SQL details.
31. As a frontend developer, I want to call `querySourceList` when the homepage loads, so that the initial dropdown state can be populated without hardcoded data.
32. As a frontend developer, I want to call `queryChannelListBySource` after a source change, so that the channel dropdown can be reset and repopulated correctly.
33. As a frontend developer, I want to call `queryGroupBuyMarketConfigBatch` with empty filters, source-only filters, or source-plus-channel filters, so that the same query contract can power all homepage filter states.
34. As a frontend developer, I want channel-only requests to fail clearly, so that frontend bugs are caught early instead of silently returning misleading data.
35. As a frontend developer, I want homepage queries to be scoped only by the binding table’s source/channel semantics, so that there is no confusion from unrelated SKU metadata.
36. As an operator, I want existing merchant-created bindings to immediately influence homepage filter options, so that newly configured source/channel combinations become queryable without extra sync steps.
37. As an operator, I want existing merchant-created bindings to determine which goods appear on the user homepage, so that operational setup directly controls storefront availability.
38. As a maintainer, I want the feature to build on the current market-trial pipeline rather than bypassing it, so that visibility, enablement, activity validity, and discount resolution continue to use existing business rules.
39. As a maintainer, I want the option-list endpoints to stay lightweight and separate from the heavy market-trial aggregation flow, so that dropdown population remains simple and fast.
40. As a maintainer, I want the solution documented as a query-contract enhancement rather than a new master-data subsystem, so that future contributors understand the scope correctly.

## Implementation Decisions

- The public read-only filter-option APIs will be exposed from the market index controller rather than the merchant activity controller, because both frontend-user and frontend-merchant need to consume them.
- The new public contracts will be `querySourceList()` and `queryChannelListBySource(source)`, both returning `Response<List<String>>` at the API/controller boundary.
- Domain service and repository layers will expose plain `List<String>` methods for source and channel lookup rather than returning HTTP response wrappers.
- Source and channel ownership for filtering will be defined by the activity-binding table, not by SKU-side source/channel fields.
- The source list will be built from distinct non-blank source values appearing in the binding table.
- The channel list will be built from distinct non-blank channel values appearing in the binding table for the selected source.
- Minimal normalization will be applied to request inputs and distinct option values, including trimming and blank filtering.
- `queryChannelListBySource(source)` will require `source` to be present after trimming; otherwise the API will return an illegal-parameter error.
- The existing batch market query contract will be enhanced or clarified rather than replaced.
- `queryGroupBuyMarketConfigBatch` will support all-bound-goods queries when both source and channel are empty.
- `queryGroupBuyMarketConfigBatch` will support source-scoped queries when source is present and channel is empty.
- `queryGroupBuyMarketConfigBatch` will support exact combination queries when both source and channel are present.
- `queryGroupBuyMarketConfigBatch` will reject channel-only requests as illegal parameters.
- Query filtering for source/channel will only apply to the binding table.
- The binding table will be treated as the first-version source of truth for filter-option discovery; no source/channel dictionary table, enum model, or schema migration is included in this feature.
- The homepage-visible goods set must resolve through the existing market-trial process, which already depends on source, channel, goods, and activity binding semantics.
- A goods record is considered queryable only if it is bound through the source-channel-goods binding relationship and can resolve to a valid activity and discount through market trial.
- Goods that fail trial resolution or produce no valid marketing result will be skipped from batch/list responses rather than breaking the entire request.
- The design intentionally keeps source/channel option lookup separate from heavy trial aggregation so that dropdown loading remains lightweight.
- The market index API remains read-only and is safe for frontend-user consumption because it does not expose any activity CRUD behavior.
- The implementation should favor reusable query methods that can be shared across current and future read-only controllers if another public query surface is added later.
- The feature is a query-behavior enhancement and API-contract clarification, not a redesign of the underlying activity-binding model.
- No new master-data management UI or synchronization flow for source/channel will be introduced in this scope.

## Testing Decisions

- Good tests should validate external behavior and observable API contracts rather than implementation details such as specific SQL statements, internal collections, or private orchestration steps.
- Trigger-layer tests should be added or updated for the market index controller because this feature changes request validation rules and introduces new read-only query endpoints.
- The controller-level tests should verify successful source-list and channel-list retrieval, parameter validation for missing source in `queryChannelListBySource`, and request validation behavior for the updated batch query combinations.
- The controller-level tests should verify that channel-only batch filtering is rejected as an illegal request.
- The controller-level tests should verify that empty filters and source-only filters are accepted when the PRD’s query rules say they should be.
- The controller-level tests should verify that the batch/list market query only returns goods that resolve through the existing market-trial path.
- Tests should treat “valid marketed goods” as an externally visible behavior: the response contains only goods that can resolve to an activity-discount result and excludes invalid goods without failing the entire batch.
- The option-list tests should validate that blank values are not returned and that the resulting lists are distinct and stable from a consumer perspective.
- Prior art already exists in the codebase for market index trigger-level testing and should be followed so the new tests match the project’s current integration-style conventions.
- Additional repository or mapper tests are not required for the first version unless the implementation becomes significantly more complex than expected; controller API coverage is the primary test target for this feature.

## Out of Scope

- Introducing a new source/channel master-data table, dictionary service, or enum-based taxonomy.
- Redesigning merchant-side activity, goods, discount, or binding CRUD.
- Allowing frontend-user to perform any activity-management operation.
- Adding bidirectional filter semantics such as querying source by channel or supporting channel-only homepage requests.
- Expanding source/channel filtering to rely on SKU-side source/channel fields.
- Reworking the market-trial strategy pipeline beyond what is required to support the clarified query behavior.
- Adding extra business filtering for activity state, discount metadata, inventory policy, or merchandising policy beyond the current trial-driven validity semantics unless required by implementation.
- Cleaning historical dirty data in existing source/channel records beyond the minimal runtime filtering of blank values.
- Building a separate cache layer for source/channel option lookup in this version.
- Creating frontend design specifications beyond the API behavior needed to support dropdown-driven homepage refresh.

## Further Notes

- The current codebase already includes source and channel on the existing market index request DTOs, but current market index methods still require both values up front; this PRD formalizes the new allowed combinations and their meanings.
- The current homepage pagination flow is SKU-first and then trial-based, while the business intent for this feature is to make the visible goods set clearly align with the source-channel activity binding relationship. The implementation should preserve correct business behavior even if the internal orchestration is refactored.
- The option-list APIs are intentionally lightweight and should be designed so both frontend-user and frontend-merchant can consume them without introducing a merchant-only dependency in the frontend-user app.
- This PRD assumes that the first version should prefer shipping a coherent query experience over solving long-term source/channel governance. If future work introduces a canonical source/channel dictionary, these query APIs can later be re-backed by that source of truth without changing the user-facing filter workflow.
