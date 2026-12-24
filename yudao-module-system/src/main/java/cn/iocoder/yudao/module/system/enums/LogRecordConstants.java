package cn.iocoder.yudao.module.system.enums;

/**
 * System 操作日志枚举
 * 目的：统一管理，也减少 Service 里各种“复杂”字符串
 *
 * @author 芋道源码
 */
public interface LogRecordConstants {

    // ======================= SYSTEM_USER 用户 =======================

    String SYSTEM_USER_TYPE = "SYSTEM 用户";
    String SYSTEM_USER_CREATE_SUB_TYPE = "创建用户";
    String SYSTEM_USER_CREATE_SUCCESS = "创建了用户【{{#user.nickname}}】";
    String SYSTEM_USER_UPDATE_SUB_TYPE = "更新用户";
    String SYSTEM_USER_UPDATE_SUCCESS = "更新了用户【{{#user.nickname}}】: {_DIFF{#updateReqVO}}";
    String SYSTEM_USER_DELETE_SUB_TYPE = "删除用户";
    String SYSTEM_USER_DELETE_SUCCESS = "删除了用户【{{#user.nickname}}】";
    String SYSTEM_USER_UPDATE_PASSWORD_SUB_TYPE = "重置用户密码";
    String SYSTEM_USER_UPDATE_PASSWORD_SUCCESS = "将用户【{{#user.nickname}}】的密码从【{{#user.password}}】重置为【{{#newPassword}}】";
    String SYSTEM_USER_UPDATE_STATUS_SUB_TYPE = "更新用户状态";
    String SYSTEM_USER_UPDATE_STATUS_SUCCESS = "把用户【{{#id}}】的状态改为 {{#status}}";
    String SYSTEM_USER_DELETE_LIST_SUB_TYPE = "批量删除用户";
    String SYSTEM_USER_DELETE_LIST_SUCCESS = "批量删除了 {{#ids.size()}} 个用户，首个编号为 {{#ids[0]}}";
    String SYSTEM_USER_IMPORT_SUB_TYPE = "导入用户";
    String SYSTEM_USER_IMPORT_SUCCESS = "导入了 {{#_ret.createUsernames.size()}} 个新用户、更新了 {{#_ret.updateUsernames.size()}} 个用户，失败 {{#_ret.failureUsernames.size()}} 个";

    // ======================= SYSTEM_ROLE 角色 =======================

    String SYSTEM_ROLE_TYPE = "SYSTEM 角色";
    String SYSTEM_ROLE_CREATE_SUB_TYPE = "创建角色";
    String SYSTEM_ROLE_CREATE_SUCCESS = "创建了角色【{{#role.name}}】";
    String SYSTEM_ROLE_UPDATE_SUB_TYPE = "更新角色";
    String SYSTEM_ROLE_UPDATE_SUCCESS = "更新了角色【{{#role.name}}】: {_DIFF{#updateReqVO}}";
    String SYSTEM_ROLE_DELETE_SUB_TYPE = "删除角色";
    String SYSTEM_ROLE_DELETE_SUCCESS = "删除了角色【{{#role.name}}】";
    String SYSTEM_ROLE_DELETE_LIST_SUB_TYPE = "批量删除角色";
    String SYSTEM_ROLE_DELETE_LIST_SUCCESS = "批量删除了 {{#ids.size()}} 个角色，首个编号为 {{#ids[0]}}";

    // ======================= SYSTEM_PERMISSION 权限 =======================

    String SYSTEM_PERMISSION_TYPE = "SYSTEM 权限";
    String SYSTEM_PERMISSION_ASSIGN_ROLE_MENU_SUB_TYPE = "分配角色菜单";
    String SYSTEM_PERMISSION_ASSIGN_ROLE_MENU_SUCCESS = "给角色【{{#roleId}}】分配了 {{#menuIds.size()}} 个菜单";
    String SYSTEM_PERMISSION_ASSIGN_ROLE_DATA_SCOPE_SUB_TYPE = "分配角色数据权限";
    String SYSTEM_PERMISSION_ASSIGN_ROLE_DATA_SCOPE_SUCCESS = "将角色【{{#roleId}}】的数据范围设为 {{#dataScope}}，含 {{#dataScopeDeptIds.size()}} 个部门";
    String SYSTEM_PERMISSION_ASSIGN_USER_ROLE_SUB_TYPE = "分配用户角色";
    String SYSTEM_PERMISSION_ASSIGN_USER_ROLE_SUCCESS = "给用户【{{#userId}}】分配了 {{#roleIds.size()}} 个角色";

    // ======================= SYSTEM_OAUTH2_CLIENT OAuth2 客户端 =======================

    String SYSTEM_OAUTH2_CLIENT_TYPE = "SYSTEM OAuth2 客户端";
    String SYSTEM_OAUTH2_CLIENT_CREATE_SUB_TYPE = "创建 OAuth2 客户端";
    String SYSTEM_OAUTH2_CLIENT_CREATE_SUCCESS = "创建了 OAuth2 客户端【{{#client.name}}】，客户端编号为 {{#client.clientId}}";
    String SYSTEM_OAUTH2_CLIENT_UPDATE_SUB_TYPE = "更新 OAuth2 客户端";
    String SYSTEM_OAUTH2_CLIENT_UPDATE_SUCCESS = "更新了 OAuth2 客户端【{{#updateReqVO.name}}】，客户端编号为 {{#updateReqVO.clientId}}，{{#credentialChangeText}}";
    String SYSTEM_OAUTH2_CLIENT_DELETE_SUB_TYPE = "删除 OAuth2 客户端";
    String SYSTEM_OAUTH2_CLIENT_DELETE_SUCCESS = "删除了 OAuth2 客户端【{{#client.name}}】";
    String SYSTEM_OAUTH2_CLIENT_DELETE_LIST_SUB_TYPE = "批量删除 OAuth2 客户端";
    String SYSTEM_OAUTH2_CLIENT_DELETE_LIST_SUCCESS = "批量删除了 {{#ids.size()}} 个 OAuth2 客户端，首个编号为 {{#ids[0]}}";

    // ======================= SYSTEM_SOCIAL_CLIENT 社交客户端 =======================

    String SYSTEM_SOCIAL_CLIENT_TYPE = "SYSTEM 社交客户端";
    String SYSTEM_SOCIAL_CLIENT_CREATE_SUB_TYPE = "创建社交客户端";
    String SYSTEM_SOCIAL_CLIENT_CREATE_SUCCESS = "创建了社交客户端【{{#client.name}}】，客户端编号为 {{#client.clientId}}";
    String SYSTEM_SOCIAL_CLIENT_UPDATE_SUB_TYPE = "更新社交客户端";
    String SYSTEM_SOCIAL_CLIENT_UPDATE_SUCCESS = "更新了社交客户端【{{#updateReqVO.name}}】，客户端编号为 {{#updateReqVO.clientId}}，{{#credentialChangeText}}";
    String SYSTEM_SOCIAL_CLIENT_DELETE_SUB_TYPE = "删除社交客户端";
    String SYSTEM_SOCIAL_CLIENT_DELETE_SUCCESS = "删除了社交客户端【{{#client.name}}】";
    String SYSTEM_SOCIAL_CLIENT_DELETE_LIST_SUB_TYPE = "批量删除社交客户端";
    String SYSTEM_SOCIAL_CLIENT_DELETE_LIST_SUCCESS = "批量删除了 {{#ids.size()}} 个社交客户端，首个编号为 {{#ids[0]}}";

    // ======================= SYSTEM_MAIL_ACCOUNT 邮箱账号 =======================

    String SYSTEM_MAIL_ACCOUNT_TYPE = "SYSTEM 邮箱账号";
    String SYSTEM_MAIL_ACCOUNT_CREATE_SUB_TYPE = "创建邮箱账号";
    String SYSTEM_MAIL_ACCOUNT_CREATE_SUCCESS = "创建了邮箱账号【{{#account.mail}}】，SMTP 服务器为 {{#account.host}}";
    String SYSTEM_MAIL_ACCOUNT_UPDATE_SUB_TYPE = "更新邮箱账号";
    String SYSTEM_MAIL_ACCOUNT_UPDATE_SUCCESS = "更新了邮箱账号【{{#updateReqVO.mail}}】，{{#credentialChangeText}}";
    String SYSTEM_MAIL_ACCOUNT_DELETE_SUB_TYPE = "删除邮箱账号";
    String SYSTEM_MAIL_ACCOUNT_DELETE_SUCCESS = "删除了邮箱账号【{{#account.mail}}】";
    String SYSTEM_MAIL_ACCOUNT_DELETE_LIST_SUB_TYPE = "批量删除邮箱账号";
    String SYSTEM_MAIL_ACCOUNT_DELETE_LIST_SUCCESS = "批量删除了 {{#ids.size()}} 个邮箱账号，首个编号为 {{#ids[0]}}";

    // ======================= SYSTEM_SMS_CHANNEL 短信渠道 =======================

    String SYSTEM_SMS_CHANNEL_TYPE = "SYSTEM 短信渠道";
    String SYSTEM_SMS_CHANNEL_CREATE_SUB_TYPE = "创建短信渠道";
    String SYSTEM_SMS_CHANNEL_CREATE_SUCCESS = "创建了短信渠道【{{#channel.signature}}】，渠道编码为 {{#channel.code}}";
    String SYSTEM_SMS_CHANNEL_UPDATE_SUB_TYPE = "更新短信渠道";
    String SYSTEM_SMS_CHANNEL_UPDATE_SUCCESS = "更新了短信渠道【{{#updateReqVO.signature}}】，渠道编码为 {{#updateReqVO.code}}，状态为 {{#updateReqVO.status}}，{{#credentialChangeText}}";
    String SYSTEM_SMS_CHANNEL_DELETE_SUB_TYPE = "删除短信渠道";
    String SYSTEM_SMS_CHANNEL_DELETE_SUCCESS = "删除了短信渠道【{{#channel.signature}}】，渠道编码为 {{#channel.code}}";
    String SYSTEM_SMS_CHANNEL_DELETE_LIST_SUB_TYPE = "批量删除短信渠道";
    String SYSTEM_SMS_CHANNEL_DELETE_LIST_SUCCESS = "批量删除了 {{#ids.size()}} 个短信渠道，首个编号为 {{#ids[0]}}";

    // ======================= SYSTEM_SMS_TEMPLATE 短信模板 =======================

    String SYSTEM_SMS_TEMPLATE_TYPE = "SYSTEM 短信模板";
    String SYSTEM_SMS_TEMPLATE_CREATE_SUB_TYPE = "创建短信模板";
    String SYSTEM_SMS_TEMPLATE_CREATE_SUCCESS = "创建了短信模板【{{#template.name}}】，模板编码为 {{#template.code}}";
    String SYSTEM_SMS_TEMPLATE_UPDATE_SUB_TYPE = "更新短信模板";
    String SYSTEM_SMS_TEMPLATE_UPDATE_SUCCESS = "更新了短信模板【{{#updateReqVO.name}}】，模板编码为 {{#updateReqVO.code}}";
    String SYSTEM_SMS_TEMPLATE_DELETE_SUB_TYPE = "删除短信模板";
    String SYSTEM_SMS_TEMPLATE_DELETE_SUCCESS = "删除了短信模板【{{#template.name}}】，模板编码为 {{#template.code}}";
    String SYSTEM_SMS_TEMPLATE_DELETE_LIST_SUB_TYPE = "批量删除短信模板";
    String SYSTEM_SMS_TEMPLATE_DELETE_LIST_SUCCESS = "批量删除了 {{#ids.size()}} 个短信模板，首个编号为 {{#ids[0]}}";
    String SYSTEM_SMS_TEMPLATE_SEND_SMS_SUB_TYPE = "发送短信";
    String SYSTEM_SMS_TEMPLATE_SEND_SMS_SUCCESS = "使用短信模板【{{#templateCode}}】向 1 个接收人发送了短信，投递日志编号为【{{#sendLogId}}】";

    // ======================= SYSTEM_NOTIFY_TEMPLATE 站内信模板 =======================

    String SYSTEM_NOTIFY_TEMPLATE_TYPE = "SYSTEM 站内信模板";
    String SYSTEM_NOTIFY_TEMPLATE_CREATE_SUB_TYPE = "创建站内信模板";
    String SYSTEM_NOTIFY_TEMPLATE_CREATE_SUCCESS = "创建了站内信模板【{{#template.name}}】，模板编码为 {{#template.code}}";
    String SYSTEM_NOTIFY_TEMPLATE_UPDATE_SUB_TYPE = "更新站内信模板";
    String SYSTEM_NOTIFY_TEMPLATE_UPDATE_SUCCESS = "更新了站内信模板【{{#updateReqVO.name}}】，模板编码为 {{#updateReqVO.code}}，状态为 {{#updateReqVO.status}}";
    String SYSTEM_NOTIFY_TEMPLATE_DELETE_SUB_TYPE = "删除站内信模板";
    String SYSTEM_NOTIFY_TEMPLATE_DELETE_SUCCESS = "删除了站内信模板【{{#template.name}}】，模板编码为 {{#template.code}}";
    String SYSTEM_NOTIFY_TEMPLATE_DELETE_LIST_SUB_TYPE = "批量删除站内信模板";
    String SYSTEM_NOTIFY_TEMPLATE_DELETE_LIST_SUCCESS = "批量删除了 {{#ids.size()}} 个站内信模板，首个编号为 {{#ids[0]}}";

}
