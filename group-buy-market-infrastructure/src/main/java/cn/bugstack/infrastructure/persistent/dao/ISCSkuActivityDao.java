package cn.bugstack.infrastructure.persistent.dao;

import cn.bugstack.infrastructure.persistent.po.SCSkuActivity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author needyou
 * @description 渠道商品活动配置关联表Dao
 * @create 2025-01-01 09:30
 */
@Mapper
public interface ISCSkuActivityDao {

    /**
     * goodsId/source/channel 必填，仅按精确上下文查询。
     */
    SCSkuActivity querySCSkuActivityBySCGoodsId(SCSkuActivity scSkuActivity);

    List<String> querySourceList();

    List<String> queryChannelListBySource(@Param("source") String source);

    List<String> queryBoundGoodsIdList(@Param("source") String source, @Param("channel") String channel);

    List<String> queryMarketCandidateGoodsIdPage(@Param("source") String source, @Param("channel") String channel);

    List<String> queryMarketCandidateGoodsIdList(@Param("source") String source, @Param("channel") String channel);

    Integer countMarketCandidateGoodsId(@Param("source") String source, @Param("channel") String channel);

    List<SCSkuActivity> queryMarketCandidateContextList(@Param("source") String source,
                                                        @Param("channel") String channel,
                                                        @Param("goodsIdList") List<String> goodsIdList);

    /**
     * 根据商品ID删除渠道商品活动关联记录
     */
    int deleteByGoodsId(String goodsId);

    int deleteBySCGoodsId(@Param("source") String source, @Param("channel") String channel, @Param("goodsId") String goodsId);

    /**
     * 绑定（upsert）：source+channel+goodsId 唯一
     */
    int upsert(@Param("source") String source,
               @Param("channel") String channel,
               @Param("goodsId") String goodsId,
               @Param("activityId") Long activityId);

}
