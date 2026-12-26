package cn.iocoder.yudao.module.iot.enums;

/**
 * IoT 操作日志枚举
 * 目的：统一管理，也减少 Service 里各种“复杂”字符串
 */
public interface LogRecordConstants {

    // ======================= IOT_ALERT_CONFIG 告警配置 =======================

    String IOT_ALERT_CONFIG_TYPE = "IoT 告警配置";
    String IOT_ALERT_CONFIG_CREATE_SUB_TYPE = "创建告警配置";
    String IOT_ALERT_CONFIG_CREATE_SUCCESS = "创建了告警配置【{{#alertConfigId}}】";
    String IOT_ALERT_CONFIG_UPDATE_SUB_TYPE = "更新告警配置";
    String IOT_ALERT_CONFIG_UPDATE_SUCCESS = "更新了告警配置【{{#updateReqVO.id}}】";
    String IOT_ALERT_CONFIG_DELETE_SUB_TYPE = "删除告警配置";
    String IOT_ALERT_CONFIG_DELETE_SUCCESS = "删除了告警配置【{{#id}}】";

    // ======================= IOT_ALERT_RECORD 告警记录 =======================

    String IOT_ALERT_RECORD_TYPE = "IoT 告警记录";
    String IOT_ALERT_RECORD_PROCESS_SUB_TYPE = "处理告警记录";
    String IOT_ALERT_RECORD_PROCESS_SUCCESS = "处理了 {{#processCount}} 条告警记录";

    // ======================= IOT_DEVICE 设备 =======================

    String IOT_DEVICE_TYPE = "IoT 设备";
    String IOT_DEVICE_CREATE_SUB_TYPE = "创建设备";
    String IOT_DEVICE_CREATE_SUCCESS = "创建了设备【{{#deviceId}}】";
    String IOT_DEVICE_UPDATE_SUB_TYPE = "更新设备";
    String IOT_DEVICE_UPDATE_SUCCESS = "更新了设备【{{#updateReqVO.id}}】";
    String IOT_DEVICE_BIND_GATEWAY_SUB_TYPE = "绑定网关";
    String IOT_DEVICE_BIND_GATEWAY_SUCCESS = "向网关【{{#gatewayId}}】绑定了 {{#bindCount}} 台子设备";
    String IOT_DEVICE_UNBIND_GATEWAY_SUB_TYPE = "解绑网关";
    String IOT_DEVICE_UNBIND_GATEWAY_SUCCESS = "从网关【{{#gatewayId}}】解绑了 {{#unbindCount}} 台子设备";
    String IOT_DEVICE_UPDATE_GROUP_SUB_TYPE = "批量更新设备分组";
    String IOT_DEVICE_UPDATE_GROUP_SUCCESS = "批量更新了 {{#groupCount}} 台设备的分组";
    String IOT_DEVICE_DELETE_SUB_TYPE = "删除设备";
    String IOT_DEVICE_DELETE_SUCCESS = "删除了设备【{{#id}}】";
    String IOT_DEVICE_DELETE_LIST_SUB_TYPE = "批量删除设备";
    String IOT_DEVICE_DELETE_LIST_SUCCESS = "批量删除了 {{#deleteCount}} 台设备";
    String IOT_DEVICE_IMPORT_SUB_TYPE = "导入设备";
    String IOT_DEVICE_IMPORT_SUCCESS = "导入了设备数据";

    // ======================= IOT_DEVICE_GROUP 设备分组 =======================

    String IOT_DEVICE_GROUP_TYPE = "IoT 设备分组";
    String IOT_DEVICE_GROUP_CREATE_SUB_TYPE = "创建设备分组";
    String IOT_DEVICE_GROUP_CREATE_SUCCESS = "创建设备分组【{{#deviceGroupId}}】";
    String IOT_DEVICE_GROUP_UPDATE_SUB_TYPE = "更新设备分组";
    String IOT_DEVICE_GROUP_UPDATE_SUCCESS = "更新了设备分组【{{#updateReqVO.id}}】";
    String IOT_DEVICE_GROUP_DELETE_SUB_TYPE = "删除设备分组";
    String IOT_DEVICE_GROUP_DELETE_SUCCESS = "删除了设备分组【{{#id}}】";

    // ======================= IOT_DEVICE_MESSAGE 设备消息 =======================

    String IOT_DEVICE_MESSAGE_TYPE = "IoT 设备消息";
    String IOT_DEVICE_MESSAGE_SEND_SUB_TYPE = "发送设备消息";
    String IOT_DEVICE_MESSAGE_SEND_SUCCESS = "向设备发送了模拟消息【{{#messageId}}】";

    // ======================= IOT_DEVICE_MODBUS_CONFIG Modbus 配置 =======================

    String IOT_DEVICE_MODBUS_CONFIG_TYPE = "IoT Modbus 配置";
    String IOT_DEVICE_MODBUS_CONFIG_SAVE_SUB_TYPE = "保存 Modbus 配置";
    String IOT_DEVICE_MODBUS_CONFIG_SAVE_SUCCESS = "保存了设备【{{#saveReqVO.deviceId}}】的 Modbus 配置";

    // ======================= IOT_DEVICE_MODBUS_POINT Modbus 点位 =======================

    String IOT_DEVICE_MODBUS_POINT_TYPE = "IoT Modbus 点位";
    String IOT_DEVICE_MODBUS_POINT_CREATE_SUB_TYPE = "创建 Modbus 点位";
    String IOT_DEVICE_MODBUS_POINT_CREATE_SUCCESS = "创建了 Modbus 点位【{{#pointId}}】";
    String IOT_DEVICE_MODBUS_POINT_UPDATE_SUB_TYPE = "更新 Modbus 点位";
    String IOT_DEVICE_MODBUS_POINT_UPDATE_SUCCESS = "更新了 Modbus 点位【{{#updateReqVO.id}}】";
    String IOT_DEVICE_MODBUS_POINT_DELETE_SUB_TYPE = "删除 Modbus 点位";
    String IOT_DEVICE_MODBUS_POINT_DELETE_SUCCESS = "删除了 Modbus 点位【{{#id}}】";

    // ======================= IOT_OTA_FIRMWARE 固件 =======================

    String IOT_OTA_FIRMWARE_TYPE = "IoT OTA 固件";
    String IOT_OTA_FIRMWARE_CREATE_SUB_TYPE = "创建固件";
    String IOT_OTA_FIRMWARE_CREATE_SUCCESS = "创建了固件【{{#firmwareId}}】";
    String IOT_OTA_FIRMWARE_UPDATE_SUB_TYPE = "更新固件";
    String IOT_OTA_FIRMWARE_UPDATE_SUCCESS = "更新了固件【{{#updateReqVO.id}}】";
    String IOT_OTA_FIRMWARE_DELETE_SUB_TYPE = "删除固件";
    String IOT_OTA_FIRMWARE_DELETE_SUCCESS = "删除了固件【{{#id}}】";

    // ======================= IOT_OTA_TASK OTA 升级任务 =======================

    String IOT_OTA_TASK_TYPE = "IoT OTA 升级任务";
    String IOT_OTA_TASK_CREATE_SUB_TYPE = "创建升级任务";
    String IOT_OTA_TASK_CREATE_SUCCESS = "创建了升级任务【{{#otaTaskId}}】";
    String IOT_OTA_TASK_CANCEL_SUB_TYPE = "取消升级任务";
    String IOT_OTA_TASK_CANCEL_SUCCESS = "取消了升级任务【{{#id}}】";

    // ======================= IOT_OTA_TASK_RECORD OTA 任务记录 =======================

    String IOT_OTA_TASK_RECORD_TYPE = "IoT OTA 任务记录";
    String IOT_OTA_TASK_RECORD_CANCEL_SUB_TYPE = "取消升级记录";
    String IOT_OTA_TASK_RECORD_CANCEL_SUCCESS = "取消了升级记录【{{#id}}】";

    // ======================= IOT_PRODUCT_CATEGORY 产品分类 =======================

    String IOT_PRODUCT_CATEGORY_TYPE = "IoT 产品分类";
    String IOT_PRODUCT_CATEGORY_CREATE_SUB_TYPE = "创建产品分类";
    String IOT_PRODUCT_CATEGORY_CREATE_SUCCESS = "创建了产品分类【{{#categoryId}}】";
    String IOT_PRODUCT_CATEGORY_UPDATE_SUB_TYPE = "更新产品分类";
    String IOT_PRODUCT_CATEGORY_UPDATE_SUCCESS = "更新了产品分类【{{#updateReqVO.id}}】";
    String IOT_PRODUCT_CATEGORY_DELETE_SUB_TYPE = "删除产品分类";
    String IOT_PRODUCT_CATEGORY_DELETE_SUCCESS = "删除了产品分类【{{#id}}】";

    // ======================= IOT_PRODUCT 产品 =======================

    String IOT_PRODUCT_TYPE = "IoT 产品";
    String IOT_PRODUCT_CREATE_SUB_TYPE = "创建产品";
    String IOT_PRODUCT_CREATE_SUCCESS = "创建了产品【{{#productId}}】";
    String IOT_PRODUCT_UPDATE_SUB_TYPE = "更新产品";
    String IOT_PRODUCT_UPDATE_SUCCESS = "更新了产品【{{#updateReqVO.id}}】";
    String IOT_PRODUCT_STATUS_SUB_TYPE = "更新产品状态";
    String IOT_PRODUCT_STATUS_SUCCESS = "更新了产品【{{#id}}】的状态";
    String IOT_PRODUCT_DELETE_SUB_TYPE = "删除产品";
    String IOT_PRODUCT_DELETE_SUCCESS = "删除了产品【{{#id}}】";
    String IOT_PRODUCT_SYNC_PROPERTY_SUB_TYPE = "同步产品属性表";
    String IOT_PRODUCT_SYNC_PROPERTY_SUCCESS = "同步了产品【{{#id}}】的属性表";

    // ======================= IOT_DATA_RULE 数据流转规则 =======================

    String IOT_DATA_RULE_TYPE = "IoT 数据流转规则";
    String IOT_DATA_RULE_CREATE_SUB_TYPE = "创建数据流转规则";
    String IOT_DATA_RULE_CREATE_SUCCESS = "创建了数据流转规则【{{#dataRuleId}}】";
    String IOT_DATA_RULE_UPDATE_SUB_TYPE = "更新数据流转规则";
    String IOT_DATA_RULE_UPDATE_SUCCESS = "更新了数据流转规则【{{#updateReqVO.id}}】";
    String IOT_DATA_RULE_DELETE_SUB_TYPE = "删除数据流转规则";
    String IOT_DATA_RULE_DELETE_SUCCESS = "删除了数据流转规则【{{#id}}】";

    // ======================= IOT_DATA_SINK 数据目的 =======================

    String IOT_DATA_SINK_TYPE = "IoT 数据目的";
    String IOT_DATA_SINK_CREATE_SUB_TYPE = "创建数据目的";
    String IOT_DATA_SINK_CREATE_SUCCESS = "创建了数据目的【{{#dataSinkId}}】";
    String IOT_DATA_SINK_UPDATE_SUB_TYPE = "更新数据目的";
    String IOT_DATA_SINK_UPDATE_SUCCESS = "更新了数据目的【{{#updateReqVO.id}}】";
    String IOT_DATA_SINK_DELETE_SUB_TYPE = "删除数据目的";
    String IOT_DATA_SINK_DELETE_SUCCESS = "删除了数据目的【{{#id}}】";

    // ======================= IOT_SCENE_RULE 场景规则 =======================

    String IOT_SCENE_RULE_TYPE = "IoT 场景规则";
    String IOT_SCENE_RULE_CREATE_SUB_TYPE = "创建场景规则";
    String IOT_SCENE_RULE_CREATE_SUCCESS = "创建了场景规则【{{#sceneRuleId}}】";
    String IOT_SCENE_RULE_UPDATE_SUB_TYPE = "更新场景规则";
    String IOT_SCENE_RULE_UPDATE_SUCCESS = "更新了场景规则【{{#updateReqVO.id}}】";
    String IOT_SCENE_RULE_STATUS_SUB_TYPE = "更新场景规则状态";
    String IOT_SCENE_RULE_STATUS_SUCCESS = "更新了场景规则【{{#updateReqVO.id}}】的状态";
    String IOT_SCENE_RULE_DELETE_SUB_TYPE = "删除场景规则";
    String IOT_SCENE_RULE_DELETE_SUCCESS = "删除了场景规则【{{#id}}】";

    // ======================= IOT_THING_MODEL 物模型 =======================

    String IOT_THING_MODEL_TYPE = "IoT 物模型";
    String IOT_THING_MODEL_CREATE_SUB_TYPE = "创建物模型";
    String IOT_THING_MODEL_CREATE_SUCCESS = "创建了物模型【{{#thingModelId}}】";
    String IOT_THING_MODEL_UPDATE_SUB_TYPE = "更新物模型";
    String IOT_THING_MODEL_UPDATE_SUCCESS = "更新了物模型【{{#updateReqVO.id}}】";
    String IOT_THING_MODEL_DELETE_SUB_TYPE = "删除物模型";
    String IOT_THING_MODEL_DELETE_SUCCESS = "删除了物模型【{{#id}}】";

}
