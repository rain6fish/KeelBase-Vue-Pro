package cn.iocoder.yudao.module.system.service.permission;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.system.dal.dataobject.permission.RoleDO;
import cn.iocoder.yudao.module.system.dal.mysql.permission.RoleMapper;
import cn.iocoder.yudao.module.system.enums.permission.DataScopeEnum;
import cn.iocoder.yudao.module.system.enums.permission.RoleTypeEnum;
import jakarta.annotation.Resource;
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
    void theAlertCanGoRedForTheOffendingRole() {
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
        roleMapper.insert(randomPojo(RoleDO.class, o -> o.setType(RoleTypeEnum.CUSTOM.getType())
                .setDataScope(DataScopeEnum.ALL.getScope())));

        Logger logger = (Logger) LoggerFactory.getLogger(RoleDataScopeAudit.class);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
        try {
            audit.auditOnStartup();
        } finally {
            logger.detachAppender(appender);
        }

        assertTrue(appender.list.stream()
                .anyMatch(event -> event.getFormattedMessage()
                        .contains("20261210-role-data-scope-existing-rows-migrate.sql")));
        assertTrue(appender.list.stream()
                .anyMatch(event -> event.getFormattedMessage().contains("共 1 个非内置角色")));
    }

}
