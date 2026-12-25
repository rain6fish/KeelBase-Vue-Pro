package cn.iocoder.yudao.module.mes.enums;

/**
 * MES operate log constants.
 * Keeping the strings in one place avoids ad-hoc literals scattered through the services.
 *
 * MES 操作日志常量。
 * 集中管理，减少 Service 里散落的字面量。
 *
 * @author 芋道源码
 */
public interface LogRecordConstants {

    // ======================= MES_AUTO_CODE_PART 自动编号段 =======================

    String MES_AUTO_CODE_PART_TYPE = "MES 自动编号段";
    String MES_AUTO_CODE_PART_CREATE_SUB_TYPE = "创建自动编号段";
    String MES_AUTO_CODE_PART_CREATE_SUCCESS = "创建了自动编号段，编号【{{#partId}}】";
    String MES_AUTO_CODE_PART_UPDATE_SUB_TYPE = "更新自动编号段";
    String MES_AUTO_CODE_PART_UPDATE_SUCCESS = "更新了自动编号段【{{#updateReqVO.id}}】";
    String MES_AUTO_CODE_PART_DELETE_SUB_TYPE = "删除自动编号段";
    String MES_AUTO_CODE_PART_DELETE_SUCCESS = "删除了自动编号段【{{#id}}】";

    // ======================= MES_AUTO_CODE_RULE 自动编号规则 =======================

    String MES_AUTO_CODE_RULE_TYPE = "MES 自动编号规则";
    String MES_AUTO_CODE_RULE_CREATE_SUB_TYPE = "创建自动编号规则";
    String MES_AUTO_CODE_RULE_CREATE_SUCCESS = "创建了自动编号规则，编号【{{#ruleId}}】";
    String MES_AUTO_CODE_RULE_UPDATE_SUB_TYPE = "更新自动编号规则";
    String MES_AUTO_CODE_RULE_UPDATE_SUCCESS = "更新了自动编号规则【{{#updateReqVO.id}}】";
    String MES_AUTO_CODE_RULE_DELETE_SUB_TYPE = "删除自动编号规则";
    String MES_AUTO_CODE_RULE_DELETE_SUCCESS = "删除了自动编号规则【{{#id}}】";

    // ======================= MES_CLIENT 客户 =======================

    String MES_CLIENT_TYPE = "MES 客户";
    String MES_CLIENT_CREATE_SUB_TYPE = "创建客户";
    String MES_CLIENT_CREATE_SUCCESS = "创建了客户，编号【{{#clientId}}】";
    String MES_CLIENT_UPDATE_SUB_TYPE = "更新客户";
    String MES_CLIENT_UPDATE_SUCCESS = "更新了客户【{{#updateReqVO.id}}】";
    String MES_CLIENT_DELETE_SUB_TYPE = "删除客户";
    String MES_CLIENT_DELETE_SUCCESS = "删除了客户【{{#id}}】";

    // ======================= MES_ITEM 物料 =======================

    String MES_ITEM_TYPE = "MES 物料";
    String MES_ITEM_CREATE_SUB_TYPE = "创建物料";
    String MES_ITEM_CREATE_SUCCESS = "创建了物料，编号【{{#itemId}}】";
    String MES_ITEM_UPDATE_SUB_TYPE = "更新物料";
    String MES_ITEM_UPDATE_SUCCESS = "更新了物料【{{#updateReqVO.id}}】";
    String MES_ITEM_DELETE_SUB_TYPE = "删除物料";
    String MES_ITEM_DELETE_SUCCESS = "删除了物料【{{#id}}】";

    // ======================= MES_ITEM_TYPE 物料类型 =======================

    String MES_ITEM_TYPE_TYPE = "MES 物料类型";
    String MES_ITEM_TYPE_CREATE_SUB_TYPE = "创建物料类型";
    String MES_ITEM_TYPE_CREATE_SUCCESS = "创建了物料类型，编号【{{#typeId}}】";
    String MES_ITEM_TYPE_UPDATE_SUB_TYPE = "更新物料类型";
    String MES_ITEM_TYPE_UPDATE_SUCCESS = "更新了物料类型【{{#updateReqVO.id}}】";
    String MES_ITEM_TYPE_DELETE_SUB_TYPE = "删除物料类型";
    String MES_ITEM_TYPE_DELETE_SUCCESS = "删除了物料类型【{{#id}}】";

    // ======================= MES_PRODUCT_BOM 产品BOM =======================

    String MES_PRODUCT_BOM_TYPE = "MES 产品BOM";
    String MES_PRODUCT_BOM_CREATE_SUB_TYPE = "创建产品BOM";
    String MES_PRODUCT_BOM_CREATE_SUCCESS = "创建了产品BOM，编号【{{#bomId}}】";
    String MES_PRODUCT_BOM_UPDATE_SUB_TYPE = "更新产品BOM";
    String MES_PRODUCT_BOM_UPDATE_SUCCESS = "更新了产品BOM【{{#updateReqVO.id}}】";
    String MES_PRODUCT_BOM_DELETE_SUB_TYPE = "删除产品BOM";
    String MES_PRODUCT_BOM_DELETE_SUCCESS = "删除了产品BOM【{{#id}}】";

    // ======================= MES_PRODUCT_SIP 产品SIP =======================

    String MES_PRODUCT_SIP_TYPE = "MES 产品SIP";
    String MES_PRODUCT_SIP_CREATE_SUB_TYPE = "创建产品SIP";
    String MES_PRODUCT_SIP_CREATE_SUCCESS = "创建了产品SIP，编号【{{#sipId}}】";
    String MES_PRODUCT_SIP_UPDATE_SUB_TYPE = "更新产品SIP";
    String MES_PRODUCT_SIP_UPDATE_SUCCESS = "更新了产品SIP【{{#updateReqVO.id}}】";
    String MES_PRODUCT_SIP_DELETE_SUB_TYPE = "删除产品SIP";
    String MES_PRODUCT_SIP_DELETE_SUCCESS = "删除了产品SIP【{{#id}}】";

    // ======================= MES_PRODUCT_SOP 产品SOP =======================

    String MES_PRODUCT_SOP_TYPE = "MES 产品SOP";
    String MES_PRODUCT_SOP_CREATE_SUB_TYPE = "创建产品SOP";
    String MES_PRODUCT_SOP_CREATE_SUCCESS = "创建了产品SOP，编号【{{#sopId}}】";
    String MES_PRODUCT_SOP_UPDATE_SUB_TYPE = "更新产品SOP";
    String MES_PRODUCT_SOP_UPDATE_SUCCESS = "更新了产品SOP【{{#updateReqVO.id}}】";
    String MES_PRODUCT_SOP_DELETE_SUB_TYPE = "删除产品SOP";
    String MES_PRODUCT_SOP_DELETE_SUCCESS = "删除了产品SOP【{{#id}}】";

    // ======================= MES_UNIT_MEASURE 计量单位 =======================

    String MES_UNIT_MEASURE_TYPE = "MES 计量单位";
    String MES_UNIT_MEASURE_CREATE_SUB_TYPE = "创建计量单位";
    String MES_UNIT_MEASURE_CREATE_SUCCESS = "创建了计量单位，编号【{{#unitId}}】";
    String MES_UNIT_MEASURE_UPDATE_SUB_TYPE = "更新计量单位";
    String MES_UNIT_MEASURE_UPDATE_SUCCESS = "更新了计量单位【{{#updateReqVO.id}}】";
    String MES_UNIT_MEASURE_DELETE_SUB_TYPE = "删除计量单位";
    String MES_UNIT_MEASURE_DELETE_SUCCESS = "删除了计量单位【{{#id}}】";

    // ======================= MES_VENDOR 供应商 =======================

    String MES_VENDOR_TYPE = "MES 供应商";
    String MES_VENDOR_CREATE_SUB_TYPE = "创建供应商";
    String MES_VENDOR_CREATE_SUCCESS = "创建了供应商，编号【{{#vendorId}}】";
    String MES_VENDOR_UPDATE_SUB_TYPE = "更新供应商";
    String MES_VENDOR_UPDATE_SUCCESS = "更新了供应商【{{#updateReqVO.id}}】";
    String MES_VENDOR_DELETE_SUB_TYPE = "删除供应商";
    String MES_VENDOR_DELETE_SUCCESS = "删除了供应商【{{#id}}】";

    // ======================= MES_WORKSHOP 车间 =======================

    String MES_WORKSHOP_TYPE = "MES 车间";
    String MES_WORKSHOP_CREATE_SUB_TYPE = "创建车间";
    String MES_WORKSHOP_CREATE_SUCCESS = "创建了车间，编号【{{#workshopId}}】";
    String MES_WORKSHOP_UPDATE_SUB_TYPE = "更新车间";
    String MES_WORKSHOP_UPDATE_SUCCESS = "更新了车间【{{#updateReqVO.id}}】";
    String MES_WORKSHOP_DELETE_SUB_TYPE = "删除车间";
    String MES_WORKSHOP_DELETE_SUCCESS = "删除了车间【{{#id}}】";

    // ======================= MES_WORKSTATION 工作站 =======================

    String MES_WORKSTATION_TYPE = "MES 工作站";
    String MES_WORKSTATION_CREATE_SUB_TYPE = "创建工作站";
    String MES_WORKSTATION_CREATE_SUCCESS = "创建了工作站，编号【{{#workstationId}}】";
    String MES_WORKSTATION_UPDATE_SUB_TYPE = "更新工作站";
    String MES_WORKSTATION_UPDATE_SUCCESS = "更新了工作站【{{#updateReqVO.id}}】";
    String MES_WORKSTATION_DELETE_SUB_TYPE = "删除工作站";
    String MES_WORKSTATION_DELETE_SUCCESS = "删除了工作站【{{#id}}】";

    // ======================= MES_WORKSTATION_MACHINE 工作站设备 =======================

    String MES_WORKSTATION_MACHINE_TYPE = "MES 工作站设备";
    String MES_WORKSTATION_MACHINE_CREATE_SUB_TYPE = "创建工作站设备";
    String MES_WORKSTATION_MACHINE_CREATE_SUCCESS = "创建了工作站设备，编号【{{#machineId}}】";
    String MES_WORKSTATION_MACHINE_UPDATE_SUB_TYPE = "更新工作站设备";
    String MES_WORKSTATION_MACHINE_UPDATE_SUCCESS = "更新了工作站设备【{{#updateReqVO.id}}】";
    String MES_WORKSTATION_MACHINE_DELETE_SUB_TYPE = "删除工作站设备";
    String MES_WORKSTATION_MACHINE_DELETE_SUCCESS = "删除了工作站设备【{{#id}}】";

    // ======================= MES_WORKSTATION_TOOL 工作站工具 =======================

    String MES_WORKSTATION_TOOL_TYPE = "MES 工作站工具";
    String MES_WORKSTATION_TOOL_CREATE_SUB_TYPE = "创建工作站工具";
    String MES_WORKSTATION_TOOL_CREATE_SUCCESS = "创建了工作站工具，编号【{{#toolId}}】";
    String MES_WORKSTATION_TOOL_UPDATE_SUB_TYPE = "更新工作站工具";
    String MES_WORKSTATION_TOOL_UPDATE_SUCCESS = "更新了工作站工具【{{#updateReqVO.id}}】";
    String MES_WORKSTATION_TOOL_DELETE_SUB_TYPE = "删除工作站工具";
    String MES_WORKSTATION_TOOL_DELETE_SUCCESS = "删除了工作站工具【{{#id}}】";

    // ======================= MES_WORKSTATION_WORKER 工作站人员 =======================

    String MES_WORKSTATION_WORKER_TYPE = "MES 工作站人员";
    String MES_WORKSTATION_WORKER_CREATE_SUB_TYPE = "创建工作站人员";
    String MES_WORKSTATION_WORKER_CREATE_SUCCESS = "创建了工作站人员，编号【{{#workerId}}】";
    String MES_WORKSTATION_WORKER_UPDATE_SUB_TYPE = "更新工作站人员";
    String MES_WORKSTATION_WORKER_UPDATE_SUCCESS = "更新了工作站人员【{{#updateReqVO.id}}】";
    String MES_WORKSTATION_WORKER_DELETE_SUB_TYPE = "删除工作站人员";
    String MES_WORKSTATION_WORKER_DELETE_SUCCESS = "删除了工作站人员【{{#id}}】";

    String MES_ITEM_STATUS_SUB_TYPE = "更新物料状态";
    String MES_ITEM_STATUS_SUCCESS = "把物料【{{#id}}】的状态改为 {{#status}}";

    String MES_CLIENT_IMPORT_SUB_TYPE = "导入客户";
    String MES_CLIENT_IMPORT_SUCCESS = "导入了 {{#importCount}} 条客户记录";

    String MES_ITEM_IMPORT_SUB_TYPE = "导入物料";
    String MES_ITEM_IMPORT_SUCCESS = "导入了 {{#importCount}} 条物料记录";

    String MES_VENDOR_IMPORT_SUB_TYPE = "导入供应商";
    String MES_VENDOR_IMPORT_SUCCESS = "导入了 {{#importCount}} 条供应商记录";

    // ======================= MES_ITEM_BATCH_CONFIG 物料批次配置 =======================

    String MES_ITEM_BATCH_CONFIG_TYPE = "MES 物料批次配置";
    String MES_ITEM_BATCH_CONFIG_SAVE_SUB_TYPE = "保存物料批次配置";
    String MES_ITEM_BATCH_CONFIG_SAVE_SUCCESS = "保存了物料【{{#saveReqVO.itemId}}】的批次配置";

    // ======================= MES_WM_ARRIVAL_NOTICE 到货通知 =======================

    String MES_WM_ARRIVAL_NOTICE_TYPE = "MES 到货通知";
    String MES_WM_ARRIVAL_NOTICE_CREATE_SUB_TYPE = "创建到货通知";
    String MES_WM_ARRIVAL_NOTICE_CREATE_SUCCESS = "创建了到货通知【{{#noticeId}}】";
    String MES_WM_ARRIVAL_NOTICE_UPDATE_SUB_TYPE = "更新到货通知";
    String MES_WM_ARRIVAL_NOTICE_UPDATE_SUCCESS = "更新了到货通知【{{#updateReqVO.id}}】";
    String MES_WM_ARRIVAL_NOTICE_DELETE_SUB_TYPE = "删除到货通知";
    String MES_WM_ARRIVAL_NOTICE_DELETE_SUCCESS = "删除了到货通知【{{#id}}】";
    String MES_WM_ARRIVAL_NOTICE_SUBMIT_SUB_TYPE = "提交到货通知";
    String MES_WM_ARRIVAL_NOTICE_SUBMIT_SUCCESS = "提交了到货通知【{{#id}}】";

    // ======================= MES_WM_ARRIVAL_NOTICE_LINE 到货通知行 =======================

    String MES_WM_ARRIVAL_NOTICE_LINE_TYPE = "MES 到货通知行";
    String MES_WM_ARRIVAL_NOTICE_LINE_CREATE_SUB_TYPE = "创建到货通知行";
    String MES_WM_ARRIVAL_NOTICE_LINE_CREATE_SUCCESS = "创建了到货通知行【{{#lineId}}】";
    String MES_WM_ARRIVAL_NOTICE_LINE_UPDATE_SUB_TYPE = "更新到货通知行";
    String MES_WM_ARRIVAL_NOTICE_LINE_UPDATE_SUCCESS = "更新了到货通知行【{{#updateReqVO.id}}】";
    String MES_WM_ARRIVAL_NOTICE_LINE_DELETE_SUB_TYPE = "删除到货通知行";
    String MES_WM_ARRIVAL_NOTICE_LINE_DELETE_SUCCESS = "删除了到货通知行【{{#id}}】";

    // ======================= MES_WM_ITEM_RECEIPT 采购入库 =======================

    String MES_WM_ITEM_RECEIPT_TYPE = "MES 采购入库";
    String MES_WM_ITEM_RECEIPT_CREATE_SUB_TYPE = "创建采购入库";
    String MES_WM_ITEM_RECEIPT_CREATE_SUCCESS = "创建了采购入库【{{#receiptId}}】";
    String MES_WM_ITEM_RECEIPT_UPDATE_SUB_TYPE = "更新采购入库";
    String MES_WM_ITEM_RECEIPT_UPDATE_SUCCESS = "更新了采购入库【{{#updateReqVO.id}}】";
    String MES_WM_ITEM_RECEIPT_DELETE_SUB_TYPE = "删除采购入库";
    String MES_WM_ITEM_RECEIPT_DELETE_SUCCESS = "删除了采购入库【{{#id}}】";
    String MES_WM_ITEM_RECEIPT_SUBMIT_SUB_TYPE = "提交采购入库";
    String MES_WM_ITEM_RECEIPT_SUBMIT_SUCCESS = "提交了采购入库【{{#id}}】";
    String MES_WM_ITEM_RECEIPT_STOCK_SUB_TYPE = "执行采购入库";
    String MES_WM_ITEM_RECEIPT_STOCK_SUCCESS = "执行了采购入库【{{#id}}】的上架";
    String MES_WM_ITEM_RECEIPT_FINISH_SUB_TYPE = "完成采购入库";
    String MES_WM_ITEM_RECEIPT_FINISH_SUCCESS = "完成了采购入库【{{#id}}】";
    String MES_WM_ITEM_RECEIPT_CANCEL_SUB_TYPE = "取消采购入库";
    String MES_WM_ITEM_RECEIPT_CANCEL_SUCCESS = "取消了采购入库【{{#id}}】";

    // ======================= MES_WM_ITEM_RECEIPT_DETAIL 采购入库明细 =======================

    String MES_WM_ITEM_RECEIPT_DETAIL_TYPE = "MES 采购入库明细";
    String MES_WM_ITEM_RECEIPT_DETAIL_CREATE_SUB_TYPE = "创建采购入库明细";
    String MES_WM_ITEM_RECEIPT_DETAIL_CREATE_SUCCESS = "创建了采购入库明细【{{#detailId}}】";
    String MES_WM_ITEM_RECEIPT_DETAIL_UPDATE_SUB_TYPE = "更新采购入库明细";
    String MES_WM_ITEM_RECEIPT_DETAIL_UPDATE_SUCCESS = "更新了采购入库明细【{{#updateReqVO.id}}】";
    String MES_WM_ITEM_RECEIPT_DETAIL_DELETE_SUB_TYPE = "删除采购入库明细";
    String MES_WM_ITEM_RECEIPT_DETAIL_DELETE_SUCCESS = "删除了采购入库明细【{{#id}}】";

    // ======================= MES_WM_ITEM_RECEIPT_LINE 采购入库行 =======================

    String MES_WM_ITEM_RECEIPT_LINE_TYPE = "MES 采购入库行";
    String MES_WM_ITEM_RECEIPT_LINE_CREATE_SUB_TYPE = "创建采购入库行";
    String MES_WM_ITEM_RECEIPT_LINE_CREATE_SUCCESS = "创建了采购入库行【{{#lineId}}】";
    String MES_WM_ITEM_RECEIPT_LINE_UPDATE_SUB_TYPE = "更新采购入库行";
    String MES_WM_ITEM_RECEIPT_LINE_UPDATE_SUCCESS = "更新了采购入库行【{{#updateReqVO.id}}】";
    String MES_WM_ITEM_RECEIPT_LINE_DELETE_SUB_TYPE = "删除采购入库行";
    String MES_WM_ITEM_RECEIPT_LINE_DELETE_SUCCESS = "删除了采购入库行【{{#id}}】";

    // ======================= MES_WM_PRODUCT_ISSUE 领料出库 =======================

    String MES_WM_PRODUCT_ISSUE_TYPE = "MES 领料出库";
    String MES_WM_PRODUCT_ISSUE_CREATE_SUB_TYPE = "创建领料出库";
    String MES_WM_PRODUCT_ISSUE_CREATE_SUCCESS = "创建了领料出库【{{#issueId}}】";
    String MES_WM_PRODUCT_ISSUE_UPDATE_SUB_TYPE = "更新领料出库";
    String MES_WM_PRODUCT_ISSUE_UPDATE_SUCCESS = "更新了领料出库【{{#updateReqVO.id}}】";
    String MES_WM_PRODUCT_ISSUE_DELETE_SUB_TYPE = "删除领料出库";
    String MES_WM_PRODUCT_ISSUE_DELETE_SUCCESS = "删除了领料出库【{{#id}}】";
    String MES_WM_PRODUCT_ISSUE_SUBMIT_SUB_TYPE = "提交领料出库";
    String MES_WM_PRODUCT_ISSUE_SUBMIT_SUCCESS = "提交了领料出库【{{#id}}】";
    String MES_WM_PRODUCT_ISSUE_STOCK_SUB_TYPE = "执行领料出库";
    String MES_WM_PRODUCT_ISSUE_STOCK_SUCCESS = "执行了领料出库【{{#id}}】的上架";
    String MES_WM_PRODUCT_ISSUE_FINISH_SUB_TYPE = "完成领料出库";
    String MES_WM_PRODUCT_ISSUE_FINISH_SUCCESS = "完成了领料出库【{{#id}}】";
    String MES_WM_PRODUCT_ISSUE_CANCEL_SUB_TYPE = "取消领料出库";
    String MES_WM_PRODUCT_ISSUE_CANCEL_SUCCESS = "取消了领料出库【{{#id}}】";

    // ======================= MES_WM_PRODUCT_ISSUE_DETAIL 领料出库明细 =======================

    String MES_WM_PRODUCT_ISSUE_DETAIL_TYPE = "MES 领料出库明细";
    String MES_WM_PRODUCT_ISSUE_DETAIL_CREATE_SUB_TYPE = "创建领料出库明细";
    String MES_WM_PRODUCT_ISSUE_DETAIL_CREATE_SUCCESS = "创建了领料出库明细【{{#detailId}}】";
    String MES_WM_PRODUCT_ISSUE_DETAIL_UPDATE_SUB_TYPE = "更新领料出库明细";
    String MES_WM_PRODUCT_ISSUE_DETAIL_UPDATE_SUCCESS = "更新了领料出库明细【{{#updateReqVO.id}}】";
    String MES_WM_PRODUCT_ISSUE_DETAIL_DELETE_SUB_TYPE = "删除领料出库明细";
    String MES_WM_PRODUCT_ISSUE_DETAIL_DELETE_SUCCESS = "删除了领料出库明细【{{#id}}】";

    // ======================= MES_WM_PRODUCT_ISSUE_LINE 领料出库行 =======================

    String MES_WM_PRODUCT_ISSUE_LINE_TYPE = "MES 领料出库行";
    String MES_WM_PRODUCT_ISSUE_LINE_CREATE_SUB_TYPE = "创建领料出库行";
    String MES_WM_PRODUCT_ISSUE_LINE_CREATE_SUCCESS = "创建了领料出库行【{{#lineId}}】";
    String MES_WM_PRODUCT_ISSUE_LINE_UPDATE_SUB_TYPE = "更新领料出库行";
    String MES_WM_PRODUCT_ISSUE_LINE_UPDATE_SUCCESS = "更新了领料出库行【{{#updateReqVO.id}}】";
    String MES_WM_PRODUCT_ISSUE_LINE_DELETE_SUB_TYPE = "删除领料出库行";
    String MES_WM_PRODUCT_ISSUE_LINE_DELETE_SUCCESS = "删除了领料出库行【{{#id}}】";

    // ======================= MES_WM_MISC_ISSUE 杂项出库 =======================

    String MES_WM_MISC_ISSUE_TYPE = "MES 杂项出库";
    String MES_WM_MISC_ISSUE_CREATE_SUB_TYPE = "创建杂项出库";
    String MES_WM_MISC_ISSUE_CREATE_SUCCESS = "创建了杂项出库【{{#issueId}}】";
    String MES_WM_MISC_ISSUE_UPDATE_SUB_TYPE = "更新杂项出库";
    String MES_WM_MISC_ISSUE_UPDATE_SUCCESS = "更新了杂项出库【{{#updateReqVO.id}}】";
    String MES_WM_MISC_ISSUE_DELETE_SUB_TYPE = "删除杂项出库";
    String MES_WM_MISC_ISSUE_DELETE_SUCCESS = "删除了杂项出库【{{#id}}】";
    String MES_WM_MISC_ISSUE_SUBMIT_SUB_TYPE = "提交杂项出库";
    String MES_WM_MISC_ISSUE_SUBMIT_SUCCESS = "提交了杂项出库【{{#id}}】";
    String MES_WM_MISC_ISSUE_FINISH_SUB_TYPE = "完成杂项出库";
    String MES_WM_MISC_ISSUE_FINISH_SUCCESS = "完成了杂项出库【{{#id}}】";
    String MES_WM_MISC_ISSUE_CANCEL_SUB_TYPE = "取消杂项出库";
    String MES_WM_MISC_ISSUE_CANCEL_SUCCESS = "取消了杂项出库【{{#id}}】";

    // ======================= MES_WM_MISC_ISSUE_LINE 杂项出库行 =======================

    String MES_WM_MISC_ISSUE_LINE_TYPE = "MES 杂项出库行";
    String MES_WM_MISC_ISSUE_LINE_CREATE_SUB_TYPE = "创建杂项出库行";
    String MES_WM_MISC_ISSUE_LINE_CREATE_SUCCESS = "创建了杂项出库行【{{#lineId}}】";
    String MES_WM_MISC_ISSUE_LINE_UPDATE_SUB_TYPE = "更新杂项出库行";
    String MES_WM_MISC_ISSUE_LINE_UPDATE_SUCCESS = "更新了杂项出库行【{{#updateReqVO.id}}】";
    String MES_WM_MISC_ISSUE_LINE_DELETE_SUB_TYPE = "删除杂项出库行";
    String MES_WM_MISC_ISSUE_LINE_DELETE_SUCCESS = "删除了杂项出库行【{{#id}}】";

    // ======================= MES_WM_MISC_RECEIPT 杂项入库 =======================

    String MES_WM_MISC_RECEIPT_TYPE = "MES 杂项入库";
    String MES_WM_MISC_RECEIPT_CREATE_SUB_TYPE = "创建杂项入库";
    String MES_WM_MISC_RECEIPT_CREATE_SUCCESS = "创建了杂项入库【{{#receiptId}}】";
    String MES_WM_MISC_RECEIPT_UPDATE_SUB_TYPE = "更新杂项入库";
    String MES_WM_MISC_RECEIPT_UPDATE_SUCCESS = "更新了杂项入库【{{#updateReqVO.id}}】";
    String MES_WM_MISC_RECEIPT_DELETE_SUB_TYPE = "删除杂项入库";
    String MES_WM_MISC_RECEIPT_DELETE_SUCCESS = "删除了杂项入库【{{#id}}】";
    String MES_WM_MISC_RECEIPT_SUBMIT_SUB_TYPE = "提交杂项入库";
    String MES_WM_MISC_RECEIPT_SUBMIT_SUCCESS = "提交了杂项入库【{{#id}}】";
    String MES_WM_MISC_RECEIPT_FINISH_SUB_TYPE = "完成杂项入库";
    String MES_WM_MISC_RECEIPT_FINISH_SUCCESS = "完成了杂项入库【{{#id}}】";
    String MES_WM_MISC_RECEIPT_CANCEL_SUB_TYPE = "取消杂项入库";
    String MES_WM_MISC_RECEIPT_CANCEL_SUCCESS = "取消了杂项入库【{{#id}}】";

    // ======================= MES_WM_MISC_RECEIPT_LINE 杂项入库行 =======================

    String MES_WM_MISC_RECEIPT_LINE_TYPE = "MES 杂项入库行";
    String MES_WM_MISC_RECEIPT_LINE_CREATE_SUB_TYPE = "创建杂项入库行";
    String MES_WM_MISC_RECEIPT_LINE_CREATE_SUCCESS = "创建了杂项入库行【{{#lineId}}】";
    String MES_WM_MISC_RECEIPT_LINE_UPDATE_SUB_TYPE = "更新杂项入库行";
    String MES_WM_MISC_RECEIPT_LINE_UPDATE_SUCCESS = "更新了杂项入库行【{{#updateReqVO.id}}】";
    String MES_WM_MISC_RECEIPT_LINE_DELETE_SUB_TYPE = "删除杂项入库行";
    String MES_WM_MISC_RECEIPT_LINE_DELETE_SUCCESS = "删除了杂项入库行【{{#id}}】";

    // ======================= MES_WM_PRODUCT_RECEIPT 产品收货 =======================

    String MES_WM_PRODUCT_RECEIPT_TYPE = "MES 产品收货";
    String MES_WM_PRODUCT_RECEIPT_CREATE_SUB_TYPE = "创建产品收货单";
    String MES_WM_PRODUCT_RECEIPT_CREATE_SUCCESS = "创建了产品收货单【{{#receiptId}}】";
    String MES_WM_PRODUCT_RECEIPT_UPDATE_SUB_TYPE = "更新产品收货单";
    String MES_WM_PRODUCT_RECEIPT_UPDATE_SUCCESS = "更新了产品收货单【{{#updateReqVO.id}}】";
    String MES_WM_PRODUCT_RECEIPT_DELETE_SUB_TYPE = "删除产品收货单";
    String MES_WM_PRODUCT_RECEIPT_DELETE_SUCCESS = "删除了产品收货单【{{#id}}】";
    String MES_WM_PRODUCT_RECEIPT_SUBMIT_SUB_TYPE = "提交产品收货单";
    String MES_WM_PRODUCT_RECEIPT_SUBMIT_SUCCESS = "提交了产品收货单【{{#id}}】";
    String MES_WM_PRODUCT_RECEIPT_STOCK_SUB_TYPE = "执行产品收货上架";
    String MES_WM_PRODUCT_RECEIPT_STOCK_SUCCESS = "执行了产品收货单【{{#id}}】的上架";
    String MES_WM_PRODUCT_RECEIPT_FINISH_SUB_TYPE = "完成产品收货";
    String MES_WM_PRODUCT_RECEIPT_FINISH_SUCCESS = "完成了产品收货单【{{#id}}】的入库";
    String MES_WM_PRODUCT_RECEIPT_CANCEL_SUB_TYPE = "取消产品收货单";
    String MES_WM_PRODUCT_RECEIPT_CANCEL_SUCCESS = "取消了产品收货单【{{#id}}】";

    // ======================= MES_WM_PRODUCT_RECEIPT_DETAIL 产品收货明细 =======================

    String MES_WM_PRODUCT_RECEIPT_DETAIL_TYPE = "MES 产品收货明细";
    String MES_WM_PRODUCT_RECEIPT_DETAIL_CREATE_SUB_TYPE = "创建产品收货明细";
    String MES_WM_PRODUCT_RECEIPT_DETAIL_CREATE_SUCCESS = "创建了产品收货明细【{{#detailId}}】";
    String MES_WM_PRODUCT_RECEIPT_DETAIL_UPDATE_SUB_TYPE = "更新产品收货明细";
    String MES_WM_PRODUCT_RECEIPT_DETAIL_UPDATE_SUCCESS = "更新了产品收货明细【{{#updateReqVO.id}}】";
    String MES_WM_PRODUCT_RECEIPT_DETAIL_DELETE_SUB_TYPE = "删除产品收货明细";
    String MES_WM_PRODUCT_RECEIPT_DETAIL_DELETE_SUCCESS = "删除了产品收货明细【{{#id}}】";

    // ======================= MES_WM_PRODUCT_RECEIPT_LINE 产品收货行 =======================

    String MES_WM_PRODUCT_RECEIPT_LINE_TYPE = "MES 产品收货行";
    String MES_WM_PRODUCT_RECEIPT_LINE_CREATE_SUB_TYPE = "创建产品收货行";
    String MES_WM_PRODUCT_RECEIPT_LINE_CREATE_SUCCESS = "创建了产品收货行【{{#lineId}}】";
    String MES_WM_PRODUCT_RECEIPT_LINE_UPDATE_SUB_TYPE = "更新产品收货行";
    String MES_WM_PRODUCT_RECEIPT_LINE_UPDATE_SUCCESS = "更新了产品收货行【{{#updateReqVO.id}}】";
    String MES_WM_PRODUCT_RECEIPT_LINE_DELETE_SUB_TYPE = "删除产品收货行";
    String MES_WM_PRODUCT_RECEIPT_LINE_DELETE_SUCCESS = "删除了产品收货行【{{#id}}】";

    // ======================= MES_WM_OUTSOURCE_ISSUE 外协发料 =======================

    String MES_WM_OUTSOURCE_ISSUE_TYPE = "MES 外协发料";
    String MES_WM_OUTSOURCE_ISSUE_CREATE_SUB_TYPE = "创建外协发料单";
    String MES_WM_OUTSOURCE_ISSUE_CREATE_SUCCESS = "创建了外协发料单【{{#issueId}}】";
    String MES_WM_OUTSOURCE_ISSUE_UPDATE_SUB_TYPE = "更新外协发料单";
    String MES_WM_OUTSOURCE_ISSUE_UPDATE_SUCCESS = "更新了外协发料单【{{#updateReqVO.id}}】";
    String MES_WM_OUTSOURCE_ISSUE_DELETE_SUB_TYPE = "删除外协发料单";
    String MES_WM_OUTSOURCE_ISSUE_DELETE_SUCCESS = "删除了外协发料单【{{#id}}】";
    String MES_WM_OUTSOURCE_ISSUE_SUBMIT_SUB_TYPE = "提交外协发料单";
    String MES_WM_OUTSOURCE_ISSUE_SUBMIT_SUCCESS = "提交了外协发料单【{{#id}}】";
    String MES_WM_OUTSOURCE_ISSUE_STOCK_SUB_TYPE = "执行外协发料拣货";
    String MES_WM_OUTSOURCE_ISSUE_STOCK_SUCCESS = "执行了外协发料单【{{#id}}】的拣货";
    String MES_WM_OUTSOURCE_ISSUE_FINISH_SUB_TYPE = "完成外协发料出库";
    String MES_WM_OUTSOURCE_ISSUE_FINISH_SUCCESS = "完成了外协发料单【{{#id}}】的出库";
    String MES_WM_OUTSOURCE_ISSUE_CANCEL_SUB_TYPE = "取消外协发料单";
    String MES_WM_OUTSOURCE_ISSUE_CANCEL_SUCCESS = "取消了外协发料单【{{#id}}】";

    // ======================= MES_WM_OUTSOURCE_ISSUE_DETAIL 外协发料明细 =======================

    String MES_WM_OUTSOURCE_ISSUE_DETAIL_TYPE = "MES 外协发料明细";
    String MES_WM_OUTSOURCE_ISSUE_DETAIL_CREATE_SUB_TYPE = "创建外协发料明细";
    String MES_WM_OUTSOURCE_ISSUE_DETAIL_CREATE_SUCCESS = "创建了外协发料明细【{{#detailId}}】";
    String MES_WM_OUTSOURCE_ISSUE_DETAIL_UPDATE_SUB_TYPE = "更新外协发料明细";
    String MES_WM_OUTSOURCE_ISSUE_DETAIL_UPDATE_SUCCESS = "更新了外协发料明细【{{#updateReqVO.id}}】";
    String MES_WM_OUTSOURCE_ISSUE_DETAIL_DELETE_SUB_TYPE = "删除外协发料明细";
    String MES_WM_OUTSOURCE_ISSUE_DETAIL_DELETE_SUCCESS = "删除了外协发料明细【{{#id}}】";

    // ======================= MES_WM_OUTSOURCE_ISSUE_LINE 外协发料行 =======================

    String MES_WM_OUTSOURCE_ISSUE_LINE_TYPE = "MES 外协发料行";
    String MES_WM_OUTSOURCE_ISSUE_LINE_CREATE_SUB_TYPE = "创建外协发料行";
    String MES_WM_OUTSOURCE_ISSUE_LINE_CREATE_SUCCESS = "创建了外协发料行【{{#lineId}}】";
    String MES_WM_OUTSOURCE_ISSUE_LINE_UPDATE_SUB_TYPE = "更新外协发料行";
    String MES_WM_OUTSOURCE_ISSUE_LINE_UPDATE_SUCCESS = "更新了外协发料行【{{#updateReqVO.id}}】";
    String MES_WM_OUTSOURCE_ISSUE_LINE_DELETE_SUB_TYPE = "删除外协发料行";
    String MES_WM_OUTSOURCE_ISSUE_LINE_DELETE_SUCCESS = "删除了外协发料行【{{#id}}】";

    // ======================= MES_WM_OUTSOURCE_RECEIPT 外协入库 =======================

    String MES_WM_OUTSOURCE_RECEIPT_TYPE = "MES 外协入库";
    String MES_WM_OUTSOURCE_RECEIPT_CREATE_SUB_TYPE = "创建外协入库单";
    String MES_WM_OUTSOURCE_RECEIPT_CREATE_SUCCESS = "创建了外协入库单【{{#receiptId}}】";
    String MES_WM_OUTSOURCE_RECEIPT_UPDATE_SUB_TYPE = "更新外协入库单";
    String MES_WM_OUTSOURCE_RECEIPT_UPDATE_SUCCESS = "更新了外协入库单【{{#updateReqVO.id}}】";
    String MES_WM_OUTSOURCE_RECEIPT_DELETE_SUB_TYPE = "删除外协入库单";
    String MES_WM_OUTSOURCE_RECEIPT_DELETE_SUCCESS = "删除了外协入库单【{{#id}}】";
    String MES_WM_OUTSOURCE_RECEIPT_SUBMIT_SUB_TYPE = "提交外协入库单";
    String MES_WM_OUTSOURCE_RECEIPT_SUBMIT_SUCCESS = "提交了外协入库单【{{#id}}】";
    String MES_WM_OUTSOURCE_RECEIPT_STOCK_SUB_TYPE = "执行外协入库上架";
    String MES_WM_OUTSOURCE_RECEIPT_STOCK_SUCCESS = "执行了外协入库单【{{#id}}】的上架";
    String MES_WM_OUTSOURCE_RECEIPT_FINISH_SUB_TYPE = "完成外协入库";
    String MES_WM_OUTSOURCE_RECEIPT_FINISH_SUCCESS = "完成了外协入库单【{{#id}}】的入库";
    String MES_WM_OUTSOURCE_RECEIPT_CANCEL_SUB_TYPE = "取消外协入库单";
    String MES_WM_OUTSOURCE_RECEIPT_CANCEL_SUCCESS = "取消了外协入库单【{{#id}}】";

    // ======================= MES_WM_OUTSOURCE_RECEIPT_DETAIL 外协入库明细 =======================

    String MES_WM_OUTSOURCE_RECEIPT_DETAIL_TYPE = "MES 外协入库明细";
    String MES_WM_OUTSOURCE_RECEIPT_DETAIL_CREATE_SUB_TYPE = "创建外协入库明细";
    String MES_WM_OUTSOURCE_RECEIPT_DETAIL_CREATE_SUCCESS = "创建了外协入库明细【{{#detailId}}】";
    String MES_WM_OUTSOURCE_RECEIPT_DETAIL_UPDATE_SUB_TYPE = "更新外协入库明细";
    String MES_WM_OUTSOURCE_RECEIPT_DETAIL_UPDATE_SUCCESS = "更新了外协入库明细【{{#updateReqVO.id}}】";
    String MES_WM_OUTSOURCE_RECEIPT_DETAIL_DELETE_SUB_TYPE = "删除外协入库明细";
    String MES_WM_OUTSOURCE_RECEIPT_DETAIL_DELETE_SUCCESS = "删除了外协入库明细【{{#id}}】";

    // ======================= MES_WM_OUTSOURCE_RECEIPT_LINE 外协入库行 =======================

    String MES_WM_OUTSOURCE_RECEIPT_LINE_TYPE = "MES 外协入库行";
    String MES_WM_OUTSOURCE_RECEIPT_LINE_CREATE_SUB_TYPE = "创建外协入库行";
    String MES_WM_OUTSOURCE_RECEIPT_LINE_CREATE_SUCCESS = "创建了外协入库行【{{#lineId}}】";
    String MES_WM_OUTSOURCE_RECEIPT_LINE_UPDATE_SUB_TYPE = "更新外协入库行";
    String MES_WM_OUTSOURCE_RECEIPT_LINE_UPDATE_SUCCESS = "更新了外协入库行【{{#updateReqVO.id}}】";
    String MES_WM_OUTSOURCE_RECEIPT_LINE_DELETE_SUB_TYPE = "删除外协入库行";
    String MES_WM_OUTSOURCE_RECEIPT_LINE_DELETE_SUCCESS = "删除了外协入库行【{{#id}}】";

    // ======================= MES_WM_RETURN_ISSUE 生产退料 =======================

    String MES_WM_RETURN_ISSUE_TYPE = "MES 生产退料";
    String MES_WM_RETURN_ISSUE_CREATE_SUB_TYPE = "创建生产退料单";
    String MES_WM_RETURN_ISSUE_CREATE_SUCCESS = "创建了生产退料单【{{#returnId}}】";
    String MES_WM_RETURN_ISSUE_UPDATE_SUB_TYPE = "更新生产退料单";
    String MES_WM_RETURN_ISSUE_UPDATE_SUCCESS = "更新了生产退料单【{{#updateReqVO.id}}】";
    String MES_WM_RETURN_ISSUE_DELETE_SUB_TYPE = "删除生产退料单";
    String MES_WM_RETURN_ISSUE_DELETE_SUCCESS = "删除了生产退料单【{{#id}}】";
    String MES_WM_RETURN_ISSUE_SUBMIT_SUB_TYPE = "提交生产退料单";
    String MES_WM_RETURN_ISSUE_SUBMIT_SUCCESS = "提交了生产退料单【{{#id}}】";
    String MES_WM_RETURN_ISSUE_STOCK_SUB_TYPE = "执行生产退料上架";
    String MES_WM_RETURN_ISSUE_STOCK_SUCCESS = "执行了生产退料单【{{#id}}】的上架";
    String MES_WM_RETURN_ISSUE_FINISH_SUB_TYPE = "完成生产退料";
    String MES_WM_RETURN_ISSUE_FINISH_SUCCESS = "完成了生产退料单【{{#id}}】";
    String MES_WM_RETURN_ISSUE_CANCEL_SUB_TYPE = "取消生产退料单";
    String MES_WM_RETURN_ISSUE_CANCEL_SUCCESS = "取消了生产退料单【{{#id}}】";

    // ======================= MES_WM_RETURN_ISSUE_DETAIL 生产退料明细 =======================

    String MES_WM_RETURN_ISSUE_DETAIL_TYPE = "MES 生产退料明细";
    String MES_WM_RETURN_ISSUE_DETAIL_CREATE_SUB_TYPE = "创建生产退料明细";
    String MES_WM_RETURN_ISSUE_DETAIL_CREATE_SUCCESS = "创建了生产退料明细【{{#detailId}}】";
    String MES_WM_RETURN_ISSUE_DETAIL_UPDATE_SUB_TYPE = "更新生产退料明细";
    String MES_WM_RETURN_ISSUE_DETAIL_UPDATE_SUCCESS = "更新了生产退料明细【{{#updateReqVO.id}}】";
    String MES_WM_RETURN_ISSUE_DETAIL_DELETE_SUB_TYPE = "删除生产退料明细";
    String MES_WM_RETURN_ISSUE_DETAIL_DELETE_SUCCESS = "删除了生产退料明细【{{#id}}】";

    // ======================= MES_WM_RETURN_ISSUE_LINE 生产退料行 =======================

    String MES_WM_RETURN_ISSUE_LINE_TYPE = "MES 生产退料行";
    String MES_WM_RETURN_ISSUE_LINE_CREATE_SUB_TYPE = "创建生产退料行";
    String MES_WM_RETURN_ISSUE_LINE_CREATE_SUCCESS = "创建了生产退料行【{{#lineId}}】";
    String MES_WM_RETURN_ISSUE_LINE_UPDATE_SUB_TYPE = "更新生产退料行";
    String MES_WM_RETURN_ISSUE_LINE_UPDATE_SUCCESS = "更新了生产退料行【{{#updateReqVO.id}}】";
    String MES_WM_RETURN_ISSUE_LINE_DELETE_SUB_TYPE = "删除生产退料行";
    String MES_WM_RETURN_ISSUE_LINE_DELETE_SUCCESS = "删除了生产退料行【{{#id}}】";

    // ======================= MES_WM_RETURN_SALES 销售退货 =======================

    String MES_WM_RETURN_SALES_TYPE = "MES 销售退货";
    String MES_WM_RETURN_SALES_CREATE_SUB_TYPE = "创建销售退货单";
    String MES_WM_RETURN_SALES_CREATE_SUCCESS = "创建了销售退货单【{{#returnId}}】";
    String MES_WM_RETURN_SALES_UPDATE_SUB_TYPE = "更新销售退货单";
    String MES_WM_RETURN_SALES_UPDATE_SUCCESS = "更新了销售退货单【{{#updateReqVO.id}}】";
    String MES_WM_RETURN_SALES_DELETE_SUB_TYPE = "删除销售退货单";
    String MES_WM_RETURN_SALES_DELETE_SUCCESS = "删除了销售退货单【{{#id}}】";
    String MES_WM_RETURN_SALES_SUBMIT_SUB_TYPE = "提交销售退货单";
    String MES_WM_RETURN_SALES_SUBMIT_SUCCESS = "提交了销售退货单【{{#id}}】";
    String MES_WM_RETURN_SALES_STOCK_SUB_TYPE = "执行销售退货上架";
    String MES_WM_RETURN_SALES_STOCK_SUCCESS = "执行了销售退货单【{{#id}}】的上架";
    String MES_WM_RETURN_SALES_FINISH_SUB_TYPE = "完成销售退货";
    String MES_WM_RETURN_SALES_FINISH_SUCCESS = "完成了销售退货单【{{#id}}】";
    String MES_WM_RETURN_SALES_CANCEL_SUB_TYPE = "取消销售退货单";
    String MES_WM_RETURN_SALES_CANCEL_SUCCESS = "取消了销售退货单【{{#id}}】";

    // ======================= MES_WM_RETURN_SALES_DETAIL 销售退货明细 =======================

    String MES_WM_RETURN_SALES_DETAIL_TYPE = "MES 销售退货明细";
    String MES_WM_RETURN_SALES_DETAIL_CREATE_SUB_TYPE = "创建销售退货明细";
    String MES_WM_RETURN_SALES_DETAIL_CREATE_SUCCESS = "创建了销售退货明细【{{#detailId}}】";
    String MES_WM_RETURN_SALES_DETAIL_UPDATE_SUB_TYPE = "更新销售退货明细";
    String MES_WM_RETURN_SALES_DETAIL_UPDATE_SUCCESS = "更新了销售退货明细【{{#updateReqVO.id}}】";
    String MES_WM_RETURN_SALES_DETAIL_DELETE_SUB_TYPE = "删除销售退货明细";
    String MES_WM_RETURN_SALES_DETAIL_DELETE_SUCCESS = "删除了销售退货明细【{{#id}}】";

    // ======================= MES_WM_RETURN_SALES_LINE 销售退货行 =======================

    String MES_WM_RETURN_SALES_LINE_TYPE = "MES 销售退货行";
    String MES_WM_RETURN_SALES_LINE_CREATE_SUB_TYPE = "创建销售退货行";
    String MES_WM_RETURN_SALES_LINE_CREATE_SUCCESS = "创建了销售退货行【{{#lineId}}】";
    String MES_WM_RETURN_SALES_LINE_UPDATE_SUB_TYPE = "更新销售退货行";
    String MES_WM_RETURN_SALES_LINE_UPDATE_SUCCESS = "更新了销售退货行【{{#updateReqVO.id}}】";
    String MES_WM_RETURN_SALES_LINE_DELETE_SUB_TYPE = "删除销售退货行";
    String MES_WM_RETURN_SALES_LINE_DELETE_SUCCESS = "删除了销售退货行【{{#id}}】";

    // ======================= MES_WM_RETURN_VENDOR 供应商退货 =======================

    String MES_WM_RETURN_VENDOR_TYPE = "MES 供应商退货";
    String MES_WM_RETURN_VENDOR_CREATE_SUB_TYPE = "创建供应商退货单";
    String MES_WM_RETURN_VENDOR_CREATE_SUCCESS = "创建了供应商退货单【{{#returnId}}】";
    String MES_WM_RETURN_VENDOR_UPDATE_SUB_TYPE = "更新供应商退货单";
    String MES_WM_RETURN_VENDOR_UPDATE_SUCCESS = "更新了供应商退货单【{{#updateReqVO.id}}】";
    String MES_WM_RETURN_VENDOR_DELETE_SUB_TYPE = "删除供应商退货单";
    String MES_WM_RETURN_VENDOR_DELETE_SUCCESS = "删除了供应商退货单【{{#id}}】";
    String MES_WM_RETURN_VENDOR_SUBMIT_SUB_TYPE = "提交供应商退货单";
    String MES_WM_RETURN_VENDOR_SUBMIT_SUCCESS = "提交了供应商退货单【{{#id}}】";
    String MES_WM_RETURN_VENDOR_STOCK_SUB_TYPE = "执行供应商退货拣货";
    String MES_WM_RETURN_VENDOR_STOCK_SUCCESS = "执行了供应商退货单【{{#id}}】的拣货";
    String MES_WM_RETURN_VENDOR_FINISH_SUB_TYPE = "完成供应商退货";
    String MES_WM_RETURN_VENDOR_FINISH_SUCCESS = "完成了供应商退货单【{{#id}}】";
    String MES_WM_RETURN_VENDOR_CANCEL_SUB_TYPE = "取消供应商退货单";
    String MES_WM_RETURN_VENDOR_CANCEL_SUCCESS = "取消了供应商退货单【{{#id}}】";

    // ======================= MES_WM_RETURN_VENDOR_DETAIL 供应商退货明细 =======================

    String MES_WM_RETURN_VENDOR_DETAIL_TYPE = "MES 供应商退货明细";
    String MES_WM_RETURN_VENDOR_DETAIL_CREATE_SUB_TYPE = "创建供应商退货明细";
    String MES_WM_RETURN_VENDOR_DETAIL_CREATE_SUCCESS = "创建了供应商退货明细【{{#detailId}}】";
    String MES_WM_RETURN_VENDOR_DETAIL_UPDATE_SUB_TYPE = "更新供应商退货明细";
    String MES_WM_RETURN_VENDOR_DETAIL_UPDATE_SUCCESS = "更新了供应商退货明细【{{#updateReqVO.id}}】";
    String MES_WM_RETURN_VENDOR_DETAIL_DELETE_SUB_TYPE = "删除供应商退货明细";
    String MES_WM_RETURN_VENDOR_DETAIL_DELETE_SUCCESS = "删除了供应商退货明细【{{#id}}】";

    // ======================= MES_WM_RETURN_VENDOR_LINE 供应商退货行 =======================

    String MES_WM_RETURN_VENDOR_LINE_TYPE = "MES 供应商退货行";
    String MES_WM_RETURN_VENDOR_LINE_CREATE_SUB_TYPE = "创建供应商退货行";
    String MES_WM_RETURN_VENDOR_LINE_CREATE_SUCCESS = "创建了供应商退货行【{{#lineId}}】";
    String MES_WM_RETURN_VENDOR_LINE_UPDATE_SUB_TYPE = "更新供应商退货行";
    String MES_WM_RETURN_VENDOR_LINE_UPDATE_SUCCESS = "更新了供应商退货行【{{#updateReqVO.id}}】";
    String MES_WM_RETURN_VENDOR_LINE_DELETE_SUB_TYPE = "删除供应商退货行";
    String MES_WM_RETURN_VENDOR_LINE_DELETE_SUCCESS = "删除了供应商退货行【{{#id}}】";

    // ======================= MES_WM_STOCK_TAKING_PLAN 盘点方案 =======================

    String MES_WM_STOCK_TAKING_PLAN_TYPE = "MES 盘点方案";
    String MES_WM_STOCK_TAKING_PLAN_CREATE_SUB_TYPE = "创建盘点方案";
    String MES_WM_STOCK_TAKING_PLAN_CREATE_SUCCESS = "创建了盘点方案【{{#planId}}】";
    String MES_WM_STOCK_TAKING_PLAN_UPDATE_SUB_TYPE = "更新盘点方案";
    String MES_WM_STOCK_TAKING_PLAN_UPDATE_SUCCESS = "更新了盘点方案【{{#updateReqVO.id}}】";
    String MES_WM_STOCK_TAKING_PLAN_STATUS_SUB_TYPE = "更新盘点方案状态";
    String MES_WM_STOCK_TAKING_PLAN_STATUS_SUCCESS = "更新了盘点方案【{{#id}}】的状态";
    String MES_WM_STOCK_TAKING_PLAN_DELETE_SUB_TYPE = "删除盘点方案";
    String MES_WM_STOCK_TAKING_PLAN_DELETE_SUCCESS = "删除了盘点方案【{{#id}}】";

    // ======================= MES_WM_STOCK_TAKING_PLAN_PARAM 盘点方案参数 =======================

    String MES_WM_STOCK_TAKING_PLAN_PARAM_TYPE = "MES 盘点方案参数";
    String MES_WM_STOCK_TAKING_PLAN_PARAM_CREATE_SUB_TYPE = "创建盘点方案参数";
    String MES_WM_STOCK_TAKING_PLAN_PARAM_CREATE_SUCCESS = "创建了盘点方案参数【{{#paramId}}】";
    String MES_WM_STOCK_TAKING_PLAN_PARAM_UPDATE_SUB_TYPE = "更新盘点方案参数";
    String MES_WM_STOCK_TAKING_PLAN_PARAM_UPDATE_SUCCESS = "更新了盘点方案参数【{{#updateReqVO.id}}】";
    String MES_WM_STOCK_TAKING_PLAN_PARAM_DELETE_SUB_TYPE = "删除盘点方案参数";
    String MES_WM_STOCK_TAKING_PLAN_PARAM_DELETE_SUCCESS = "删除了盘点方案参数【{{#id}}】";

    // ======================= MES_WM_STOCK_TAKING_TASK 盘点任务 =======================

    String MES_WM_STOCK_TAKING_TASK_TYPE = "MES 盘点任务";
    String MES_WM_STOCK_TAKING_TASK_CREATE_SUB_TYPE = "创建盘点任务";
    String MES_WM_STOCK_TAKING_TASK_CREATE_SUCCESS = "创建了盘点任务【{{#taskId}}】";
    String MES_WM_STOCK_TAKING_TASK_UPDATE_SUB_TYPE = "更新盘点任务";
    String MES_WM_STOCK_TAKING_TASK_UPDATE_SUCCESS = "更新了盘点任务【{{#updateReqVO.id}}】";
    String MES_WM_STOCK_TAKING_TASK_DELETE_SUB_TYPE = "删除盘点任务";
    String MES_WM_STOCK_TAKING_TASK_DELETE_SUCCESS = "删除了盘点任务【{{#id}}】";
    String MES_WM_STOCK_TAKING_TASK_SUBMIT_SUB_TYPE = "提交盘点任务";
    String MES_WM_STOCK_TAKING_TASK_SUBMIT_SUCCESS = "提交了盘点任务【{{#id}}】";
    String MES_WM_STOCK_TAKING_TASK_FINISH_SUB_TYPE = "完成盘点任务";
    String MES_WM_STOCK_TAKING_TASK_FINISH_SUCCESS = "完成了盘点任务【{{#id}}】";
    String MES_WM_STOCK_TAKING_TASK_CANCEL_SUB_TYPE = "取消盘点任务";
    String MES_WM_STOCK_TAKING_TASK_CANCEL_SUCCESS = "取消了盘点任务【{{#id}}】";

    // ======================= MES_WM_STOCK_TAKING_TASK_LINE 盘点任务行 =======================

    String MES_WM_STOCK_TAKING_TASK_LINE_TYPE = "MES 盘点任务行";
    String MES_WM_STOCK_TAKING_TASK_LINE_CREATE_SUB_TYPE = "创建盘点任务行";
    String MES_WM_STOCK_TAKING_TASK_LINE_CREATE_SUCCESS = "创建了盘点任务行【{{#lineId}}】";
    String MES_WM_STOCK_TAKING_TASK_LINE_UPDATE_SUB_TYPE = "更新盘点任务行";
    String MES_WM_STOCK_TAKING_TASK_LINE_UPDATE_SUCCESS = "更新了盘点任务行【{{#updateReqVO.id}}】";
    String MES_WM_STOCK_TAKING_TASK_LINE_DELETE_SUB_TYPE = "删除盘点任务行";
    String MES_WM_STOCK_TAKING_TASK_LINE_DELETE_SUCCESS = "删除了盘点任务行【{{#id}}】";

    // ======================= MES_WM_STOCK_TAKING_TASK_RESULT 盘点结果 =======================

    String MES_WM_STOCK_TAKING_TASK_RESULT_TYPE = "MES 盘点结果";
    String MES_WM_STOCK_TAKING_TASK_RESULT_CREATE_SUB_TYPE = "创建盘点结果";
    String MES_WM_STOCK_TAKING_TASK_RESULT_CREATE_SUCCESS = "创建了盘点结果【{{#resultId}}】";
    String MES_WM_STOCK_TAKING_TASK_RESULT_UPDATE_SUB_TYPE = "更新盘点结果";
    String MES_WM_STOCK_TAKING_TASK_RESULT_UPDATE_SUCCESS = "更新了盘点结果【{{#updateReqVO.id}}】";
    String MES_WM_STOCK_TAKING_TASK_RESULT_DELETE_SUB_TYPE = "删除盘点结果";
    String MES_WM_STOCK_TAKING_TASK_RESULT_DELETE_SUCCESS = "删除了盘点结果【{{#id}}】";

}
