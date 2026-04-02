package cn.bugstack.infrastructure.adapter.repository;

import cn.bugstack.domain.activity.adapter.repository.IActivityRepository;
import cn.bugstack.domain.activity.model.entity.GroupBuyActivityEntity;
import cn.bugstack.domain.activity.model.entity.SCSkuActivityEntity;
import cn.bugstack.domain.activity.model.entity.UserGroupBuyOrderDetailEntity;
import cn.bugstack.domain.activity.model.valobj.*;
import cn.bugstack.infrastructure.utils.dcc.DCCService;
import cn.bugstack.infrastructure.persistent.dao.*;
import cn.bugstack.infrastructure.persistent.po.*;
import cn.bugstack.infrastructure.utils.redis.IRedisService;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import org.redisson.api.RBitSet;
import org.springframework.stereotype.Repository;

import javax.annotation.Resource;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @author needyou
 * @description 活动仓储
 * @create 2024-12-21 10:10
 */
@Repository
public class ActivityRepository extends AbstractRepository implements IActivityRepository {

    @Resource
    private IGroupBuyActivityDao groupBuyActivityDao;
    @Resource
    private IGroupBuyDiscountDao groupBuyDiscountDao;
    @Resource
    private ISkuDao skuDao;
    @Resource
    private ISCSkuActivityDao skuActivityDao;
    @Resource
    private IRedisService redisService;
    @Resource
    private DCCService dccService;
    @Resource
    private IGroupBuyOrderDao groupBuyOrderDao;
    @Resource
    private IGroupBuyOrderListDao groupBuyOrderListDao;

    @Override
    public boolean insertGroupBuyActivity(GroupBuyActivityEntity activityEntity) {
        GroupBuyActivity activity = GroupBuyActivity.builder()
                .activityId(activityEntity.getActivityId())
                .activityName(activityEntity.getActivityName())
                .discountId(activityEntity.getDiscountId())
                .groupType(activityEntity.getGroupType())
                .takeLimitCount(activityEntity.getTakeLimitCount())
                .target(activityEntity.getTarget())
                .validTime(activityEntity.getValidTime())
                .status(activityEntity.getStatus())
                .startTime(activityEntity.getStartTime())
                .endTime(activityEntity.getEndTime())
                .tagId(activityEntity.getTagId())
                .tagScope(activityEntity.getTagScope())
                .createTime(activityEntity.getCreateTime())
                .updateTime(activityEntity.getUpdateTime())
                .build();
        return groupBuyActivityDao.insert(activity) > 0;
    }

    @Override
    public boolean updateGroupBuyActivity(GroupBuyActivityEntity activityEntity) {
        int count = groupBuyActivityDao.updateByActivityId(
                activityEntity.getActivityId(),
                activityEntity.getActivityName(),
                activityEntity.getDiscountId(),
                activityEntity.getGroupType(),
                activityEntity.getTakeLimitCount(),
                activityEntity.getTarget(),
                activityEntity.getValidTime(),
                activityEntity.getStatus(),
                activityEntity.getStartTime(),
                activityEntity.getEndTime(),
                activityEntity.getTagId(),
                activityEntity.getTagScope()
        );
        if (count > 0) {
            redisService.remove(GroupBuyActivity.cacheRedisKey(activityEntity.getActivityId()));
            return true;
        }
        return false;
    }

    @Override
    public boolean deleteGroupBuyActivity(Long activityId) {
        int count = groupBuyActivityDao.deleteByActivityId(activityId);
        if (count > 0) {
            redisService.remove(GroupBuyActivity.cacheRedisKey(activityId));
            return true;
        }
        return false;
    }

    @Override
    public GroupBuyActivityEntity queryGroupBuyActivityByActivityId(Long activityId) {
        GroupBuyActivity activity = groupBuyActivityDao.queryGroupBuyActivityByActivityId(activityId);
        return convertToEntity(activity);
    }

    @Override
    public List<GroupBuyActivityEntity> queryGroupBuyActivityList() {
        List<GroupBuyActivity> list = groupBuyActivityDao.queryGroupBuyActivityList();
        if (null == list || list.isEmpty()) return Collections.emptyList();
        return list.stream().map(this::convertToEntity).collect(Collectors.toList());
    }

    @Override
    public boolean bindSkuActivity(String source, String channel, String goodsId, Long activityId) {
        return skuActivityDao.upsert(source, channel, goodsId, activityId) > 0;
    }

    @Override
    public boolean unbindSkuActivity(String source, String channel, String goodsId) {
        return skuActivityDao.deleteBySCGoodsId(source, channel, goodsId) > 0;
    }

    @Override
    public SCSkuActivityEntity querySCSkuActivity(String source, String channel, String goodsId) {
        SCSkuActivity activity = skuActivityDao.querySCSkuActivityBySCGoodsId(SCSkuActivity.builder()
                .source(source)
                .channel(channel)
                .goodsId(goodsId)
                .build());
        if (null == activity) return null;
        return SCSkuActivityEntity.builder()
                .id(activity.getId())
                .source(activity.getSource())
                .channel(activity.getChannel())
                .activityId(activity.getActivityId())
                .goodsId(activity.getGoodsId())
                .createTime(activity.getCreateTime())
                .updateTime(activity.getUpdateTime())
                .build();
    }

    @Override
    public GroupBuyActivityDiscountVO queryGroupBuyActivityDiscountVO(Long activityId) {
        // 优先从缓存获取&写缓存，注意如果实现了后台配置，在更新时要更库，删缓存。
        GroupBuyActivity groupBuyActivityRes = getFromCacheOrDb(GroupBuyActivity.cacheRedisKey(activityId),
                () -> groupBuyActivityDao.queryValidGroupBuyActivityId(activityId));
        if (null == groupBuyActivityRes) return null;

        String discountId = groupBuyActivityRes.getDiscountId();

        // 优先从缓存获取&写缓存
        GroupBuyDiscount groupBuyDiscountRes = getFromCacheOrDb(GroupBuyDiscount.cacheRedisKey(discountId),
                () -> groupBuyDiscountDao.queryGroupBuyActivityDiscountByDiscountId(discountId));
        if (null == groupBuyDiscountRes) return null;

        GroupBuyActivityDiscountVO.GroupBuyDiscount groupBuyDiscount = GroupBuyActivityDiscountVO.GroupBuyDiscount.builder()
                .discountName(groupBuyDiscountRes.getDiscountName())
                .discountDesc(groupBuyDiscountRes.getDiscountDesc())
                .discountType(DiscountTypeEnum.get(groupBuyDiscountRes.getDiscountType()))
                .marketPlan(groupBuyDiscountRes.getMarketPlan())
                .marketExpr(groupBuyDiscountRes.getMarketExpr())
                .tagId(groupBuyDiscountRes.getTagId())
                .build();

        return GroupBuyActivityDiscountVO.builder()
                .activityId(groupBuyActivityRes.getActivityId())
                .activityName(groupBuyActivityRes.getActivityName())
                .groupBuyDiscount(groupBuyDiscount)
                .groupType(groupBuyActivityRes.getGroupType())
                .takeLimitCount(groupBuyActivityRes.getTakeLimitCount())
                .target(groupBuyActivityRes.getTarget())
                .validTime(groupBuyActivityRes.getValidTime())
                .status(groupBuyActivityRes.getStatus())
                .startTime(groupBuyActivityRes.getStartTime())
                .endTime(groupBuyActivityRes.getEndTime())
                .tagId(groupBuyActivityRes.getTagId())
                .tagScope(groupBuyActivityRes.getTagScope())
                .build();
    }

    @Override
    public SkuVO querySkuByGoodsId(String goodsId) {
        Sku sku = skuDao.querySkuByGoodsId(goodsId);
        if (null == sku) return null;
        return SkuVO.builder()
                .goodsId(sku.getGoodsId())
                .goodsName(sku.getGoodsName())
                .originalPrice(sku.getOriginalPrice())
                .build();
    }

    @Override
    public SCSkuActivityVO querySCSkuActivityBySCGoodsId(String source, String channel, String goodsId) {
        SCSkuActivity scSkuActivityReq = new SCSkuActivity();
        scSkuActivityReq.setSource(source);
        scSkuActivityReq.setChannel(channel);
        scSkuActivityReq.setGoodsId(goodsId);

        SCSkuActivity scSkuActivity = skuActivityDao.querySCSkuActivityBySCGoodsId(scSkuActivityReq);
        if (null == scSkuActivity) return null;

        return SCSkuActivityVO.builder()
                .source(scSkuActivity.getSource())
                .chanel(scSkuActivity.getChannel())
                .activityId(scSkuActivity.getActivityId())
                .goodsId(scSkuActivity.getGoodsId())
                .build();
    }

    @Override
    public List<String> querySourceList() {
        return skuActivityDao.querySourceList();
    }

    @Override
    public List<String> queryChannelListBySource(String source) {
        return skuActivityDao.queryChannelListBySource(source);
    }

    @Override
    public List<String> queryBoundGoodsIdList(String source, String channel) {
        return skuActivityDao.queryBoundGoodsIdList(source, channel);
    }

    @Override
    public PageInfo<String> queryMarketCandidateGoodsIdPage(String source, String channel, int page, int pageSize) {
        PageHelper.startPage(page, pageSize);
        List<String> goodsIdList = skuActivityDao.queryMarketCandidateGoodsIdPage(source, channel);
        if (goodsIdList == null) {
            goodsIdList = new ArrayList<>();
        }
        return new PageInfo<>(goodsIdList);
    }

    @Override
    public List<String> queryMarketCandidateGoodsIdList(String source, String channel) {
        List<String> goodsIdList = skuActivityDao.queryMarketCandidateGoodsIdList(source, channel);
        if (goodsIdList == null) {
            return Collections.emptyList();
        }
        return goodsIdList;
    }

    @Override
    public List<SCSkuActivityEntity> queryMarketCandidateContextList(String source, String channel, List<String> goodsIdList) {
        if (goodsIdList == null || goodsIdList.isEmpty()) {
            return Collections.emptyList();
        }

        List<SCSkuActivity> scSkuActivityList = skuActivityDao.queryMarketCandidateContextList(source, channel, goodsIdList);
        if (scSkuActivityList == null || scSkuActivityList.isEmpty()) {
            return Collections.emptyList();
        }

        List<SCSkuActivityEntity> result = new ArrayList<>(scSkuActivityList.size());
        for (SCSkuActivity scSkuActivity : scSkuActivityList) {
            result.add(SCSkuActivityEntity.builder()
                    .id(scSkuActivity.getId())
                    .source(scSkuActivity.getSource())
                    .channel(scSkuActivity.getChannel())
                    .activityId(scSkuActivity.getActivityId())
                    .goodsId(scSkuActivity.getGoodsId())
                    .createTime(scSkuActivity.getCreateTime())
                    .updateTime(scSkuActivity.getUpdateTime())
                    .build());
        }
        return result;
    }

    @Override
    public boolean isTagCrowdRange(String tagId, String userId) {
        RBitSet bitSet = redisService.getBitSet(tagId);
        if (!bitSet.isExists()) return true;

        // 判断用户是否存在人群中
        return bitSet.get(redisService.getIndexFromUserId(userId));
    }

    @Override
    public boolean downgradeSwitch() {
        return dccService.isDowngradeSwitch();
    }

    @Override
    public boolean cutRange(String userId) {
        return dccService.isCutRange(userId);
    }

    @Override
    public List<UserGroupBuyOrderDetailEntity> queryInProgressUserGroupBuyOrderDetailListByOwner(Long activityId, String userId, Integer ownerCount) {
        // 1. 根据用户ID、活动ID，查询用户参与的拼团队伍
        GroupBuyOrderList groupBuyOrderListReq = new GroupBuyOrderList();
        groupBuyOrderListReq.setActivityId(activityId);
        groupBuyOrderListReq.setUserId(userId);
        groupBuyOrderListReq.setCount(ownerCount);
        List<GroupBuyOrderList> groupBuyOrderLists = groupBuyOrderListDao.queryInProgressUserGroupBuyOrderDetailListByUserId(groupBuyOrderListReq);
        if (null == groupBuyOrderLists || groupBuyOrderLists.isEmpty()) return null;

        // 2. 过滤队伍获取 TeamId
        Set<String> teamIds = groupBuyOrderLists.stream()
                .map(GroupBuyOrderList::getTeamId)
                .filter(teamId -> teamId != null && !teamId.isEmpty())
                .collect(Collectors.toSet());

        // 3. 查询队伍明细，组装Map结构
        List<GroupBuyOrder> groupBuyOrders = groupBuyOrderDao.queryGroupBuyProgressByTeamIds(teamIds);
        if (null == groupBuyOrders || groupBuyOrders.isEmpty()) return null;

        Map<String, GroupBuyOrder> groupBuyOrderMap = groupBuyOrders.stream()
                .collect(Collectors.toMap(GroupBuyOrder::getTeamId, order -> order));

        // 4. 转换数据
        List<UserGroupBuyOrderDetailEntity> userGroupBuyOrderDetailEntities = new ArrayList<>();
        for (GroupBuyOrderList groupBuyOrderList : groupBuyOrderLists) {
            String teamId = groupBuyOrderList.getTeamId();
            GroupBuyOrder groupBuyOrder = groupBuyOrderMap.get(teamId);
            if (null == groupBuyOrder) continue;

            UserGroupBuyOrderDetailEntity userGroupBuyOrderDetailEntity = UserGroupBuyOrderDetailEntity.builder()
                    .userId(groupBuyOrderList.getUserId())
                    .teamId(groupBuyOrder.getTeamId())
                    .activityId(groupBuyOrder.getActivityId())
                    .goodsId(groupBuyOrderList.getGoodsId())
                    .targetCount(groupBuyOrder.getTargetCount())
                    .completeCount(groupBuyOrder.getCompleteCount())
                    .lockCount(groupBuyOrder.getLockCount())
                    .validStartTime(groupBuyOrder.getValidStartTime())
                    .validEndTime(groupBuyOrder.getValidEndTime())
                    .outTradeNo(groupBuyOrderList.getOutTradeNo())
                    .build();

            userGroupBuyOrderDetailEntities.add(userGroupBuyOrderDetailEntity);
        }

        return userGroupBuyOrderDetailEntities;
    }

    @Override
    public List<UserGroupBuyOrderDetailEntity> queryInProgressUserGroupBuyOrderDetailListByRandom(Long activityId, String userId, Integer randomCount) {
        GroupBuyOrderList groupBuyOrderListReq = new GroupBuyOrderList();
        groupBuyOrderListReq.setActivityId(activityId);
        groupBuyOrderListReq.setUserId(userId);
        groupBuyOrderListReq.setCount(randomCount * 2);
        List<GroupBuyOrderList> groupBuyOrderLists = groupBuyOrderListDao.queryInProgressUserGroupBuyOrderDetailListByRandom(groupBuyOrderListReq);
        if (null == groupBuyOrderLists || groupBuyOrderLists.isEmpty()) return null;

        if (groupBuyOrderLists.size() > randomCount) {
            Collections.shuffle(groupBuyOrderLists);
            groupBuyOrderLists = groupBuyOrderLists.subList(0, randomCount);
        }

        Set<String> teamIds = groupBuyOrderLists.stream()
                .map(GroupBuyOrderList::getTeamId)
                .filter(teamId -> teamId != null && !teamId.isEmpty())
                .collect(Collectors.toSet());

        List<GroupBuyOrder> groupBuyOrders = groupBuyOrderDao.queryGroupBuyProgressByTeamIds(teamIds);
        if (null == groupBuyOrders || groupBuyOrders.isEmpty()) return null;

        Map<String, GroupBuyOrder> groupBuyOrderMap = groupBuyOrders.stream()
                .collect(Collectors.toMap(GroupBuyOrder::getTeamId, order -> order));

        List<UserGroupBuyOrderDetailEntity> userGroupBuyOrderDetailEntities = new ArrayList<>();
        for (GroupBuyOrderList groupBuyOrderList : groupBuyOrderLists) {
            String teamId = groupBuyOrderList.getTeamId();
            GroupBuyOrder groupBuyOrder = groupBuyOrderMap.get(teamId);
            if (null == groupBuyOrder) continue;

            UserGroupBuyOrderDetailEntity userGroupBuyOrderDetailEntity = UserGroupBuyOrderDetailEntity.builder()
                    .userId(groupBuyOrderList.getUserId())
                    .teamId(groupBuyOrder.getTeamId())
                    .activityId(groupBuyOrder.getActivityId())
                    .goodsId(groupBuyOrderList.getGoodsId())
                    .targetCount(groupBuyOrder.getTargetCount())
                    .completeCount(groupBuyOrder.getCompleteCount())
                    .lockCount(groupBuyOrder.getLockCount())
                    .validStartTime(groupBuyOrder.getValidStartTime())
                    .validEndTime(groupBuyOrder.getValidEndTime())
                    .build();

            userGroupBuyOrderDetailEntities.add(userGroupBuyOrderDetailEntity);
        }

        return userGroupBuyOrderDetailEntities;
    }

    @Override
    public TeamStatisticVO queryTeamStatisticByActivityId(Long activityId) {
        List<GroupBuyOrderList> groupBuyOrderLists = groupBuyOrderListDao.queryInProgressUserGroupBuyOrderDetailListByActivityId(activityId);

        if (null == groupBuyOrderLists || groupBuyOrderLists.isEmpty()) {
            return new TeamStatisticVO(0, 0, 0);
        }

        Set<String> teamIds = groupBuyOrderLists.stream()
                .map(GroupBuyOrderList::getTeamId)
                .filter(teamId -> teamId != null && !teamId.isEmpty())
                .collect(Collectors.toSet());

        Integer allTeamCount = groupBuyOrderDao.queryAllTeamCount(teamIds);
        Integer allTeamCompleteCount = groupBuyOrderDao.queryAllTeamCompleteCount(teamIds);
        Integer allTeamUserCount = groupBuyOrderDao.queryAllUserCount(teamIds);

        return TeamStatisticVO.builder()
                .allTeamCount(allTeamCount)
                .allTeamCompleteCount(allTeamCompleteCount)
                .allTeamUserCount(allTeamUserCount)
                .build();
    }

    private GroupBuyActivityEntity convertToEntity(GroupBuyActivity activity) {
        if (null == activity) return null;
        return GroupBuyActivityEntity.builder()
                .id(activity.getId())
                .activityId(activity.getActivityId())
                .activityName(activity.getActivityName())
                .discountId(activity.getDiscountId())
                .groupType(activity.getGroupType())
                .takeLimitCount(activity.getTakeLimitCount())
                .target(activity.getTarget())
                .validTime(activity.getValidTime())
                .status(activity.getStatus())
                .startTime(activity.getStartTime())
                .endTime(activity.getEndTime())
                .tagId(activity.getTagId())
                .tagScope(activity.getTagScope())
                .createTime(activity.getCreateTime())
                .updateTime(activity.getUpdateTime())
                .build();
    }

}
