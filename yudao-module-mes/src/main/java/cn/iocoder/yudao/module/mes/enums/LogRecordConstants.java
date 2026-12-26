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

    // ======================= MES_WM_PRODUCT_SALES 销售出库 =======================

    String MES_WM_PRODUCT_SALES_TYPE = "MES 销售出库";
    String MES_WM_PRODUCT_SALES_CREATE_SUB_TYPE = "创建销售出库单";
    String MES_WM_PRODUCT_SALES_CREATE_SUCCESS = "创建了销售出库单【{{#salesId}}】";
    String MES_WM_PRODUCT_SALES_UPDATE_SUB_TYPE = "更新销售出库单";
    String MES_WM_PRODUCT_SALES_UPDATE_SUCCESS = "更新了销售出库单【{{#updateReqVO.id}}】";
    String MES_WM_PRODUCT_SALES_DELETE_SUB_TYPE = "删除销售出库单";
    String MES_WM_PRODUCT_SALES_DELETE_SUCCESS = "删除了销售出库单【{{#id}}】";
    String MES_WM_PRODUCT_SALES_SUBMIT_SUB_TYPE = "提交销售出库单";
    String MES_WM_PRODUCT_SALES_SUBMIT_SUCCESS = "提交了销售出库单【{{#id}}】";
    String MES_WM_PRODUCT_SALES_STOCK_SUB_TYPE = "执行销售出库拣货";
    String MES_WM_PRODUCT_SALES_STOCK_SUCCESS = "执行了销售出库单【{{#id}}】的拣货";
    String MES_WM_PRODUCT_SALES_SHIPPING_SUB_TYPE = "填写销售出库运单";
    String MES_WM_PRODUCT_SALES_SHIPPING_SUCCESS = "填写了销售出库单【{{#reqVO.id}}】的运单";
    String MES_WM_PRODUCT_SALES_FINISH_SUB_TYPE = "完成销售出库";
    String MES_WM_PRODUCT_SALES_FINISH_SUCCESS = "完成了销售出库单【{{#id}}】的出库";
    String MES_WM_PRODUCT_SALES_CANCEL_SUB_TYPE = "取消销售出库单";
    String MES_WM_PRODUCT_SALES_CANCEL_SUCCESS = "取消了销售出库单【{{#id}}】";

    // ======================= MES_WM_PRODUCT_SALES_DETAIL 销售出库明细 =======================

    String MES_WM_PRODUCT_SALES_DETAIL_TYPE = "MES 销售出库明细";
    String MES_WM_PRODUCT_SALES_DETAIL_CREATE_SUB_TYPE = "创建销售出库明细";
    String MES_WM_PRODUCT_SALES_DETAIL_CREATE_SUCCESS = "创建了销售出库明细【{{#detailId}}】";
    String MES_WM_PRODUCT_SALES_DETAIL_UPDATE_SUB_TYPE = "更新销售出库明细";
    String MES_WM_PRODUCT_SALES_DETAIL_UPDATE_SUCCESS = "更新了销售出库明细【{{#updateReqVO.id}}】";
    String MES_WM_PRODUCT_SALES_DETAIL_DELETE_SUB_TYPE = "删除销售出库明细";
    String MES_WM_PRODUCT_SALES_DETAIL_DELETE_SUCCESS = "删除了销售出库明细【{{#id}}】";

    // ======================= MES_WM_PRODUCT_SALES_LINE 销售出库行 =======================

    String MES_WM_PRODUCT_SALES_LINE_TYPE = "MES 销售出库行";
    String MES_WM_PRODUCT_SALES_LINE_CREATE_SUB_TYPE = "创建销售出库行";
    String MES_WM_PRODUCT_SALES_LINE_CREATE_SUCCESS = "创建了销售出库行【{{#lineId}}】";
    String MES_WM_PRODUCT_SALES_LINE_UPDATE_SUB_TYPE = "更新销售出库行";
    String MES_WM_PRODUCT_SALES_LINE_UPDATE_SUCCESS = "更新了销售出库行【{{#updateReqVO.id}}】";
    String MES_WM_PRODUCT_SALES_LINE_DELETE_SUB_TYPE = "删除销售出库行";
    String MES_WM_PRODUCT_SALES_LINE_DELETE_SUCCESS = "删除了销售出库行【{{#id}}】";

    // ======================= MES_WM_TRANSFER 转移单 =======================

    String MES_WM_TRANSFER_TYPE = "MES 转移单";
    String MES_WM_TRANSFER_CREATE_SUB_TYPE = "创建转移单";
    String MES_WM_TRANSFER_CREATE_SUCCESS = "创建了转移单【{{#transferId}}】";
    String MES_WM_TRANSFER_UPDATE_SUB_TYPE = "更新转移单";
    String MES_WM_TRANSFER_UPDATE_SUCCESS = "更新了转移单【{{#updateReqVO.id}}】";
    String MES_WM_TRANSFER_DELETE_SUB_TYPE = "删除转移单";
    String MES_WM_TRANSFER_DELETE_SUCCESS = "删除了转移单【{{#id}}】";
    String MES_WM_TRANSFER_SUBMIT_SUB_TYPE = "提交转移单";
    String MES_WM_TRANSFER_SUBMIT_SUCCESS = "提交了转移单【{{#id}}】";
    String MES_WM_TRANSFER_CONFIRM_SUB_TYPE = "确认转移单";
    String MES_WM_TRANSFER_CONFIRM_SUCCESS = "确认了转移单【{{#id}}】";
    String MES_WM_TRANSFER_STOCK_SUB_TYPE = "执行转移上架";
    String MES_WM_TRANSFER_STOCK_SUCCESS = "执行了转移单【{{#id}}】的上架";
    String MES_WM_TRANSFER_FINISH_SUB_TYPE = "完成转移";
    String MES_WM_TRANSFER_FINISH_SUCCESS = "完成了转移单【{{#id}}】";
    String MES_WM_TRANSFER_CANCEL_SUB_TYPE = "取消转移单";
    String MES_WM_TRANSFER_CANCEL_SUCCESS = "取消了转移单【{{#id}}】";

    // ======================= MES_WM_TRANSFER_DETAIL 转移明细 =======================

    String MES_WM_TRANSFER_DETAIL_TYPE = "MES 转移明细";
    String MES_WM_TRANSFER_DETAIL_CREATE_SUB_TYPE = "创建转移明细";
    String MES_WM_TRANSFER_DETAIL_CREATE_SUCCESS = "创建了转移明细【{{#detailId}}】";
    String MES_WM_TRANSFER_DETAIL_UPDATE_SUB_TYPE = "更新转移明细";
    String MES_WM_TRANSFER_DETAIL_UPDATE_SUCCESS = "更新了转移明细【{{#updateReqVO.id}}】";
    String MES_WM_TRANSFER_DETAIL_DELETE_SUB_TYPE = "删除转移明细";
    String MES_WM_TRANSFER_DETAIL_DELETE_SUCCESS = "删除了转移明细【{{#id}}】";

    // ======================= MES_WM_TRANSFER_LINE 转移行 =======================

    String MES_WM_TRANSFER_LINE_TYPE = "MES 转移行";
    String MES_WM_TRANSFER_LINE_CREATE_SUB_TYPE = "创建转移行";
    String MES_WM_TRANSFER_LINE_CREATE_SUCCESS = "创建了转移行【{{#lineId}}】";
    String MES_WM_TRANSFER_LINE_UPDATE_SUB_TYPE = "更新转移行";
    String MES_WM_TRANSFER_LINE_UPDATE_SUCCESS = "更新了转移行【{{#updateReqVO.id}}】";
    String MES_WM_TRANSFER_LINE_DELETE_SUB_TYPE = "删除转移行";
    String MES_WM_TRANSFER_LINE_DELETE_SUCCESS = "删除了转移行【{{#id}}】";

    // ======================= MES_WM_SALES_NOTICE 发货通知单 =======================

    String MES_WM_SALES_NOTICE_TYPE = "MES 发货通知单";
    String MES_WM_SALES_NOTICE_CREATE_SUB_TYPE = "创建发货通知单";
    String MES_WM_SALES_NOTICE_CREATE_SUCCESS = "创建了发货通知单【{{#noticeId}}】";
    String MES_WM_SALES_NOTICE_UPDATE_SUB_TYPE = "更新发货通知单";
    String MES_WM_SALES_NOTICE_UPDATE_SUCCESS = "更新了发货通知单【{{#updateReqVO.id}}】";
    String MES_WM_SALES_NOTICE_DELETE_SUB_TYPE = "删除发货通知单";
    String MES_WM_SALES_NOTICE_DELETE_SUCCESS = "删除了发货通知单【{{#id}}】";
    String MES_WM_SALES_NOTICE_SUBMIT_SUB_TYPE = "提交发货通知单";
    String MES_WM_SALES_NOTICE_SUBMIT_SUCCESS = "提交了发货通知单【{{#id}}】";

    // ======================= MES_WM_SALES_NOTICE_LINE 发货通知单行 =======================

    String MES_WM_SALES_NOTICE_LINE_TYPE = "MES 发货通知单行";
    String MES_WM_SALES_NOTICE_LINE_CREATE_SUB_TYPE = "创建发货通知单行";
    String MES_WM_SALES_NOTICE_LINE_CREATE_SUCCESS = "创建了发货通知单行【{{#lineId}}】";
    String MES_WM_SALES_NOTICE_LINE_UPDATE_SUB_TYPE = "更新发货通知单行";
    String MES_WM_SALES_NOTICE_LINE_UPDATE_SUCCESS = "更新了发货通知单行【{{#updateReqVO.id}}】";
    String MES_WM_SALES_NOTICE_LINE_DELETE_SUB_TYPE = "删除发货通知单行";
    String MES_WM_SALES_NOTICE_LINE_DELETE_SUCCESS = "删除了发货通知单行【{{#id}}】";

    // ======================= MES_WM_BARCODE_CONFIG 条码配置 =======================

    String MES_WM_BARCODE_CONFIG_TYPE = "MES 条码配置";
    String MES_WM_BARCODE_CONFIG_CREATE_SUB_TYPE = "创建条码配置";
    String MES_WM_BARCODE_CONFIG_CREATE_SUCCESS = "创建了条码配置【{{#configId}}】";
    String MES_WM_BARCODE_CONFIG_UPDATE_SUB_TYPE = "更新条码配置";
    String MES_WM_BARCODE_CONFIG_UPDATE_SUCCESS = "更新了条码配置【{{#updateReqVO.id}}】";
    String MES_WM_BARCODE_CONFIG_DELETE_SUB_TYPE = "删除条码配置";
    String MES_WM_BARCODE_CONFIG_DELETE_SUCCESS = "删除了条码配置【{{#id}}】";

    // ======================= MES_WM_BARCODE 条码 =======================

    String MES_WM_BARCODE_TYPE = "MES 条码";
    String MES_WM_BARCODE_CREATE_SUB_TYPE = "创建条码";
    String MES_WM_BARCODE_CREATE_SUCCESS = "创建了条码【{{#barcodeId}}】";
    String MES_WM_BARCODE_UPDATE_SUB_TYPE = "更新条码";
    String MES_WM_BARCODE_UPDATE_SUCCESS = "更新了条码【{{#updateReqVO.id}}】";
    String MES_WM_BARCODE_DELETE_SUB_TYPE = "删除条码";
    String MES_WM_BARCODE_DELETE_SUCCESS = "删除了条码【{{#id}}】";

    // ======================= MES_WM_SN SN 码 =======================

    String MES_WM_SN_TYPE = "MES SN 码";
    String MES_WM_SN_GENERATE_SUB_TYPE = "生成 SN 码";
    String MES_WM_SN_GENERATE_SUCCESS = "为物料【{{#reqVO.itemId}}】生成了 {{#reqVO.count}} 个 SN 码";
    String MES_WM_SN_DELETE_BATCH_SUB_TYPE = "批量删除 SN 码";
    String MES_WM_SN_DELETE_BATCH_SUCCESS = "按批次【{{#uuid}}】删除了 SN 码";

    // ======================= MES_WM_WAREHOUSE 仓库 =======================

    String MES_WM_WAREHOUSE_TYPE = "MES 仓库";
    String MES_WM_WAREHOUSE_CREATE_SUB_TYPE = "创建仓库";
    String MES_WM_WAREHOUSE_CREATE_SUCCESS = "创建了仓库【{{#warehouseId}}】";
    String MES_WM_WAREHOUSE_UPDATE_SUB_TYPE = "更新仓库";
    String MES_WM_WAREHOUSE_UPDATE_SUCCESS = "更新了仓库【{{#updateReqVO.id}}】";
    String MES_WM_WAREHOUSE_DELETE_SUB_TYPE = "删除仓库";
    String MES_WM_WAREHOUSE_DELETE_SUCCESS = "删除了仓库【{{#id}}】";

    // ======================= MES_WM_WAREHOUSE_AREA 库区 =======================

    String MES_WM_WAREHOUSE_AREA_TYPE = "MES 库区";
    String MES_WM_WAREHOUSE_AREA_CREATE_SUB_TYPE = "创建库区";
    String MES_WM_WAREHOUSE_AREA_CREATE_SUCCESS = "创建了库区【{{#areaId}}】";
    String MES_WM_WAREHOUSE_AREA_UPDATE_SUB_TYPE = "更新库区";
    String MES_WM_WAREHOUSE_AREA_UPDATE_SUCCESS = "更新了库区【{{#updateReqVO.id}}】";
    String MES_WM_WAREHOUSE_AREA_DELETE_SUB_TYPE = "删除库区";
    String MES_WM_WAREHOUSE_AREA_DELETE_SUCCESS = "删除了库区【{{#id}}】";
    String MES_WM_WAREHOUSE_AREA_MIXING_SUB_TYPE = "批量设置库位混放规则";
    String MES_WM_WAREHOUSE_AREA_MIXING_SUCCESS = "按库位【{{#locationId}}】批量设置了库区的混放规则";

    // ======================= MES_WM_WAREHOUSE_LOCATION 库位 =======================

    String MES_WM_WAREHOUSE_LOCATION_TYPE = "MES 库位";
    String MES_WM_WAREHOUSE_LOCATION_CREATE_SUB_TYPE = "创建库位";
    String MES_WM_WAREHOUSE_LOCATION_CREATE_SUCCESS = "创建了库位【{{#locationId}}】";
    String MES_WM_WAREHOUSE_LOCATION_UPDATE_SUB_TYPE = "更新库位";
    String MES_WM_WAREHOUSE_LOCATION_UPDATE_SUCCESS = "更新了库位【{{#updateReqVO.id}}】";
    String MES_WM_WAREHOUSE_LOCATION_DELETE_SUB_TYPE = "删除库位";
    String MES_WM_WAREHOUSE_LOCATION_DELETE_SUCCESS = "删除了库位【{{#id}}】";

    // ======================= MES_WM_MATERIAL_STOCK 库存台账 =======================

    String MES_WM_MATERIAL_STOCK_TYPE = "MES 库存台账";
    String MES_WM_MATERIAL_STOCK_FROZEN_SUB_TYPE = "更新库存冻结状态";
    String MES_WM_MATERIAL_STOCK_FROZEN_SUCCESS = "更新了库存【{{#updateReqVO.id}}】的冻结状态";

    // ======================= MES_WM_PACKAGE 装箱单 =======================

    String MES_WM_PACKAGE_TYPE = "MES 装箱单";
    String MES_WM_PACKAGE_CREATE_SUB_TYPE = "创建装箱单";
    String MES_WM_PACKAGE_CREATE_SUCCESS = "创建了装箱单【{{#packageId}}】";
    String MES_WM_PACKAGE_UPDATE_SUB_TYPE = "更新装箱单";
    String MES_WM_PACKAGE_UPDATE_SUCCESS = "更新了装箱单【{{#updateReqVO.id}}】";
    String MES_WM_PACKAGE_DELETE_SUB_TYPE = "删除装箱单";
    String MES_WM_PACKAGE_DELETE_SUCCESS = "删除了装箱单【{{#id}}】";
    String MES_WM_PACKAGE_FINISH_SUB_TYPE = "完成装箱单";
    String MES_WM_PACKAGE_FINISH_SUCCESS = "完成了装箱单【{{#id}}】";
    String MES_WM_PACKAGE_ADD_CHILD_SUB_TYPE = "添加子箱";
    String MES_WM_PACKAGE_ADD_CHILD_SUCCESS = "为装箱单【{{#parentId}}】添加了子箱【{{#childId}}】";
    String MES_WM_PACKAGE_REMOVE_CHILD_SUB_TYPE = "移除子箱";
    String MES_WM_PACKAGE_REMOVE_CHILD_SUCCESS = "移除了子箱【{{#childId}}】";

    // ======================= MES_WM_PACKAGE_LINE 装箱明细 =======================

    String MES_WM_PACKAGE_LINE_TYPE = "MES 装箱明细";
    String MES_WM_PACKAGE_LINE_CREATE_SUB_TYPE = "创建装箱明细";
    String MES_WM_PACKAGE_LINE_CREATE_SUCCESS = "创建了装箱明细【{{#lineId}}】";
    String MES_WM_PACKAGE_LINE_UPDATE_SUB_TYPE = "更新装箱明细";
    String MES_WM_PACKAGE_LINE_UPDATE_SUCCESS = "更新了装箱明细【{{#updateReqVO.id}}】";
    String MES_WM_PACKAGE_LINE_DELETE_SUB_TYPE = "删除装箱明细";
    String MES_WM_PACKAGE_LINE_DELETE_SUCCESS = "删除了装箱明细【{{#id}}】";

    // ======================= MES_PRO_ANDON_CONFIG 安灯配置 =======================

    String MES_PRO_ANDON_CONFIG_TYPE = "MES 安灯配置";
    String MES_PRO_ANDON_CONFIG_CREATE_SUB_TYPE = "创建安灯配置";
    String MES_PRO_ANDON_CONFIG_CREATE_SUCCESS = "创建了安灯配置【{{#andonConfigId}}】";
    String MES_PRO_ANDON_CONFIG_UPDATE_SUB_TYPE = "更新安灯配置";
    String MES_PRO_ANDON_CONFIG_UPDATE_SUCCESS = "更新了安灯配置【{{#updateReqVO.id}}】";
    String MES_PRO_ANDON_CONFIG_DELETE_SUB_TYPE = "删除安灯配置";
    String MES_PRO_ANDON_CONFIG_DELETE_SUCCESS = "删除了安灯配置【{{#id}}】";

    // ======================= MES_PRO_ANDON_RECORD 安灯呼叫 =======================

    String MES_PRO_ANDON_RECORD_TYPE = "MES 安灯呼叫";
    String MES_PRO_ANDON_RECORD_CREATE_SUB_TYPE = "创建安灯呼叫记录";
    String MES_PRO_ANDON_RECORD_CREATE_SUCCESS = "创建了安灯呼叫记录【{{#andonRecordId}}】";
    String MES_PRO_ANDON_RECORD_UPDATE_SUB_TYPE = "更新安灯呼叫记录";
    String MES_PRO_ANDON_RECORD_UPDATE_SUCCESS = "更新了安灯呼叫记录【{{#updateReqVO.id}}】";
    String MES_PRO_ANDON_RECORD_DELETE_SUB_TYPE = "删除安灯呼叫记录";
    String MES_PRO_ANDON_RECORD_DELETE_SUCCESS = "删除了安灯呼叫记录【{{#id}}】";

    // ======================= MES_PRO_CARD 生产流转卡 =======================

    String MES_PRO_CARD_TYPE = "MES 生产流转卡";
    String MES_PRO_CARD_CREATE_SUB_TYPE = "创建生产流转卡";
    String MES_PRO_CARD_CREATE_SUCCESS = "创建了生产流转卡【{{#cardId}}】";
    String MES_PRO_CARD_UPDATE_SUB_TYPE = "更新生产流转卡";
    String MES_PRO_CARD_UPDATE_SUCCESS = "更新了生产流转卡【{{#updateReqVO.id}}】";
    String MES_PRO_CARD_DELETE_SUB_TYPE = "删除生产流转卡";
    String MES_PRO_CARD_DELETE_SUCCESS = "删除了生产流转卡【{{#id}}】";
    String MES_PRO_CARD_SUBMIT_SUB_TYPE = "提交生产流转卡";
    String MES_PRO_CARD_SUBMIT_SUCCESS = "提交了生产流转卡【{{#id}}】";
    String MES_PRO_CARD_FINISH_SUB_TYPE = "完成生产流转卡";
    String MES_PRO_CARD_FINISH_SUCCESS = "完成了生产流转卡【{{#id}}】";
    String MES_PRO_CARD_CANCEL_SUB_TYPE = "取消生产流转卡";
    String MES_PRO_CARD_CANCEL_SUCCESS = "取消了生产流转卡【{{#id}}】";

    // ======================= MES_PRO_CARD_PROCESS 流转卡工序 =======================

    String MES_PRO_CARD_PROCESS_TYPE = "MES 流转卡工序";
    String MES_PRO_CARD_PROCESS_CREATE_SUB_TYPE = "创建流转卡工序";
    String MES_PRO_CARD_PROCESS_CREATE_SUCCESS = "创建了流转卡工序【{{#cardProcessId}}】";
    String MES_PRO_CARD_PROCESS_UPDATE_SUB_TYPE = "更新流转卡工序";
    String MES_PRO_CARD_PROCESS_UPDATE_SUCCESS = "更新了流转卡工序【{{#updateReqVO.id}}】";
    String MES_PRO_CARD_PROCESS_DELETE_SUB_TYPE = "删除流转卡工序";
    String MES_PRO_CARD_PROCESS_DELETE_SUCCESS = "删除了流转卡工序【{{#id}}】";

    // ======================= MES_PRO_FEEDBACK 生产报工 =======================

    String MES_PRO_FEEDBACK_TYPE = "MES 生产报工";
    String MES_PRO_FEEDBACK_CREATE_SUB_TYPE = "创建生产报工";
    String MES_PRO_FEEDBACK_CREATE_SUCCESS = "创建了生产报工【{{#feedbackId}}】";
    String MES_PRO_FEEDBACK_UPDATE_SUB_TYPE = "更新生产报工";
    String MES_PRO_FEEDBACK_UPDATE_SUCCESS = "更新了生产报工【{{#updateReqVO.id}}】";
    String MES_PRO_FEEDBACK_DELETE_SUB_TYPE = "删除生产报工";
    String MES_PRO_FEEDBACK_DELETE_SUCCESS = "删除了生产报工【{{#id}}】";
    String MES_PRO_FEEDBACK_SUBMIT_SUB_TYPE = "提交生产报工";
    String MES_PRO_FEEDBACK_SUBMIT_SUCCESS = "提交了生产报工【{{#id}}】";
    String MES_PRO_FEEDBACK_REJECT_SUB_TYPE = "驳回报工";
    String MES_PRO_FEEDBACK_REJECT_SUCCESS = "驳回了生产报工【{{#id}}】";
    String MES_PRO_FEEDBACK_APPROVE_SUB_TYPE = "通过报工";
    String MES_PRO_FEEDBACK_APPROVE_SUCCESS = "通过了生产报工【{{#id}}】";

    // ======================= MES_PRO_PROCESS_CONTENT 工序内容 =======================

    String MES_PRO_PROCESS_CONTENT_TYPE = "MES 工序内容";
    String MES_PRO_PROCESS_CONTENT_CREATE_SUB_TYPE = "创建工序内容";
    String MES_PRO_PROCESS_CONTENT_CREATE_SUCCESS = "创建了工序内容【{{#contentId}}】";
    String MES_PRO_PROCESS_CONTENT_UPDATE_SUB_TYPE = "更新工序内容";
    String MES_PRO_PROCESS_CONTENT_UPDATE_SUCCESS = "更新了工序内容【{{#updateReqVO.id}}】";
    String MES_PRO_PROCESS_CONTENT_DELETE_SUB_TYPE = "删除工序内容";
    String MES_PRO_PROCESS_CONTENT_DELETE_SUCCESS = "删除了工序内容【{{#id}}】";

    // ======================= MES_PRO_PROCESS 工序 =======================

    String MES_PRO_PROCESS_TYPE = "MES 工序";
    String MES_PRO_PROCESS_CREATE_SUB_TYPE = "创建工序";
    String MES_PRO_PROCESS_CREATE_SUCCESS = "创建了工序【{{#processId}}】";
    String MES_PRO_PROCESS_UPDATE_SUB_TYPE = "更新工序";
    String MES_PRO_PROCESS_UPDATE_SUCCESS = "更新了工序【{{#updateReqVO.id}}】";
    String MES_PRO_PROCESS_DELETE_SUB_TYPE = "删除工序";
    String MES_PRO_PROCESS_DELETE_SUCCESS = "删除了工序【{{#id}}】";

    // ======================= MES_PRO_ROUTE 工艺路线 =======================

    String MES_PRO_ROUTE_TYPE = "MES 工艺路线";
    String MES_PRO_ROUTE_CREATE_SUB_TYPE = "创建工艺路线";
    String MES_PRO_ROUTE_CREATE_SUCCESS = "创建了工艺路线【{{#routeId}}】";
    String MES_PRO_ROUTE_UPDATE_SUB_TYPE = "更新工艺路线";
    String MES_PRO_ROUTE_UPDATE_SUCCESS = "更新了工艺路线【{{#updateReqVO.id}}】";
    String MES_PRO_ROUTE_STATUS_SUB_TYPE = "更新工艺路线状态";
    String MES_PRO_ROUTE_STATUS_SUCCESS = "更新了工艺路线【{{#id}}】的状态";
    String MES_PRO_ROUTE_DELETE_SUB_TYPE = "删除工艺路线";
    String MES_PRO_ROUTE_DELETE_SUCCESS = "删除了工艺路线【{{#id}}】";

    // ======================= MES_PRO_ROUTE_PROCESS 工艺路线工序 =======================

    String MES_PRO_ROUTE_PROCESS_TYPE = "MES 工艺路线工序";
    String MES_PRO_ROUTE_PROCESS_CREATE_SUB_TYPE = "创建工艺路线工序";
    String MES_PRO_ROUTE_PROCESS_CREATE_SUCCESS = "创建了工艺路线工序【{{#routeProcessId}}】";
    String MES_PRO_ROUTE_PROCESS_UPDATE_SUB_TYPE = "更新工艺路线工序";
    String MES_PRO_ROUTE_PROCESS_UPDATE_SUCCESS = "更新了工艺路线工序【{{#updateReqVO.id}}】";
    String MES_PRO_ROUTE_PROCESS_DELETE_SUB_TYPE = "删除工艺路线工序";
    String MES_PRO_ROUTE_PROCESS_DELETE_SUCCESS = "删除了工艺路线工序【{{#id}}】";

    // ======================= MES_PRO_ROUTE_PRODUCT_BOM 工艺路线产品 BOM =======================

    String MES_PRO_ROUTE_PRODUCT_BOM_TYPE = "MES 工艺路线产品 BOM";
    String MES_PRO_ROUTE_PRODUCT_BOM_CREATE_SUB_TYPE = "创建工艺路线产品 BOM";
    String MES_PRO_ROUTE_PRODUCT_BOM_CREATE_SUCCESS = "创建了工艺路线产品 BOM【{{#bomId}}】";
    String MES_PRO_ROUTE_PRODUCT_BOM_UPDATE_SUB_TYPE = "更新工艺路线产品 BOM";
    String MES_PRO_ROUTE_PRODUCT_BOM_UPDATE_SUCCESS = "更新了工艺路线产品 BOM【{{#updateReqVO.id}}】";
    String MES_PRO_ROUTE_PRODUCT_BOM_DELETE_SUB_TYPE = "删除工艺路线产品 BOM";
    String MES_PRO_ROUTE_PRODUCT_BOM_DELETE_SUCCESS = "删除了工艺路线产品 BOM【{{#id}}】";

    // ======================= MES_PRO_ROUTE_PRODUCT 工艺路线产品 =======================

    String MES_PRO_ROUTE_PRODUCT_TYPE = "MES 工艺路线产品";
    String MES_PRO_ROUTE_PRODUCT_CREATE_SUB_TYPE = "创建工艺路线产品";
    String MES_PRO_ROUTE_PRODUCT_CREATE_SUCCESS = "创建了工艺路线产品【{{#routeProductId}}】";
    String MES_PRO_ROUTE_PRODUCT_UPDATE_SUB_TYPE = "更新工艺路线产品";
    String MES_PRO_ROUTE_PRODUCT_UPDATE_SUCCESS = "更新了工艺路线产品【{{#updateReqVO.id}}】";
    String MES_PRO_ROUTE_PRODUCT_DELETE_SUB_TYPE = "删除工艺路线产品";
    String MES_PRO_ROUTE_PRODUCT_DELETE_SUCCESS = "删除了工艺路线产品【{{#id}}】";

    // ======================= MES_PRO_TASK 生产任务 =======================

    String MES_PRO_TASK_TYPE = "MES 生产任务";
    String MES_PRO_TASK_CREATE_SUB_TYPE = "创建生产任务";
    String MES_PRO_TASK_CREATE_SUCCESS = "创建了生产任务【{{#taskId}}】";
    String MES_PRO_TASK_UPDATE_SUB_TYPE = "更新生产任务";
    String MES_PRO_TASK_UPDATE_SUCCESS = "更新了生产任务【{{#updateReqVO.id}}】";
    String MES_PRO_TASK_DELETE_SUB_TYPE = "删除生产任务";
    String MES_PRO_TASK_DELETE_SUCCESS = "删除了生产任务【{{#id}}】";

    // ======================= MES_PRO_TASK_ISSUE 生产任务投料 =======================

    String MES_PRO_TASK_ISSUE_TYPE = "MES 生产任务投料";
    String MES_PRO_TASK_ISSUE_CREATE_SUB_TYPE = "创建生产任务投料";
    String MES_PRO_TASK_ISSUE_CREATE_SUCCESS = "创建了生产任务投料【{{#taskIssueId}}】";
    String MES_PRO_TASK_ISSUE_UPDATE_SUB_TYPE = "更新生产任务投料";
    String MES_PRO_TASK_ISSUE_UPDATE_SUCCESS = "更新了生产任务投料【{{#updateReqVO.id}}】";
    String MES_PRO_TASK_ISSUE_DELETE_SUB_TYPE = "删除生产任务投料";
    String MES_PRO_TASK_ISSUE_DELETE_SUCCESS = "删除了生产任务投料【{{#id}}】";

    // ======================= MES_PRO_WORK_ORDER_BOM 生产工单 BOM =======================

    String MES_PRO_WORK_ORDER_BOM_TYPE = "MES 生产工单 BOM";
    String MES_PRO_WORK_ORDER_BOM_CREATE_SUB_TYPE = "创建生产工单 BOM";
    String MES_PRO_WORK_ORDER_BOM_CREATE_SUCCESS = "创建了生产工单 BOM【{{#workOrderBomId}}】";
    String MES_PRO_WORK_ORDER_BOM_UPDATE_SUB_TYPE = "更新生产工单 BOM";
    String MES_PRO_WORK_ORDER_BOM_UPDATE_SUCCESS = "更新了生产工单 BOM【{{#updateReqVO.id}}】";
    String MES_PRO_WORK_ORDER_BOM_DELETE_SUB_TYPE = "删除生产工单 BOM";
    String MES_PRO_WORK_ORDER_BOM_DELETE_SUCCESS = "删除了生产工单 BOM【{{#id}}】";

    // ======================= MES_PRO_WORK_ORDER 生产工单 =======================

    String MES_PRO_WORK_ORDER_TYPE = "MES 生产工单";
    String MES_PRO_WORK_ORDER_CREATE_SUB_TYPE = "创建生产工单";
    String MES_PRO_WORK_ORDER_CREATE_SUCCESS = "创建了生产工单【{{#workOrderId}}】";
    String MES_PRO_WORK_ORDER_UPDATE_SUB_TYPE = "更新生产工单";
    String MES_PRO_WORK_ORDER_UPDATE_SUCCESS = "更新了生产工单【{{#updateReqVO.id}}】";
    String MES_PRO_WORK_ORDER_DELETE_SUB_TYPE = "删除生产工单";
    String MES_PRO_WORK_ORDER_DELETE_SUCCESS = "删除了生产工单【{{#id}}】";
    String MES_PRO_WORK_ORDER_CONFIRM_SUB_TYPE = "确认生产工单";
    String MES_PRO_WORK_ORDER_CONFIRM_SUCCESS = "确认了生产工单【{{#id}}】";
    String MES_PRO_WORK_ORDER_FINISH_SUB_TYPE = "完成生产工单";
    String MES_PRO_WORK_ORDER_FINISH_SUCCESS = "完成了生产工单【{{#id}}】";
    String MES_PRO_WORK_ORDER_CANCEL_SUB_TYPE = "取消生产工单";
    String MES_PRO_WORK_ORDER_CANCEL_SUCCESS = "取消了生产工单【{{#id}}】";

    // ======================= MES_PRO_WORK_RECORD 工作记录 =======================

    String MES_PRO_WORK_RECORD_TYPE = "MES 工作记录";
    String MES_PRO_WORK_RECORD_CLOCK_IN_SUB_TYPE = "员工上线";
    String MES_PRO_WORK_RECORD_CLOCK_IN_SUCCESS = "员工【{{#userId}}】上线到工作站【{{#workstationId}}】";
    String MES_PRO_WORK_RECORD_CLOCK_OUT_SUB_TYPE = "员工下线";
    String MES_PRO_WORK_RECORD_CLOCK_OUT_SUCCESS = "员工【{{#userId}}】下线";

    // ======================= MES_DV_CHECK_PLAN 点检保养方案 =======================

    String MES_DV_CHECK_PLAN_TYPE = "MES 点检保养方案";
    String MES_DV_CHECK_PLAN_CREATE_SUB_TYPE = "创建点检保养方案";
    String MES_DV_CHECK_PLAN_CREATE_SUCCESS = "创建了点检保养方案【{{#planId}}】";
    String MES_DV_CHECK_PLAN_UPDATE_SUB_TYPE = "更新点检保养方案";
    String MES_DV_CHECK_PLAN_UPDATE_SUCCESS = "更新了点检保养方案【{{#updateReqVO.id}}】";
    String MES_DV_CHECK_PLAN_ENABLE_SUB_TYPE = "启用点检保养方案";
    String MES_DV_CHECK_PLAN_ENABLE_SUCCESS = "启用了点检保养方案【{{#id}}】";
    String MES_DV_CHECK_PLAN_DISABLE_SUB_TYPE = "停用点检保养方案";
    String MES_DV_CHECK_PLAN_DISABLE_SUCCESS = "停用了点检保养方案【{{#id}}】";
    String MES_DV_CHECK_PLAN_DELETE_SUB_TYPE = "删除点检保养方案";
    String MES_DV_CHECK_PLAN_DELETE_SUCCESS = "删除了点检保养方案【{{#id}}】";

    // ======================= MES_DV_CHECK_PLAN_MACHINERY 点检保养方案设备 =======================

    String MES_DV_CHECK_PLAN_MACHINERY_TYPE = "MES 点检保养方案设备";
    String MES_DV_CHECK_PLAN_MACHINERY_CREATE_SUB_TYPE = "创建点检保养方案设备";
    String MES_DV_CHECK_PLAN_MACHINERY_CREATE_SUCCESS = "创建了点检保养方案设备【{{#planMachineryId}}】";
    String MES_DV_CHECK_PLAN_MACHINERY_DELETE_SUB_TYPE = "删除点检保养方案设备";
    String MES_DV_CHECK_PLAN_MACHINERY_DELETE_SUCCESS = "删除了点检保养方案设备【{{#id}}】";

    // ======================= MES_DV_CHECK_PLAN_SUBJECT 点检保养方案项目 =======================

    String MES_DV_CHECK_PLAN_SUBJECT_TYPE = "MES 点检保养方案项目";
    String MES_DV_CHECK_PLAN_SUBJECT_CREATE_SUB_TYPE = "创建点检保养方案项目";
    String MES_DV_CHECK_PLAN_SUBJECT_CREATE_SUCCESS = "创建了点检保养方案项目【{{#planSubjectId}}】";
    String MES_DV_CHECK_PLAN_SUBJECT_DELETE_SUB_TYPE = "删除点检保养方案项目";
    String MES_DV_CHECK_PLAN_SUBJECT_DELETE_SUCCESS = "删除了点检保养方案项目【{{#id}}】";

    // ======================= MES_DV_CHECK_RECORD 设备点检记录 =======================

    String MES_DV_CHECK_RECORD_TYPE = "MES 设备点检记录";
    String MES_DV_CHECK_RECORD_CREATE_SUB_TYPE = "创建设备点检记录";
    String MES_DV_CHECK_RECORD_CREATE_SUCCESS = "创建设备了点检记录【{{#recordId}}】";
    String MES_DV_CHECK_RECORD_UPDATE_SUB_TYPE = "更新设备点检记录";
    String MES_DV_CHECK_RECORD_UPDATE_SUCCESS = "更新了设备点检记录【{{#updateReqVO.id}}】";
    String MES_DV_CHECK_RECORD_SUBMIT_SUB_TYPE = "提交设备点检记录";
    String MES_DV_CHECK_RECORD_SUBMIT_SUCCESS = "提交了设备点检记录【{{#id}}】";
    String MES_DV_CHECK_RECORD_DELETE_SUB_TYPE = "删除设备点检记录";
    String MES_DV_CHECK_RECORD_DELETE_SUCCESS = "删除了设备点检记录【{{#id}}】";

    // ======================= MES_DV_CHECK_RECORD_LINE 设备点检记录明细 =======================

    String MES_DV_CHECK_RECORD_LINE_TYPE = "MES 设备点检记录明细";
    String MES_DV_CHECK_RECORD_LINE_CREATE_SUB_TYPE = "创建设备点检记录明细";
    String MES_DV_CHECK_RECORD_LINE_CREATE_SUCCESS = "创建设备了点检记录明细【{{#lineId}}】";
    String MES_DV_CHECK_RECORD_LINE_UPDATE_SUB_TYPE = "更新设备点检记录明细";
    String MES_DV_CHECK_RECORD_LINE_UPDATE_SUCCESS = "更新了设备点检记录明细【{{#updateReqVO.id}}】";
    String MES_DV_CHECK_RECORD_LINE_DELETE_SUB_TYPE = "删除设备点检记录明细";
    String MES_DV_CHECK_RECORD_LINE_DELETE_SUCCESS = "删除了设备点检记录明细【{{#id}}】";

    // ======================= MES_DV_MACHINERY 设备 =======================

    String MES_DV_MACHINERY_TYPE_ITEM = "MES 设备";
    String MES_DV_MACHINERY_CREATE_SUB_TYPE = "创建设备";
    String MES_DV_MACHINERY_CREATE_SUCCESS = "创建了设备【{{#machineryId}}】";
    String MES_DV_MACHINERY_UPDATE_SUB_TYPE = "更新设备";
    String MES_DV_MACHINERY_UPDATE_SUCCESS = "更新了设备【{{#updateReqVO.id}}】";
    String MES_DV_MACHINERY_DELETE_SUB_TYPE = "删除设备";
    String MES_DV_MACHINERY_DELETE_SUCCESS = "删除了设备【{{#id}}】";
    String MES_DV_MACHINERY_IMPORT_SUB_TYPE = "导入设备";
    String MES_DV_MACHINERY_IMPORT_SUCCESS = "导入了 {{#importCount}} 条设备";

    // ======================= MES_DV_MACHINERY_TYPE 设备类型 =======================

    String MES_DV_MACHINERY_TYPE_TYPE = "MES 设备类型";
    String MES_DV_MACHINERY_TYPE_CREATE_SUB_TYPE = "创建设备类型";
    String MES_DV_MACHINERY_TYPE_CREATE_SUCCESS = "创建了设备类型【{{#machineryTypeId}}】";
    String MES_DV_MACHINERY_TYPE_UPDATE_SUB_TYPE = "更新设备类型";
    String MES_DV_MACHINERY_TYPE_UPDATE_SUCCESS = "更新了设备类型【{{#updateReqVO.id}}】";
    String MES_DV_MACHINERY_TYPE_DELETE_SUB_TYPE = "删除设备类型";
    String MES_DV_MACHINERY_TYPE_DELETE_SUCCESS = "删除了设备类型【{{#id}}】";

    // ======================= MES_DV_MAINTEN_RECORD 设备保养记录 =======================

    String MES_DV_MAINTEN_RECORD_TYPE = "MES 设备保养记录";
    String MES_DV_MAINTEN_RECORD_CREATE_SUB_TYPE = "创建设备保养记录";
    String MES_DV_MAINTEN_RECORD_CREATE_SUCCESS = "创建设备了保养记录【{{#recordId}}】";
    String MES_DV_MAINTEN_RECORD_UPDATE_SUB_TYPE = "更新设备保养记录";
    String MES_DV_MAINTEN_RECORD_UPDATE_SUCCESS = "更新了设备保养记录【{{#updateReqVO.id}}】";
    String MES_DV_MAINTEN_RECORD_SUBMIT_SUB_TYPE = "提交设备保养记录";
    String MES_DV_MAINTEN_RECORD_SUBMIT_SUCCESS = "提交了设备保养记录【{{#id}}】";
    String MES_DV_MAINTEN_RECORD_DELETE_SUB_TYPE = "删除设备保养记录";
    String MES_DV_MAINTEN_RECORD_DELETE_SUCCESS = "删除了设备保养记录【{{#id}}】";

    // ======================= MES_DV_MAINTEN_RECORD_LINE 设备保养记录明细 =======================

    String MES_DV_MAINTEN_RECORD_LINE_TYPE = "MES 设备保养记录明细";
    String MES_DV_MAINTEN_RECORD_LINE_CREATE_SUB_TYPE = "创建设备保养记录明细";
    String MES_DV_MAINTEN_RECORD_LINE_CREATE_SUCCESS = "创建设备了保养记录明细【{{#lineId}}】";
    String MES_DV_MAINTEN_RECORD_LINE_UPDATE_SUB_TYPE = "更新设备保养记录明细";
    String MES_DV_MAINTEN_RECORD_LINE_UPDATE_SUCCESS = "更新了设备保养记录明细【{{#updateReqVO.id}}】";
    String MES_DV_MAINTEN_RECORD_LINE_DELETE_SUB_TYPE = "删除设备保养记录明细";
    String MES_DV_MAINTEN_RECORD_LINE_DELETE_SUCCESS = "删除了设备保养记录明细【{{#id}}】";

    // ======================= MES_DV_REPAIR 维修工单 =======================

    String MES_DV_REPAIR_TYPE = "MES 维修工单";
    String MES_DV_REPAIR_CREATE_SUB_TYPE = "创建维修工单";
    String MES_DV_REPAIR_CREATE_SUCCESS = "创建了维修工单【{{#repairId}}】";
    String MES_DV_REPAIR_UPDATE_SUB_TYPE = "更新维修工单";
    String MES_DV_REPAIR_UPDATE_SUCCESS = "更新了维修工单【{{#updateReqVO.id}}】";
    String MES_DV_REPAIR_DELETE_SUB_TYPE = "删除维修工单";
    String MES_DV_REPAIR_DELETE_SUCCESS = "删除了维修工单【{{#id}}】";
    String MES_DV_REPAIR_SUBMIT_SUB_TYPE = "提交维修工单";
    String MES_DV_REPAIR_SUBMIT_SUCCESS = "提交了维修工单【{{#id}}】";
    String MES_DV_REPAIR_CONFIRM_SUB_TYPE = "确认维修工单";
    String MES_DV_REPAIR_CONFIRM_SUCCESS = "确认了维修工单【{{#confirmReqVO.id}}】";
    String MES_DV_REPAIR_FINISH_SUB_TYPE = "完成维修验收";
    String MES_DV_REPAIR_FINISH_SUCCESS = "完成了维修工单【{{#id}}】的验收";

    // ======================= MES_DV_REPAIR_LINE 维修工单明细 =======================

    String MES_DV_REPAIR_LINE_TYPE = "MES 维修工单明细";
    String MES_DV_REPAIR_LINE_CREATE_SUB_TYPE = "创建维修工单明细";
    String MES_DV_REPAIR_LINE_CREATE_SUCCESS = "创建了维修工单明细【{{#lineId}}】";
    String MES_DV_REPAIR_LINE_UPDATE_SUB_TYPE = "更新维修工单明细";
    String MES_DV_REPAIR_LINE_UPDATE_SUCCESS = "更新了维修工单明细【{{#updateReqVO.id}}】";
    String MES_DV_REPAIR_LINE_DELETE_SUB_TYPE = "删除维修工单明细";
    String MES_DV_REPAIR_LINE_DELETE_SUCCESS = "删除了维修工单明细【{{#id}}】";

    // ======================= MES_DV_SUBJECT 点检保养项目 =======================

    String MES_DV_SUBJECT_TYPE = "MES 点检保养项目";
    String MES_DV_SUBJECT_CREATE_SUB_TYPE = "创建点检保养项目";
    String MES_DV_SUBJECT_CREATE_SUCCESS = "创建了点检保养项目【{{#subjectId}}】";
    String MES_DV_SUBJECT_UPDATE_SUB_TYPE = "更新点检保养项目";
    String MES_DV_SUBJECT_UPDATE_SUCCESS = "更新了点检保养项目【{{#updateReqVO.id}}】";
    String MES_DV_SUBJECT_DELETE_SUB_TYPE = "删除点检保养项目";
    String MES_DV_SUBJECT_DELETE_SUCCESS = "删除了点检保养项目【{{#id}}】";

    // ======================= MES_QC_DEFECT 缺陷类型 =======================

    String MES_QC_DEFECT_TYPE = "MES 缺陷类型";
    String MES_QC_DEFECT_CREATE_SUB_TYPE = "创建缺陷类型";
    String MES_QC_DEFECT_CREATE_SUCCESS = "创建了缺陷类型【{{#defectId}}】";
    String MES_QC_DEFECT_UPDATE_SUB_TYPE = "更新缺陷类型";
    String MES_QC_DEFECT_UPDATE_SUCCESS = "更新了缺陷类型【{{#updateReqVO.id}}】";
    String MES_QC_DEFECT_DELETE_SUB_TYPE = "删除缺陷类型";
    String MES_QC_DEFECT_DELETE_SUCCESS = "删除了缺陷类型【{{#id}}】";

    // ======================= MES_QC_DEFECT_RECORD 质检缺陷记录 =======================

    String MES_QC_DEFECT_RECORD_TYPE = "MES 质检缺陷记录";
    String MES_QC_DEFECT_RECORD_CREATE_SUB_TYPE = "创建质检缺陷记录";
    String MES_QC_DEFECT_RECORD_CREATE_SUCCESS = "创建了质检缺陷记录【{{#defectRecordId}}】";
    String MES_QC_DEFECT_RECORD_UPDATE_SUB_TYPE = "更新质检缺陷记录";
    String MES_QC_DEFECT_RECORD_UPDATE_SUCCESS = "更新了质检缺陷记录【{{#updateReqVO.id}}】";
    String MES_QC_DEFECT_RECORD_DELETE_SUB_TYPE = "删除质检缺陷记录";
    String MES_QC_DEFECT_RECORD_DELETE_SUCCESS = "删除了质检缺陷记录【{{#id}}】";

    // ======================= MES_QC_INDICATOR 质检指标 =======================

    String MES_QC_INDICATOR_TYPE = "MES 质检指标";
    String MES_QC_INDICATOR_CREATE_SUB_TYPE = "创建质检指标";
    String MES_QC_INDICATOR_CREATE_SUCCESS = "创建了质检指标【{{#indicatorId}}】";
    String MES_QC_INDICATOR_UPDATE_SUB_TYPE = "更新质检指标";
    String MES_QC_INDICATOR_UPDATE_SUCCESS = "更新了质检指标【{{#updateReqVO.id}}】";
    String MES_QC_INDICATOR_DELETE_SUB_TYPE = "删除质检指标";
    String MES_QC_INDICATOR_DELETE_SUCCESS = "删除了质检指标【{{#id}}】";

    // ======================= MES_QC_INDICATOR_RESULT 检验结果 =======================

    String MES_QC_INDICATOR_RESULT_TYPE = "MES 检验结果";
    String MES_QC_INDICATOR_RESULT_CREATE_SUB_TYPE = "创建检验结果";
    String MES_QC_INDICATOR_RESULT_CREATE_SUCCESS = "创建了检验结果【{{#indicatorResultId}}】";
    String MES_QC_INDICATOR_RESULT_UPDATE_SUB_TYPE = "更新检验结果";
    String MES_QC_INDICATOR_RESULT_UPDATE_SUCCESS = "更新了检验结果【{{#updateReqVO.id}}】";
    String MES_QC_INDICATOR_RESULT_DELETE_SUB_TYPE = "删除检验结果";
    String MES_QC_INDICATOR_RESULT_DELETE_SUCCESS = "删除了检验结果【{{#id}}】";

    // ======================= MES_QC_IPQC 过程检验 =======================

    String MES_QC_IPQC_TYPE = "MES 过程检验单";
    String MES_QC_IPQC_CREATE_SUB_TYPE = "创建过程检验单";
    String MES_QC_IPQC_CREATE_SUCCESS = "创建了过程检验单【{{#ipqcId}}】";
    String MES_QC_IPQC_UPDATE_SUB_TYPE = "更新过程检验单";
    String MES_QC_IPQC_UPDATE_SUCCESS = "更新了过程检验单【{{#updateReqVO.id}}】";
    String MES_QC_IPQC_FINISH_SUB_TYPE = "完成过程检验单";
    String MES_QC_IPQC_FINISH_SUCCESS = "完成了过程检验单【{{#id}}】";
    String MES_QC_IPQC_DELETE_SUB_TYPE = "删除过程检验单";
    String MES_QC_IPQC_DELETE_SUCCESS = "删除了过程检验单【{{#id}}】";

    // ======================= MES_QC_IQC 来料检验 =======================

    String MES_QC_IQC_TYPE = "MES 来料检验单";
    String MES_QC_IQC_CREATE_SUB_TYPE = "创建来料检验单";
    String MES_QC_IQC_CREATE_SUCCESS = "创建了来料检验单【{{#iqcId}}】";
    String MES_QC_IQC_UPDATE_SUB_TYPE = "更新来料检验单";
    String MES_QC_IQC_UPDATE_SUCCESS = "更新了来料检验单【{{#updateReqVO.id}}】";
    String MES_QC_IQC_FINISH_SUB_TYPE = "完成来料检验单";
    String MES_QC_IQC_FINISH_SUCCESS = "完成了来料检验单【{{#id}}】";
    String MES_QC_IQC_DELETE_SUB_TYPE = "删除来料检验单";
    String MES_QC_IQC_DELETE_SUCCESS = "删除了来料检验单【{{#id}}】";

    // ======================= MES_QC_OQC 出货检验 =======================

    String MES_QC_OQC_TYPE = "MES 出货检验单";
    String MES_QC_OQC_CREATE_SUB_TYPE = "创建出货检验单";
    String MES_QC_OQC_CREATE_SUCCESS = "创建了出货检验单【{{#oqcId}}】";
    String MES_QC_OQC_UPDATE_SUB_TYPE = "更新出货检验单";
    String MES_QC_OQC_UPDATE_SUCCESS = "更新了出货检验单【{{#updateReqVO.id}}】";
    String MES_QC_OQC_FINISH_SUB_TYPE = "完成出货检验单";
    String MES_QC_OQC_FINISH_SUCCESS = "完成了出货检验单【{{#id}}】";
    String MES_QC_OQC_DELETE_SUB_TYPE = "删除出货检验单";
    String MES_QC_OQC_DELETE_SUCCESS = "删除了出货检验单【{{#id}}】";

    // ======================= MES_QC_RQC 退货检验 =======================

    String MES_QC_RQC_TYPE = "MES 退货检验单";
    String MES_QC_RQC_CREATE_SUB_TYPE = "创建退货检验单";
    String MES_QC_RQC_CREATE_SUCCESS = "创建了退货检验单【{{#rqcId}}】";
    String MES_QC_RQC_UPDATE_SUB_TYPE = "更新退货检验单";
    String MES_QC_RQC_UPDATE_SUCCESS = "更新了退货检验单【{{#updateReqVO.id}}】";
    String MES_QC_RQC_FINISH_SUB_TYPE = "完成退货检验单";
    String MES_QC_RQC_FINISH_SUCCESS = "完成了退货检验单【{{#id}}】";
    String MES_QC_RQC_DELETE_SUB_TYPE = "删除退货检验单";
    String MES_QC_RQC_DELETE_SUCCESS = "删除了退货检验单【{{#id}}】";

    // ======================= MES_QC_TEMPLATE 质检方案 =======================

    String MES_QC_TEMPLATE_TYPE = "MES 质检方案";
    String MES_QC_TEMPLATE_CREATE_SUB_TYPE = "创建质检方案";
    String MES_QC_TEMPLATE_CREATE_SUCCESS = "创建了质检方案【{{#templateId}}】";
    String MES_QC_TEMPLATE_UPDATE_SUB_TYPE = "更新质检方案";
    String MES_QC_TEMPLATE_UPDATE_SUCCESS = "更新了质检方案【{{#updateReqVO.id}}】";
    String MES_QC_TEMPLATE_DELETE_SUB_TYPE = "删除质检方案";
    String MES_QC_TEMPLATE_DELETE_SUCCESS = "删除了质检方案【{{#id}}】";

    // ======================= MES_QC_TEMPLATE_INDICATOR 质检方案检测指标项 =======================

    String MES_QC_TEMPLATE_INDICATOR_TYPE = "MES 质检方案检测指标项";
    String MES_QC_TEMPLATE_INDICATOR_CREATE_SUB_TYPE = "创建质检方案检测指标项";
    String MES_QC_TEMPLATE_INDICATOR_CREATE_SUCCESS = "创建了质检方案检测指标项【{{#templateIndicatorId}}】";
    String MES_QC_TEMPLATE_INDICATOR_UPDATE_SUB_TYPE = "更新质检方案检测指标项";
    String MES_QC_TEMPLATE_INDICATOR_UPDATE_SUCCESS = "更新了质检方案检测指标项【{{#updateReqVO.id}}】";
    String MES_QC_TEMPLATE_INDICATOR_DELETE_SUB_TYPE = "删除质检方案检测指标项";
    String MES_QC_TEMPLATE_INDICATOR_DELETE_SUCCESS = "删除了质检方案检测指标项【{{#id}}】";

    // ======================= MES_QC_TEMPLATE_ITEM 质检方案产品关联 =======================

    String MES_QC_TEMPLATE_ITEM_TYPE = "MES 质检方案产品关联";
    String MES_QC_TEMPLATE_ITEM_CREATE_SUB_TYPE = "创建质检方案产品关联";
    String MES_QC_TEMPLATE_ITEM_CREATE_SUCCESS = "创建了质检方案产品关联【{{#templateItemId}}】";
    String MES_QC_TEMPLATE_ITEM_UPDATE_SUB_TYPE = "更新质检方案产品关联";
    String MES_QC_TEMPLATE_ITEM_UPDATE_SUCCESS = "更新了质检方案产品关联【{{#updateReqVO.id}}】";
    String MES_QC_TEMPLATE_ITEM_DELETE_SUB_TYPE = "删除质检方案产品关联";
    String MES_QC_TEMPLATE_ITEM_DELETE_SUCCESS = "删除了质检方案产品关联【{{#id}}】";

    // ======================= MES_CAL_HOLIDAY 假期设置 =======================

    String MES_CAL_HOLIDAY_TYPE = "MES 假期设置";
    String MES_CAL_HOLIDAY_SAVE_SUB_TYPE = "保存假期设置";
    String MES_CAL_HOLIDAY_SAVE_SUCCESS = "保存了【{{#saveReqVO.day}}】的假期设置";

    // ======================= MES_CAL_PLAN 排班计划 =======================

    String MES_CAL_PLAN_TYPE = "MES 排班计划";
    String MES_CAL_PLAN_CREATE_SUB_TYPE = "创建排班计划";
    String MES_CAL_PLAN_CREATE_SUCCESS = "创建了排班计划【{{#planId}}】";
    String MES_CAL_PLAN_UPDATE_SUB_TYPE = "更新排班计划";
    String MES_CAL_PLAN_UPDATE_SUCCESS = "更新了排班计划【{{#updateReqVO.id}}】";
    String MES_CAL_PLAN_CONFIRM_SUB_TYPE = "确认排班计划";
    String MES_CAL_PLAN_CONFIRM_SUCCESS = "确认了排班计划【{{#id}}】";
    String MES_CAL_PLAN_DELETE_SUB_TYPE = "删除排班计划";
    String MES_CAL_PLAN_DELETE_SUCCESS = "删除了排班计划【{{#id}}】";

    // ======================= MES_CAL_PLAN_SHIFT 计划班次 =======================

    String MES_CAL_PLAN_SHIFT_TYPE = "MES 计划班次";
    String MES_CAL_PLAN_SHIFT_CREATE_SUB_TYPE = "创建计划班次";
    String MES_CAL_PLAN_SHIFT_CREATE_SUCCESS = "创建了计划班次【{{#planShiftId}}】";
    String MES_CAL_PLAN_SHIFT_UPDATE_SUB_TYPE = "更新计划班次";
    String MES_CAL_PLAN_SHIFT_UPDATE_SUCCESS = "更新了计划班次【{{#updateReqVO.id}}】";
    String MES_CAL_PLAN_SHIFT_DELETE_SUB_TYPE = "删除计划班次";
    String MES_CAL_PLAN_SHIFT_DELETE_SUCCESS = "删除了计划班次【{{#id}}】";

    // ======================= MES_CAL_PLAN_TEAM 计划班组 =======================

    String MES_CAL_PLAN_TEAM_TYPE = "MES 计划班组";
    String MES_CAL_PLAN_TEAM_CREATE_SUB_TYPE = "创建计划班组";
    String MES_CAL_PLAN_TEAM_CREATE_SUCCESS = "创建了计划班组【{{#planTeamId}}】";
    String MES_CAL_PLAN_TEAM_DELETE_SUB_TYPE = "删除计划班组";
    String MES_CAL_PLAN_TEAM_DELETE_SUCCESS = "删除了计划班组【{{#id}}】";

    // ======================= MES_CAL_TEAM 班组 =======================

    String MES_CAL_TEAM_TYPE = "MES 班组";
    String MES_CAL_TEAM_CREATE_SUB_TYPE = "创建班组";
    String MES_CAL_TEAM_CREATE_SUCCESS = "创建了班组【{{#teamId}}】";
    String MES_CAL_TEAM_UPDATE_SUB_TYPE = "更新班组";
    String MES_CAL_TEAM_UPDATE_SUCCESS = "更新了班组【{{#updateReqVO.id}}】";
    String MES_CAL_TEAM_DELETE_SUB_TYPE = "删除班组";
    String MES_CAL_TEAM_DELETE_SUCCESS = "删除了班组【{{#id}}】";

    // ======================= MES_CAL_TEAM_MEMBER 班组成员 =======================

    String MES_CAL_TEAM_MEMBER_TYPE = "MES 班组成员";
    String MES_CAL_TEAM_MEMBER_CREATE_SUB_TYPE = "创建班组成员";
    String MES_CAL_TEAM_MEMBER_CREATE_SUCCESS = "创建了班组成员【{{#teamMemberId}}】";
    String MES_CAL_TEAM_MEMBER_DELETE_SUB_TYPE = "删除班组成员";
    String MES_CAL_TEAM_MEMBER_DELETE_SUCCESS = "删除了班组成员【{{#id}}】";

    // ======================= MES_TM_TOOL 工装工具 =======================

    String MES_TM_TOOL_TYPE_ITEM = "MES 工装工具";
    String MES_TM_TOOL_CREATE_SUB_TYPE = "创建工具";
    String MES_TM_TOOL_CREATE_SUCCESS = "创建了工具【{{#toolId}}】";
    String MES_TM_TOOL_UPDATE_SUB_TYPE = "更新工具";
    String MES_TM_TOOL_UPDATE_SUCCESS = "更新了工具【{{#updateReqVO.id}}】";
    String MES_TM_TOOL_DELETE_SUB_TYPE = "删除工具";
    String MES_TM_TOOL_DELETE_SUCCESS = "删除了工具【{{#id}}】";

    // ======================= MES_TM_TOOL_TYPE 工装工具类型 =======================

    String MES_TM_TOOL_TYPE_TYPE = "MES 工装工具类型";
    String MES_TM_TOOL_TYPE_CREATE_SUB_TYPE = "创建工具类型";
    String MES_TM_TOOL_TYPE_CREATE_SUCCESS = "创建了工具类型【{{#toolTypeId}}】";
    String MES_TM_TOOL_TYPE_UPDATE_SUB_TYPE = "更新工具类型";
    String MES_TM_TOOL_TYPE_UPDATE_SUCCESS = "更新了工具类型【{{#updateReqVO.id}}】";
    String MES_TM_TOOL_TYPE_DELETE_SUB_TYPE = "删除工具类型";
    String MES_TM_TOOL_TYPE_DELETE_SUCCESS = "删除了工具类型【{{#id}}】";

}
