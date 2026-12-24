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
    String SYSTEM_USER_UPDATE_SUCCESS = "更新了用户【{{#user.nickname}}】";
    String SYSTEM_USER_DELETE_SUB_TYPE = "删除用户";
    String SYSTEM_USER_DELETE_SUCCESS = "删除了用户【{{#user.nickname}}】";
    String SYSTEM_USER_UPDATE_PASSWORD_SUB_TYPE = "重置用户密码";
    String SYSTEM_USER_UPDATE_PASSWORD_SUCCESS = "重置了用户【{{#user.nickname}}】的密码";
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
    String SYSTEM_ROLE_UPDATE_SUCCESS = "更新了角色【{{#role.name}}】";
    String SYSTEM_ROLE_DELETE_SUB_TYPE = "删除角色";
    String SYSTEM_ROLE_DELETE_SUCCESS = "删除了角色【{{#role.name}}】";
    String SYSTEM_ROLE_DELETE_LIST_SUB_TYPE = "批量删除角色";
    String SYSTEM_ROLE_DELETE_LIST_SUCCESS = "批量删除了 {{#ids.size()}} 个角色，首个编号为 {{#ids[0]}}";

    // ======================= SYSTEM_DEPT 部门 =======================

    String SYSTEM_DEPT_TYPE = "SYSTEM 部门";
    String SYSTEM_DEPT_CREATE_SUB_TYPE = "创建部门";
    String SYSTEM_DEPT_CREATE_SUCCESS = "创建了部门【{{#dept.name}}】，上级部门编号 {{#dept.parentId}}";
    String SYSTEM_DEPT_UPDATE_SUB_TYPE = "更新部门";
    String SYSTEM_DEPT_UPDATE_SUCCESS = "更新了部门【{{#dept.name}}】: {_DIFF{#updateReqVO}}";
    String SYSTEM_DEPT_DELETE_SUB_TYPE = "删除部门";
    String SYSTEM_DEPT_DELETE_SUCCESS = "删除了部门【{{#dept.name}}】";
    String SYSTEM_DEPT_DELETE_LIST_SUB_TYPE = "批量删除部门";
    String SYSTEM_DEPT_DELETE_LIST_SUCCESS = "批量删除了 {{#ids.size()}} 个部门，首个编号为 {{#ids[0]}}";

    // ======================= SYSTEM_POST 岗位 =======================

    String SYSTEM_POST_TYPE = "SYSTEM 岗位";
    String SYSTEM_POST_CREATE_SUB_TYPE = "创建岗位";
    String SYSTEM_POST_CREATE_SUCCESS = "创建了岗位【{{#post.name}}】（编码 {{#post.code}}）";
    String SYSTEM_POST_UPDATE_SUB_TYPE = "更新岗位";
    String SYSTEM_POST_UPDATE_SUCCESS = "更新了岗位【{{#post.name}}】: {_DIFF{#updateReqVO}}";
    String SYSTEM_POST_DELETE_SUB_TYPE = "删除岗位";
    String SYSTEM_POST_DELETE_SUCCESS = "删除了岗位【{{#post.name}}】";
    String SYSTEM_POST_DELETE_LIST_SUB_TYPE = "批量删除岗位";
    String SYSTEM_POST_DELETE_LIST_SUCCESS = "批量删除了 {{#ids.size()}} 个岗位，首个编号为 {{#ids[0]}}";

    // ======================= SYSTEM_DICT_TYPE 字典类型 =======================

    String SYSTEM_DICT_TYPE_TYPE = "SYSTEM 字典类型";
    String SYSTEM_DICT_TYPE_CREATE_SUB_TYPE = "创建字典类型";
    String SYSTEM_DICT_TYPE_CREATE_SUCCESS = "创建了字典类型【{{#dictType.name}}】（标识 {{#dictType.type}}）";
    String SYSTEM_DICT_TYPE_UPDATE_SUB_TYPE = "更新字典类型";
    String SYSTEM_DICT_TYPE_UPDATE_SUCCESS = "更新了字典类型【{{#dictType.name}}】: {_DIFF{#updateReqVO}}";
    String SYSTEM_DICT_TYPE_DELETE_SUB_TYPE = "删除字典类型";
    String SYSTEM_DICT_TYPE_DELETE_SUCCESS = "删除了字典类型【{{#dictType.name}}】";
    String SYSTEM_DICT_TYPE_DELETE_LIST_SUB_TYPE = "批量删除字典类型";
    String SYSTEM_DICT_TYPE_DELETE_LIST_SUCCESS = "批量删除了 {{#ids.size()}} 个字典类型，首个编号为 {{#ids[0]}}";

    // ======================= SYSTEM_DICT_DATA 字典数据 =======================

    String SYSTEM_DICT_DATA_TYPE = "SYSTEM 字典数据";
    String SYSTEM_DICT_DATA_CREATE_SUB_TYPE = "创建字典数据";
    String SYSTEM_DICT_DATA_CREATE_SUCCESS = "创建了字典数据【{{#dictData.label}}】（字典 {{#dictData.dictType}}，值 {{#dictData.value}}）";
    String SYSTEM_DICT_DATA_UPDATE_SUB_TYPE = "更新字典数据";
    String SYSTEM_DICT_DATA_UPDATE_SUCCESS = "更新了字典数据【{{#dictData.label}}】: {_DIFF{#updateReqVO}}";
    String SYSTEM_DICT_DATA_DELETE_SUB_TYPE = "删除字典数据";
    String SYSTEM_DICT_DATA_DELETE_SUCCESS = "删除了字典数据【{{#dictData.label}}】";
    String SYSTEM_DICT_DATA_DELETE_LIST_SUB_TYPE = "批量删除字典数据";
    String SYSTEM_DICT_DATA_DELETE_LIST_SUCCESS = "批量删除了 {{#ids.size()}} 个字典数据，首个编号为 {{#ids[0]}}";

    // ======================= SYSTEM_MENU 菜单 =======================

    String SYSTEM_MENU_TYPE = "SYSTEM 菜单";
    String SYSTEM_MENU_CREATE_SUB_TYPE = "创建菜单";
    String SYSTEM_MENU_CREATE_SUCCESS = "创建了菜单【{{#menu.name}}】";
    String SYSTEM_MENU_UPDATE_SUB_TYPE = "更新菜单";
    String SYSTEM_MENU_UPDATE_SUCCESS = "更新了菜单【{{#menu.name}}】: {_DIFF{#updateReqVO}}";
    String SYSTEM_MENU_DELETE_SUB_TYPE = "删除菜单";
    String SYSTEM_MENU_DELETE_SUCCESS = "删除了菜单【{{#menu.name}}】";
    String SYSTEM_MENU_DELETE_LIST_SUB_TYPE = "批量删除菜单";
    String SYSTEM_MENU_DELETE_LIST_SUCCESS = "批量删除了 {{#ids.size()}} 个菜单，首个编号为 {{#ids[0]}}";

    // ======================= SYSTEM_NOTICE 公告 =======================

    String SYSTEM_NOTICE_TYPE = "SYSTEM 公告";
    String SYSTEM_NOTICE_CREATE_SUB_TYPE = "创建公告";
    String SYSTEM_NOTICE_CREATE_SUCCESS = "创建了公告【{{#notice.title}}】";
    String SYSTEM_NOTICE_UPDATE_SUB_TYPE = "更新公告";
    String SYSTEM_NOTICE_UPDATE_SUCCESS = "更新了公告【{{#notice.title}}】，字段已更新";
    String SYSTEM_NOTICE_DELETE_SUB_TYPE = "删除公告";
    String SYSTEM_NOTICE_DELETE_SUCCESS = "删除了公告【{{#notice.title}}】";
    String SYSTEM_NOTICE_DELETE_LIST_SUB_TYPE = "批量删除公告";
    String SYSTEM_NOTICE_DELETE_LIST_SUCCESS = "批量删除了 {{#ids.size()}} 个公告，首个编号为 {{#ids[0]}}";
    String SYSTEM_NOTICE_PUSH_SUB_TYPE = "推送公告";
    String SYSTEM_NOTICE_PUSH_SUCCESS = "推送了公告【{{#notice.title}}】（编号 {{#id}}），在线接收会话 {{#_ret}} 个";

    // ======================= SYSTEM_TENANT 租户 =======================

    String SYSTEM_TENANT_TYPE = "SYSTEM 租户";
    String SYSTEM_TENANT_CREATE_SUB_TYPE = "创建租户";
    String SYSTEM_TENANT_CREATE_SUCCESS = "创建了租户【{{#tenant.name}}】（编号 {{#tenant.id}}），套餐编号 {{#tenant.packageId}}";
    String SYSTEM_TENANT_UPDATE_SUB_TYPE = "更新租户";
    String SYSTEM_TENANT_UPDATE_SUCCESS = "更新了租户【{{#tenant.name}}】: {_DIFF{#updateReqVO}}";
    String SYSTEM_TENANT_DELETE_SUB_TYPE = "删除租户";
    String SYSTEM_TENANT_DELETE_SUCCESS = "删除了租户【{{#tenant.name}}】";
    String SYSTEM_TENANT_DELETE_LIST_SUB_TYPE = "批量删除租户";
    String SYSTEM_TENANT_DELETE_LIST_SUCCESS = "批量删除了 {{#ids.size()}} 个租户，首个编号为 {{#ids[0]}}";

    // ======================= SYSTEM_TENANT_PACKAGE 租户套餐 =======================

    String SYSTEM_TENANT_PACKAGE_TYPE = "SYSTEM 租户套餐";
    String SYSTEM_TENANT_PACKAGE_CREATE_SUB_TYPE = "创建租户套餐";
    String SYSTEM_TENANT_PACKAGE_CREATE_SUCCESS = "创建了租户套餐【{{#tenantPackage.name}}】，含 {{#tenantPackage.menuIds.size()}} 个菜单";
    String SYSTEM_TENANT_PACKAGE_UPDATE_SUB_TYPE = "更新租户套餐";
    String SYSTEM_TENANT_PACKAGE_UPDATE_SUCCESS = "更新了租户套餐【{{#tenantPackage.name}}】: {_DIFF{#updateReqVO}}";
    String SYSTEM_TENANT_PACKAGE_DELETE_SUB_TYPE = "删除租户套餐";
    String SYSTEM_TENANT_PACKAGE_DELETE_SUCCESS = "删除了租户套餐【{{#tenantPackage.name}}】";
    String SYSTEM_TENANT_PACKAGE_DELETE_LIST_SUB_TYPE = "批量删除租户套餐";
    String SYSTEM_TENANT_PACKAGE_DELETE_LIST_SUCCESS = "批量删除了 {{#ids.size()}} 个租户套餐，首个编号为 {{#ids[0]}}";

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

    // ======================= SYSTEM_MAIL_TEMPLATE 邮件模板 =======================

    String SYSTEM_MAIL_TEMPLATE_TYPE = "SYSTEM 邮件模板";
    String SYSTEM_MAIL_TEMPLATE_CREATE_SUB_TYPE = "创建邮件模板";
    String SYSTEM_MAIL_TEMPLATE_CREATE_SUCCESS = "创建了邮件模板【{{#template.name}}】，模板编码为 {{#template.code}}";
    String SYSTEM_MAIL_TEMPLATE_UPDATE_SUB_TYPE = "更新邮件模板";
    String SYSTEM_MAIL_TEMPLATE_UPDATE_SUCCESS = "更新了邮件模板【{{#updateReqVO.name}}】，模板编码为 {{#updateReqVO.code}}，状态为 {{#updateReqVO.status}}";
    String SYSTEM_MAIL_TEMPLATE_DELETE_SUB_TYPE = "删除邮件模板";
    String SYSTEM_MAIL_TEMPLATE_DELETE_SUCCESS = "删除了邮件模板【{{#id}}】";
    String SYSTEM_MAIL_TEMPLATE_DELETE_LIST_SUB_TYPE = "批量删除邮件模板";
    String SYSTEM_MAIL_TEMPLATE_DELETE_LIST_SUCCESS = "批量删除了 {{#ids.size()}} 个邮件模板，首个编号为 {{#ids[0]}}";

    // ======================= SYSTEM_USER_PROFILE 个人资料 =======================

    String SYSTEM_USER_PROFILE = "SYSTEM 个人资料";
    String SYSTEM_USER_PROFILE_UPDATE_PASSWORD_SUB_TYPE = "修改本人登录密码";
    String SYSTEM_USER_PROFILE_UPDATE_PASSWORD_SUCCESS = "修改了本人（用户 {{#id}}）的登录密码";
    String SYSTEM_USER_PROFILE_UPDATE_SUB_TYPE = "修改个人资料";
    String SYSTEM_USER_PROFILE_UPDATE_SUCCESS = "修改了个人资料（用户 {{#id}}）";

    // ======================= SYSTEM_MAIL_TEMPLATE 邮件模板（补充动作） =======================

    String SYSTEM_MAIL_TEMPLATE_SEND_SUB_TYPE = "发送邮件";
    String SYSTEM_MAIL_TEMPLATE_SEND_SUCCESS = "使用邮件模板【{{#sendReqVO.templateCode}}】向 {{#sendReqVO.toMails.size()}} 位收件人发送了邮件";

    // ======================= SYSTEM_NOTIFY_TEMPLATE 站内信模板（补充动作） =======================

    String SYSTEM_NOTIFY_TEMPLATE_SEND_SUB_TYPE = "发送站内信";
    String SYSTEM_NOTIFY_TEMPLATE_SEND_SUCCESS = "向用户【{{#sendReqVO.userId}}】发送了站内信【{{#sendReqVO.templateCode}}】";

    // ======================= SYSTEM_NOTIFY_MESSAGE 站内信消息 =======================

    String SYSTEM_NOTIFY_MESSAGE_TYPE = "SYSTEM 站内信消息";
    String SYSTEM_NOTIFY_MESSAGE_READ_SUB_TYPE = "标记站内信已读";
    String SYSTEM_NOTIFY_MESSAGE_READ_SUCCESS = "把 {{#ids.size()}} 条站内信标记为已读，首条编号为 {{#ids[0]}}";
    String SYSTEM_NOTIFY_MESSAGE_READ_ALL_SUB_TYPE = "全部标记已读";
    String SYSTEM_NOTIFY_MESSAGE_READ_ALL_SUCCESS = "把本人全部站内信标记为已读";

    // ======================= SYSTEM_OAUTH2_TOKEN 访问令牌 =======================

    String SYSTEM_OAUTH2_TOKEN_TYPE = "SYSTEM 访问令牌";
    String SYSTEM_OAUTH2_TOKEN_DELETE_SUB_TYPE = "撤销访问令牌";
    String SYSTEM_OAUTH2_TOKEN_DELETE_SUCCESS = "撤销了一个访问令牌";
    String SYSTEM_OAUTH2_TOKEN_DELETE_LIST_SUB_TYPE = "批量撤销访问令牌";
    String SYSTEM_OAUTH2_TOKEN_DELETE_LIST_SUCCESS = "批量撤销了 {{#accessTokens.size()}} 个访问令牌";

    // ======================= SYSTEM_SOCIAL_USER 社交用户 =======================

    String SYSTEM_SOCIAL_USER_TYPE = "SYSTEM 社交用户";
    String SYSTEM_SOCIAL_USER_BIND_SUB_TYPE = "绑定社交账号";
    String SYSTEM_SOCIAL_USER_BIND_SUCCESS = "用户【{{#reqDTO.userId}}】绑定了社交账号，类型 {{#reqDTO.socialType}}";
    String SYSTEM_SOCIAL_USER_UNBIND_SUB_TYPE = "解绑社交账号";
    String SYSTEM_SOCIAL_USER_UNBIND_SUCCESS = "用户【{{#userId}}】解绑了社交账号，类型 {{#socialType}}";

    // ======================= SYSTEM_SOCIAL_CLIENT 社交客户端（补充动作） =======================

    String SYSTEM_SOCIAL_CLIENT_SEND_SUB_TYPE = "发送订阅消息";
    String SYSTEM_SOCIAL_CLIENT_SEND_SUCCESS = "向用户【{{#reqDTO.userId}}】发送了订阅消息【{{#reqDTO.templateTitle}}】";

}
