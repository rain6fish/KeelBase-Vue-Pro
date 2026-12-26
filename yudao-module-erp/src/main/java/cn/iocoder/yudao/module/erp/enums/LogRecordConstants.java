package cn.iocoder.yudao.module.erp.enums;

/**
 * ERP 操作日志枚举
 * 目的：统一管理，也减少 Service 里各种“复杂”字符串
 *
 * @author 芋道源码
 */
public interface LogRecordConstants {



    // ======================= ERP_ACCOUNT 结算账户 =======================

    String ERP_ACCOUNT_TYPE = "ERP 结算账户";
    String ERP_ACCOUNT_CREATE_SUB_TYPE = "创建结算账户";
    String ERP_ACCOUNT_CREATE_SUCCESS = "创建了结算账户【{{#accountId}}】";
    String ERP_ACCOUNT_UPDATE_SUB_TYPE = "更新结算账户";
    String ERP_ACCOUNT_UPDATE_SUCCESS = "更新了结算账户【{{#updateReqVO.id}}】";
    String ERP_ACCOUNT_STATUS_SUB_TYPE = "更新结算账户状态";
    String ERP_ACCOUNT_STATUS_SUCCESS = "更新了结算账户【{{#id}}】的状态";
    String ERP_ACCOUNT_DEFAULT_STATUS_SUB_TYPE = "更新结算账户默认状态";
    String ERP_ACCOUNT_DEFAULT_STATUS_SUCCESS = "更新了结算账户【{{#id}}】的默认状态";
    String ERP_ACCOUNT_DELETE_SUB_TYPE = "删除结算账户";
    String ERP_ACCOUNT_DELETE_SUCCESS = "删除了结算账户【{{#id}}】";
    String ERP_ACCOUNT_DELETE_BATCH_SUB_TYPE = "批量删除结算账户";
    String ERP_ACCOUNT_DELETE_BATCH_SUCCESS = "批量删除了 {{#deleteCount}} 个结算账户";

    // ======================= ERP_FINANCE_PAYMENT 付款单 =======================

    String ERP_FINANCE_PAYMENT_TYPE = "ERP 付款单";
    String ERP_FINANCE_PAYMENT_CREATE_SUB_TYPE = "创建付款单";
    String ERP_FINANCE_PAYMENT_CREATE_SUCCESS = "创建了付款单【{{#paymentId}}】";
    String ERP_FINANCE_PAYMENT_UPDATE_SUB_TYPE = "更新付款单";
    String ERP_FINANCE_PAYMENT_UPDATE_SUCCESS = "更新了付款单【{{#updateReqVO.id}}】";
    String ERP_FINANCE_PAYMENT_STATUS_SUB_TYPE = "更新付款单状态";
    String ERP_FINANCE_PAYMENT_STATUS_SUCCESS = "更新了付款单【{{#id}}】的状态";
    String ERP_FINANCE_PAYMENT_DEFAULT_STATUS_SUB_TYPE = "更新付款单默认状态";
    String ERP_FINANCE_PAYMENT_DEFAULT_STATUS_SUCCESS = "更新了付款单【{{#id}}】的默认状态";
    String ERP_FINANCE_PAYMENT_DELETE_SUB_TYPE = "删除付款单";
    String ERP_FINANCE_PAYMENT_DELETE_SUCCESS = "删除了付款单【{{#id}}】";
    String ERP_FINANCE_PAYMENT_DELETE_BATCH_SUB_TYPE = "批量删除付款单";
    String ERP_FINANCE_PAYMENT_DELETE_BATCH_SUCCESS = "批量删除了 {{#deleteCount}} 个付款单";

    // ======================= ERP_FINANCE_RECEIPT 收款单 =======================

    String ERP_FINANCE_RECEIPT_TYPE = "ERP 收款单";
    String ERP_FINANCE_RECEIPT_CREATE_SUB_TYPE = "创建收款单";
    String ERP_FINANCE_RECEIPT_CREATE_SUCCESS = "创建了收款单【{{#receiptId}}】";
    String ERP_FINANCE_RECEIPT_UPDATE_SUB_TYPE = "更新收款单";
    String ERP_FINANCE_RECEIPT_UPDATE_SUCCESS = "更新了收款单【{{#updateReqVO.id}}】";
    String ERP_FINANCE_RECEIPT_STATUS_SUB_TYPE = "更新收款单状态";
    String ERP_FINANCE_RECEIPT_STATUS_SUCCESS = "更新了收款单【{{#id}}】的状态";
    String ERP_FINANCE_RECEIPT_DEFAULT_STATUS_SUB_TYPE = "更新收款单默认状态";
    String ERP_FINANCE_RECEIPT_DEFAULT_STATUS_SUCCESS = "更新了收款单【{{#id}}】的默认状态";
    String ERP_FINANCE_RECEIPT_DELETE_SUB_TYPE = "删除收款单";
    String ERP_FINANCE_RECEIPT_DELETE_SUCCESS = "删除了收款单【{{#id}}】";
    String ERP_FINANCE_RECEIPT_DELETE_BATCH_SUB_TYPE = "批量删除收款单";
    String ERP_FINANCE_RECEIPT_DELETE_BATCH_SUCCESS = "批量删除了 {{#deleteCount}} 个收款单";

    // ======================= ERP_PRODUCT_CATEGORY 产品分类 =======================

    String ERP_PRODUCT_CATEGORY_TYPE = "ERP 产品分类";
    String ERP_PRODUCT_CATEGORY_CREATE_SUB_TYPE = "创建产品分类";
    String ERP_PRODUCT_CATEGORY_CREATE_SUCCESS = "创建了产品分类【{{#categoryId}}】";
    String ERP_PRODUCT_CATEGORY_UPDATE_SUB_TYPE = "更新产品分类";
    String ERP_PRODUCT_CATEGORY_UPDATE_SUCCESS = "更新了产品分类【{{#updateReqVO.id}}】";
    String ERP_PRODUCT_CATEGORY_STATUS_SUB_TYPE = "更新产品分类状态";
    String ERP_PRODUCT_CATEGORY_STATUS_SUCCESS = "更新了产品分类【{{#id}}】的状态";
    String ERP_PRODUCT_CATEGORY_DEFAULT_STATUS_SUB_TYPE = "更新产品分类默认状态";
    String ERP_PRODUCT_CATEGORY_DEFAULT_STATUS_SUCCESS = "更新了产品分类【{{#id}}】的默认状态";
    String ERP_PRODUCT_CATEGORY_DELETE_SUB_TYPE = "删除产品分类";
    String ERP_PRODUCT_CATEGORY_DELETE_SUCCESS = "删除了产品分类【{{#id}}】";
    String ERP_PRODUCT_CATEGORY_DELETE_BATCH_SUB_TYPE = "批量删除产品分类";
    String ERP_PRODUCT_CATEGORY_DELETE_BATCH_SUCCESS = "批量删除了 {{#deleteCount}} 个产品分类";

    // ======================= ERP_PRODUCT 产品 =======================

    String ERP_PRODUCT_TYPE = "ERP 产品";
    String ERP_PRODUCT_CREATE_SUB_TYPE = "创建产品";
    String ERP_PRODUCT_CREATE_SUCCESS = "创建了产品【{{#productId}}】";
    String ERP_PRODUCT_UPDATE_SUB_TYPE = "更新产品";
    String ERP_PRODUCT_UPDATE_SUCCESS = "更新了产品【{{#updateReqVO.id}}】";
    String ERP_PRODUCT_STATUS_SUB_TYPE = "更新产品状态";
    String ERP_PRODUCT_STATUS_SUCCESS = "更新了产品【{{#id}}】的状态";
    String ERP_PRODUCT_DEFAULT_STATUS_SUB_TYPE = "更新产品默认状态";
    String ERP_PRODUCT_DEFAULT_STATUS_SUCCESS = "更新了产品【{{#id}}】的默认状态";
    String ERP_PRODUCT_DELETE_SUB_TYPE = "删除产品";
    String ERP_PRODUCT_DELETE_SUCCESS = "删除了产品【{{#id}}】";
    String ERP_PRODUCT_DELETE_BATCH_SUB_TYPE = "批量删除产品";
    String ERP_PRODUCT_DELETE_BATCH_SUCCESS = "批量删除了 {{#deleteCount}} 个产品";

    // ======================= ERP_PRODUCT_UNIT 产品单位 =======================

    String ERP_PRODUCT_UNIT_TYPE = "ERP 产品单位";
    String ERP_PRODUCT_UNIT_CREATE_SUB_TYPE = "创建产品单位";
    String ERP_PRODUCT_UNIT_CREATE_SUCCESS = "创建了产品单位【{{#unitId}}】";
    String ERP_PRODUCT_UNIT_UPDATE_SUB_TYPE = "更新产品单位";
    String ERP_PRODUCT_UNIT_UPDATE_SUCCESS = "更新了产品单位【{{#updateReqVO.id}}】";
    String ERP_PRODUCT_UNIT_STATUS_SUB_TYPE = "更新产品单位状态";
    String ERP_PRODUCT_UNIT_STATUS_SUCCESS = "更新了产品单位【{{#id}}】的状态";
    String ERP_PRODUCT_UNIT_DEFAULT_STATUS_SUB_TYPE = "更新产品单位默认状态";
    String ERP_PRODUCT_UNIT_DEFAULT_STATUS_SUCCESS = "更新了产品单位【{{#id}}】的默认状态";
    String ERP_PRODUCT_UNIT_DELETE_SUB_TYPE = "删除产品单位";
    String ERP_PRODUCT_UNIT_DELETE_SUCCESS = "删除了产品单位【{{#id}}】";
    String ERP_PRODUCT_UNIT_DELETE_BATCH_SUB_TYPE = "批量删除产品单位";
    String ERP_PRODUCT_UNIT_DELETE_BATCH_SUCCESS = "批量删除了 {{#deleteCount}} 个产品单位";

    // ======================= ERP_PURCHASE_IN 采购入库单 =======================

    String ERP_PURCHASE_IN_TYPE = "ERP 采购入库单";
    String ERP_PURCHASE_IN_CREATE_SUB_TYPE = "创建采购入库单";
    String ERP_PURCHASE_IN_CREATE_SUCCESS = "创建了采购入库单【{{#purchaseInId}}】";
    String ERP_PURCHASE_IN_UPDATE_SUB_TYPE = "更新采购入库单";
    String ERP_PURCHASE_IN_UPDATE_SUCCESS = "更新了采购入库单【{{#updateReqVO.id}}】";
    String ERP_PURCHASE_IN_STATUS_SUB_TYPE = "更新采购入库单状态";
    String ERP_PURCHASE_IN_STATUS_SUCCESS = "更新了采购入库单【{{#id}}】的状态";
    String ERP_PURCHASE_IN_DEFAULT_STATUS_SUB_TYPE = "更新采购入库单默认状态";
    String ERP_PURCHASE_IN_DEFAULT_STATUS_SUCCESS = "更新了采购入库单【{{#id}}】的默认状态";
    String ERP_PURCHASE_IN_DELETE_SUB_TYPE = "删除采购入库单";
    String ERP_PURCHASE_IN_DELETE_SUCCESS = "删除了采购入库单【{{#id}}】";
    String ERP_PURCHASE_IN_DELETE_BATCH_SUB_TYPE = "批量删除采购入库单";
    String ERP_PURCHASE_IN_DELETE_BATCH_SUCCESS = "批量删除了 {{#deleteCount}} 个采购入库单";

    // ======================= ERP_PURCHASE_ORDER 采购订单 =======================

    String ERP_PURCHASE_ORDER_TYPE = "ERP 采购订单";
    String ERP_PURCHASE_ORDER_CREATE_SUB_TYPE = "创建采购订单";
    String ERP_PURCHASE_ORDER_CREATE_SUCCESS = "创建了采购订单【{{#purchaseOrderId}}】";
    String ERP_PURCHASE_ORDER_UPDATE_SUB_TYPE = "更新采购订单";
    String ERP_PURCHASE_ORDER_UPDATE_SUCCESS = "更新了采购订单【{{#updateReqVO.id}}】";
    String ERP_PURCHASE_ORDER_STATUS_SUB_TYPE = "更新采购订单状态";
    String ERP_PURCHASE_ORDER_STATUS_SUCCESS = "更新了采购订单【{{#id}}】的状态";
    String ERP_PURCHASE_ORDER_DEFAULT_STATUS_SUB_TYPE = "更新采购订单默认状态";
    String ERP_PURCHASE_ORDER_DEFAULT_STATUS_SUCCESS = "更新了采购订单【{{#id}}】的默认状态";
    String ERP_PURCHASE_ORDER_DELETE_SUB_TYPE = "删除采购订单";
    String ERP_PURCHASE_ORDER_DELETE_SUCCESS = "删除了采购订单【{{#id}}】";
    String ERP_PURCHASE_ORDER_DELETE_BATCH_SUB_TYPE = "批量删除采购订单";
    String ERP_PURCHASE_ORDER_DELETE_BATCH_SUCCESS = "批量删除了 {{#deleteCount}} 个采购订单";

    // ======================= ERP_PURCHASE_RETURN 采购退货单 =======================

    String ERP_PURCHASE_RETURN_TYPE = "ERP 采购退货单";
    String ERP_PURCHASE_RETURN_CREATE_SUB_TYPE = "创建采购退货单";
    String ERP_PURCHASE_RETURN_CREATE_SUCCESS = "创建了采购退货单【{{#purchaseReturnId}}】";
    String ERP_PURCHASE_RETURN_UPDATE_SUB_TYPE = "更新采购退货单";
    String ERP_PURCHASE_RETURN_UPDATE_SUCCESS = "更新了采购退货单【{{#updateReqVO.id}}】";
    String ERP_PURCHASE_RETURN_STATUS_SUB_TYPE = "更新采购退货单状态";
    String ERP_PURCHASE_RETURN_STATUS_SUCCESS = "更新了采购退货单【{{#id}}】的状态";
    String ERP_PURCHASE_RETURN_DEFAULT_STATUS_SUB_TYPE = "更新采购退货单默认状态";
    String ERP_PURCHASE_RETURN_DEFAULT_STATUS_SUCCESS = "更新了采购退货单【{{#id}}】的默认状态";
    String ERP_PURCHASE_RETURN_DELETE_SUB_TYPE = "删除采购退货单";
    String ERP_PURCHASE_RETURN_DELETE_SUCCESS = "删除了采购退货单【{{#id}}】";
    String ERP_PURCHASE_RETURN_DELETE_BATCH_SUB_TYPE = "批量删除采购退货单";
    String ERP_PURCHASE_RETURN_DELETE_BATCH_SUCCESS = "批量删除了 {{#deleteCount}} 个采购退货单";

    // ======================= ERP_SUPPLIER 供应商 =======================

    String ERP_SUPPLIER_TYPE = "ERP 供应商";
    String ERP_SUPPLIER_CREATE_SUB_TYPE = "创建供应商";
    String ERP_SUPPLIER_CREATE_SUCCESS = "创建了供应商【{{#supplierId}}】";
    String ERP_SUPPLIER_UPDATE_SUB_TYPE = "更新供应商";
    String ERP_SUPPLIER_UPDATE_SUCCESS = "更新了供应商【{{#updateReqVO.id}}】";
    String ERP_SUPPLIER_STATUS_SUB_TYPE = "更新供应商状态";
    String ERP_SUPPLIER_STATUS_SUCCESS = "更新了供应商【{{#id}}】的状态";
    String ERP_SUPPLIER_DEFAULT_STATUS_SUB_TYPE = "更新供应商默认状态";
    String ERP_SUPPLIER_DEFAULT_STATUS_SUCCESS = "更新了供应商【{{#id}}】的默认状态";
    String ERP_SUPPLIER_DELETE_SUB_TYPE = "删除供应商";
    String ERP_SUPPLIER_DELETE_SUCCESS = "删除了供应商【{{#id}}】";
    String ERP_SUPPLIER_DELETE_BATCH_SUB_TYPE = "批量删除供应商";
    String ERP_SUPPLIER_DELETE_BATCH_SUCCESS = "批量删除了 {{#deleteCount}} 个供应商";

    // ======================= ERP_CUSTOMER 客户 =======================

    String ERP_CUSTOMER_TYPE = "ERP 客户";
    String ERP_CUSTOMER_CREATE_SUB_TYPE = "创建客户";
    String ERP_CUSTOMER_CREATE_SUCCESS = "创建了客户【{{#customerId}}】";
    String ERP_CUSTOMER_UPDATE_SUB_TYPE = "更新客户";
    String ERP_CUSTOMER_UPDATE_SUCCESS = "更新了客户【{{#updateReqVO.id}}】";
    String ERP_CUSTOMER_STATUS_SUB_TYPE = "更新客户状态";
    String ERP_CUSTOMER_STATUS_SUCCESS = "更新了客户【{{#id}}】的状态";
    String ERP_CUSTOMER_DEFAULT_STATUS_SUB_TYPE = "更新客户默认状态";
    String ERP_CUSTOMER_DEFAULT_STATUS_SUCCESS = "更新了客户【{{#id}}】的默认状态";
    String ERP_CUSTOMER_DELETE_SUB_TYPE = "删除客户";
    String ERP_CUSTOMER_DELETE_SUCCESS = "删除了客户【{{#id}}】";
    String ERP_CUSTOMER_DELETE_BATCH_SUB_TYPE = "批量删除客户";
    String ERP_CUSTOMER_DELETE_BATCH_SUCCESS = "批量删除了 {{#deleteCount}} 个客户";

    // ======================= ERP_SALE_ORDER 销售订单 =======================

    String ERP_SALE_ORDER_TYPE = "ERP 销售订单";
    String ERP_SALE_ORDER_CREATE_SUB_TYPE = "创建销售订单";
    String ERP_SALE_ORDER_CREATE_SUCCESS = "创建了销售订单【{{#saleOrderId}}】";
    String ERP_SALE_ORDER_UPDATE_SUB_TYPE = "更新销售订单";
    String ERP_SALE_ORDER_UPDATE_SUCCESS = "更新了销售订单【{{#updateReqVO.id}}】";
    String ERP_SALE_ORDER_STATUS_SUB_TYPE = "更新销售订单状态";
    String ERP_SALE_ORDER_STATUS_SUCCESS = "更新了销售订单【{{#id}}】的状态";
    String ERP_SALE_ORDER_DEFAULT_STATUS_SUB_TYPE = "更新销售订单默认状态";
    String ERP_SALE_ORDER_DEFAULT_STATUS_SUCCESS = "更新了销售订单【{{#id}}】的默认状态";
    String ERP_SALE_ORDER_DELETE_SUB_TYPE = "删除销售订单";
    String ERP_SALE_ORDER_DELETE_SUCCESS = "删除了销售订单【{{#id}}】";
    String ERP_SALE_ORDER_DELETE_BATCH_SUB_TYPE = "批量删除销售订单";
    String ERP_SALE_ORDER_DELETE_BATCH_SUCCESS = "批量删除了 {{#deleteCount}} 个销售订单";

    // ======================= ERP_SALE_OUT 销售出库单 =======================

    String ERP_SALE_OUT_TYPE = "ERP 销售出库单";
    String ERP_SALE_OUT_CREATE_SUB_TYPE = "创建销售出库单";
    String ERP_SALE_OUT_CREATE_SUCCESS = "创建了销售出库单【{{#saleOutId}}】";
    String ERP_SALE_OUT_UPDATE_SUB_TYPE = "更新销售出库单";
    String ERP_SALE_OUT_UPDATE_SUCCESS = "更新了销售出库单【{{#updateReqVO.id}}】";
    String ERP_SALE_OUT_STATUS_SUB_TYPE = "更新销售出库单状态";
    String ERP_SALE_OUT_STATUS_SUCCESS = "更新了销售出库单【{{#id}}】的状态";
    String ERP_SALE_OUT_DEFAULT_STATUS_SUB_TYPE = "更新销售出库单默认状态";
    String ERP_SALE_OUT_DEFAULT_STATUS_SUCCESS = "更新了销售出库单【{{#id}}】的默认状态";
    String ERP_SALE_OUT_DELETE_SUB_TYPE = "删除销售出库单";
    String ERP_SALE_OUT_DELETE_SUCCESS = "删除了销售出库单【{{#id}}】";
    String ERP_SALE_OUT_DELETE_BATCH_SUB_TYPE = "批量删除销售出库单";
    String ERP_SALE_OUT_DELETE_BATCH_SUCCESS = "批量删除了 {{#deleteCount}} 个销售出库单";

    // ======================= ERP_SALE_RETURN 销售退货单 =======================

    String ERP_SALE_RETURN_TYPE = "ERP 销售退货单";
    String ERP_SALE_RETURN_CREATE_SUB_TYPE = "创建销售退货单";
    String ERP_SALE_RETURN_CREATE_SUCCESS = "创建了销售退货单【{{#saleReturnId}}】";
    String ERP_SALE_RETURN_UPDATE_SUB_TYPE = "更新销售退货单";
    String ERP_SALE_RETURN_UPDATE_SUCCESS = "更新了销售退货单【{{#updateReqVO.id}}】";
    String ERP_SALE_RETURN_STATUS_SUB_TYPE = "更新销售退货单状态";
    String ERP_SALE_RETURN_STATUS_SUCCESS = "更新了销售退货单【{{#id}}】的状态";
    String ERP_SALE_RETURN_DEFAULT_STATUS_SUB_TYPE = "更新销售退货单默认状态";
    String ERP_SALE_RETURN_DEFAULT_STATUS_SUCCESS = "更新了销售退货单【{{#id}}】的默认状态";
    String ERP_SALE_RETURN_DELETE_SUB_TYPE = "删除销售退货单";
    String ERP_SALE_RETURN_DELETE_SUCCESS = "删除了销售退货单【{{#id}}】";
    String ERP_SALE_RETURN_DELETE_BATCH_SUB_TYPE = "批量删除销售退货单";
    String ERP_SALE_RETURN_DELETE_BATCH_SUCCESS = "批量删除了 {{#deleteCount}} 个销售退货单";

    // ======================= ERP_STOCK_CHECK 库存盘点单 =======================

    String ERP_STOCK_CHECK_TYPE = "ERP 库存盘点单";
    String ERP_STOCK_CHECK_CREATE_SUB_TYPE = "创建库存盘点单";
    String ERP_STOCK_CHECK_CREATE_SUCCESS = "创建了库存盘点单【{{#stockCheckId}}】";
    String ERP_STOCK_CHECK_UPDATE_SUB_TYPE = "更新库存盘点单";
    String ERP_STOCK_CHECK_UPDATE_SUCCESS = "更新了库存盘点单【{{#updateReqVO.id}}】";
    String ERP_STOCK_CHECK_STATUS_SUB_TYPE = "更新库存盘点单状态";
    String ERP_STOCK_CHECK_STATUS_SUCCESS = "更新了库存盘点单【{{#id}}】的状态";
    String ERP_STOCK_CHECK_DEFAULT_STATUS_SUB_TYPE = "更新库存盘点单默认状态";
    String ERP_STOCK_CHECK_DEFAULT_STATUS_SUCCESS = "更新了库存盘点单【{{#id}}】的默认状态";
    String ERP_STOCK_CHECK_DELETE_SUB_TYPE = "删除库存盘点单";
    String ERP_STOCK_CHECK_DELETE_SUCCESS = "删除了库存盘点单【{{#id}}】";
    String ERP_STOCK_CHECK_DELETE_BATCH_SUB_TYPE = "批量删除库存盘点单";
    String ERP_STOCK_CHECK_DELETE_BATCH_SUCCESS = "批量删除了 {{#deleteCount}} 个库存盘点单";

    // ======================= ERP_STOCK_IN 其他入库单 =======================

    String ERP_STOCK_IN_TYPE = "ERP 其他入库单";
    String ERP_STOCK_IN_CREATE_SUB_TYPE = "创建其他入库单";
    String ERP_STOCK_IN_CREATE_SUCCESS = "创建了其他入库单【{{#stockInId}}】";
    String ERP_STOCK_IN_UPDATE_SUB_TYPE = "更新其他入库单";
    String ERP_STOCK_IN_UPDATE_SUCCESS = "更新了其他入库单【{{#updateReqVO.id}}】";
    String ERP_STOCK_IN_STATUS_SUB_TYPE = "更新其他入库单状态";
    String ERP_STOCK_IN_STATUS_SUCCESS = "更新了其他入库单【{{#id}}】的状态";
    String ERP_STOCK_IN_DEFAULT_STATUS_SUB_TYPE = "更新其他入库单默认状态";
    String ERP_STOCK_IN_DEFAULT_STATUS_SUCCESS = "更新了其他入库单【{{#id}}】的默认状态";
    String ERP_STOCK_IN_DELETE_SUB_TYPE = "删除其他入库单";
    String ERP_STOCK_IN_DELETE_SUCCESS = "删除了其他入库单【{{#id}}】";
    String ERP_STOCK_IN_DELETE_BATCH_SUB_TYPE = "批量删除其他入库单";
    String ERP_STOCK_IN_DELETE_BATCH_SUCCESS = "批量删除了 {{#deleteCount}} 个其他入库单";

    // ======================= ERP_STOCK_MOVE 库存调拨单 =======================

    String ERP_STOCK_MOVE_TYPE = "ERP 库存调拨单";
    String ERP_STOCK_MOVE_CREATE_SUB_TYPE = "创建库存调拨单";
    String ERP_STOCK_MOVE_CREATE_SUCCESS = "创建了库存调拨单【{{#stockMoveId}}】";
    String ERP_STOCK_MOVE_UPDATE_SUB_TYPE = "更新库存调拨单";
    String ERP_STOCK_MOVE_UPDATE_SUCCESS = "更新了库存调拨单【{{#updateReqVO.id}}】";
    String ERP_STOCK_MOVE_STATUS_SUB_TYPE = "更新库存调拨单状态";
    String ERP_STOCK_MOVE_STATUS_SUCCESS = "更新了库存调拨单【{{#id}}】的状态";
    String ERP_STOCK_MOVE_DEFAULT_STATUS_SUB_TYPE = "更新库存调拨单默认状态";
    String ERP_STOCK_MOVE_DEFAULT_STATUS_SUCCESS = "更新了库存调拨单【{{#id}}】的默认状态";
    String ERP_STOCK_MOVE_DELETE_SUB_TYPE = "删除库存调拨单";
    String ERP_STOCK_MOVE_DELETE_SUCCESS = "删除了库存调拨单【{{#id}}】";
    String ERP_STOCK_MOVE_DELETE_BATCH_SUB_TYPE = "批量删除库存调拨单";
    String ERP_STOCK_MOVE_DELETE_BATCH_SUCCESS = "批量删除了 {{#deleteCount}} 个库存调拨单";

    // ======================= ERP_STOCK_OUT 其他出库单 =======================

    String ERP_STOCK_OUT_TYPE = "ERP 其他出库单";
    String ERP_STOCK_OUT_CREATE_SUB_TYPE = "创建其他出库单";
    String ERP_STOCK_OUT_CREATE_SUCCESS = "创建了其他出库单【{{#stockOutId}}】";
    String ERP_STOCK_OUT_UPDATE_SUB_TYPE = "更新其他出库单";
    String ERP_STOCK_OUT_UPDATE_SUCCESS = "更新了其他出库单【{{#updateReqVO.id}}】";
    String ERP_STOCK_OUT_STATUS_SUB_TYPE = "更新其他出库单状态";
    String ERP_STOCK_OUT_STATUS_SUCCESS = "更新了其他出库单【{{#id}}】的状态";
    String ERP_STOCK_OUT_DEFAULT_STATUS_SUB_TYPE = "更新其他出库单默认状态";
    String ERP_STOCK_OUT_DEFAULT_STATUS_SUCCESS = "更新了其他出库单【{{#id}}】的默认状态";
    String ERP_STOCK_OUT_DELETE_SUB_TYPE = "删除其他出库单";
    String ERP_STOCK_OUT_DELETE_SUCCESS = "删除了其他出库单【{{#id}}】";
    String ERP_STOCK_OUT_DELETE_BATCH_SUB_TYPE = "批量删除其他出库单";
    String ERP_STOCK_OUT_DELETE_BATCH_SUCCESS = "批量删除了 {{#deleteCount}} 个其他出库单";

    // ======================= ERP_WAREHOUSE 仓库 =======================

    String ERP_WAREHOUSE_TYPE = "ERP 仓库";
    String ERP_WAREHOUSE_CREATE_SUB_TYPE = "创建仓库";
    String ERP_WAREHOUSE_CREATE_SUCCESS = "创建了仓库【{{#warehouseId}}】";
    String ERP_WAREHOUSE_UPDATE_SUB_TYPE = "更新仓库";
    String ERP_WAREHOUSE_UPDATE_SUCCESS = "更新了仓库【{{#updateReqVO.id}}】";
    String ERP_WAREHOUSE_STATUS_SUB_TYPE = "更新仓库状态";
    String ERP_WAREHOUSE_STATUS_SUCCESS = "更新了仓库【{{#id}}】的状态";
    String ERP_WAREHOUSE_DEFAULT_STATUS_SUB_TYPE = "更新仓库默认状态";
    String ERP_WAREHOUSE_DEFAULT_STATUS_SUCCESS = "更新了仓库【{{#id}}】的默认状态";
    String ERP_WAREHOUSE_DELETE_SUB_TYPE = "删除仓库";
    String ERP_WAREHOUSE_DELETE_SUCCESS = "删除了仓库【{{#id}}】";
    String ERP_WAREHOUSE_DELETE_BATCH_SUB_TYPE = "批量删除仓库";
    String ERP_WAREHOUSE_DELETE_BATCH_SUCCESS = "批量删除了 {{#deleteCount}} 个仓库";

}
