package cn.iocoder.yudao.module.system.service.permission;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.system.dal.dataobject.permission.RoleDO;
import cn.iocoder.yudao.module.system.dal.mysql.permission.RoleMapper;
import cn.iocoder.yudao.module.system.enums.permission.DataScopeEnum;
import cn.iocoder.yudao.module.system.enums.permission.RoleTypeEnum;
import jakarta.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Import;

import static cn.iocoder.yudao.framework.test.core.util.RandomUtils.randomPojo;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The audit's job is to make a business role that ranges over every row visible. These tests pin the two
 * halves that can regress silently: a custom role with {@code data_scope=1} is reported, and a built-in
 * role with the same value is not (the seeded administrator and the tenant administrator are meant to
 * see every row, so reporting them would make the alert useless noise).
 *
 * 审计的职责是让「覆盖全部行的业务角色」可见。这些测试钉住会无声退化的两半：自定义角色 `data_scope=1` 会被报告，
 * 同样取值的内置角色不会被报告（种子管理员与租户管理员本就该看全部行，报告它们只会让告警变成噪音）。
 */
@Import(RoleDataScopeAudit.class)
class RoleDataScopeAuditTest extends BaseDbUnitTest {

    @Resource
    private RoleDataScopeAudit audit;

    @Resource
    private RoleMapper roleMapper;

    @Test
    void reportsACustomRoleThatDeclaresEveryRow() {
        RoleDO offending = randomPojo(RoleDO.class, o -> o.setType(RoleTypeEnum.CUSTOM.getType())
                .setDataScope(DataScopeEnum.ALL.getScope()));
        roleMapper.insert(offending);
        roleMapper.insert(randomPojo(RoleDO.class, o -> o.setType(RoleTypeEnum.SYSTEM.getType())
                .setDataScope(DataScopeEnum.ALL.getScope())));
        roleMapper.insert(randomPojo(RoleDO.class, o -> o.setType(RoleTypeEnum.CUSTOM.getType())
                .setDataScope(DataScopeEnum.SELF.getScope())));

        List<RoleDO> found = audit.findEveryRowNonSystemRoles();

        assertEquals(1, found.size());
        assertEquals(offending.getId(), found.get(0).getId());
    }

    @Test
    void aBuiltInRoleIsNeverReportedEvenWhenItRangesOverEveryRow() {
        roleMapper.insert(randomPojo(RoleDO.class, o -> o.setType(RoleTypeEnum.SYSTEM.getType())
                .setDataScope(DataScopeEnum.ALL.getScope())));

        assertTrue(audit.findEveryRowNonSystemRoles().isEmpty());
        assertFalse(audit.warnIfEveryRowNonSystem(1L, "super_admin",
                RoleTypeEnum.SYSTEM.getType(), DataScopeEnum.ALL.getScope()));
    }

    @Test
    void theAlertLogsAWarningOnlyForTheOffendingRole() {
        List<ILoggingEvent> events = captureAuditLogs(() -> {
            // The boolean answer stays as side evidence; the log line is what an operator actually sees.
            // 布尔返回值保留为旁证；操作者真正看到的是日志行。
            assertTrue(audit.warnIfEveryRowNonSystem(9L, "sales",
                    RoleTypeEnum.CUSTOM.getType(), DataScopeEnum.ALL.getScope()));
            assertFalse(audit.warnIfEveryRowNonSystem(9L, "sales",
                    RoleTypeEnum.CUSTOM.getType(), DataScopeEnum.SELF.getScope()));
            // An unknown type is not known to be built-in, so every row is still reported: missing
            // information lands on the alerting side, never on the exempt one.
            // 未知类型不等于内置角色，故全部行仍然报告：信息缺失落在告警侧，不落在豁免侧。
            assertTrue(audit.warnIfEveryRowNonSystem(9L, "sales",
                    null, DataScopeEnum.ALL.getScope()));
            assertFalse(audit.warnIfEveryRowNonSystem(9L, "sales",
                    RoleTypeEnum.CUSTOM.getType(), null));
        });

        List<ILoggingEvent> warnings = events.stream()
                .filter(event -> event.getLevel() == Level.WARN).toList();
        assertEquals(2, warnings.size());
        warnings.forEach(event -> {
            assertTrue(event.getFormattedMessage().contains("[warnIfEveryRowNonSystem]"));
            assertTrue(event.getFormattedMessage().contains("9/sales"));
            assertTrue(event.getFormattedMessage().contains("data_scope=1(ALL)"));
            assertTrue(event.getFormattedMessage()
                    .contains("20261210-role-data-scope-existing-rows-migrate.sql"));
        });
    }

    @Test
    void theWarningTextNamesTheMigrationScript() {
        String warning = RoleDataScopeAudit.everyRowNonSystemWarning(9L, "sales");

        assertTrue(warning.contains("9/sales"));
        assertTrue(warning.contains("data_scope=1(ALL)"));
        assertTrue(warning.contains("20261210-role-data-scope-existing-rows-migrate.sql"));
    }

    @Test
    void theStartupAuditLogsTheOffendingRoleAndTheMigrationScript() {
        RoleDO offending = randomPojo(RoleDO.class, o -> o.setType(RoleTypeEnum.CUSTOM.getType())
                .setDataScope(DataScopeEnum.ALL.getScope()).setCode("bl07_offending"));
        roleMapper.insert(offending);
        // Two roles that must stay out of the log: the built-in administrator is meant to range over every
        // row, and a narrowed business role does not range over every row. Both are present so that either
        // way of breaking the condition — reporting too little or reporting too much — turns this test red.
        // 两个必须不出现在日志里的角色：内置管理员本就该覆盖全部行，收窄后的业务角色并没有覆盖全部行。
        // 两者都放进来，以便条件往任一方向改坏——报少了或报多了——都会让这条测试红。
        RoleDO builtIn = randomPojo(RoleDO.class, o -> o.setType(RoleTypeEnum.SYSTEM.getType())
                .setDataScope(DataScopeEnum.ALL.getScope()).setCode("bl07_builtin"));
        roleMapper.insert(builtIn);
        RoleDO narrowed = randomPojo(RoleDO.class, o -> o.setType(RoleTypeEnum.CUSTOM.getType())
                .setDataScope(DataScopeEnum.SELF.getScope()).setCode("bl07_narrowed"));
        roleMapper.insert(narrowed);

        List<ILoggingEvent> warnings = captureAuditLogs(() -> {
            audit.auditOnStartup();
            // The startup query filters before the condition runs, so the update path's direct call is
            // exercised too: it reads the role's own type and scope into the same appender.
            // 启动查询先过滤、条件才运行，故更新路径那次直接调用也走一遍：它读角色自己的类型与范围，
            // 日志落在同一个 appender 里。
            assertFalse(audit.warnIfEveryRowNonSystem(builtIn.getId(), builtIn.getCode(),
                    builtIn.getType(), builtIn.getDataScope()));
            assertFalse(audit.warnIfEveryRowNonSystem(narrowed.getId(), narrowed.getCode(),
                    narrowed.getType(), narrowed.getDataScope()));
        }).stream().filter(event -> event.getLevel() == Level.WARN).toList();

        // One warning per offending role plus the summary: an extra warning (a role that must stay quiet)
        // or a missing one changes the count.
        // 每个越界角色一条告警，另加一条汇总：多报一条（本该沉默的角色）或少报一条，都会改变这个数量。
        assertEquals(2, warnings.size());
        // The per-role line names the role; the summary line counts it. Both must really be printed.
        // 逐角色行点名该角色，汇总行给出计数；两者都必须真的打出来。
        assertTrue(warnings.stream().anyMatch(event -> event.getFormattedMessage()
                .contains("[warnIfEveryRowNonSystem]")
                && event.getFormattedMessage().contains(offending.getId() + "/" + offending.getCode())
                && event.getFormattedMessage()
                        .contains("20261210-role-data-scope-existing-rows-migrate.sql")));
        assertTrue(warnings.stream().anyMatch(event -> event.getFormattedMessage()
                .contains("[auditOnStartup]")
                && event.getFormattedMessage().contains("共 1 个非内置角色")
                && event.getFormattedMessage()
                        .contains("20261210-role-data-scope-existing-rows-migrate.sql")));
        assertTrue(warnings.stream()
                .noneMatch(event -> event.getFormattedMessage().contains("bl07_builtin")));
        assertTrue(warnings.stream()
                .noneMatch(event -> event.getFormattedMessage().contains("bl07_narrowed")));
    }

    @Test
    void theStartupAuditStaysSilentWhenOnlyBuiltInRolesDeclareEveryRow() {
        roleMapper.insert(randomPojo(RoleDO.class, o -> o.setType(RoleTypeEnum.SYSTEM.getType())
                .setDataScope(DataScopeEnum.ALL.getScope())));

        List<ILoggingEvent> events = captureAuditLogs(audit::auditOnStartup);

        assertTrue(events.stream().noneMatch(event -> event.getLevel() == Level.WARN));
    }

    private static List<ILoggingEvent> captureAuditLogs(Runnable action) {
        Logger logger = (Logger) LoggerFactory.getLogger(RoleDataScopeAudit.class);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
        try {
            action.run();
        } finally {
            logger.detachAppender(appender);
        }
        return new ArrayList<>(appender.list);
    }

}
