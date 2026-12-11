// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import java.sql.Connection;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.sql.DataSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.mock.web.MockHttpServletRequest;

/**
 * <p>The **server-side join** behind the ledger's "who" column: who may be named and who may not. The
 * endpoint's safety is entirely in how far the answer goes, so these tests pin these bounds — the caller
 * always gets their own name, an ordinary caller learns nobody else, an audit reader may name the people
 * who appear in a ledger (including the one whose only trace is the bypass trail), an administrator gets
 * that same range (G-3), and another tenant's user or an id that never appeared in a ledger is never
 * named. One more: an unreadable ledger drops names and never throws.
 *
 * 台账「谁」那一列的**服务端联名**：谁能被叫出名字，谁不能。
 *
 * <p>这条端点的安全面全在「答到什么范围」上——故这里钉的是这些边界：自己总有名字、普通调用方只知道自己、
 * 审计读者能叫出**账本里出现过**的人（含只在旁路留痕里出现过的那位）、管理员与审计读者同一范围（G-3）、
 * 别的租户与从没在账本里出现过的 id 一律不给。外加一条：账本读不出来时只是少给名字，绝不抛错。
 *
 * <p>英文：
 */
class YudaoCallerDirectoryTest {

    private DataSource dataSource;
    private YudaoAuditReaderRules auditReaders;
    private YudaoAdministrator administrators;
    private YudaoCallerDirectory directory;

    @BeforeEach
    void setUp() throws Exception {
        dataSource = new DriverManagerDataSource("jdbc:h2:mem:callerdirectory;DB_CLOSE_DELAY=-1", "sa", "");
        resetSchema();
        auditReaders = mock(YudaoAuditReaderRules.class);
        when(auditReaders.isAuditReader("9002")).thenReturn(true); // 审计读者 / the audit reader
        administrators = mock(YudaoAdministrator.class);
        when(administrators.isAdmin(1L)).thenReturn(true); // 宿主管理员 / the host administrator
        directory = new YudaoCallerDirectory(dataSource, auditReaders, administrators);
        TenantContextHolder.setTenantId(1L);
    }

    @AfterEach
    void tearDown() {
        TenantContextHolder.clear();
    }

    private void resetSchema() throws Exception {
        try (Connection connection = dataSource.getConnection(); Statement statement = connection.createStatement()) {
            statement.execute("drop all objects");
            statement.execute("create table system_users (id bigint primary key, tenant_id bigint,"
                    + " nickname varchar(64), username varchar(64), deleted smallint default 0)");
            statement.execute("create table ai_audit_logs (id bigint auto_increment primary key,"
                    + " user_id varchar(255), action varchar(255))");
            statement.execute("create table system_operate_log (id bigint auto_increment primary key,"
                    + " user_id bigint, tenant_id bigint, deleted smallint default 0)");
            statement.execute("create table keelbase_bypass_log (id bigint auto_increment primary key,"
                    + " caller_id bigint, tenant_id bigint)");
            statement.execute("insert into system_users (id, tenant_id, nickname, username) values"
                    + " (1, 1, '管理员', 'admin'),"
                    + " (9001, 1, '走查读者', 'm7reader'),"
                    + " (9002, 1, '审计读者', 'm7audit'),"
                    + " (9003, 1, '直连写入者', 'consolewriter'),"
                    + " (42, 2, '别的租户', 'other')");
            statement.execute("insert into ai_audit_logs (user_id, action) values ('9001', 'tool_call')");
            statement.execute("insert into system_operate_log (user_id, tenant_id) values (9002, 1)");
            statement.execute("insert into keelbase_bypass_log (caller_id, tenant_id) values (9003, 1)");
        }
    }

    @Test
    void aCallerIsAlwaysNamed() {
        Map<String, String> names = directory.namesFor(9001L, List.of(9001L));

        assertEquals(Map.of("9001", "走查读者"), names);
    }

    @Test
    void anOrdinaryCallerLearnsNobodyElse() {
        // 9002 appears in the operation audit, but 9001 is not an audit reader — it must not learn that name.
        // 9002 出现在操作审计里，但 9001 不是审计读者 —— 他不该知道这个名字。
        Map<String, String> names = directory.namesFor(9001L, List.of(9001L, 9002L, 1L));

        assertEquals(Map.of("9001", "走查读者"), names);
    }

    @Test
    void anAuditReaderNamesThePeopleInTheLedgers() {
        // 9001 is in the audit chain, 9002 in the operation audit; 1 (the administrator) never appears in a
        // ledger, so it is not named.
        // 9001 在审计链里、9002 在操作审计里；1（管理员）从未在账本里出现 ⇒ 不给。
        Map<String, String> names = directory.namesFor(9002L, List.of(1L, 9001L, 9002L, 777L));

        assertEquals(Map.of("9001", "走查读者", "9002", "审计读者"), names);
    }

    @Test
    void aHostAdministratorNamesThePeopleInTheLedgers() {
        // An administrator gets the same range as an audit reader: the people who appear in a ledger. The
        // administrator used to see bare ids where the reader saw names (G-3, measured 2026-11-08). 1 is
        // the caller, so they are always named; 777 and 42 do not appear in a ledger.
        //
        // 管理员与审计读者同一范围：账本里出现过的人。过去只有读者读得出姓名，而最常打开审计页的正是
        // 管理员，他看到的是裸 id（2026-11-08 走查 G-3）。1 是调用方本人，故总有名字；777 与 42 不在账本里。
        Map<String, String> names = directory.namesFor(1L, List.of(1L, 9001L, 777L, 42L));

        assertEquals(Map.of("1", "管理员", "9001", "走查读者"), names);
    }

    @Test
    void anAuditReaderNamesSomeoneWhoseOnlyTraceIsInTheBypassTrail() {
        // 9003 appears only in the bypass trail (a direct upstream REST write, no AI, and possibly no YuDao
        // operation-audit row). The boundary page's table shows that id, so it has to be nameable — otherwise
        // the column is back to bare numbers.
        // 9003 只在旁路留痕里出现过（一次直连上游 REST 的写，没走 AI、也可能没进芋道操作审计）。
        // 边界页那张表就摆着这个 id，故它必须叫得出名字 —— 否则那一列只剩一串数字。
        Map<String, String> names = directory.namesFor(9002L, List.of(9003L));

        assertEquals(Map.of("9003", "直连写入者"), names);
    }

    @Test
    void anotherTenantsUserIsNeverNamed() {
        Map<String, String> names = directory.namesFor(9002L, List.of(42L));

        assertTrue(names.isEmpty(), "a user of another tenant must not be named: " + names);
    }

    @Test
    void anUnreadableLedgerNarrowsInsteadOfThrowing() throws Exception {
        try (Connection connection = dataSource.getConnection(); Statement statement = connection.createStatement()) {
            statement.execute("drop table ai_audit_logs");
            statement.execute("drop table system_operate_log");
        }

        // With no ledger left the audit reader keeps only their own name, and nothing throws.
        // 账本没了：审计读者只剩「自己」这一条，而这不抛错。
        assertEquals(Map.of("9002", "审计读者"), directory.namesFor(9002L, List.of(9001L, 9002L)));
        assertEquals(Map.of(), directory.namesFor(9001L, List.of(9002L)));
    }

    @Test
    void theIdListIsCappedAndDeduplicated() {
        List<Long> parsed = YudaoCallerNamesController.parse("9001, 9001, 9002");

        assertEquals(List.of(9001L, 9002L), parsed);

        List<String> many = new ArrayList<>();
        for (int i = 1; i <= YudaoCallerDirectory.MAX_IDS + 5; i++) {
            many.add(String.valueOf(i));
        }
        assertEquals(YudaoCallerDirectory.MAX_IDS,
                YudaoCallerNamesController.parse(String.join(",", many)).size(),
                "a batch larger than the cap is bounded, not failed");
    }

    @Test
    void aMalformedIdIsRefusedWithABadRequest() {
        for (String bad : List.of("abc", "9001,", ",9001", "0", "-1", "999999999999999999999")) {
            ServiceException refused = assertThrows(ServiceException.class,
                    () -> YudaoCallerNamesController.parse(bad), bad);
            assertEquals(400, refused.getCode().intValue(),
                    "a malformed ids piece must be an explicit 400, not a silent drop: " + bad);
        }
    }

    @Test
    void aMalformedIdAnswersRealHttp400() {
        YudaoCallerNamesController controller = new YudaoCallerNamesController(
                mock(YudaoCallerDirectory.class), mock(YudaoCallerId.class));

        ResponseEntity<CommonResult<List<Map<String, Object>>>> response =
                controller.names(new MockHttpServletRequest(), "abc");

        assertEquals(400, response.getStatusCode().value(),
                "the wire status, not only the envelope, must say 400");
        assertEquals(400, response.getBody().getCode().intValue());
    }
}
