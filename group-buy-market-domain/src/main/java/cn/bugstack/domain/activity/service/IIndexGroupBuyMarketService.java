package cn.bugstack.domain.activity.service;

import cn.bugstack.domain.activity.model.entity.UserGroupBuyOrderDetailEntity;
import cn.bugstack.domain.activity.model.entity.MarketProductEntity;
import cn.bugstack.domain.activity.model.entity.SCSkuActivityEntity;
import cn.bugstack.domain.activity.model.entity.TrialBalanceEntity;
import cn.bugstack.domain.activity.model.valobj.TeamStatisticVO;
import com.github.pagehelper.PageInfo;

import java.util.List;

/**
 * @author needyou
 * @description 首页营销服务接口
 * @create 2024-12-14 13:39
 */
public interface IIndexGroupBuyMarketService {

    TrialBalanceEntity indexMarketTrial(MarketProductEntity marketProductEntity) throws Exception;

    /**
     * 查询来源列表
     */
    List<String> querySourceList();

    /**
     * 根据来源查询渠道列表
     */
    List<String> queryChannelListBySource(String source);

    /**
     * 根据 source/channel 查询已绑定商品ID列表
     */
    List<String> queryBoundGoodsIdList(String source, String channel);

    PageInfo<String> queryMarketCandidateGoodsIdPage(String source, String channel, int page, int pageSize);

    List<String> queryMarketCandidateGoodsIdList(String source, String channel);

    List<SCSkuActivityEntity> queryMarketCandidateContextList(String source, String channel, List<String> goodsIdList);

    /**
     * 查询进行中的拼团订单
     *
     * @param activityId  活动ID
     * @param userId      用户ID
     * @param ownerCount  个人数量
     * @param randomCount 随机数量
     * @return 用户拼团明细数据
     */
    List<UserGroupBuyOrderDetailEntity> queryInProgressUserGroupBuyOrderDetailList(Long activityId, String userId, Integer ownerCount, Integer randomCount);

    /**
     * 活动拼团队伍总结
     *
     * @param activityId 活动ID
     * @return 队伍统计
     */
    TeamStatisticVO queryTeamStatisticByActivityId(Long activityId);

}
