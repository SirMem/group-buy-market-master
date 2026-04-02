package cn.bugstack.test.trigger;

import cn.bugstack.api.dto.GoodsMarketBatchRequestDTO;
import cn.bugstack.api.dto.GoodsMarketBatchResponseDTO;
import cn.bugstack.api.dto.GoodsMarketRequestDTO;
import cn.bugstack.api.dto.GoodsMarketResponseDTO;
import cn.bugstack.api.dto.MarketGoodsCardDTO;
import cn.bugstack.api.dto.MarketGoodsPageRequestDTO;
import cn.bugstack.api.response.Response;
import cn.bugstack.domain.activity.adapter.repository.IActivityRepository;
import cn.bugstack.domain.activity.model.entity.MarketProductEntity;
import cn.bugstack.domain.activity.model.entity.SCSkuActivityEntity;
import cn.bugstack.domain.activity.model.entity.TrialBalanceEntity;
import cn.bugstack.domain.activity.service.IIndexGroupBuyMarketService;
import cn.bugstack.trigger.http.MarketIndexController;
import cn.bugstack.types.enums.ResponseCode;
import com.alibaba.fastjson.JSON;
import com.github.pagehelper.PageInfo;
import lombok.extern.slf4j.Slf4j;
import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit4.SpringRunner;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * @author needyou
 * @description 营销首页服务
 * @create 2025-02-02 16:05
 */
@Slf4j
@RunWith(SpringRunner.class)
@SpringBootTest
public class MarketIndexControllerTest {

    @Resource
    private MarketIndexController marketIndexController;
    @Resource
    private IIndexGroupBuyMarketService indexGroupBuyMarketService;
    @Resource
    private IActivityRepository activityRepository;

    @Test
    public void test_queryGroupBuyMarketConfigBatch_sourceAndChannelPresent() {
        GoodsMarketBatchRequestDTO requestDTO = buildBatchRequest("s01", "c01", Arrays.asList("9890001", "9890002"));

        Response<GoodsMarketBatchResponseDTO> response = marketIndexController.queryGroupBuyMarketConfigBatch(requestDTO);

        log.info("请求参数:{}", JSON.toJSONString(requestDTO));
        log.info("应答结果:{}", JSON.toJSONString(response));
        Assert.assertEquals(ResponseCode.SUCCESS.getCode(), response.getCode());
    }

    @Test
    public void test_queryGroupBuyMarketConfigBatch_sourceOnly() {
        GoodsMarketBatchRequestDTO requestDTO = buildBatchRequest("s01", "", Arrays.asList("9890001", "9890002"));

        Response<GoodsMarketBatchResponseDTO> response = marketIndexController.queryGroupBuyMarketConfigBatch(requestDTO);

        log.info("请求参数:{}", JSON.toJSONString(requestDTO));
        log.info("应答结果:{}", JSON.toJSONString(response));
        Assert.assertEquals(ResponseCode.SUCCESS.getCode(), response.getCode());
    }

    @Test
    public void test_queryGroupBuyMarketConfigBatch_emptySourceAndChannel() {
        GoodsMarketBatchRequestDTO requestDTO = buildBatchRequest("", "", Arrays.asList("9890001", "9890002"));

        Response<GoodsMarketBatchResponseDTO> response = marketIndexController.queryGroupBuyMarketConfigBatch(requestDTO);

        log.info("请求参数:{}", JSON.toJSONString(requestDTO));
        log.info("应答结果:{}", JSON.toJSONString(response));
        Assert.assertEquals(ResponseCode.SUCCESS.getCode(), response.getCode());
    }

    @Test
    public void test_queryGroupBuyMarketConfigBatch_channelOnlyIllegal() {
        GoodsMarketBatchRequestDTO requestDTO = buildBatchRequest("", "c01", Arrays.asList("9890001", "9890002"));

        Response<GoodsMarketBatchResponseDTO> response = marketIndexController.queryGroupBuyMarketConfigBatch(requestDTO);

        log.info("请求参数:{}", JSON.toJSONString(requestDTO));
        log.info("应答结果:{}", JSON.toJSONString(response));
        Assert.assertEquals(ResponseCode.ILLEGAL_PARAMETER.getCode(), response.getCode());
    }

    @Test
    public void test_queryGroupBuyMarketConfigBatch_trimBeforeValidation() {
        GoodsMarketBatchRequestDTO requestDTO = buildBatchRequest("  s01  ", "   ", Arrays.asList("9890001", "9890002"));

        Response<GoodsMarketBatchResponseDTO> response = marketIndexController.queryGroupBuyMarketConfigBatch(requestDTO);

        log.info("请求参数:{}", JSON.toJSONString(requestDTO));
        log.info("应答结果:{}", JSON.toJSONString(response));
        Assert.assertEquals(ResponseCode.SUCCESS.getCode(), response.getCode());
    }

    @Test
    public void test_queryGroupBuyMarketConfigBatch_trimmedChannelOnlyIllegal() {
        GoodsMarketBatchRequestDTO requestDTO = buildBatchRequest("   ", "  c01  ", Arrays.asList("9890001", "9890002"));

        Response<GoodsMarketBatchResponseDTO> response = marketIndexController.queryGroupBuyMarketConfigBatch(requestDTO);

        log.info("请求参数:{}", JSON.toJSONString(requestDTO));
        log.info("应答结果:{}", JSON.toJSONString(response));
        Assert.assertEquals(ResponseCode.ILLEGAL_PARAMETER.getCode(), response.getCode());
    }

    @Test
    public void test_queryGroupBuyMarketConfigBatch_goodsIdListSizeGuard() {
        List<String> goodsIdList = new ArrayList<>();
        for (int i = 0; i < 51; i++) {
            goodsIdList.add("goods-" + i);
        }

        GoodsMarketBatchRequestDTO requestDTO = buildBatchRequest("s01", "c01", goodsIdList);

        Response<GoodsMarketBatchResponseDTO> response = marketIndexController.queryGroupBuyMarketConfigBatch(requestDTO);

        log.info("请求参数:{}", JSON.toJSONString(requestDTO));
        log.info("应答结果:{}", JSON.toJSONString(response));
        Assert.assertEquals(ResponseCode.ILLEGAL_PARAMETER.getCode(), response.getCode());
        Assert.assertEquals("goodsIdList size must <= 50", response.getInfo());
    }

    @Test
    public void test_queryGroupBuyMarketConfigBatch_invalidGoodsRemainIsolated() {
        GoodsMarketBatchRequestDTO requestDTO = buildBatchRequest("s01", "c01", Arrays.asList("9890001", "invalid-goods-id"));

        Response<GoodsMarketBatchResponseDTO> response = marketIndexController.queryGroupBuyMarketConfigBatch(requestDTO);

        log.info("请求参数:{}", JSON.toJSONString(requestDTO));
        log.info("应答结果:{}", JSON.toJSONString(response));
        Assert.assertEquals(ResponseCode.SUCCESS.getCode(), response.getCode());
        Assert.assertNotNull(response.getData());
        Assert.assertNotNull(response.getData().getInvalidGoodsIdList());
        Assert.assertTrue(response.getData().getInvalidGoodsIdList().contains("invalid-goods-id"));
    }

    @Test
    public void test_queryGroupBuyMarketConfigBatch_onlyReturnsBoundGoodsForSourceAndChannel() {
        GoodsMarketBatchRequestDTO requestDTO = buildBatchRequest("s01", "c01", Arrays.asList("9890001", "9890002"));

        Response<GoodsMarketBatchResponseDTO> response = marketIndexController.queryGroupBuyMarketConfigBatch(requestDTO);

        log.info("请求参数:{}", JSON.toJSONString(requestDTO));
        log.info("应答结果:{}", JSON.toJSONString(response));
        Assert.assertEquals(ResponseCode.SUCCESS.getCode(), response.getCode());
        Assert.assertNotNull(response.getData());
        Assert.assertNotNull(response.getData().getGoodsMarketList());
        Assert.assertFalse(response.getData().getGoodsMarketList().isEmpty());
        Assert.assertTrue(response.getData().getGoodsMarketList().stream()
                .allMatch(item -> item != null && item.getGoods() != null && "9890001".equals(item.getGoods().getGoodsId())));
        Assert.assertTrue(response.getData().getGoodsMarketList().stream()
                .noneMatch(item -> item != null && item.getGoods() != null && "9890002".equals(item.getGoods().getGoodsId())));
    }

    @Test
    public void test_queryGroupBuyMarketConfigBatch_sourceOnlyUsesBindingSourceOfTruth() {
        GoodsMarketBatchRequestDTO requestDTO = buildBatchRequest("s01", "", Arrays.asList("9890001", "9890002"));

        Response<GoodsMarketBatchResponseDTO> response = marketIndexController.queryGroupBuyMarketConfigBatch(requestDTO);

        log.info("请求参数:{}", JSON.toJSONString(requestDTO));
        log.info("应答结果:{}", JSON.toJSONString(response));
        Assert.assertEquals(ResponseCode.SUCCESS.getCode(), response.getCode());
        Assert.assertNotNull(response.getData());
        Assert.assertNotNull(response.getData().getGoodsMarketList());
        Assert.assertTrue(response.getData().getGoodsMarketList().stream()
                .allMatch(item -> item != null && item.getGoods() != null && "9890001".equals(item.getGoods().getGoodsId())));
    }

    @Test
    public void test_queryGroupBuyMarketConfigBatch_emptyFiltersOnlyReturnEligibleBoundGoods() {
        GoodsMarketBatchRequestDTO requestDTO = buildBatchRequest("", "", Arrays.asList("9890001", "9890002", "invalid-goods-id"));

        Response<GoodsMarketBatchResponseDTO> response = marketIndexController.queryGroupBuyMarketConfigBatch(requestDTO);

        log.info("请求参数:{}", JSON.toJSONString(requestDTO));
        log.info("应答结果:{}", JSON.toJSONString(response));
        Assert.assertEquals(ResponseCode.SUCCESS.getCode(), response.getCode());
        Assert.assertNotNull(response.getData());
        Assert.assertNotNull(response.getData().getGoodsMarketList());
        Assert.assertFalse(response.getData().getGoodsMarketList().isEmpty());
        Assert.assertTrue(response.getData().getGoodsMarketList().stream()
                .allMatch(item -> item != null && item.getGoods() != null && "9890001".equals(item.getGoods().getGoodsId())));
        Assert.assertTrue(response.getData().getInvalidGoodsIdList() == null || !response.getData().getInvalidGoodsIdList().contains("invalid-goods-id"));
    }

    @Test
    public void test_queryGroupBuyMarketConfigBatch_unboundGoodsDoNotAppearOrBreakBatch() {
        GoodsMarketBatchRequestDTO requestDTO = buildBatchRequest("s01", "c01", Arrays.asList("9890002", "invalid-goods-id"));

        Response<GoodsMarketBatchResponseDTO> response = marketIndexController.queryGroupBuyMarketConfigBatch(requestDTO);

        log.info("请求参数:{}", JSON.toJSONString(requestDTO));
        log.info("应答结果:{}", JSON.toJSONString(response));
        Assert.assertEquals(ResponseCode.SUCCESS.getCode(), response.getCode());
        Assert.assertNotNull(response.getData());
        Assert.assertNotNull(response.getData().getGoodsMarketList());
        Assert.assertTrue(response.getData().getGoodsMarketList().isEmpty());
        Assert.assertNotNull(response.getData().getInvalidGoodsIdList());
        Assert.assertTrue(response.getData().getInvalidGoodsIdList().isEmpty());
    }

    @Test
    public void test_queryMarketGoodsPage_sourceAndChannelPresent() {
        MarketGoodsPageRequestDTO requestDTO = buildPageRequest("s01", "c01");

        Response<PageInfo<MarketGoodsCardDTO>> response = marketIndexController.queryMarketGoodsPage(requestDTO);

        log.info("请求参数:{}", JSON.toJSONString(requestDTO));
        log.info("应答结果:{}", JSON.toJSONString(response));
        Assert.assertEquals(ResponseCode.SUCCESS.getCode(), response.getCode());
        Assert.assertNotNull(response.getData());
        Assert.assertNotNull(response.getData().getList());
        Assert.assertFalse(response.getData().getList().isEmpty());
        Assert.assertTrue(response.getData().getList().stream()
                .allMatch(item -> item != null && "9890001".equals(item.getGoodsId())));
        Assert.assertTrue(response.getData().getList().stream()
                .noneMatch(item -> item != null && "9890002".equals(item.getGoodsId())));
    }

    @Test
    public void test_queryMarketGoodsPage_sourceOnly() {
        MarketGoodsPageRequestDTO requestDTO = buildPageRequest("s01", "");

        Response<PageInfo<MarketGoodsCardDTO>> response = marketIndexController.queryMarketGoodsPage(requestDTO);

        log.info("请求参数:{}", JSON.toJSONString(requestDTO));
        log.info("应答结果:{}", JSON.toJSONString(response));
        Assert.assertEquals(ResponseCode.SUCCESS.getCode(), response.getCode());
        Assert.assertNotNull(response.getData());
        Assert.assertNotNull(response.getData().getList());
        Assert.assertFalse(response.getData().getList().isEmpty());
        assertPageMatchesEffectiveCandidates("s01", "", requestDTO, response.getData());
    }

    @Test
    public void test_queryMarketGoodsPage_emptySourceAndChannel() {
        MarketGoodsPageRequestDTO requestDTO = buildPageRequest("", "");

        Response<PageInfo<MarketGoodsCardDTO>> response = marketIndexController.queryMarketGoodsPage(requestDTO);

        log.info("请求参数:{}", JSON.toJSONString(requestDTO));
        log.info("应答结果:{}", JSON.toJSONString(response));
        Assert.assertEquals(ResponseCode.SUCCESS.getCode(), response.getCode());
        Assert.assertNotNull(response.getData());
        Assert.assertNotNull(response.getData().getList());
        Assert.assertFalse(response.getData().getList().isEmpty());
        assertPageMatchesEffectiveCandidates("", "", requestDTO, response.getData());
    }

    @Test
    public void test_queryMarketGoodsPage_channelOnlyIllegal() {
        MarketGoodsPageRequestDTO requestDTO = buildPageRequest("", "c01");

        Response<PageInfo<MarketGoodsCardDTO>> response = marketIndexController.queryMarketGoodsPage(requestDTO);

        log.info("请求参数:{}", JSON.toJSONString(requestDTO));
        log.info("应答结果:{}", JSON.toJSONString(response));
        Assert.assertEquals(ResponseCode.ILLEGAL_PARAMETER.getCode(), response.getCode());
    }

    @Test
    public void test_queryMarketGoodsPage_trimBeforeValidation() {
        MarketGoodsPageRequestDTO requestDTO = buildPageRequest("  s01  ", "   ");

        Response<PageInfo<MarketGoodsCardDTO>> response = marketIndexController.queryMarketGoodsPage(requestDTO);

        log.info("请求参数:{}", JSON.toJSONString(requestDTO));
        log.info("应答结果:{}", JSON.toJSONString(response));
        Assert.assertEquals(ResponseCode.SUCCESS.getCode(), response.getCode());
    }

    @Test
    public void test_queryMarketGoodsPage_trimmedChannelOnlyIllegal() {
        MarketGoodsPageRequestDTO requestDTO = buildPageRequest("   ", "  c01  ");

        Response<PageInfo<MarketGoodsCardDTO>> response = marketIndexController.queryMarketGoodsPage(requestDTO);

        log.info("请求参数:{}", JSON.toJSONString(requestDTO));
        log.info("应答结果:{}", JSON.toJSONString(response));
        Assert.assertEquals(ResponseCode.ILLEGAL_PARAMETER.getCode(), response.getCode());
    }

    @Test
    public void test_queryMarketGoodsPage_negativeOwnerCountIllegal() {
        MarketGoodsPageRequestDTO requestDTO = buildPageRequest("s01", "c01");
        requestDTO.setOwnerCount(-1);

        Response<PageInfo<MarketGoodsCardDTO>> response = marketIndexController.queryMarketGoodsPage(requestDTO);

        log.info("请求参数:{}", JSON.toJSONString(requestDTO));
        log.info("应答结果:{}", JSON.toJSONString(response));
        Assert.assertEquals(ResponseCode.ILLEGAL_PARAMETER.getCode(), response.getCode());
    }

    @Test
    public void test_queryMarketGoodsPage_negativeRandomCountIllegal() {
        MarketGoodsPageRequestDTO requestDTO = buildPageRequest("s01", "c01");
        requestDTO.setRandomCount(-1);

        Response<PageInfo<MarketGoodsCardDTO>> response = marketIndexController.queryMarketGoodsPage(requestDTO);

        log.info("请求参数:{}", JSON.toJSONString(requestDTO));
        log.info("应答结果:{}", JSON.toJSONString(response));
        Assert.assertEquals(ResponseCode.ILLEGAL_PARAMETER.getCode(), response.getCode());
    }

    @Test
    public void test_queryMarketGoodsPage_preservesOptionalFields() {
        MarketGoodsPageRequestDTO requestDTO = buildPageRequest("s01", "c01");
        requestDTO.setIncludeInventory(true);
        requestDTO.setIncludeTeamStatistic(true);
        requestDTO.setIncludeTeamList(true);

        Response<PageInfo<MarketGoodsCardDTO>> response = marketIndexController.queryMarketGoodsPage(requestDTO);

        log.info("请求参数:{}", JSON.toJSONString(requestDTO));
        log.info("应答结果:{}", JSON.toJSONString(response));
        Assert.assertEquals(ResponseCode.SUCCESS.getCode(), response.getCode());
        Assert.assertNotNull(response.getData());
        Assert.assertNotNull(response.getData().getList());
        Assert.assertFalse(response.getData().getList().isEmpty());
        MarketGoodsCardDTO first = response.getData().getList().get(0);
        Assert.assertNotNull(first.getInventory());
        Assert.assertNotNull(first.getTeamStatistic());
        Assert.assertNotNull(first.getTeamList());
    }

    @Test
    public void test_queryGroupBuyMarketConfig_returnsEmptyDataWhenTrialMisses() {
        GoodsMarketRequestDTO requestDTO = new GoodsMarketRequestDTO();
        requestDTO.setSource("s01");
        requestDTO.setChannel("c01");
        requestDTO.setUserId("xfg01");
        requestDTO.setGoodsId("invalid-goods-id");

        Response<GoodsMarketResponseDTO> response = marketIndexController.queryGroupBuyMarketConfig(requestDTO);

        log.info("请求参数:{}", JSON.toJSONString(requestDTO));
        log.info("应答结果:{}", JSON.toJSONString(response));
        Assert.assertEquals(ResponseCode.SUCCESS.getCode(), response.getCode());
        Assert.assertNotNull(response.getData());
        Assert.assertNull(response.getData().getActivityId());
        Assert.assertNull(response.getData().getGoods());
    }

    @Test
    public void test_queryGroupBuyMarketConfig() {
        GoodsMarketRequestDTO requestDTO = new GoodsMarketRequestDTO();
        requestDTO.setSource("s01");
        requestDTO.setChannel("c01");
        requestDTO.setUserId("xfg01");
        requestDTO.setGoodsId("9890001");

        Response<GoodsMarketResponseDTO> response = marketIndexController.queryGroupBuyMarketConfig(requestDTO);

        log.info("请求参数:{}", JSON.toJSONString(requestDTO));
        log.info("应答结果:{}", JSON.toJSONString(response));
    }

    @Test
    public void test_queryMarketGoodsPage_exactMatchRemainsPreferred() {
        MarketGoodsPageRequestDTO exactRequest = buildPageRequest("s01", "c01");
        MarketGoodsPageRequestDTO sourceOnlyRequest = buildPageRequest("s01", "");
        MarketGoodsPageRequestDTO allScopeRequest = buildPageRequest("", "");

        Response<PageInfo<MarketGoodsCardDTO>> exactResponse = marketIndexController.queryMarketGoodsPage(exactRequest);
        Response<PageInfo<MarketGoodsCardDTO>> sourceOnlyResponse = marketIndexController.queryMarketGoodsPage(sourceOnlyRequest);
        Response<PageInfo<MarketGoodsCardDTO>> allScopeResponse = marketIndexController.queryMarketGoodsPage(allScopeRequest);

        log.info("精确查询应答结果:{}", JSON.toJSONString(exactResponse));
        log.info("source 查询应答结果:{}", JSON.toJSONString(sourceOnlyResponse));
        log.info("全量查询应答结果:{}", JSON.toJSONString(allScopeResponse));

        Assert.assertEquals(ResponseCode.SUCCESS.getCode(), exactResponse.getCode());
        Assert.assertEquals(ResponseCode.SUCCESS.getCode(), sourceOnlyResponse.getCode());
        Assert.assertEquals(ResponseCode.SUCCESS.getCode(), allScopeResponse.getCode());
        Assert.assertNotNull(exactResponse.getData());
        Assert.assertNotNull(sourceOnlyResponse.getData());
        Assert.assertNotNull(allScopeResponse.getData());
        Assert.assertNotNull(exactResponse.getData().getList());
        Assert.assertNotNull(sourceOnlyResponse.getData().getList());
        Assert.assertNotNull(allScopeResponse.getData().getList());
        Assert.assertFalse(exactResponse.getData().getList().isEmpty());
        Assert.assertFalse(sourceOnlyResponse.getData().getList().isEmpty());
        Assert.assertFalse(allScopeResponse.getData().getList().isEmpty());
        assertPageMatchesEffectiveCandidates("s01", "c01", exactRequest, exactResponse.getData());
        assertPageMatchesEffectiveCandidates("s01", "", sourceOnlyRequest, sourceOnlyResponse.getData());
        assertPageMatchesEffectiveCandidates("", "", allScopeRequest, allScopeResponse.getData());
    }

    @Test
    public void test_queryMarketGoodsPage_wideScopeUsesExpandedExactCandidates() throws Exception {
        List<String> candidateGoodsIdList = activityRepository.queryMarketCandidateGoodsIdList("", "");
        Assert.assertNotNull(candidateGoodsIdList);
        Assert.assertFalse(candidateGoodsIdList.isEmpty());

        String goodsId = candidateGoodsIdList.get(0);
        List<SCSkuActivityEntity> candidateContextList = activityRepository.queryMarketCandidateContextList("", "", Collections.singletonList(goodsId));
        Assert.assertNotNull(candidateContextList);
        Assert.assertFalse(candidateContextList.isEmpty());

        TrialBalanceEntity expectedTrial = null;
        for (SCSkuActivityEntity candidate : candidateContextList) {
            try {
                TrialBalanceEntity current = indexGroupBuyMarketService.indexMarketTrial(MarketProductEntity.builder()
                        .userId("xfg01")
                        .source(candidate.getSource())
                        .channel(candidate.getChannel())
                        .goodsId(candidate.getGoodsId())
                        .build());
                if (current != null
                        && current.getGroupBuyActivityDiscountVO() != null
                        && Boolean.TRUE.equals(current.getIsVisible())
                        && Boolean.TRUE.equals(current.getIsEnable())) {
                    expectedTrial = current;
                    break;
                }
            } catch (Exception ignore) {
            }
        }

        Assert.assertNotNull(expectedTrial);

        MarketGoodsPageRequestDTO requestDTO = buildPageRequest("", "");
        requestDTO.setPageSize(Math.max(requestDTO.getPageSize(), 10));
        Response<PageInfo<MarketGoodsCardDTO>> response = marketIndexController.queryMarketGoodsPage(requestDTO);

        log.info("请求参数:{}", JSON.toJSONString(requestDTO));
        log.info("应答结果:{}", JSON.toJSONString(response));

        Assert.assertEquals(ResponseCode.SUCCESS.getCode(), response.getCode());
        Assert.assertNotNull(response.getData());
        Assert.assertNotNull(response.getData().getList());
        Assert.assertFalse(response.getData().getList().isEmpty());

        MarketGoodsCardDTO matchedCard = response.getData().getList().stream()
                .filter(item -> item != null && goodsId.equals(item.getGoodsId()))
                .findFirst()
                .orElse(null);
        Assert.assertNotNull(matchedCard);
        Assert.assertEquals(expectedTrial.getGroupBuyActivityDiscountVO().getActivityId(), matchedCard.getActivityId());
        Assert.assertEquals(expectedTrial.getPayPrice(), matchedCard.getPayPrice());
    }

    @Test
    public void test_queryMarketGoodsPage_totalAndPagesUseFinalEffectiveGoods() {
        MarketGoodsPageRequestDTO requestDTO = buildPageRequest("", "");
        requestDTO.setPageSize(10);

        Response<PageInfo<MarketGoodsCardDTO>> response = marketIndexController.queryMarketGoodsPage(requestDTO);

        log.info("请求参数:{}", JSON.toJSONString(requestDTO));
        log.info("应答结果:{}", JSON.toJSONString(response));
        Assert.assertEquals(ResponseCode.SUCCESS.getCode(), response.getCode());
        Assert.assertNotNull(response.getData());
        assertPageMatchesEffectiveCandidates("", "", requestDTO, response.getData());
    }

    @Test
    public void test_queryMarketGoodsPage_pageDoesNotShrinkBeforeLastPage() {
        MarketGoodsPageRequestDTO firstPageRequest = buildPageRequest("", "");
        firstPageRequest.setPage(1);
        firstPageRequest.setPageSize(10);

        ExpectedPage expectedFirstPage = buildExpectedPage("", "", firstPageRequest);
        Assert.assertTrue(expectedFirstPage.getTotal() >= 10);

        Response<PageInfo<MarketGoodsCardDTO>> firstPageResponse = marketIndexController.queryMarketGoodsPage(firstPageRequest);
        Assert.assertEquals(ResponseCode.SUCCESS.getCode(), firstPageResponse.getCode());
        assertPageMatchesEffectiveCandidates("", "", firstPageRequest, firstPageResponse.getData());
        Assert.assertEquals(10, firstPageResponse.getData().getList().size());

        if (expectedFirstPage.getPages() >= 3) {
            MarketGoodsPageRequestDTO secondPageRequest = buildPageRequest("", "");
            secondPageRequest.setPage(2);
            secondPageRequest.setPageSize(10);

            Response<PageInfo<MarketGoodsCardDTO>> secondPageResponse = marketIndexController.queryMarketGoodsPage(secondPageRequest);
            Assert.assertEquals(ResponseCode.SUCCESS.getCode(), secondPageResponse.getCode());
            assertPageMatchesEffectiveCandidates("", "", secondPageRequest, secondPageResponse.getData());
            Assert.assertEquals(10, secondPageResponse.getData().getList().size());
        }
    }

    @Test
    public void test_queryMarketGoodsPage_lastPageUsesRemainingEffectiveGoodsOnly() {
        MarketGoodsPageRequestDTO probeRequest = buildPageRequest("", "");
        probeRequest.setPageSize(10);
        ExpectedPage expectedProbePage = buildExpectedPage("", "", probeRequest);
        Assert.assertTrue(expectedProbePage.getTotal() > 0);

        MarketGoodsPageRequestDTO lastPageRequest = buildPageRequest("", "");
        lastPageRequest.setPageSize(10);
        lastPageRequest.setPage(Math.max(expectedProbePage.getPages(), 1));

        Response<PageInfo<MarketGoodsCardDTO>> response = marketIndexController.queryMarketGoodsPage(lastPageRequest);

        log.info("最后一页请求参数:{}", JSON.toJSONString(lastPageRequest));
        log.info("最后一页应答结果:{}", JSON.toJSONString(response));
        Assert.assertEquals(ResponseCode.SUCCESS.getCode(), response.getCode());
        assertPageMatchesEffectiveCandidates("", "", lastPageRequest, response.getData());

        int expectedLastPageSize = expectedProbePage.getTotal() - (lastPageRequest.getPage() - 1) * lastPageRequest.getPageSize();
        expectedLastPageSize = Math.max(expectedLastPageSize, 0);
        Assert.assertEquals(expectedLastPageSize, response.getData().getList().size());
        if (lastPageRequest.getPage() > 1) {
            Assert.assertTrue(response.getData().getList().size() <= lastPageRequest.getPageSize());
        }
    }

    @Test
    public void test_querySourceList() {
        Response<List<String>> response = marketIndexController.querySourceList();
        log.info("应答结果:{}", JSON.toJSONString(response));
    }

    @Test
    public void test_queryChannelListBySource() {
        Response<List<String>> response = marketIndexController.queryChannelListBySource("s01");
        log.info("应答结果 source=s01:{}", JSON.toJSONString(response));
    }

    private void assertPageMatchesEffectiveCandidates(String source, String channel, MarketGoodsPageRequestDTO requestDTO, PageInfo<MarketGoodsCardDTO> actualPage) {
        ExpectedPage expectedPage = buildExpectedPage(source, channel, requestDTO);
        Assert.assertNotNull(actualPage);
        Assert.assertEquals(((Number) requestDTO.getPage()).longValue(), (long) actualPage.getPageNum());
        Assert.assertEquals(((Number) requestDTO.getPageSize()).longValue(), (long) actualPage.getPageSize());
        Assert.assertEquals(expectedPage.getTotal(), actualPage.getTotal());
        Assert.assertEquals(expectedPage.getPages(), actualPage.getPages());
        Assert.assertEquals(expectedPage.getList().size(), actualPage.getSize());
        Assert.assertEquals(expectedPage.getList().size(), actualPage.getList().size());

        for (int i = 0; i < expectedPage.getList().size(); i++) {
            ExpectedCard expectedCard = expectedPage.getList().get(i);
            MarketGoodsCardDTO actualCard = actualPage.getList().get(i);
            Assert.assertNotNull(actualCard);
            Assert.assertEquals(expectedCard.getGoodsId(), actualCard.getGoodsId());
            Assert.assertEquals(expectedCard.getTrialBalanceEntity().getGroupBuyActivityDiscountVO().getActivityId(), actualCard.getActivityId());
            Assert.assertEquals(expectedCard.getTrialBalanceEntity().getPayPrice(), actualCard.getPayPrice());
        }
    }

    private ExpectedPage buildExpectedPage(String source, String channel, MarketGoodsPageRequestDTO requestDTO) {
        List<String> candidateGoodsIdList = activityRepository.queryMarketCandidateGoodsIdList(source, channel);
        if (candidateGoodsIdList == null) {
            candidateGoodsIdList = Collections.emptyList();
        }

        List<SCSkuActivityEntity> candidateContextList = activityRepository.queryMarketCandidateContextList(source, channel, candidateGoodsIdList);
        List<ExpectedCard> allEffectiveCardList = buildExpectedEffectiveCardList(candidateGoodsIdList, candidateContextList,
                requestDTO.getOnlyEffective() == null || Boolean.TRUE.equals(requestDTO.getOnlyEffective()));

        int pageNum = requestDTO.getPage();
        int pageSize = requestDTO.getPageSize();
        int total = allEffectiveCardList.size();
        int pages = total == 0 ? 0 : (total + pageSize - 1) / pageSize;
        int fromIndex = Math.min(Math.max(pageNum - 1, 0) * pageSize, total);
        int toIndex = Math.min(fromIndex + pageSize, total);
        List<ExpectedCard> pageList = new ArrayList<>(allEffectiveCardList.subList(fromIndex, toIndex));
        return new ExpectedPage(total, pages, pageList);
    }

    private List<ExpectedCard> buildExpectedEffectiveCardList(List<String> goodsIdList,
                                                              List<SCSkuActivityEntity> candidateContextList,
                                                              boolean onlyEffective) {
        Map<String, List<SCSkuActivityEntity>> groupedMap = new LinkedHashMap<>();
        for (String goodsId : goodsIdList) {
            groupedMap.put(goodsId, new ArrayList<>());
        }
        if (candidateContextList != null) {
            for (SCSkuActivityEntity entity : candidateContextList) {
                if (entity != null && groupedMap.containsKey(entity.getGoodsId())) {
                    groupedMap.get(entity.getGoodsId()).add(entity);
                }
            }
        }

        List<ExpectedCard> expectedCardList = new ArrayList<>();
        for (Map.Entry<String, List<SCSkuActivityEntity>> entry : groupedMap.entrySet()) {
            TrialBalanceEntity trialBalanceEntity = resolveExpectedTrial(entry.getValue(), onlyEffective);
            if (trialBalanceEntity != null) {
                expectedCardList.add(new ExpectedCard(entry.getKey(), trialBalanceEntity));
            }
        }
        return expectedCardList;
    }

    private TrialBalanceEntity resolveExpectedTrial(List<SCSkuActivityEntity> candidateList, boolean onlyEffective) {
        if (candidateList == null) {
            return null;
        }
        for (SCSkuActivityEntity candidate : candidateList) {
            try {
                TrialBalanceEntity trialBalanceEntity = indexGroupBuyMarketService.indexMarketTrial(MarketProductEntity.builder()
                        .userId("xfg01")
                        .source(candidate.getSource())
                        .channel(candidate.getChannel())
                        .goodsId(candidate.getGoodsId())
                        .build());
                if (trialBalanceEntity == null || trialBalanceEntity.getGroupBuyActivityDiscountVO() == null) {
                    continue;
                }
                boolean effective = Boolean.TRUE.equals(trialBalanceEntity.getIsVisible())
                        && Boolean.TRUE.equals(trialBalanceEntity.getIsEnable());
                if (onlyEffective && !effective) {
                    continue;
                }
                return trialBalanceEntity;
            } catch (Exception ignore) {
            }
        }
        return null;
    }

    private MarketGoodsPageRequestDTO buildPageRequest(String source, String channel) {
        MarketGoodsPageRequestDTO requestDTO = new MarketGoodsPageRequestDTO();
        requestDTO.setSource(source);
        requestDTO.setChannel(channel);
        requestDTO.setUserId("xfg01");
        requestDTO.setPage(1);
        requestDTO.setPageSize(5);
        requestDTO.setIncludeInventory(false);
        requestDTO.setIncludeTeamStatistic(false);
        requestDTO.setIncludeTeamList(false);
        return requestDTO;
    }

    private GoodsMarketBatchRequestDTO buildBatchRequest(String source, String channel, List<String> goodsIdList) {
        GoodsMarketBatchRequestDTO requestDTO = new GoodsMarketBatchRequestDTO();
        requestDTO.setSource(source);
        requestDTO.setChannel(channel);
        requestDTO.setUserId("xfg01");
        requestDTO.setGoodsIdList(goodsIdList);
        requestDTO.setIncludeTeamList(false);
        return requestDTO;
    }

    private static class ExpectedPage {
        private final int total;
        private final int pages;
        private final List<ExpectedCard> list;

        private ExpectedPage(int total, int pages, List<ExpectedCard> list) {
            this.total = total;
            this.pages = pages;
            this.list = list;
        }

        private int getTotal() {
            return total;
        }

        private int getPages() {
            return pages;
        }

        private List<ExpectedCard> getList() {
            return list;
        }
    }

    private static class ExpectedCard {
        private final String goodsId;
        private final TrialBalanceEntity trialBalanceEntity;

        private ExpectedCard(String goodsId, TrialBalanceEntity trialBalanceEntity) {
            this.goodsId = goodsId;
            this.trialBalanceEntity = trialBalanceEntity;
        }

        private String getGoodsId() {
            return goodsId;
        }

        private TrialBalanceEntity getTrialBalanceEntity() {
            return trialBalanceEntity;
        }
    }

}
