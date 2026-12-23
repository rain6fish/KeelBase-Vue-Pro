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

}
