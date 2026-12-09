// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.configuration.Configuration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Refuses to let Flyway baseline a legacy runtime schema at version 0 and then abort inside V1.
 *
 * <p>A database that already holds KeelBase's runtime tables but has <b>no</b> {@code
 * flyway_schema_history} is a shape the shipped options cannot handle: {@code baselineOnMigrate=true}
 * writes a baseline row at version 0, then runs V1 anyway; V1's plain {@code CREATE TABLE} collides
 * with the existing table, the V1 transaction rolls back, and every later migration — including V3's
 * approval-mode columns — never runs. On the Spring Boot start path that aborts startup, and every
 * restart repeats it. Measured 2026-12-09 with Flyway 12.4.0 against the 0.1.22 jar.
 *
 * <p>This guard reads the schema before {@code flyway.migrate()} and turns that raw failure into an
 * actionable stop. It never writes anything: the baseline row stays the operator's decision, because
 * Flyway does not validate what a baseline skips and the version must match the object set actually
 * present. The check is deliberately fail-open on "cannot decide" (an inspection error only warns and
 * lets Flyway run exactly as before), so it can never add a new way for a healthy deployment to fail.
 * It does not change {@code baselineOnMigrate}, {@code baselineVersion}, or any migration file.
 *
 * <p>The two object sets it knows are the sentinels V1 and V2 create: V1's five tables and V2's
 * {@code customers}/{@code follow_ups}. That is enough to recommend the baseline version (1, or 2 when
 * V2's set is fully present too); it is not a schema-drift validator. A managed history — any row that
 * is not a BASELINE row — is always left to Flyway, even when a runtime table is missing.
 *
 * <p>The inspection and the runbook SQL in the refusal message are PostgreSQL-specific: they use
 * {@code information_schema} with PostgreSQL's identifier rules and {@code to_regclass}. The host's
 * datastores are PostgreSQL; MySQL and H2 starts are not covered by this guard.
 *
 * <p>The V1 and V2 sentinel table names are hard-coded from the runtime 0.1.22 migration set. Re-check
 * them when the pinned runtime changes.
 *
 * 拒绝让 Flyway 把「旧运行时 schema」按版本 0 建基线、再在 V1 里中止。
 *
 * <p>一个已经持有 KeelBase 运行时各表、却**没有** {@code flyway_schema_history} 的库，是现行选项处理不了的
 * 形状：{@code baselineOnMigrate=true} 会写入一行版本 0 的基线，然后照样执行 V1；V1 的普通
 * {@code CREATE TABLE} 撞上既有表，V1 事务回滚，含 V3 审批列在内的后续迁移永不执行。在 Spring Boot 启动
 * 路径上这会中止启动，且每次重启都重复。2026-12-09 用 Flyway 12.4.0 对 0.1.22 的 jar 实测。
 *
 * <p>本守卫在 {@code flyway.migrate()} 之前读一次 schema，把那条原始失败换成可操作的停止。它**不写任何
 * 东西**：基线行仍是运维方的决定，因为 Flyway 不校验基线跳过的内容，版本必须与实际存在的对象集一致。
 * 对「判不了」的情况刻意**放行**（检查出错只告警，随后 Flyway 按原样运行），所以它不会给健康部署新增一种
 * 起不来的方式。它不改 {@code baselineOnMigrate}、{@code baselineVersion}，也不改任何迁移文件。
 *
 * <p>它认识的两个对象集是 V1、V2 各自建出的哨兵：V1 的五张表与 V2 的 {@code customers}/{@code follow_ups}。
 * 这足够推荐基线版本（1，V2 对象集也齐全时为 2）；它不是 schema 漂移校验器。已纳管的历史（任何非 BASELINE
 * 的行）一律交给 Flyway，即使少一张运行时表也一样。
 *
 * <p>检查与中止信息里的规程 SQL 是 PostgreSQL 专用：它们按 PostgreSQL 的标识符规则使用
 * {@code information_schema} 与 {@code to_regclass}。本宿主的数据库是 PostgreSQL；MySQL 与 H2 的启动不在本守卫
 * 覆盖范围内。
 *
 * <p>V1、V2 的哨兵表名硬编码自 runtime 0.1.22 的迁移内容；换 pin 时需要复核。
 */
final class FlywayBaselineGuard {

    static final String DEFAULT_HISTORY_TABLE = "flyway_schema_history";

    static final List<String> V1_TABLES = List.of(
            "conversation_messages",
            "confirmation_requests",
            "side_effects",
            "audit_chain_head",
            "ai_audit_logs");

    static final List<String> V2_TABLES = List.of("customers", "follow_ups");

    private static final Logger log = LoggerFactory.getLogger(FlywayBaselineGuard.class);

    // Identifiers come from Flyway configuration and JDBC metadata, but they are interpolated into a
    // SELECT; restricting them to the identifier alphabet keeps that interpolation boring.
    // 标识符来自 Flyway 配置与 JDBC 元数据，但会拼进 SELECT；限定成标识符字符集，让这次拼接保持无聊。
    private static final Pattern SIMPLE_IDENTIFIER = Pattern.compile("[A-Za-z0-9_]+");

    private FlywayBaselineGuard() {
    }

    /**
     * The {@link org.springframework.boot.flyway.autoconfigure.FlywayMigrationStrategy} entry point:
     * inspect, then migrate exactly as Spring Boot would have.
     *
     * <p>Flyway 的迁移策略入口：先检查，再按 Spring Boot 原本的方式迁移。
     */
    static void migrate(Flyway flyway) {
        Decision decision;
        try {
            decision = inspect(flyway.getConfiguration());
        } catch (SQLException | RuntimeException cannotDecide) {
            // Any inspection failure — including a driver's IllegalStateException — is "cannot
            // decide", not a refusal: warn and run Flyway exactly as it would have run.
            // 任何检查期失败 —— 包括驱动抛出的 IllegalStateException —— 都算「判不了」、不算拒绝：告警后
            // 按 Flyway 原本的方式运行。
            log.warn("Flyway baseline preflight could not inspect the database; continuing exactly as before.",
                    cannotDecide);
            log.warn("Flyway 基线预检无法读取数据库；按原样继续。");
            flyway.migrate();
            return;
        }
        if (decision.verdict() == Verdict.ABORT) {
            // Spring prints an exception's message once per cause frame; log the full runbook once
            // and keep the thrown message to the decision itself.
            // Spring 会为每一层 cause 打印一次异常消息；完整规程只记一次日志，抛出的消息只留判定本身。
            log.error(decision.abortMessage());
            throw new RefusalException(decision.shortMessage());
        }
        log.debug("Flyway baseline preflight: {} — {}", decision.state(), decision.schema());
        flyway.migrate();
    }

    static Decision inspect(Configuration configuration) throws SQLException {
        if (configuration == null || configuration.getDataSource() == null) {
            throw new SQLException("Flyway has no DataSource; the baseline preflight cannot inspect the schema.");
        }
        String historyTable = blank(configuration.getTable()) ? DEFAULT_HISTORY_TABLE : configuration.getTable();
        try (Connection connection = configuration.getDataSource().getConnection()) {
            return inspect(connection, configuration.getDefaultSchema(), historyTable);
        }
    }

    static Decision inspect(Connection connection, String defaultSchema, String historyTable) throws SQLException {
        String schema = blank(defaultSchema) ? connection.getSchema() : defaultSchema;
        if (blank(schema)) {
            throw new SQLException("The database reported no current schema; cannot tell where the runtime tables live.");
        }
        requireSimpleIdentifier(schema, "schema");
        String table = blank(historyTable) ? DEFAULT_HISTORY_TABLE : historyTable;
        requireSimpleIdentifier(table, "history table");

        Set<String> tables = readTables(connection, schema);
        List<HistoryEntry> history = containsIgnoreCase(tables, table) ? readHistory(connection, schema, table) : null;
        return classify(tables, history, schema);
    }

    static Decision classify(Set<String> tables, List<HistoryEntry> history, String schema) {
        Set<String> present = new LinkedHashSet<>();
        for (String table : tables) {
            present.add(table.toLowerCase(Locale.ROOT));
        }

        List<String> runtimeTables = new ArrayList<>();
        for (String table : V1_TABLES) {
            if (present.contains(table)) {
                runtimeTables.add(table);
            }
        }
        boolean v1Complete = runtimeTables.size() == V1_TABLES.size();
        boolean v2Complete = true;
        for (String table : V2_TABLES) {
            if (!present.contains(table)) {
                v2Complete = false;
            }
        }

        String historyState = history == null ? "absent" : (history.isEmpty() ? "present but empty" : "present");

        boolean anyMigrationRow = false;
        boolean baselineMoved = false;
        if (history != null) {
            for (HistoryEntry entry : history) {
                if (!"BASELINE".equalsIgnoreCase(entry.type())) {
                    anyMigrationRow = true;
                } else if (entry.version() != null && !"0".equals(entry.version().trim())) {
                    // A baseline row moved to 1 (or 2) is the recovery state the runbook prescribes:
                    // Flyway now starts from that version and applies the rest. / 基线行改到 1（或 2）正是规程
                    // 给的恢复态：Flyway 从该版本起，补跑其余迁移。
                    baselineMoved = true;
                }
            }
        }

        // Only an unmanaged, partial runtime schema is refused: baselining past V1 there would leave
        // the missing tables uncreated forever. A managed history (any non-BASELINE row) is left to
        // Flyway even when a table is missing — this guard is not a drift validator.
        // 只有「未纳管且残缺」的运行时 schema 才拒绝：在这种库上越过 V1 建基线会让缺失的表永远建不出来。
        // 已纳管（有任何非 BASELINE 行）时即使少一张表也交给 Flyway —— 本守卫不是漂移校验器。
        if ((history == null || !anyMigrationRow) && !runtimeTables.isEmpty() && !v1Complete) {
            return Decision.abort(State.PARTIAL_LEGACY, schema, runtimeTables, false, v2Complete, 0, historyState);
        }

        if (history == null) {
            if (runtimeTables.isEmpty()) {
                return Decision.proceed(State.FRESH_INSTALL, schema, runtimeTables, false, false, historyState);
            }
            return Decision.abort(State.LEGACY_UNMANAGED, schema, runtimeTables, true, v2Complete,
                    v2Complete ? 2 : 1, historyState);
        }

        if (anyMigrationRow || baselineMoved || runtimeTables.isEmpty()) {
            return Decision.proceed(State.MANAGED, schema, runtimeTables, v1Complete, v2Complete, historyState);
        }
        // History exists, holds only baseline row(s) (or nothing), and the runtime tables are there:
        // Flyway will start at version 0 and collide in V1 on the next start.
        // 历史表存在、只有基线行（或为空），而运行时表已在：下一次启动 Flyway 会从版本 0 起、在 V1 撞表。
        return Decision.abort(State.WEDGED_BASELINE, schema, runtimeTables, v1Complete, v2Complete,
                v2Complete ? 2 : 1, historyState);
    }

    private static Set<String> readTables(Connection connection, String schema) throws SQLException {
        Set<String> tables = new LinkedHashSet<>();
        String sql = "SELECT table_name FROM information_schema.tables "
                + "WHERE table_schema = ? AND table_type = 'BASE TABLE'";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, schema);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    tables.add(resultSet.getString(1));
                }
            }
        }
        return tables;
    }

    private static List<HistoryEntry> readHistory(Connection connection, String schema, String table) throws SQLException {
        List<HistoryEntry> history = new ArrayList<>();
        String sql = "SELECT version, type FROM " + schema + "." + table + " ORDER BY installed_rank";
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                history.add(new HistoryEntry(resultSet.getString(1), resultSet.getString(2)));
            }
        }
        return history;
    }

    private static boolean containsIgnoreCase(Set<String> tables, String name) {
        for (String table : tables) {
            if (table.equalsIgnoreCase(name)) {
                return true;
            }
        }
        return false;
    }

    private static void requireSimpleIdentifier(String value, String what) {
        if (!SIMPLE_IDENTIFIER.matcher(value).matches()) {
            throw new IllegalArgumentException("The Flyway " + what + " \"" + value + "\" is not a simple identifier.");
        }
    }

    private static boolean blank(String value) {
        return value == null || value.isBlank();
    }

    enum Verdict {
        PROCEED, ABORT
    }

    /**
     * The one reason this guard aborts. A dedicated type keeps an unrelated {@code
     * IllegalStateException} from inspection from being mistaken for a refusal.
     *
     * <p>本守卫唯一会主动中止的原因。专用类型让「检查期间别处抛出的 IllegalStateException」不会被误认成拒绝。
     */
    static final class RefusalException extends IllegalStateException {

        RefusalException(String message) {
            super(message);
        }
    }

    enum State {
        FRESH_INSTALL, MANAGED, LEGACY_UNMANAGED, PARTIAL_LEGACY, WEDGED_BASELINE
    }

    record HistoryEntry(String version, String type) {
    }

    record Decision(Verdict verdict,
                    State state,
                    String schema,
                    List<String> runtimeTables,
                    boolean v1Complete,
                    boolean v2Complete,
                    int suggestedBaseline,
                    String historyState) {

        static Decision proceed(State state, String schema, List<String> runtimeTables, boolean v1Complete,
                                boolean v2Complete, String historyState) {
            return new Decision(Verdict.PROCEED, state, schema, List.copyOf(runtimeTables), v1Complete, v2Complete,
                    0, historyState);
        }

        static Decision abort(State state, String schema, List<String> runtimeTables, boolean v1Complete,
                              boolean v2Complete, int suggestedBaseline, String historyState) {
            return new Decision(Verdict.ABORT, state, schema, List.copyOf(runtimeTables), v1Complete, v2Complete,
                    suggestedBaseline, historyState);
        }

        String shortMessage() {
            if (state == State.PARTIAL_LEGACY) {
                return "KeelBase refused to start: the runtime schema is partial (some V1 tables are missing). "
                        + "Do not baseline it; repair it first. The full guidance is in the log above. "
                        + "KeelBase 拒绝启动：运行时 schema 残缺（缺少部分 V1 表）。不要给它建基线，先修好；"
                        + "完整指引见上面的日志。";
            }
            return "KeelBase refused to start: runtime tables exist but the Flyway history is not usable. "
                    + "Baseline at version " + (suggestedBaseline == 2 ? "2" : "1")
                    + " — the highest fully-present version — never at 0. The full guidance is in the log above. "
                    + "KeelBase 拒绝启动：运行时表已在、Flyway 历史不可用。把基线写到版本 "
                    + (suggestedBaseline == 2 ? "2" : "1") + "（对象集齐全的最高版本），绝不写 0；"
                    + "完整指引见上面的日志。";
        }

        String abortMessage() {
            String tables = runtimeTables.isEmpty() ? "(none)" : String.join(", ", runtimeTables);
            String baselineLine;
            if (state == State.PARTIAL_LEGACY) {
                baselineLine = "The V1 object set is incomplete (" + tables + "). Do not baseline this schema; "
                        + "rebuild or repair the missing runtime tables first.";
            } else {
                String version = suggestedBaseline == 2 ? "2" : "1";
                baselineLine = "Write the baseline row at version " + version + " — the highest migration version "
                        + "whose object set is fully present — never at 0. V2's object set is "
                        + (v2Complete ? "complete, so version 2 is correct." : "incomplete, so version 1 is correct.");
            }
            return String.join("\n",
                    "",
                    "KeelBase refused to start: Flyway would baseline this database at version 0 and then abort in V1.",
                    "",
                    "Schema \"" + schema + "\" already holds runtime tables (" + tables + "), but its Flyway",
                    "history is " + historyState + " and no migration has been applied.",
                    "With baselineOnMigrate=true and baselineVersion=0 Flyway writes a baseline row at 0 and then",
                    "runs V1 anyway; V1's plain CREATE TABLE collides with an existing table, the V1 transaction",
                    "rolls back, and every later migration — including V3's approval-mode columns — never runs.",
                    "Every restart repeats the failure.",
                    "",
                    baselineLine,
                    "",
                    "Stop the host, take a backup, and run as the database owner (PostgreSQL):",
                    "",
                    "  -- 1) verify which object sets are actually present",
                    "  SELECT (to_regclass('" + schema + ".conversation_messages') IS NOT NULL",
                    "      AND to_regclass('" + schema + ".confirmation_requests') IS NOT NULL",
                    "      AND to_regclass('" + schema + ".side_effects') IS NOT NULL",
                    "      AND to_regclass('" + schema + ".audit_chain_head') IS NOT NULL",
                    "      AND to_regclass('" + schema + ".ai_audit_logs') IS NOT NULL) AS v1_complete,",
                    "    (to_regclass('" + schema + ".customers') IS NOT NULL",
                    "      AND to_regclass('" + schema + ".follow_ups') IS NOT NULL) AS v2_complete;",
                    "",
                    "  -- 2) never-managed history: create Flyway's table and write the baseline row",
                    "  --    use version '2' only when v2_complete is true",
                    "  CREATE TABLE " + schema + ".flyway_schema_history (",
                    "      installed_rank integer NOT NULL,",
                    "      version character varying(50),",
                    "      description character varying(200) NOT NULL,",
                    "      type character varying(20) NOT NULL,",
                    "      script character varying(1000) NOT NULL,",
                    "      checksum integer,",
                    "      installed_by character varying(100) NOT NULL,",
                    "      installed_on timestamp without time zone DEFAULT now() NOT NULL,",
                    "      execution_time integer NOT NULL,",
                    "      success boolean NOT NULL);",
                    "  ALTER TABLE ONLY " + schema + ".flyway_schema_history",
                    "      ADD CONSTRAINT flyway_schema_history_pk PRIMARY KEY (installed_rank);",
                    "  CREATE INDEX flyway_schema_history_s_idx ON " + schema
                            + ".flyway_schema_history USING btree (success);",
                    "  INSERT INTO " + schema + ".flyway_schema_history",
                    "    (installed_rank, version, description, type, script, checksum, installed_by, execution_time, success)",
                    "  VALUES (1, '" + (suggestedBaseline == 2 ? "2" : "1") + "', '<< Flyway Baseline >>', 'BASELINE',",
                    "          '<< Flyway Baseline >>', NULL, current_user, 0, true);",
                    "",
                    "  -- 3) already wedged (history holds only a baseline-0 row): move that row instead",
                    "  UPDATE " + schema + ".flyway_schema_history",
                    "     SET version = '" + (suggestedBaseline == 2 ? "2" : "1") + "'",
                    "   WHERE type = 'BASELINE' AND version = '0';",
                    "",
                    "Then start the host; Flyway applies the remaining migrations, V3 included.",
                    "Do NOT hand-run V3's ALTER TABLE statements first: Flyway re-runs V3 unless the history records",
                    "it, and the next start fails on \"column mode of relation confirmation_requests already exists\".",
                    "Full procedure: keelbase-docs/KEELBASE-DEV.md, \"Upgrading a database the runtime did not create",
                    "— Flyway baseline\".",
                    "",
                    "——",
                    "",
                    "KeelBase 拒绝启动：Flyway 会把本库按版本 0 建基线，然后在 V1 里中止。",
                    "",
                    "schema \"" + schema + "\" 已持有运行时表（" + tables + "），但它的 Flyway 历史为 " + historyState
                            + "，",
                    "且没有任何迁移被应用。在 baselineOnMigrate=true、baselineVersion=0 下，Flyway 会先写一行版本 0",
                    "的基线，然后照样执行 V1；V1 的普通 CREATE TABLE 撞上既有表，V1 事务回滚，含 V3 审批列在内的",
                    "后续迁移永不执行。每次重启都重复这次失败。",
                    "",
                    state == State.PARTIAL_LEGACY
                            ? "V1 对象集不完整（" + tables + "）。不要给这个 schema 建基线；先重建或修好缺失的运行时表。"
                            : "把基线行写到版本 " + (suggestedBaseline == 2 ? "2" : "1")
                                    + " —— 也就是「对象集确实齐全的最高版本」—— 绝不写 0。V2 的对象集"
                                    + (v2Complete ? "齐全，故版本 2 正确。" : "不齐，故版本 1 正确。"),
                    "",
                    "先停宿主、做备份，并以库属主身份执行（PostgreSQL）：",
                    "",
                    "  第 1 步「核对对象集」、第 2 步「未纳管历史：建表并写入基线行」、第 3 步「已卡住：只把基线 0 那行",
                    "  改到正确版本」的完整 SQL 见上面的英文块；版本取 1，v2_complete 为真时取 2。",
                    "",
                    "随后启动宿主；Flyway 会补跑其余迁移，含 V3。",
                    "**不要**先手工执行 V3 的 ALTER TABLE：除非历史记录说 V3 跑过，Flyway 会重跑它，下一次启动就报",
                    "\"column mode of relation confirmation_requests already exists\"。",
                    "完整规程：keelbase-docs/KEELBASE-DEV.md 的「Upgrading a database the runtime did not create",
                    "— Flyway baseline」节。");
        }
    }
}
