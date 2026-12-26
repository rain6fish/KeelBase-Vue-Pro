package cn.iocoder.yudao.module.wms.enums;

/**
 * WMS 操作日志枚举
 * 目的：统一管理，也减少 Service 里各种“复杂”字符串
 */
public interface LogRecordConstants {

    // ======================= WMS_ITEM_BRAND 商品品牌 =======================

    String WMS_ITEM_BRAND_TYPE = "WMS 商品品牌";
    String WMS_ITEM_BRAND_CREATE_SUB_TYPE = "创建商品品牌";
    String WMS_ITEM_BRAND_CREATE_SUCCESS = "创建了商品品牌【{{#brandId}}】";
    String WMS_ITEM_BRAND_UPDATE_SUB_TYPE = "更新商品品牌";
    String WMS_ITEM_BRAND_UPDATE_SUCCESS = "更新了商品品牌【{{#updateReqVO.id}}】";
    String WMS_ITEM_BRAND_DELETE_SUB_TYPE = "删除商品品牌";
    String WMS_ITEM_BRAND_DELETE_SUCCESS = "删除了商品品牌【{{#id}}】";

    // ======================= WMS_ITEM_CATEGORY 商品分类 =======================

    String WMS_ITEM_CATEGORY_TYPE = "WMS 商品分类";
    String WMS_ITEM_CATEGORY_CREATE_SUB_TYPE = "创建商品分类";
    String WMS_ITEM_CATEGORY_CREATE_SUCCESS = "创建了商品分类【{{#categoryId}}】";
    String WMS_ITEM_CATEGORY_UPDATE_SUB_TYPE = "更新商品分类";
    String WMS_ITEM_CATEGORY_UPDATE_SUCCESS = "更新了商品分类【{{#updateReqVO.id}}】";
    String WMS_ITEM_CATEGORY_DELETE_SUB_TYPE = "删除商品分类";
    String WMS_ITEM_CATEGORY_DELETE_SUCCESS = "删除了商品分类【{{#id}}】";

    // ======================= WMS_ITEM 商品 =======================

    String WMS_ITEM_TYPE = "WMS 商品";
    String WMS_ITEM_CREATE_SUB_TYPE = "创建商品";
    String WMS_ITEM_CREATE_SUCCESS = "创建了商品【{{#itemId}}】";
    String WMS_ITEM_UPDATE_SUB_TYPE = "更新商品";
    String WMS_ITEM_UPDATE_SUCCESS = "更新了商品【{{#updateReqVO.id}}】";
    String WMS_ITEM_DELETE_SUB_TYPE = "删除商品";
    String WMS_ITEM_DELETE_SUCCESS = "删除了商品【{{#id}}】";

    // ======================= WMS_MERCHANT 往来企业 =======================

    String WMS_MERCHANT_TYPE = "WMS 往来企业";
    String WMS_MERCHANT_CREATE_SUB_TYPE = "创建往来企业";
    String WMS_MERCHANT_CREATE_SUCCESS = "创建了往来企业【{{#merchantId}}】";
    String WMS_MERCHANT_UPDATE_SUB_TYPE = "更新往来企业";
    String WMS_MERCHANT_UPDATE_SUCCESS = "更新了往来企业【{{#updateReqVO.id}}】";
    String WMS_MERCHANT_DELETE_SUB_TYPE = "删除往来企业";
    String WMS_MERCHANT_DELETE_SUCCESS = "删除了往来企业【{{#id}}】";

    // ======================= WMS_WAREHOUSE 仓库 =======================

    String WMS_WAREHOUSE_TYPE = "WMS 仓库";
    String WMS_WAREHOUSE_CREATE_SUB_TYPE = "创建仓库";
    String WMS_WAREHOUSE_CREATE_SUCCESS = "创建了仓库【{{#warehouseId}}】";
    String WMS_WAREHOUSE_UPDATE_SUB_TYPE = "更新仓库";
    String WMS_WAREHOUSE_UPDATE_SUCCESS = "更新了仓库【{{#updateReqVO.id}}】";
    String WMS_WAREHOUSE_DELETE_SUB_TYPE = "删除仓库";
    String WMS_WAREHOUSE_DELETE_SUCCESS = "删除了仓库【{{#id}}】";

    // ======================= WMS_CHECK_ORDER 盘库单 =======================

    String WMS_CHECK_ORDER_TYPE = "WMS 盘库单";
    String WMS_CHECK_ORDER_CREATE_SUB_TYPE = "创建盘库单";
    String WMS_CHECK_ORDER_CREATE_SUCCESS = "创建了盘库单【{{#orderId}}】";
    String WMS_CHECK_ORDER_UPDATE_SUB_TYPE = "更新盘库单";
    String WMS_CHECK_ORDER_UPDATE_SUCCESS = "更新了盘库单【{{#updateReqVO.id}}】";
    String WMS_CHECK_ORDER_DELETE_SUB_TYPE = "删除盘库单";
    String WMS_CHECK_ORDER_DELETE_SUCCESS = "删除了盘库单【{{#id}}】";
    String WMS_CHECK_ORDER_COMPLETE_SUB_TYPE = "完成盘库";
    String WMS_CHECK_ORDER_COMPLETE_SUCCESS = "完成了盘库单【{{#id}}】";
    String WMS_CHECK_ORDER_CANCEL_SUB_TYPE = "取消盘库单";
    String WMS_CHECK_ORDER_CANCEL_SUCCESS = "取消了盘库单【{{#id}}】";

    // ======================= WMS_MOVEMENT_ORDER 移库单 =======================

    String WMS_MOVEMENT_ORDER_TYPE = "WMS 移库单";
    String WMS_MOVEMENT_ORDER_CREATE_SUB_TYPE = "创建移库单";
    String WMS_MOVEMENT_ORDER_CREATE_SUCCESS = "创建了移库单【{{#orderId}}】";
    String WMS_MOVEMENT_ORDER_UPDATE_SUB_TYPE = "更新移库单";
    String WMS_MOVEMENT_ORDER_UPDATE_SUCCESS = "更新了移库单【{{#updateReqVO.id}}】";
    String WMS_MOVEMENT_ORDER_DELETE_SUB_TYPE = "删除移库单";
    String WMS_MOVEMENT_ORDER_DELETE_SUCCESS = "删除了移库单【{{#id}}】";
    String WMS_MOVEMENT_ORDER_COMPLETE_SUB_TYPE = "完成移库";
    String WMS_MOVEMENT_ORDER_COMPLETE_SUCCESS = "完成了移库单【{{#id}}】";
    String WMS_MOVEMENT_ORDER_CANCEL_SUB_TYPE = "取消移库单";
    String WMS_MOVEMENT_ORDER_CANCEL_SUCCESS = "取消了移库单【{{#id}}】";

    // ======================= WMS_RECEIPT_ORDER 入库单 =======================

    String WMS_RECEIPT_ORDER_TYPE = "WMS 入库单";
    String WMS_RECEIPT_ORDER_CREATE_SUB_TYPE = "创建入库单";
    String WMS_RECEIPT_ORDER_CREATE_SUCCESS = "创建了入库单【{{#orderId}}】";
    String WMS_RECEIPT_ORDER_UPDATE_SUB_TYPE = "更新入库单";
    String WMS_RECEIPT_ORDER_UPDATE_SUCCESS = "更新了入库单【{{#updateReqVO.id}}】";
    String WMS_RECEIPT_ORDER_DELETE_SUB_TYPE = "删除入库单";
    String WMS_RECEIPT_ORDER_DELETE_SUCCESS = "删除了入库单【{{#id}}】";
    String WMS_RECEIPT_ORDER_COMPLETE_SUB_TYPE = "完成入库";
    String WMS_RECEIPT_ORDER_COMPLETE_SUCCESS = "完成了入库单【{{#id}}】";
    String WMS_RECEIPT_ORDER_CANCEL_SUB_TYPE = "取消入库单";
    String WMS_RECEIPT_ORDER_CANCEL_SUCCESS = "取消了入库单【{{#id}}】";

    // ======================= WMS_SHIPMENT_ORDER 出库单 =======================

    String WMS_SHIPMENT_ORDER_TYPE = "WMS 出库单";
    String WMS_SHIPMENT_ORDER_CREATE_SUB_TYPE = "创建出库单";
    String WMS_SHIPMENT_ORDER_CREATE_SUCCESS = "创建了出库单【{{#orderId}}】";
    String WMS_SHIPMENT_ORDER_UPDATE_SUB_TYPE = "更新出库单";
    String WMS_SHIPMENT_ORDER_UPDATE_SUCCESS = "更新了出库单【{{#updateReqVO.id}}】";
    String WMS_SHIPMENT_ORDER_DELETE_SUB_TYPE = "删除出库单";
    String WMS_SHIPMENT_ORDER_DELETE_SUCCESS = "删除了出库单【{{#id}}】";
    String WMS_SHIPMENT_ORDER_COMPLETE_SUB_TYPE = "完成出库";
    String WMS_SHIPMENT_ORDER_COMPLETE_SUCCESS = "完成了出库单【{{#id}}】";
    String WMS_SHIPMENT_ORDER_CANCEL_SUB_TYPE = "取消出库单";
    String WMS_SHIPMENT_ORDER_CANCEL_SUCCESS = "取消了出库单【{{#id}}】";

}
