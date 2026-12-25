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

    // ======================= PROMOTION_ARTICLE 文章 =======================

    String PROMOTION_ARTICLE_TYPE = "PROMOTION 文章";
    String PROMOTION_ARTICLE_CREATE_SUB_TYPE = "创建文章";
    String PROMOTION_ARTICLE_CREATE_SUCCESS = "创建了文章【{{#createReqVO.title}}】";
    String PROMOTION_ARTICLE_UPDATE_SUB_TYPE = "更新文章";
    String PROMOTION_ARTICLE_UPDATE_SUCCESS = "更新了文章【{{#updateReqVO.id}}】的标题为【{{#updateReqVO.title}}】";
    String PROMOTION_ARTICLE_DELETE_SUB_TYPE = "删除文章";
    String PROMOTION_ARTICLE_DELETE_SUCCESS = "删除了文章【{{#id}}】";

    // ======================= PROMOTION_ARTICLE_CATEGORY 文章分类 =======================

    String PROMOTION_ARTICLE_CATEGORY_TYPE = "PROMOTION 文章分类";
    String PROMOTION_ARTICLE_CATEGORY_CREATE_SUB_TYPE = "创建文章分类";
    String PROMOTION_ARTICLE_CATEGORY_CREATE_SUCCESS = "创建了文章分类【{{#createReqVO.name}}】";
    String PROMOTION_ARTICLE_CATEGORY_UPDATE_SUB_TYPE = "更新文章分类";
    String PROMOTION_ARTICLE_CATEGORY_UPDATE_SUCCESS = "更新了文章分类【{{#updateReqVO.id}}】的名称为【{{#updateReqVO.name}}】";
    String PROMOTION_ARTICLE_CATEGORY_DELETE_SUB_TYPE = "删除文章分类";
    String PROMOTION_ARTICLE_CATEGORY_DELETE_SUCCESS = "删除了文章分类【{{#id}}】";

    // ======================= PROMOTION_BANNER 轮播图 =======================

    String PROMOTION_BANNER_TYPE = "PROMOTION 轮播图";
    String PROMOTION_BANNER_CREATE_SUB_TYPE = "创建轮播图";
    String PROMOTION_BANNER_CREATE_SUCCESS = "创建了轮播图【{{#createReqVO.title}}】";
    String PROMOTION_BANNER_UPDATE_SUB_TYPE = "更新轮播图";
    String PROMOTION_BANNER_UPDATE_SUCCESS = "更新了轮播图【{{#updateReqVO.id}}】的标题为【{{#updateReqVO.title}}】";
    String PROMOTION_BANNER_DELETE_SUB_TYPE = "删除轮播图";
    String PROMOTION_BANNER_DELETE_SUCCESS = "删除了轮播图【{{#id}}】";

    // ======================= PROMOTION_DIY_PAGE 装修页面 =======================

    String PROMOTION_DIY_PAGE_TYPE = "PROMOTION 装修页面";
    String PROMOTION_DIY_PAGE_CREATE_SUB_TYPE = "创建装修页面";
    String PROMOTION_DIY_PAGE_CREATE_SUCCESS = "创建了装修页面【{{#createReqVO.name}}】";
    String PROMOTION_DIY_PAGE_UPDATE_SUB_TYPE = "更新装修页面";
    String PROMOTION_DIY_PAGE_UPDATE_SUCCESS = "更新了装修页面【{{#updateReqVO.id}}】的名称为【{{#updateReqVO.name}}】";
    String PROMOTION_DIY_PAGE_DELETE_SUB_TYPE = "删除装修页面";
    String PROMOTION_DIY_PAGE_DELETE_SUCCESS = "删除了装修页面【{{#id}}】";
    String PROMOTION_DIY_PAGE_PROPERTY_SUB_TYPE = "更新装修页面属性";
    // 装修 JSON 体积大且属展示配置，只记改过，不记原文。
    // The DIY JSON is bulky presentation config; only the change itself is recorded.
    String PROMOTION_DIY_PAGE_PROPERTY_SUCCESS = "更新了装修页面【{{#updateReqVO.id}}】的属性配置";

    // ======================= PROMOTION_DIY_TEMPLATE 装修模板 =======================

    String PROMOTION_DIY_TEMPLATE_TYPE = "PROMOTION 装修模板";
    String PROMOTION_DIY_TEMPLATE_CREATE_SUB_TYPE = "创建装修模板";
    String PROMOTION_DIY_TEMPLATE_CREATE_SUCCESS = "创建了装修模板【{{#createReqVO.name}}】";
    String PROMOTION_DIY_TEMPLATE_UPDATE_SUB_TYPE = "更新装修模板";
    String PROMOTION_DIY_TEMPLATE_UPDATE_SUCCESS = "更新了装修模板【{{#updateReqVO.id}}】的名称为【{{#updateReqVO.name}}】";
    String PROMOTION_DIY_TEMPLATE_DELETE_SUB_TYPE = "删除装修模板";
    String PROMOTION_DIY_TEMPLATE_DELETE_SUCCESS = "删除了装修模板【{{#id}}】";
    String PROMOTION_DIY_TEMPLATE_USE_SUB_TYPE = "启用装修模板";
    String PROMOTION_DIY_TEMPLATE_USE_SUCCESS = "启用了装修模板【{{#id}}】";
    String PROMOTION_DIY_TEMPLATE_PROPERTY_SUB_TYPE = "更新装修模板属性";
    String PROMOTION_DIY_TEMPLATE_PROPERTY_SUCCESS = "更新了装修模板【{{#updateReqVO.id}}】的属性配置";

    // ======================= PROMOTION_COUPON_TEMPLATE 优惠券模板 =======================

    String PROMOTION_COUPON_TEMPLATE_TYPE = "PROMOTION 优惠券模板";
    String PROMOTION_COUPON_TEMPLATE_CREATE_SUB_TYPE = "创建优惠券模板";
    String PROMOTION_COUPON_TEMPLATE_CREATE_SUCCESS = "创建了优惠券模板【{{#createReqVO.name}}】";
    String PROMOTION_COUPON_TEMPLATE_UPDATE_SUB_TYPE = "更新优惠券模板";
    String PROMOTION_COUPON_TEMPLATE_UPDATE_SUCCESS = "更新了优惠券模板【{{#updateReqVO.id}}】的名称为【{{#updateReqVO.name}}】";
    String PROMOTION_COUPON_TEMPLATE_STATUS_SUB_TYPE = "更新优惠券模板状态";
    String PROMOTION_COUPON_TEMPLATE_STATUS_SUCCESS = "把优惠券模板【{{#id}}】的状态改为 {{#status}}";
    String PROMOTION_COUPON_TEMPLATE_DELETE_SUB_TYPE = "删除优惠券模板";
    String PROMOTION_COUPON_TEMPLATE_DELETE_SUCCESS = "删除了优惠券模板【{{#id}}】";

    // ======================= PROMOTION_COUPON 优惠券 =======================

    String PROMOTION_COUPON_TYPE = "PROMOTION 优惠券";
    String PROMOTION_COUPON_SEND_SUB_TYPE = "管理员发放优惠券";
    String PROMOTION_COUPON_SEND_SUCCESS = "为 {{#issuedUserCount}} 名会员发放了优惠券模板【{{#templateId}}】的券";
    String PROMOTION_COUPON_DELETE_SUB_TYPE = "删除优惠券";
    String PROMOTION_COUPON_DELETE_SUCCESS = "删除了优惠券【{{#id}}】";

    // ======================= PROMOTION_KEFU_CONVERSATION 客服会话 =======================

    String PROMOTION_KEFU_CONVERSATION_TYPE = "PROMOTION 客服会话";
    String PROMOTION_KEFU_CONVERSATION_DELETE_SUB_TYPE = "删除客服会话";
    String PROMOTION_KEFU_CONVERSATION_DELETE_SUCCESS = "删除了客服会话【{{#id}}】";
    String PROMOTION_KEFU_CONVERSATION_PINNED_SUB_TYPE = "更新客服会话置顶";
    String PROMOTION_KEFU_CONVERSATION_PINNED_SUCCESS = "把客服会话【{{#updateReqVO.id}}】的置顶状态改为 {{#updateReqVO.pinned}}";

    // ======================= PROMOTION_KEFU_MESSAGE 客服消息 =======================

    String PROMOTION_KEFU_MESSAGE_TYPE = "PROMOTION 客服消息";
    String PROMOTION_KEFU_MESSAGE_SEND_SUB_TYPE = "管理员发送客服消息";
    // 消息正文不记原文。
    // The message text is not recorded verbatim.
    String PROMOTION_KEFU_MESSAGE_SEND_SUCCESS = "在客服会话【{{#sendReqVO.conversationId}}】中发送了消息";

}
