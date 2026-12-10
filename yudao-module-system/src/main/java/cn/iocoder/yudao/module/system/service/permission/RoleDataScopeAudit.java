package cn.iocoder.yudao.module.system.service.permission;

import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.framework.tenant.core.util.TenantUtils;
import cn.iocoder.yudao.module.system.dal.dataobject.permission.RoleDO;
import cn.iocoder.yudao.module.system.dal.mysql.permission.RoleMapper;
import cn.iocoder.yudao.module.system.enums.permission.DataScopeEnum;
import cn.iocoder.yudao.module.system.enums.permission.RoleTypeEnum;
import jakarta.annotation.Resource;
import java.util.List;
import java.util.concurrent.Callable;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Makes "a business role ranges over every row" visible without changing any existing row.
 *
 * <p>{@code system_role.data_scope} 1 ({@code DataScopeEnum.ALL}) switches row narrowing off for the
 * caller: {@code YudaoRowScope} and the runtime's {@code DataScopeRules} both read it as "every row".
 * New business roles no longer start there — {@link RoleServiceImpl#createRole} now gives them
 * {@code SELF} — but roles created before that change, or set to every row afterwards, still exist. This
 * audit names them instead of rewriting them: the built-in roles (type {@code SYSTEM}: the seeded
 * administrator, the tenant administrator, module administrators) are meant to range over every row, so
 * only a role of another type is reported.
 *
 * <p>The report is emitted twice: once on startup for whatever is already in the table, and once from
 * {@code updateRoleDataScope} when someone explicitly sets a business role to every row. It is an alert,
 * not a gate — refusing the update could break an existing project that relies on the wide range.
 *
 * 让「业务角色覆盖全部行」**可见**，而不改写任何既有行。
 *
 * <p>`system_role.data_scope` 为 1（`DataScopeEnum.ALL`）时，行收束对调用方关闭：`YudaoRowScope` 与运行时的
 * `DataScopeRules` 都把它读作「全部行」。新业务角色不再从这里起步——{@link RoleServiceImpl#createRole} 现在给它们
 * `SELF`——但这次改动之前建的角色、以及之后被显式设成全部行的角色仍然存在。本审计只**点名**、不改写：内置角色
 * （类型 `SYSTEM`：种子管理员、租户管理员、模块管理员）本就该覆盖全部行，故只报告其它类型的角色。
 *
 * <p>报告出两次：启动时对表里已有的角色出一次，`updateRoleDataScope` 里有人把业务角色显式设成全部行时再出一次。
 * 它是**告警**、不是闸——拒绝更新可能弄坏依赖这个宽范围的既有项目。
 */
@Component
@Slf4j
public class RoleDataScopeAudit {

    @Resource
    private RoleMapper roleMapper;

    /**
     * The manual migration an operator runs to move existing rows. Named in the alert so the warning leads
     * somewhere instead of only reporting the condition.
     *
     * 操作者手工执行的存量迁移件。写进告警里，让告警指向可执行的下一步，而不只是报告现状。
     */
    public static final String EXISTING_ROWS_MIGRATION_SCRIPT =
            "sql/<dialect>/upgrade/20261210-role-data-scope-existing-rows-migrate.sql";

    /** Whether the role is not built-in yet declares every row — the combination this audit reports. */
    public static boolean isEveryRowNonSystem(Integer type, Integer dataScope) {
        return DataScopeEnum.ALL.getScope().equals(dataScope)
                && !RoleTypeEnum.SYSTEM.getType().equals(type);
    }

    /**
     * Builds the alert text. Split out from the logging call so a test can assert the wording, including the
     * migration-script pointer, without parsing a log appender.
     *
     * 生成告警文案。从日志调用里拆出来，测试可以直接断言文案（含迁移件路径），不必解析日志。
     */
    public static String everyRowNonSystemWarning(Long roleId, String roleCode) {
        return String.format("[warnIfEveryRowNonSystem][角色(%s/%s) 不是内置角色，却声明 data_scope=1(ALL)；"
                + "行收束对它关闭；存量迁移见 %s]", roleId, roleCode, EXISTING_ROWS_MIGRATION_SCRIPT);
    }

    /**
     * Logs the offending role, and answers whether it was offending — the answer is what a test can
     * assert without capturing a log.
     *
     * 记录这个越界的角色，并回答它是否越界——这个返回值让测试不必捕获日志也能断言。
     */
    public boolean warnIfEveryRowNonSystem(Long roleId, String roleCode, Integer type, Integer dataScope) {
        if (!isEveryRowNonSystem(type, dataScope)) {
            return false;
        }
        log.warn("{}", everyRowNonSystemWarning(roleId, roleCode));
        return true;
    }

    /** The roles that are not built-in but declare every row. / 非内置却声明全部行的角色。 */
    public List<RoleDO> findEveryRowNonSystemRoles() {
        return roleMapper.selectList(new LambdaQueryWrapperX<RoleDO>()
                .eq(RoleDO::getDataScope, DataScopeEnum.ALL.getScope())
                .ne(RoleDO::getType, RoleTypeEnum.SYSTEM.getType()));
    }

    /**
     * Reports every offending role already in the table. Tenant scoping is ignored so the startup pass
     * can see roles of every tenant rather than only whichever tenant the startup thread happens to
     * carry (usually none).
     *
     * 报告表里已经存在的每个越界角色。忽略租户，好让启动这一遍能看到所有租户的角色，而不是启动线程碰巧带着的
     * 那个（通常一个也没有）。
     */
    @EventListener(ApplicationReadyEvent.class)
    public void auditOnStartup() {
        try {
            List<RoleDO> roles = TenantUtils.executeIgnore(
                    (Callable<List<RoleDO>>) this::findEveryRowNonSystemRoles);
            if (roles == null || roles.isEmpty()) {
                return;
            }
            roles.forEach(role -> warnIfEveryRowNonSystem(
                    role.getId(), role.getCode(), role.getType(), role.getDataScope()));
            log.warn("[auditOnStartup][共 {} 个非内置角色声明 data_scope=1(ALL)，行收束对它们关闭；手工迁移见 {}]",
                    roles.size(), EXISTING_ROWS_MIGRATION_SCRIPT);
        } catch (RuntimeException cannotRead) {
            log.warn("[auditOnStartup][角色数据范围自检读不出来，跳过]", cannotRead);
        }
    }

}
