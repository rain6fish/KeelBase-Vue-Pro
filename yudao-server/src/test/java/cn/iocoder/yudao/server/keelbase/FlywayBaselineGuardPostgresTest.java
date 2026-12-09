// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;

/**
 * The same guard decision through real JDBC, against a disposable PostgreSQL.
 *
 * <p>Skipped unless {@code KEELBASE_PREFLIGHT_PG_URL} names a database the test may create schemas in
 * (for example {@code jdbc:postgresql://127.0.0.1:39898/postgres}, user {@code root}, password {@code
 * password}). Every schema it creates carries a unique prefix and is dropped afterwards, so a second
 * run is independent of the first.
 *
 * <p>It is the repeatable reading behind the unit tests: the classification is proved with fake table
 * sets above, and here the table and history reads run SQL against the server the deployment uses.
 *
 * 同一套守卫判定经真实 JDBC、对着一次性 PostgreSQL 再跑一遍。
 *
 * <p>只有 {@code KEELBASE_PREFLIGHT_PG_URL} 指向一个允许建 schema 的库时才跑（例如
 * {@code jdbc:postgresql://127.0.0.1:39898/postgres}，用户 {@code root}、口令 {@code password}）。它建的
 * 每个 schema 都带唯一前缀、跑完删除，故第二次运行与第一次互不影响。
 *
 * <p>这是单元测试背后的可复现读数：分类在上面的假表集合里已钉住，这里把「读表」与「读历史」两段 SQL 拿到
 * 部署所用的那种服务器上跑一遍。
 */
class FlywayBaselineGuardPostgresTest {

    @Test
    void classifiesRealPostgresSchemas() throws SQLException {
        String url = System.getenv("KEELBASE_PREFLIGHT_PG_URL");
        assumeTrue(url != null && !url.isBlank(),
                "set KEELBASE_PREFLIGHT_PG_URL to run the PostgreSQL reading");
        String user = System.getenv().getOrDefault("KEELBASE_PREFLIGHT_PG_USER", "root");
        String password = System.getenv().getOrDefault("KEELBASE_PREFLIGHT_PG_PASSWORD", "password");

        String prefix = "pf_" + Long.toUnsignedString(System.nanoTime());
        String empty = prefix + "_empty";
        String host = prefix + "_host";
        String legacy = prefix + "_legacy";
        String legacyV2 = prefix + "_legacy_v2";
        String wedged = prefix + "_wedged";
        String managed = prefix + "_managed";

        try (Connection connection = DriverManager.getConnection(url, user, password)) {
            createSchema(connection, empty);
            createSchema(connection, host);
            createSchema(connection, legacy);
            createSchema(connection, legacyV2);
            createSchema(connection, wedged);
            createSchema(connection, managed);

            execute(connection, "CREATE TABLE " + host + ".sys_user (id integer)");

            createV1(connection, legacy);
            createV1(connection, legacyV2);
            execute(connection, "CREATE TABLE " + legacyV2 + ".customers (id integer)");
            execute(connection, "CREATE TABLE " + legacyV2 + ".follow_ups (id integer)");

            createV1(connection, wedged);
            createHistory(connection, wedged, "(1, '0', 'BASELINE', true)");

            createV1(connection, managed);
            createHistory(connection, managed, "(1, '0', 'BASELINE', true), (2, '1', 'SQL', true)");

            assertEquals(FlywayBaselineGuard.State.FRESH_INSTALL,
                    FlywayBaselineGuard.inspect(connection, empty, "flyway_schema_history").state());
            assertEquals(FlywayBaselineGuard.State.FRESH_INSTALL,
                    FlywayBaselineGuard.inspect(connection, host, "flyway_schema_history").state());

            FlywayBaselineGuard.Decision legacyDecision =
                    FlywayBaselineGuard.inspect(connection, legacy, "flyway_schema_history");
            assertEquals(FlywayBaselineGuard.Verdict.ABORT, legacyDecision.verdict());
            assertEquals(FlywayBaselineGuard.State.LEGACY_UNMANAGED, legacyDecision.state());
            assertEquals(1, legacyDecision.suggestedBaseline());

            FlywayBaselineGuard.Decision legacyV2Decision =
                    FlywayBaselineGuard.inspect(connection, legacyV2, "flyway_schema_history");
            assertEquals(FlywayBaselineGuard.Verdict.ABORT, legacyV2Decision.verdict());
            assertEquals(2, legacyV2Decision.suggestedBaseline());

            FlywayBaselineGuard.Decision wedgedDecision =
                    FlywayBaselineGuard.inspect(connection, wedged, "flyway_schema_history");
            assertEquals(FlywayBaselineGuard.Verdict.ABORT, wedgedDecision.verdict());
            assertEquals(FlywayBaselineGuard.State.WEDGED_BASELINE, wedgedDecision.state());

            assertEquals(FlywayBaselineGuard.State.MANAGED,
                    FlywayBaselineGuard.inspect(connection, managed, "flyway_schema_history").state());
        } finally {
            try (Connection cleanup = DriverManager.getConnection(url, user, password);
                 Statement statement = cleanup.createStatement()) {
                for (String schema : new String[]{empty, host, legacy, legacyV2, wedged, managed}) {
                    statement.execute("DROP SCHEMA IF EXISTS " + schema + " CASCADE");
                }
            }
        }
    }

    @Test
    void theStrategyLetsAFreshSchemaMigrate() throws SQLException {
        Env env = envOrSkip();
        String schema = uniqueSchema("fresh");
        try (Connection connection = DriverManager.getConnection(env.url(), env.user(), env.password())) {
            createSchema(connection, schema);
        }
        try {
            Flyway flyway = flyway(env, schema);
            FlywayBaselineGuard.migrate(flyway);

            assertEquals("18", flyway.info().current().getVersion().getVersion());
            assertEquals(3, countApprovalColumns(env, schema));
        } finally {
            dropSchema(env, schema);
        }
    }

    @Test
    void theStrategyRefusesALegacySchemaAndAppliesTheRestAfterTheBaselineRowMoves() throws SQLException, IOException {
        Env env = envOrSkip();
        String schema = uniqueSchema("legacy_e2e");
        try (Connection connection = DriverManager.getConnection(env.url(), env.user(), env.password())) {
            createSchema(connection, schema);
            connection.setSchema(schema);
            execute(connection, v1Sql());
        }
        try {
            Flyway flyway = flyway(env, schema);
            FlywayBaselineGuard.RefusalException refused = assertThrows(FlywayBaselineGuard.RefusalException.class,
                    () -> FlywayBaselineGuard.migrate(flyway));
            assertTrue(refused.getMessage().contains("KeelBase refused to start"));
            assertTrue(refused.getMessage().contains("version 1"));
            assertEquals(0, countHistory(env, schema), "the guard must not write a baseline row");

            // The runbook step the refusal describes: write the baseline row at version 1, then start.
            // 拒绝信息里给出的规程步骤：写入版本 1 的基线行，再启动。
            writeBaselineOne(env, schema);
            FlywayBaselineGuard.migrate(flyway(env, schema));

            assertEquals("18", flyway(env, schema).info().current().getVersion().getVersion());
            assertEquals(3, countApprovalColumns(env, schema));
        } finally {
            dropSchema(env, schema);
        }
    }

    private record Env(String url, String user, String password) {
    }

    private static Env envOrSkip() {
        String url = System.getenv("KEELBASE_PREFLIGHT_PG_URL");
        assumeTrue(url != null && !url.isBlank(),
                "set KEELBASE_PREFLIGHT_PG_URL to run the PostgreSQL reading");
        return new Env(url,
                System.getenv().getOrDefault("KEELBASE_PREFLIGHT_PG_USER", "root"),
                System.getenv().getOrDefault("KEELBASE_PREFLIGHT_PG_PASSWORD", "password"));
    }

    private static String uniqueSchema(String suffix) {
        return "pf_" + Long.toUnsignedString(System.nanoTime()) + "_" + suffix;
    }

    private static Flyway flyway(Env env, String schema) {
        return Flyway.configure()
                .dataSource(env.url(), env.user(), env.password())
                .schemas(schema)
                .defaultSchema(schema)
                .table("flyway_schema_history")
                .locations("classpath:db/keelbase-migration/postgresql")
                .baselineOnMigrate(true)
                .baselineVersion("0")
                .load();
    }

    private static String v1Sql() throws IOException {
        try (InputStream stream = FlywayBaselineGuardPostgresTest.class.getClassLoader()
                .getResourceAsStream("db/keelbase-migration/postgresql/V1__governance_state.sql")) {
            if (stream == null) {
                throw new IOException("V1__governance_state.sql is not on the test classpath");
            }
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static void writeBaselineOne(Env env, String schema) throws SQLException {
        try (Connection connection = DriverManager.getConnection(env.url(), env.user(), env.password())) {
            execute(connection, "CREATE TABLE " + schema + ".flyway_schema_history ("
                    + "installed_rank integer NOT NULL, version varchar(50), description varchar(200) NOT NULL, "
                    + "type varchar(20) NOT NULL, script varchar(1000) NOT NULL, checksum integer, "
                    + "installed_by varchar(100) NOT NULL, installed_on timestamp NOT NULL DEFAULT now(), "
                    + "execution_time integer NOT NULL, success boolean NOT NULL)");
            execute(connection, "ALTER TABLE ONLY " + schema + ".flyway_schema_history "
                    + "ADD CONSTRAINT flyway_schema_history_pk PRIMARY KEY (installed_rank)");
            execute(connection, "INSERT INTO " + schema + ".flyway_schema_history "
                    + "(installed_rank, version, description, type, script, checksum, installed_by, "
                    + "execution_time, success) VALUES (1, '1', '<< Flyway Baseline >>', 'BASELINE', "
                    + "'<< Flyway Baseline >>', NULL, current_user, 0, true)");
        }
    }

    private static int countHistory(Env env, String schema) throws SQLException {
        return count(env, "SELECT count(*) FROM information_schema.tables "
                + "WHERE table_schema = ? AND table_name = 'flyway_schema_history'", schema);
    }

    private static int countApprovalColumns(Env env, String schema) throws SQLException {
        return count(env, "SELECT count(*) FROM information_schema.columns "
                + "WHERE table_schema = ? AND table_name = 'confirmation_requests' "
                + "AND column_name IN ('mode', 'approver_id', 'operator_identity')", schema);
    }

    private static int count(Env env, String sql, String schema) throws SQLException {
        try (Connection connection = DriverManager.getConnection(env.url(), env.user(), env.password());
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, schema);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getInt(1);
            }
        }
    }

    private static void dropSchema(Env env, String schema) throws SQLException {
        try (Connection connection = DriverManager.getConnection(env.url(), env.user(), env.password())) {
            execute(connection, "DROP SCHEMA IF EXISTS " + schema + " CASCADE");
        }
    }

    private static void createSchema(Connection connection, String schema) throws SQLException {
        execute(connection, "CREATE SCHEMA " + schema);
    }

    private static void createV1(Connection connection, String schema) throws SQLException {
        for (String table : FlywayBaselineGuard.V1_TABLES) {
            execute(connection, "CREATE TABLE " + schema + "." + table + " (id integer)");
        }
    }

    private static void createHistory(Connection connection, String schema, String rows) throws SQLException {
        execute(connection, "CREATE TABLE " + schema + ".flyway_schema_history ("
                + "installed_rank integer NOT NULL, version varchar(50), type varchar(20) NOT NULL, "
                + "success boolean NOT NULL)");
        // Values come from this test's own literals, never from an external source.
        // 取值来自本测试自己的字面量，绝不来自外部输入。
        execute(connection, "INSERT INTO " + schema + ".flyway_schema_history "
                + "(installed_rank, version, type, success) VALUES " + rows);
    }

    private static void execute(Connection connection, String sql) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }
}
