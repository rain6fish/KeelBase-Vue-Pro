// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.configuration.Configuration;
import org.junit.jupiter.api.Test;
import org.springframework.boot.flyway.autoconfigure.FlywayMigrationStrategy;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

/**
 * The baseline guard's classification, pinned in both directions: proceed on every healthy shape,
 * abort on the two shapes that would make V1 collide.
 *
 * <p>No database is touched here; {@code FlywayBaselineGuardPostgresTest} exercises the same decision
 * through real JDBC against a disposable PostgreSQL when one is offered.
 *
 * 基线守卫的分类，正反两面都钉住：健康的形状放行，会让 V1 撞表的两种形状拒绝。这里不碰数据库；
 * {@code FlywayBaselineGuardPostgresTest} 在有人提供一次性 PostgreSQL 时经真实 JDBC 走同一套判定。
 */
class FlywayBaselineGuardTest {

    private static final String SCHEMA = "public";

    private static FlywayBaselineGuard.Decision classify(Set<String> tables,
                                                         List<FlywayBaselineGuard.HistoryEntry> history) {
        return FlywayBaselineGuard.classify(tables, history, SCHEMA);
    }

    private static Set<String> tables(String... names) {
        return new LinkedHashSet<>(List.of(names));
    }

    private static List<FlywayBaselineGuard.HistoryEntry> baseline(String version) {
        return List.of(new FlywayBaselineGuard.HistoryEntry(version, "BASELINE"));
    }

    @Test
    void anEmptySchemaProceeds() {
        FlywayBaselineGuard.Decision decision = classify(tables(), null);

        assertEquals(FlywayBaselineGuard.Verdict.PROCEED, decision.verdict());
        assertEquals(FlywayBaselineGuard.State.FRESH_INSTALL, decision.state());
    }

    @Test
    void aProvisionedHostDatabaseWithoutRuntimeTablesProceeds() {
        // The ordinary "host database prepared, first core install" shape: baseline 0 is correct here,
        // and V1 must still run. / 常见的「宿主库已备好、首次装核心」形状：这里基线 0 是对的，V1 仍须执行。
        FlywayBaselineGuard.Decision decision = classify(tables("sys_user", "sys_role"), null);

        assertEquals(FlywayBaselineGuard.Verdict.PROCEED, decision.verdict());
        assertEquals(FlywayBaselineGuard.State.FRESH_INSTALL, decision.state());
    }

    @Test
    void aLegacyV1SchemaWithoutHistoryAbortsAndRecommendsBaselineOne() {
        FlywayBaselineGuard.Decision decision = classify(
                tables("conversation_messages", "confirmation_requests", "side_effects",
                        "audit_chain_head", "ai_audit_logs"),
                null);

        assertEquals(FlywayBaselineGuard.Verdict.ABORT, decision.verdict());
        assertEquals(FlywayBaselineGuard.State.LEGACY_UNMANAGED, decision.state());
        assertTrue(decision.v1Complete());
        assertEquals(false, decision.v2Complete());
        assertEquals(1, decision.suggestedBaseline());
    }

    @Test
    void aLegacyV1AndV2SchemaWithoutHistoryRecommendsBaselineTwo() {
        FlywayBaselineGuard.Decision decision = classify(
                tables("conversation_messages", "confirmation_requests", "side_effects",
                        "audit_chain_head", "ai_audit_logs", "customers", "follow_ups"),
                null);

        assertEquals(FlywayBaselineGuard.Verdict.ABORT, decision.verdict());
        assertTrue(decision.v2Complete());
        assertEquals(2, decision.suggestedBaseline());
    }

    @Test
    void aPartialRuntimeSchemaWithoutHistoryAbortsWithoutABaselineNumber() {
        // Baselining a partial runtime schema skips repairing what is missing; the guard must not
        // suggest a version for it. / 给残缺的运行时 schema 建基线会跳过该补的东西；守卫不该给它版本号。
        FlywayBaselineGuard.Decision decision = classify(tables("confirmation_requests", "side_effects"), null);

        assertEquals(FlywayBaselineGuard.Verdict.ABORT, decision.verdict());
        assertEquals(FlywayBaselineGuard.State.PARTIAL_LEGACY, decision.state());
        assertEquals(0, decision.suggestedBaseline());
        assertTrue(decision.abortMessage().contains("Do not baseline"));
    }

    @Test
    void aWedgedBaselineZeroRowWithRuntimeTablesAborts() {
        FlywayBaselineGuard.Decision decision = classify(
                tables("conversation_messages", "confirmation_requests", "side_effects",
                        "audit_chain_head", "ai_audit_logs"),
                baseline("0"));

        assertEquals(FlywayBaselineGuard.Verdict.ABORT, decision.verdict());
        assertEquals(FlywayBaselineGuard.State.WEDGED_BASELINE, decision.state());
        assertEquals(1, decision.suggestedBaseline());
        assertTrue(decision.abortMessage().contains("UPDATE public.flyway_schema_history"));
    }

    @Test
    void aWedgedBaselineZeroRowOnAPartialRuntimeSchemaIsNotToldToBaseline() {
        // Moving this baseline row to 1 would skip V1 and leave the missing tables uncreated; a
        // partial runtime schema must be repaired first, whatever the history says.
        // 把这行基线改到 1 会跳过 V1、缺失的表永远建不出来；残缺的运行时 schema 不论历史如何都得先修好。
        FlywayBaselineGuard.Decision decision = classify(
                tables("confirmation_requests", "side_effects"),
                baseline("0"));

        assertEquals(FlywayBaselineGuard.Verdict.ABORT, decision.verdict());
        assertEquals(FlywayBaselineGuard.State.PARTIAL_LEGACY, decision.state());
        assertEquals(0, decision.suggestedBaseline());
        assertTrue(decision.abortMessage().contains("Do not baseline"));
    }

    @Test
    void aManagedHistoryWithAPartialRuntimeSchemaProceeds() {
        // A history that already records a migration is Flyway's to validate; missing a table is
        // drift, not the baseline-0 shape this guard refuses.
        // 历史里已记录迁移的库交给 Flyway 校验；少一张表是漂移，不是本守卫要拒绝的基线 0 形状。
        FlywayBaselineGuard.Decision decision = classify(
                tables("confirmation_requests", "side_effects"),
                List.of(new FlywayBaselineGuard.HistoryEntry("0", "BASELINE"),
                        new FlywayBaselineGuard.HistoryEntry("1", "SQL")));

        assertEquals(FlywayBaselineGuard.Verdict.PROCEED, decision.verdict());
        assertEquals(FlywayBaselineGuard.State.MANAGED, decision.state());
    }

    @Test
    void anEmptyHistoryTableWithRuntimeTablesAborts() {
        // A history table with no rows is no more managed than a missing one: Flyway will start at
        // the beginning and run V1. / 空历史表与缺历史表一样「未纳管」：Flyway 会从头开始跑 V1。
        FlywayBaselineGuard.Decision decision = classify(
                tables("conversation_messages", "confirmation_requests", "side_effects",
                        "audit_chain_head", "ai_audit_logs"),
                List.of());

        assertEquals(FlywayBaselineGuard.Verdict.ABORT, decision.verdict());
        assertEquals(FlywayBaselineGuard.State.WEDGED_BASELINE, decision.state());
    }

    @Test
    void aBaselineMovedToTheRightVersionProceeds() {
        FlywayBaselineGuard.Decision decision = classify(
                tables("conversation_messages", "confirmation_requests", "side_effects",
                        "audit_chain_head", "ai_audit_logs"),
                baseline("1"));

        assertEquals(FlywayBaselineGuard.Verdict.PROCEED, decision.verdict());
        assertEquals(FlywayBaselineGuard.State.MANAGED, decision.state());
    }

    @Test
    void aHistoryWithAnAppliedMigrationProceeds() {
        FlywayBaselineGuard.Decision decision = classify(
                tables("conversation_messages", "confirmation_requests", "side_effects",
                        "audit_chain_head", "ai_audit_logs"),
                List.of(new FlywayBaselineGuard.HistoryEntry("0", "BASELINE"),
                        new FlywayBaselineGuard.HistoryEntry("1", "SQL")));

        assertEquals(FlywayBaselineGuard.Verdict.PROCEED, decision.verdict());
        assertEquals(FlywayBaselineGuard.State.MANAGED, decision.state());
    }

    @Test
    void tableNamesAreMatchedCaseInsensitively() {
        FlywayBaselineGuard.Decision decision = classify(
                tables("CONVERSATION_MESSAGES", "CONFIRMATION_REQUESTS", "SIDE_EFFECTS",
                        "AUDIT_CHAIN_HEAD", "AI_AUDIT_LOGS"),
                null);

        assertEquals(FlywayBaselineGuard.Verdict.ABORT, decision.verdict());
        assertTrue(decision.v1Complete());
    }

    @Test
    void theAbortMessageStatesTheHighestFullyPresentVersionRule() {
        FlywayBaselineGuard.Decision decision = classify(
                tables("conversation_messages", "confirmation_requests", "side_effects",
                        "audit_chain_head", "ai_audit_logs"),
                null);

        String message = decision.abortMessage();
        assertTrue(message.contains("highest migration version whose object set is fully present"));
        assertTrue(message.contains("never at 0"));
        assertTrue(message.contains("Do NOT hand-run V3"));
        assertTrue(message.contains("对象集确实齐全的最高版本"));
    }

    @Test
    void aRefusalIsTheDedicatedTypeAndFlywayIsNotCalled() throws Exception {
        Flyway flyway = mock(Flyway.class);
        Configuration configuration = mock(Configuration.class);
        DataSource dataSource = mock(DataSource.class);
        Connection connection = mock(Connection.class);
        PreparedStatement statement = mock(PreparedStatement.class);
        ResultSet resultSet = mock(ResultSet.class);

        when(flyway.getConfiguration()).thenReturn(configuration);
        when(configuration.getDataSource()).thenReturn(dataSource);
        when(configuration.getTable()).thenReturn("flyway_schema_history");
        when(configuration.getDefaultSchema()).thenReturn("public");
        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.prepareStatement(anyString())).thenReturn(statement);
        when(statement.executeQuery()).thenReturn(resultSet);
        when(resultSet.next()).thenReturn(true, true, true, true, true, false);
        when(resultSet.getString(1)).thenReturn(
                "conversation_messages", "confirmation_requests", "side_effects",
                "audit_chain_head", "ai_audit_logs");

        assertThrows(FlywayBaselineGuard.RefusalException.class, () -> FlywayBaselineGuard.migrate(flyway));
        verify(flyway, never()).migrate();
    }

    @Test
    void anInspectionErrorIsTreatedAsCannotDecideAndFlywayStillRuns() throws Exception {
        // A driver's IllegalStateException during inspection is not a refusal: warn and run Flyway.
        // 检查期间驱动抛出的 IllegalStateException 不是拒绝：告警后照常运行 Flyway。
        Flyway flyway = mock(Flyway.class);
        Configuration configuration = mock(Configuration.class);
        DataSource dataSource = mock(DataSource.class);
        when(flyway.getConfiguration()).thenReturn(configuration);
        when(configuration.getDataSource()).thenReturn(dataSource);
        when(dataSource.getConnection()).thenThrow(new IllegalStateException("driver hiccup"));

        assertDoesNotThrow(() -> FlywayBaselineGuard.migrate(flyway));
        verify(flyway).migrate();
    }

    @Test
    void anSqlInspectionErrorIsTreatedAsCannotDecideAndFlywayStillRuns() throws Exception {
        Flyway flyway = mock(Flyway.class);
        Configuration configuration = mock(Configuration.class);
        DataSource dataSource = mock(DataSource.class);
        when(flyway.getConfiguration()).thenReturn(configuration);
        when(configuration.getDataSource()).thenReturn(dataSource);
        when(dataSource.getConnection()).thenThrow(new SQLException("unreachable"));

        assertDoesNotThrow(() -> FlywayBaselineGuard.migrate(flyway));
        verify(flyway).migrate();
    }

    @Test
    void theConfigurationContributesTheMigrationStrategy() {
        // Spring Boot's FlywayMigrationInitializer looks this bean up and, when present, calls it
        // instead of flyway.migrate(); the scan must therefore see exactly one such bean.
        // Spring Boot 的 FlywayMigrationInitializer 会查这个 bean，有就改调它、不再直接调
        // flyway.migrate()；故组件扫描必须看得到恰好一个。
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
            context.register(FlywayBaselineGuardConfiguration.class);
            context.refresh();

            assertEquals(1, context.getBeansOfType(FlywayMigrationStrategy.class).size());
        }
    }
}
