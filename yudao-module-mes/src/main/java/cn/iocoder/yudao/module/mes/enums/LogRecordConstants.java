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

}
