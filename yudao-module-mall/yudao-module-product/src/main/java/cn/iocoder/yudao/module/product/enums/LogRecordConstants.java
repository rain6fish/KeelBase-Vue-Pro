package cn.iocoder.yudao.module.product.enums;

/**
 * PRODUCT operate log constants.
 * Keeping the strings in one place avoids ad-hoc literals scattered through the services.
 *
 * PRODUCT 操作日志常量。
 * 集中管理，减少 Service 里散落的字面量。
 *
 * @author 芋道源码
 */
public interface LogRecordConstants {

    // ======================= PRODUCT_BRAND 商品品牌 =======================

    String PRODUCT_BRAND_TYPE = "PRODUCT 商品品牌";
    String PRODUCT_BRAND_CREATE_SUB_TYPE = "创建品牌";
    String PRODUCT_BRAND_CREATE_SUCCESS = "创建了品牌【{{#createReqVO.name}}】";
    String PRODUCT_BRAND_UPDATE_SUB_TYPE = "更新品牌";
    String PRODUCT_BRAND_UPDATE_SUCCESS = "更新了品牌【{{#updateReqVO.id}}】的名称为【{{#updateReqVO.name}}】";
    String PRODUCT_BRAND_DELETE_SUB_TYPE = "删除品牌";
    String PRODUCT_BRAND_DELETE_SUCCESS = "删除了品牌【{{#id}}】";

    // ======================= PRODUCT_CATEGORY 商品分类 =======================

    String PRODUCT_CATEGORY_TYPE = "PRODUCT 商品分类";
    String PRODUCT_CATEGORY_CREATE_SUB_TYPE = "创建分类";
    String PRODUCT_CATEGORY_CREATE_SUCCESS = "创建了分类【{{#createReqVO.name}}】，上级分类【{{#createReqVO.parentId}}】";
    String PRODUCT_CATEGORY_UPDATE_SUB_TYPE = "更新分类";
    String PRODUCT_CATEGORY_UPDATE_SUCCESS = "更新了分类【{{#updateReqVO.id}}】的名称为【{{#updateReqVO.name}}】";
    String PRODUCT_CATEGORY_DELETE_SUB_TYPE = "删除分类";
    String PRODUCT_CATEGORY_DELETE_SUCCESS = "删除了分类【{{#id}}】";

    // ======================= PRODUCT_COMMENT 商品评论 =======================

    String PRODUCT_COMMENT_TYPE = "PRODUCT 商品评论";
    String PRODUCT_COMMENT_CREATE_SUB_TYPE = "管理员添加自评";
    String PRODUCT_COMMENT_CREATE_SUCCESS = "为商品评论【{{#commentId}}】添加了自评";
    String PRODUCT_COMMENT_VISIBLE_SUB_TYPE = "更新评论可见性";
    String PRODUCT_COMMENT_VISIBLE_SUCCESS = "把评论【{{#updateReqVO.id}}】的可见状态改为 {{#updateReqVO.visible}}";
    String PRODUCT_COMMENT_REPLY_SUB_TYPE = "回复评论";
    // 回复内容不记原文。
    // The reply text is not recorded verbatim.
    String PRODUCT_COMMENT_REPLY_SUCCESS = "回复了评论【{{#replyVO.id}}】";

    // ======================= PRODUCT_PROPERTY 商品属性 =======================

    String PRODUCT_PROPERTY_TYPE = "PRODUCT 商品属性";
    String PRODUCT_PROPERTY_CREATE_SUB_TYPE = "创建属性";
    String PRODUCT_PROPERTY_CREATE_SUCCESS = "创建了属性【{{#createReqVO.name}}】";
    String PRODUCT_PROPERTY_UPDATE_SUB_TYPE = "更新属性";
    String PRODUCT_PROPERTY_UPDATE_SUCCESS = "更新了属性【{{#updateReqVO.id}}】的名称为【{{#updateReqVO.name}}】";
    String PRODUCT_PROPERTY_DELETE_SUB_TYPE = "删除属性";
    String PRODUCT_PROPERTY_DELETE_SUCCESS = "删除了属性【{{#id}}】";

    // ======================= PRODUCT_PROPERTY_VALUE 商品属性值 =======================

    String PRODUCT_PROPERTY_VALUE_TYPE = "PRODUCT 商品属性值";
    String PRODUCT_PROPERTY_VALUE_CREATE_SUB_TYPE = "创建属性值";
    String PRODUCT_PROPERTY_VALUE_CREATE_SUCCESS = "为属性【{{#createReqVO.propertyId}}】新增属性值【{{#createReqVO.name}}】";
    String PRODUCT_PROPERTY_VALUE_UPDATE_SUB_TYPE = "更新属性值";
    String PRODUCT_PROPERTY_VALUE_UPDATE_SUCCESS = "更新了属性值【{{#updateReqVO.id}}】的名称为【{{#updateReqVO.name}}】";
    String PRODUCT_PROPERTY_VALUE_DELETE_SUB_TYPE = "删除属性值";
    String PRODUCT_PROPERTY_VALUE_DELETE_SUCCESS = "删除了属性值【{{#id}}】";

    // ======================= PRODUCT_SPU 商品 =======================

    String PRODUCT_SPU_TYPE = "PRODUCT 商品";
    String PRODUCT_SPU_CREATE_SUB_TYPE = "创建商品";
    String PRODUCT_SPU_CREATE_SUCCESS = "创建了商品【{{#createReqVO.name}}】";
    String PRODUCT_SPU_UPDATE_SUB_TYPE = "更新商品";
    String PRODUCT_SPU_UPDATE_SUCCESS = "更新了商品【{{#updateReqVO.id}}】的名称为【{{#updateReqVO.name}}】";
    String PRODUCT_SPU_STATUS_SUB_TYPE = "更新商品状态";
    String PRODUCT_SPU_STATUS_SUCCESS = "把商品【{{#updateReqVO.id}}】的状态改为 {{#updateReqVO.status}}";
    String PRODUCT_SPU_DELETE_SUB_TYPE = "删除商品";
    String PRODUCT_SPU_DELETE_SUCCESS = "删除了商品【{{#id}}】";

}
