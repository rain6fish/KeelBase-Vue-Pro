// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import cn.com.keelbase.runtime.effect.SideEffect;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;

/**
 * <p>The compensation must run under the tenant of the effect owner's write, not the revoker's
 * current tenant. The runtime's {@code side_effects} has no tenant column and the host's module
 * deletes are tenant-filtered: using the revoker's tenant misses the owner's row, returns normally,
 * and the ledger says {@code revoked}. This test pins the repair's two halves: the owner's tenant is
 * read from {@code system_users}, and an unreadable one is refused rather than guessed.
 *
 * 撤销的补偿必须跑在 **effect 属主那次写所在的租户** 下，而不是撤销者当前的租户。
 *
 * <p>运行时的 {@code side_effects} 没有租户列，宿主模块的删除又是租户过滤的；拿撤销者的租户去删属主的行，
 * 跨租户时匹配不到行、正常返回，账本却说 {@code revoked}。本测试钉住修复后的两条：属主租户从
 * {@code system_users} 读出来；读不出来就拒绝，绝不回落到撤销者或种子租户。
 */
class YudaoEffectTenantTest {

    @AfterEach
    void clearTenant() {
        TenantContextHolder.clear();
    }

    @Test
    void theOwnersTenantWinsOverTheRevokersContext() {
        JdbcDataSource dataSource = database();
        insertOwner(dataSource, 42L, 1L);
        TenantContextHolder.setTenantId(2L); // the revoker

        assertEquals(1L, new YudaoEffectTenant(dataSource).of(effect("42")),
                "the tenant must come from the effect's owner, not from the revoke request");
    }

    @Test
    void anOwnerWithNoTenantRowIsRefusedRatherThanGuessed() {
        JdbcDataSource dataSource = database();
        TenantContextHolder.setTenantId(2L);

        ResponseStatusException refused = assertThrows(ResponseStatusException.class,
                () -> new YudaoEffectTenant(dataSource).of(effect("42")));

        assertEquals(HttpStatus.CONFLICT, refused.getStatusCode());
    }

    /**
     * <p>The row-shaped entry point: a business row's owner column names the tenant it was written
     * under. This is the {@code products} half of the "one real column, two derived" ruling — the
     * owner column is a decimal user id held in a varchar, so it has to be parsed rather than joined
     * by the database.
     *
     * <p>行形态的入口：业务行的属主列指明它写在哪个租户下。这是「一真列两派生」里 {@code products}
     * 那半边 —— 属主列是以字符串存的十进制用户 id，所以要解析，而不是交给数据库去 join。
     */
    @Test
    void aRowsOwnerColumnNamesItsTenant() {
        JdbcDataSource dataSource = database();
        insertOwner(dataSource, 111L, 121L);

        assertEquals(121L, new YudaoEffectTenant(dataSource).ofOwner("111", "product 1"),
                "the owner column must resolve through system_users, not be guessed");
    }

    /**
     * <p>A non-numeric owner column is refused. {@code products.owner_user_id} is a varchar, so a
     * future write path could put something else there; answering "the caller's tenant" would turn
     * an unknown into a wrong answer.
     *
     * <p>属主列不是数字时拒绝。{@code products.owner_user_id} 是字符串列，将来的写路径可能塞进别的
     * 东西；回一个「调用方的租户」等于把「不知道」变成「答错」。
     */
    @Test
    void aNonNumericOwnerColumnIsRefused() {
        JdbcDataSource dataSource = database();
        TenantContextHolder.setTenantId(2L);

        ResponseStatusException refused = assertThrows(ResponseStatusException.class,
                () -> new YudaoEffectTenant(dataSource).ofOwner("alice@example", "product 1"));

        assertEquals(HttpStatus.CONFLICT, refused.getStatusCode());
    }

    @Test
    void anOwnerColumnWithNoUserRowIsRefused() {
        JdbcDataSource dataSource = database();

        ResponseStatusException refused = assertThrows(ResponseStatusException.class,
                () -> new YudaoEffectTenant(dataSource).ofOwner("999", "product 1"));

        assertEquals(HttpStatus.CONFLICT, refused.getStatusCode());
    }

    /**
     * <p>The row-shaped read deliberately keeps no {@code deleted} predicate: a row written under a
     * tenant keeps that tenant after its owner is disabled. The operator-side reads filter on
     * {@code deleted = 0} because they ask a different question. This test exists so that adding the
     * filter here later fails loudly instead of silently changing the answer.
     *
     * <p>行形态的读**刻意不带** {@code deleted} 谓词：属主被停用之后，他写过的行仍属于那个租户。
     * 操作者侧那两条读带 {@code deleted = 0}，因为它们问的是另一个问题。这条测试的作用是：将来谁在这里
     * 加上那个过滤，会当场变红，而不是悄悄把答案改掉。
     */
    @Test
    void aDisabledOwnersRowStillNamesItsTenant() {
        JdbcDataSource dataSource = database();
        new JdbcTemplate(dataSource).update(
                "insert into system_users (id, tenant_id, deleted) values (?, ?, ?)", 111L, 121L, 1);

        assertEquals(121L, new YudaoEffectTenant(dataSource).ofOwner("111", "product 1"),
                "the row keeps the tenant it was written under, even after its owner was disabled");
    }

    @Test
    void compensationRunsUnderTheEffectsTenantNotTheRevokers() {        JdbcDataSource dataSource = database();
        insertOwner(dataSource, 42L, 1L);
        new YudaoLocalCompensators(new YudaoEffectTenant(dataSource)); // installs the resolver
        TenantContextHolder.setTenantId(2L); // the revoker

        AtomicLong seen = new AtomicLong();
        YudaoLocalCompensators.as(effect("42"), () -> seen.set(YudaoCallerTenant.current()));

        assertEquals(1L, seen.get(),
                "the compensation must run in the write's tenant, not the revoker's");
    }

    private static JdbcDataSource database() {
        JdbcDataSource dataSource = new JdbcDataSource();
        dataSource.setURL("jdbc:h2:mem:yd46-" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1");
        new JdbcTemplate(dataSource).execute(
                "create table system_users (id bigint primary key, tenant_id bigint, deleted smallint)");
        return dataSource;
    }

    private static void insertOwner(JdbcDataSource dataSource, long userId, long tenantId) {
        new JdbcTemplate(dataSource).update(
                "insert into system_users (id, tenant_id, deleted) values (?, ?, 0)", userId, tenantId);
    }

    private static SideEffect effect(String userId) {
        return new SideEffect("yd46-" + UUID.randomUUID(), userId, "create_x", "x", "1",
                "local_compensate", "hash", null);
    }
}
