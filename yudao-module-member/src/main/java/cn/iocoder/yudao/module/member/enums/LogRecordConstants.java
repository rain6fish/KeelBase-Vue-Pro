package cn.iocoder.yudao.module.member.enums;

/**
 * Member 模块的操作日志常量
 *
 * Operation-log constants for the member module.
 */
public interface LogRecordConstants {

    // ======================= MEMBER_USER 会员用户 =======================

    String MEMBER_USER_TYPE = "MEMBER 会员用户";
    String MEMBER_USER_UPDATE_SUB_TYPE = "管理员更新会员资料";
    String MEMBER_USER_UPDATE_SUCCESS = "管理员更新会员【{{#updateReqVO.id}}】的资料，状态 {{#updateReqVO.status}}";
    String MEMBER_USER_UPDATE_LEVEL_SUB_TYPE = "管理员调整会员等级";
    String MEMBER_USER_UPDATE_LEVEL_SUCCESS = "管理员将会员【{{#updateReqVO.id}}】的等级从 {{#oldLevelId}} 调整为 {{#newLevelId}}";
    String MEMBER_USER_UPDATE_POINT_SUB_TYPE = "管理员调整会员积分";
    String MEMBER_USER_UPDATE_POINT_SUCCESS = "管理员将会员【{{#userId}}】的积分{{#direction}} {{#point}} 分";

    // ======================= MEMBER_CONFIG 会员配置 =======================

    String MEMBER_CONFIG_TYPE = "MEMBER 会员配置";
    String MEMBER_CONFIG_SAVE_SUB_TYPE = "保存会员配置";
    String MEMBER_CONFIG_SAVE_SUCCESS = "保存会员配置【{{#config.id}}】，修改积分抵扣与赠送规则";

    // ======================= MEMBER_LEVEL 会员等级 =======================

    String MEMBER_LEVEL_TYPE = "MEMBER 会员等级";
    String MEMBER_LEVEL_CREATE_SUB_TYPE = "创建会员等级";
    String MEMBER_LEVEL_CREATE_SUCCESS = "创建会员等级【{{#level.name}}】，等级值 {{#level.level}}，升级经验 {{#level.experience}}";
    String MEMBER_LEVEL_UPDATE_SUB_TYPE = "更新会员等级";
    String MEMBER_LEVEL_UPDATE_SUCCESS = "更新会员等级【{{#updateReqVO.id}}】，名称【{{#updateReqVO.name}}】，等级值 {{#updateReqVO.level}}，升级经验 {{#updateReqVO.experience}}";
    String MEMBER_LEVEL_DELETE_SUB_TYPE = "删除会员等级";
    String MEMBER_LEVEL_DELETE_SUCCESS = "删除会员等级【{{#id}}】";

    // ======================= MEMBER_GROUP 用户分组 =======================

    String MEMBER_GROUP_TYPE = "MEMBER 用户分组";
    String MEMBER_GROUP_CREATE_SUB_TYPE = "创建用户分组";
    String MEMBER_GROUP_CREATE_SUCCESS = "创建用户分组【{{#group.name}}】";
    String MEMBER_GROUP_UPDATE_SUB_TYPE = "更新用户分组";
    String MEMBER_GROUP_UPDATE_SUCCESS = "更新用户分组【{{#updateReqVO.id}}】，名称【{{#updateReqVO.name}}】";
    String MEMBER_GROUP_DELETE_SUB_TYPE = "删除用户分组";
    String MEMBER_GROUP_DELETE_SUCCESS = "删除用户分组【{{#id}}】";

    // ======================= MEMBER_TAG 会员标签 =======================

    String MEMBER_TAG_TYPE = "MEMBER 会员标签";
    String MEMBER_TAG_CREATE_SUB_TYPE = "创建会员标签";
    String MEMBER_TAG_CREATE_SUCCESS = "创建会员标签【{{#tag.name}}】";
    String MEMBER_TAG_UPDATE_SUB_TYPE = "更新会员标签";
    String MEMBER_TAG_UPDATE_SUCCESS = "更新会员标签【{{#updateReqVO.id}}】，名称【{{#updateReqVO.name}}】";
    String MEMBER_TAG_DELETE_SUB_TYPE = "删除会员标签";
    String MEMBER_TAG_DELETE_SUCCESS = "删除会员标签【{{#id}}】";

    // ======================= MEMBER_SIGN_IN_CONFIG 签到规则 =======================

    String MEMBER_SIGN_IN_CONFIG_TYPE = "MEMBER 签到规则";
    String MEMBER_SIGN_IN_CONFIG_CREATE_SUB_TYPE = "创建签到规则";
    String MEMBER_SIGN_IN_CONFIG_CREATE_SUCCESS = "创建签到规则【{{#signInConfig.id}}】：第 {{#signInConfig.day}} 天，奖励积分 {{#signInConfig.point}}，奖励经验 {{#signInConfig.experience}}";
    String MEMBER_SIGN_IN_CONFIG_UPDATE_SUB_TYPE = "更新签到规则";
    String MEMBER_SIGN_IN_CONFIG_UPDATE_SUCCESS = "更新签到规则【{{#updateReqVO.id}}】：第 {{#updateReqVO.day}} 天，奖励积分 {{#updateReqVO.point}}，奖励经验 {{#updateReqVO.experience}}";
    String MEMBER_SIGN_IN_CONFIG_DELETE_SUB_TYPE = "删除签到规则";
    String MEMBER_SIGN_IN_CONFIG_DELETE_SUCCESS = "删除签到规则【{{#id}}】";

    // ======================= MEMBER_USER_SECURITY 会员账号安全 =======================

    String MEMBER_USER_SECURITY_TYPE = "MEMBER 账号安全";
    String MEMBER_USER_SECURITY_UPDATE_MOBILE_SUB_TYPE = "会员修改绑定手机";
    String MEMBER_USER_SECURITY_UPDATE_MOBILE_SUCCESS = "修改了会员【{{#userId}}】的绑定手机，新号码尾号 {{#mobileSuffix}}";
    String MEMBER_USER_SECURITY_UPDATE_PASSWORD_SUB_TYPE = "会员修改登录密码";
    String MEMBER_USER_SECURITY_UPDATE_PASSWORD_SUCCESS = "修改了会员【{{#userId}}】的登录密码";

    // ======================= MEMBER_USER_PROFILE 会员个人资料 =======================

    String MEMBER_USER_PROFILE_UPDATE_SUB_TYPE = "会员修改个人资料";
    String MEMBER_USER_PROFILE_UPDATE_SUCCESS = "修改了会员【{{#userId}}】的个人资料";

    // ======================= MEMBER_ADDRESS 收货地址 =======================

    String MEMBER_ADDRESS_TYPE = "MEMBER 收货地址";
    String MEMBER_ADDRESS_CREATE_SUB_TYPE = "创建收货地址";
    String MEMBER_ADDRESS_CREATE_SUCCESS = "创建了收货地址【{{#address.id}}】，默认地址={{#address.defaultStatus}}";
    String MEMBER_ADDRESS_UPDATE_SUB_TYPE = "修改收货地址";
    String MEMBER_ADDRESS_UPDATE_SUCCESS = "修改了收货地址【{{#updateReqVO.id}}】，默认地址={{#updateReqVO.defaultStatus}}";
    String MEMBER_ADDRESS_DELETE_SUB_TYPE = "删除收货地址";
    String MEMBER_ADDRESS_DELETE_SUCCESS = "删除了收货地址【{{#id}}】";

    // ======================= MEMBER_SIGN_IN 会员签到 =======================

    String MEMBER_SIGN_IN_TYPE = "MEMBER 签到";
    String MEMBER_SIGN_IN_CREATE_SUB_TYPE = "会员签到";
    String MEMBER_SIGN_IN_CREATE_SUCCESS = "完成了第 {{#record.day}} 天签到，获得积分 {{#record.point}}、经验 {{#record.experience}}";

}
