# Market Source/Channel Homepage Query API Handoff

Date: 2026-03-30

Related docs:
- PRD: `docs/2026-03-27/market-source-channel-homepage-query-prd.md`
- Issue breakdown: `docs/2026-03-27/market-source-channel-homepage-query-issues.md`
- Backend plan: `docs/2026-03-27/market-source-channel-backend-implementation-plan.md`

## 1. Purpose

This document describes the backend read-only APIs for homepage source/channel filtering and marketed-goods querying.

These APIs are intended for frontend-user and frontend-merchant consumers that need to:
- load available `source` options
- load available `channel` options for a selected `source`
- query marketed goods using the same source/channel semantics across batch and paged flows

This document is consumer-facing. Frontend teams should be able to integrate without reading backend source code.

---

## 2. Core business semantics

### 2.1 Source of truth

`source` and `channel` filtering is defined by `sc_sku_activity`.

This means:
- the option lists come from `sc_sku_activity`
- marketed-goods filtering also uses `sc_sku_activity`
- SKU-side source/channel fields are not the source of truth for this feature

### 2.2 What “all goods” means

When this document says “all goods”, it does **not** mean all SKU records.

It means:
- all goods that are bound through `sc_sku_activity` for the current filter scope, and
- can resolve through the existing market-trial flow to a valid activity-discount result

Goods that are unbound or cannot resolve to a valid market-trial result must not appear in the marketed-goods result list.

### 2.3 Legal source/channel combinations

The same request-rule matrix applies to both:
- `queryGroupBuyMarketConfigBatch(...)`
- `queryMarketGoodsPage(...)`

| source | channel | Legal | Meaning |
|---|---|---:|---|
| empty | empty | Yes | all eligible bound goods |
| present | empty | Yes | all eligible bound goods under that source |
| present | present | Yes | all eligible bound goods under that exact source + channel combination |
| empty | present | No | illegal parameter |

Inputs are trimmed before blank/non-blank validation.

So for example:
- `source = " s01 "` is treated as `s01`
- `channel = " c01 "` is treated as `c01`
- `source = "   "` is treated as empty

### 2.4 Recommended frontend call order

1. On page initialization, call `querySourceList()`
2. After source selection, call `queryChannelListBySource(source)`
3. After source/channel selection changes, call a marketed-goods query API:
   - `queryMarketGoodsPage(...)` for a paged goods list
   - `queryGroupBuyMarketConfigBatch(...)` if the frontend already has a goods ID list and wants batch market enrichment

---

## 3. API summary

## 3.1 Query source list

### Endpoint

`GET /api/v1/market/query_source_list`

### Purpose

Return distinct non-blank source values from `sc_sku_activity`.

### Request parameters

None.

### Success response shape

```json
{
  "code": "0000",
  "info": "success",
  "data": ["s01", "s02", "s03"]
}
```

### Response semantics

- returns only non-blank values
- values are distinct
- values are stably ordered
- values come from `sc_sku_activity`

### Frontend notes

Use this API to populate the source dropdown on page load.

---

## 3.2 Query channel list by source

### Endpoint

`GET /api/v1/market/query_channel_list?source=<source>`

### Purpose

Return distinct non-blank channel values for the selected source from `sc_sku_activity`.

### Request parameters

| Name | Type | Required | Notes |
|---|---|---:|---|
| source | string | Yes | trimmed before validation; blank is illegal |

### Legal request example

```http
GET /api/v1/market/query_channel_list?source=s01
```

### Success response shape

```json
{
  "code": "0000",
  "info": "success",
  "data": ["c01", "c02"]
}
```

### Illegal request behavior

Blank `source` is rejected.

Example illegal request:

```http
GET /api/v1/market/query_channel_list?source=
```

Example error response:

```json
{
  "code": "0001",
  "info": "illegal parameter",
  "data": null
}
```

### Response semantics

- returns only non-blank values
- values are distinct
- values are stably ordered
- values come from `sc_sku_activity` for the selected source only

### Frontend notes

- call this only after a source has been selected
- if source changes, clear the previous channel selection and reload the channel list
- if source is empty, do not call this API

---

## 3.3 Batch query marketed goods config

### Endpoint

`POST /api/v1/market/query_group_buy_market_config_batch`

### Purpose

Batch query marketed-goods results for a provided goods ID list.

This API is useful when the frontend already has a goods ID list and wants to enrich those goods with market-trial results.

### Request body

```json
{
  "userId": "xfg01",
  "source": "s01",
  "channel": "c01",
  "goodsIdList": ["9890001", "9890002"],
  "includeTeamList": false,
  "ownerCount": 1,
  "randomCount": 2
}
```

### Request fields

| Name | Type | Required | Notes |
|---|---|---:|---|
| userId | string | Yes | required |
| source | string | No | trimmed before validation |
| channel | string | No | trimmed before validation |
| goodsIdList | string[] | Yes | cannot be empty; max size 50 |
| includeTeamList | boolean | No | default false-like behavior unless explicitly true |
| ownerCount | number | No | used when `includeTeamList=true`; default 1 |
| randomCount | number | No | used when `includeTeamList=true`; default 2 |

### Request-rule matrix

| source | channel | Result |
|---|---|---|
| empty | empty | legal |
| present | empty | legal |
| present | present | legal |
| empty | present | illegal |

### Success response shape

```json
{
  "code": "0000",
  "info": "success",
  "data": {
    "goodsMarketList": [
      {
        "activityId": 100123,
        "goods": {
          "goodsId": "9890001",
          "originalPrice": 100.00,
          "deductionPrice": 20.00,
          "payPrice": 80.00
        },
        "teamList": [],
        "teamStatistic": {
          "allTeamCount": 10,
          "allTeamCompleteCount": 3,
          "allTeamUserCount": 26
        }
      }
    ],
    "invalidGoodsIdList": ["9899999"]
  }
}
```

### Observable behavior

- filtering is binding-driven through `sc_sku_activity`
- only bound + valid market-trial goods are returned in `goodsMarketList`
- unbound goods do not appear in `goodsMarketList`
- goods that fail market trial do not appear in `goodsMarketList`
- invalid goods are isolated in `invalidGoodsIdList`
- invalid goods do not fail the entire batch response

### Illegal request behavior

Channel-only requests are rejected.

Example illegal request:

```json
{
  "userId": "xfg01",
  "source": "",
  "channel": "c01",
  "goodsIdList": ["9890001"]
}
```

Example error response:

```json
{
  "code": "0001",
  "info": "illegal parameter",
  "data": null
}
```

### Frontend notes

Use this API when:
- the UI already has a candidate goods ID list from another source, and
- wants backend market enrichment for only those IDs

Do not use this API as the first choice for a homepage-style paged goods list. For that case, prefer `queryMarketGoodsPage(...)`.

---

## 3.4 Query paged marketed goods

### Endpoint

`POST /api/v1/market/query_market_goods_page`

### Purpose

Return a paged marketed-goods card list for homepage-style goods display.

### Request body

```json
{
  "userId": "xfg01",
  "source": "s01",
  "channel": "c01",
  "page": 1,
  "pageSize": 10,
  "onlyEffective": true,
  "includeInventory": true,
  "includeTeamStatistic": true,
  "includeTeamList": false,
  "ownerCount": 1,
  "randomCount": 2
}
```

### Request fields

| Name | Type | Required | Notes |
|---|---|---:|---|
| userId | string | Yes | required |
| source | string | No | trimmed before validation |
| channel | string | No | trimmed before validation |
| page | number | No | default 1 |
| pageSize | number | No | default 10 |
| keyword | string | No | currently present in DTO; not part of Step 4 source/channel semantics |
| onlyEffective | boolean | No | default true |
| includeInventory | boolean | No | default true |
| includeTeamStatistic | boolean | No | default true |
| includeTeamList | boolean | No | default false |
| ownerCount | number | No | used when `includeTeamList=true`; default 1 |
| randomCount | number | No | used when `includeTeamList=true`; default 2 |

### Request-rule matrix

| source | channel | Result |
|---|---|---|
| empty | empty | legal |
| present | empty | legal |
| present | present | legal |
| empty | present | illegal |

### Success response shape

```json
{
  "code": "0000",
  "info": "success",
  "data": {
    "pageNum": 1,
    "pageSize": 10,
    "size": 1,
    "total": 1,
    "pages": 1,
    "list": [
      {
        "activityId": 100123,
        "goodsId": "9890001",
        "goodsName": "Demo Goods",
        "originalPrice": 100.00,
        "deductionPrice": 20.00,
        "payPrice": 80.00,
        "visible": true,
        "enable": true,
        "effective": true,
        "inventory": {
          "totalStock": 100,
          "reservedStock": 10,
          "soldStock": 20,
          "availableStock": 70
        },
        "teamStatistic": {
          "allTeamCount": 10,
          "allTeamCompleteCount": 3,
          "allTeamUserCount": 26
        },
        "teamList": []
      }
    ]
  }
}
```

### Observable behavior

- filtering is binding-driven through `sc_sku_activity`
- only goods that resolve to a valid market-trial result are included
- if `onlyEffective=true`, non-effective goods are excluded
- unbound goods do not appear
- market-trial-invalid goods do not appear
- optional inventory/team-statistic/team-list behavior is preserved

### Illegal request behavior

Channel-only requests are rejected.

Example illegal request:

```json
{
  "userId": "xfg01",
  "source": "",
  "channel": "c01",
  "page": 1,
  "pageSize": 10
}
```

Example error response:

```json
{
  "code": "0001",
  "info": "illegal parameter",
  "data": null
}
```

### Frontend notes

This is the recommended homepage goods API when the UI needs:
- a marketed goods list
- inventory data
- team statistics
- optional team list details

---

## 4. Error response semantics

The controller returns the common `Response<T>` wrapper.

Typical semantics for this feature:
- success: `code = "0000"`
- illegal parameter: `code = "0001"`
- unexpected server failure: non-success error code with `data = null`

Frontend should rely on:
- `code` for success/failure handling
- `info` for user-facing or debug-facing error text when needed
- `data` only when `code` indicates success

For this feature specifically, treat these as illegal parameter cases:
- calling `queryChannelListBySource(source)` with blank source
- calling marketed-goods APIs with channel present while source is empty
- calling batch API with empty goodsIdList
- calling batch API with goodsIdList size greater than 50

---

## 5. Frontend integration guidance

## 5.1 Recommended UX rules

- load source options on page init
- disable or clear channel selection when source is empty
- reload channel options after source changes
- reset selected channel when source changes
- refresh marketed goods after source/channel changes
- never send channel-only requests

## 5.2 Suggested integration flow

### Step 1: Load source list

```ts
const sourceResp = await request.get('/api/v1/market/query_source_list')
const sourceList = sourceResp.data.data ?? []
```

### Step 2: Load channel list after source selection

```ts
const channelResp = await request.get('/api/v1/market/query_channel_list', {
  params: { source: selectedSource }
})
const channelList = channelResp.data.data ?? []
```

### Step 3: Load paged marketed goods

```ts
const goodsResp = await request.post('/api/v1/market/query_market_goods_page', {
  userId,
  source: selectedSource || '',
  channel: selectedChannel || '',
  page: 1,
  pageSize: 10,
  onlyEffective: true,
  includeInventory: true,
  includeTeamStatistic: true,
  includeTeamList: false
})
const pageInfo = goodsResp.data.data
```

## 5.3 Frontend validation rule

Before sending a marketed-goods query:
- if `source` is empty, force `channel` to empty
- do not allow a standalone `channel`

---

## 6. Scope notes

Included in this backend feature:
- source list API
- channel list API
- batch marketed-goods source/channel semantics
- paged marketed-goods source/channel semantics

Not included in this backend feature:
- frontend UI implementation
- merchant CRUD changes
- source/channel master-data redesign
- channel-only query semantics

---

## 7. Summary

Frontend should treat this feature as a source-first filtering model:
- load source list
- then load channel list by source
- then query marketed goods

The backend guarantees that marketed-goods results are:
- binding-driven by `sc_sku_activity`
- not based on SKU-side source/channel as the source of truth
- limited to goods that can resolve through the existing market-trial flow
