package cn.iocoder.yudao.module.promotion.enums;

/**
 * PROMOTION operate log constants.
 * Keeping the strings in one place avoids ad-hoc literals scattered through the services.
 *
 * PROMOTION 操作日志常量。
 * 集中管理，减少 Service 里散落的字面量。
 *
 * @author 芋道源码
 */
public interface LogRecordConstants {

    // ======================= PROMOTION_SECKILL_ACTIVITY 秒杀活动 =======================

    String PROMOTION_SECKILL_ACTIVITY_TYPE = "PROMOTION 秒杀活动";
    String PROMOTION_SECKILL_ACTIVITY_CREATE_SUB_TYPE = "创建秒杀活动";
    String PROMOTION_SECKILL_ACTIVITY_CREATE_SUCCESS = "创建了秒杀活动【{{#createReqVO.name}}】";
    String PROMOTION_SECKILL_ACTIVITY_UPDATE_SUB_TYPE = "更新秒杀活动";
    String PROMOTION_SECKILL_ACTIVITY_UPDATE_SUCCESS = "更新了秒杀活动【{{#updateReqVO.id}}】的名称为【{{#updateReqVO.name}}】";
    String PROMOTION_SECKILL_ACTIVITY_CLOSE_SUB_TYPE = "关闭秒杀活动";
    String PROMOTION_SECKILL_ACTIVITY_CLOSE_SUCCESS = "关闭了秒杀活动【{{#id}}】";
    String PROMOTION_SECKILL_ACTIVITY_DELETE_SUB_TYPE = "删除秒杀活动";
    String PROMOTION_SECKILL_ACTIVITY_DELETE_SUCCESS = "删除了秒杀活动【{{#id}}】";

    // ======================= PROMOTION_COMBINATION_ACTIVITY 拼团活动 =======================

    String PROMOTION_COMBINATION_ACTIVITY_TYPE = "PROMOTION 拼团活动";
    String PROMOTION_COMBINATION_ACTIVITY_CREATE_SUB_TYPE = "创建拼团活动";
    String PROMOTION_COMBINATION_ACTIVITY_CREATE_SUCCESS = "创建了拼团活动【{{#createReqVO.name}}】";
    String PROMOTION_COMBINATION_ACTIVITY_UPDATE_SUB_TYPE = "更新拼团活动";
    String PROMOTION_COMBINATION_ACTIVITY_UPDATE_SUCCESS = "更新了拼团活动【{{#updateReqVO.id}}】的名称为【{{#updateReqVO.name}}】";
    String PROMOTION_COMBINATION_ACTIVITY_CLOSE_SUB_TYPE = "关闭拼团活动";
    String PROMOTION_COMBINATION_ACTIVITY_CLOSE_SUCCESS = "关闭了拼团活动【{{#id}}】";
    String PROMOTION_COMBINATION_ACTIVITY_DELETE_SUB_TYPE = "删除拼团活动";
    String PROMOTION_COMBINATION_ACTIVITY_DELETE_SUCCESS = "删除了拼团活动【{{#id}}】";

    // ======================= PROMOTION_BARGAIN_ACTIVITY 砍价活动 =======================

    String PROMOTION_BARGAIN_ACTIVITY_TYPE = "PROMOTION 砍价活动";
    String PROMOTION_BARGAIN_ACTIVITY_CREATE_SUB_TYPE = "创建砍价活动";
    String PROMOTION_BARGAIN_ACTIVITY_CREATE_SUCCESS = "创建了砍价活动【{{#createReqVO.name}}】";
    String PROMOTION_BARGAIN_ACTIVITY_UPDATE_SUB_TYPE = "更新砍价活动";
    String PROMOTION_BARGAIN_ACTIVITY_UPDATE_SUCCESS = "更新了砍价活动【{{#updateReqVO.id}}】的名称为【{{#updateReqVO.name}}】";
    String PROMOTION_BARGAIN_ACTIVITY_CLOSE_SUB_TYPE = "关闭砍价活动";
    String PROMOTION_BARGAIN_ACTIVITY_CLOSE_SUCCESS = "关闭了砍价活动【{{#id}}】";
    String PROMOTION_BARGAIN_ACTIVITY_DELETE_SUB_TYPE = "删除砍价活动";
    String PROMOTION_BARGAIN_ACTIVITY_DELETE_SUCCESS = "删除了砍价活动【{{#id}}】";

    // ======================= PROMOTION_DISCOUNT_ACTIVITY 限时折扣活动 =======================

    String PROMOTION_DISCOUNT_ACTIVITY_TYPE = "PROMOTION 限时折扣活动";
    String PROMOTION_DISCOUNT_ACTIVITY_CREATE_SUB_TYPE = "创建限时折扣活动";
    String PROMOTION_DISCOUNT_ACTIVITY_CREATE_SUCCESS = "创建了限时折扣活动【{{#createReqVO.name}}】";
    String PROMOTION_DISCOUNT_ACTIVITY_UPDATE_SUB_TYPE = "更新限时折扣活动";
    String PROMOTION_DISCOUNT_ACTIVITY_UPDATE_SUCCESS = "更新了限时折扣活动【{{#updateReqVO.id}}】的名称为【{{#updateReqVO.name}}】";
    String PROMOTION_DISCOUNT_ACTIVITY_CLOSE_SUB_TYPE = "关闭限时折扣活动";
    String PROMOTION_DISCOUNT_ACTIVITY_CLOSE_SUCCESS = "关闭了限时折扣活动【{{#id}}】";
    String PROMOTION_DISCOUNT_ACTIVITY_DELETE_SUB_TYPE = "删除限时折扣活动";
    String PROMOTION_DISCOUNT_ACTIVITY_DELETE_SUCCESS = "删除了限时折扣活动【{{#id}}】";

    // ======================= PROMOTION_POINT_ACTIVITY 积分商城活动 =======================

    String PROMOTION_POINT_ACTIVITY_TYPE = "PROMOTION 积分商城活动";
    String PROMOTION_POINT_ACTIVITY_CREATE_SUB_TYPE = "创建积分商城活动";
    String PROMOTION_POINT_ACTIVITY_CREATE_SUCCESS = "创建了积分商城活动【{{#activityId}}】，商品 {{#createReqVO.spuId}}";
    String PROMOTION_POINT_ACTIVITY_UPDATE_SUB_TYPE = "更新积分商城活动";
    String PROMOTION_POINT_ACTIVITY_UPDATE_SUCCESS = "更新了积分商城活动【{{#updateReqVO.id}}】，商品 {{#updateReqVO.spuId}}";
    String PROMOTION_POINT_ACTIVITY_CLOSE_SUB_TYPE = "关闭积分商城活动";
    String PROMOTION_POINT_ACTIVITY_CLOSE_SUCCESS = "关闭了积分商城活动【{{#id}}】";
    String PROMOTION_POINT_ACTIVITY_DELETE_SUB_TYPE = "删除积分商城活动";
    String PROMOTION_POINT_ACTIVITY_DELETE_SUCCESS = "删除了积分商城活动【{{#id}}】";

    // ======================= PROMOTION_REWARD_ACTIVITY 满减送活动 =======================

    String PROMOTION_REWARD_ACTIVITY_TYPE = "PROMOTION 满减送活动";
    String PROMOTION_REWARD_ACTIVITY_CREATE_SUB_TYPE = "创建满减送活动";
    String PROMOTION_REWARD_ACTIVITY_CREATE_SUCCESS = "创建了满减送活动【{{#createReqVO.name}}】";
    String PROMOTION_REWARD_ACTIVITY_UPDATE_SUB_TYPE = "更新满减送活动";
    String PROMOTION_REWARD_ACTIVITY_UPDATE_SUCCESS = "更新了满减送活动【{{#updateReqVO.id}}】的名称为【{{#updateReqVO.name}}】";
    String PROMOTION_REWARD_ACTIVITY_CLOSE_SUB_TYPE = "关闭满减送活动";
    String PROMOTION_REWARD_ACTIVITY_CLOSE_SUCCESS = "关闭了满减送活动【{{#id}}】";
    String PROMOTION_REWARD_ACTIVITY_DELETE_SUB_TYPE = "删除满减送活动";
    String PROMOTION_REWARD_ACTIVITY_DELETE_SUCCESS = "删除了满减送活动【{{#id}}】";

    // ======================= PROMOTION_SECKILL_CONFIG 秒杀时段配置 =======================

    String PROMOTION_SECKILL_CONFIG_TYPE = "PROMOTION 秒杀时段配置";
    String PROMOTION_SECKILL_CONFIG_CREATE_SUB_TYPE = "创建秒杀时段";
    String PROMOTION_SECKILL_CONFIG_CREATE_SUCCESS = "创建了秒杀时段【{{#createReqVO.name}}】，{{#createReqVO.startTime}}-{{#createReqVO.endTime}}";
    String PROMOTION_SECKILL_CONFIG_UPDATE_SUB_TYPE = "更新秒杀时段";
    String PROMOTION_SECKILL_CONFIG_UPDATE_SUCCESS = "更新了秒杀时段【{{#updateReqVO.id}}】的名称为【{{#updateReqVO.name}}】";
    String PROMOTION_SECKILL_CONFIG_STATUS_SUB_TYPE = "更新秒杀时段状态";
    String PROMOTION_SECKILL_CONFIG_STATUS_SUCCESS = "把秒杀时段【{{#id}}】的状态改为 {{#status}}";
    String PROMOTION_SECKILL_CONFIG_DELETE_SUB_TYPE = "删除秒杀时段";
    String PROMOTION_SECKILL_CONFIG_DELETE_SUCCESS = "删除了秒杀时段【{{#id}}】";

}
