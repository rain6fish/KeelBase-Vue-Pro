// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import static org.junit.jupiter.api.Assertions.assertSame;

import cn.com.keelbase.runtime.authz.RuleDeniedException;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

/**
 * 租户包装拆几层、认几种拒绝。
 *
 * <p>`TenantUtils.execute` 的收尾是 `catch (Exception e) { throw new RuntimeException(e); }`，故切面在
 * `call.proceed()` 之前抛的拒绝会被**压平**成一层裸 `RuntimeException`。运行时那句「一次失败**证明**没落库
 * 就释放认领」（`provesNothingLanded`）只认**裸类型**，认不出被压平的 —— 于是被拒的写在 `write_claims`
 * 里留下一条 `claimed` 行，幂等键被占。这里钉住两件事：两种拒绝类型都要拆，且**只拆一层**。
 *
 * <p>How many layers are unwrapped, and which refusal types are recognised.
 *
 * <p>{@code TenantUtils.execute} ends with {@code catch (Exception e) { throw new
 * RuntimeException(e); }}, so a refusal the aspect raises before {@code call.proceed()} is flattened into
 * one bare {@code RuntimeException}. The runtime's "the failure proves nothing landed, release the claim"
 * names the bare type only, so a refused write leaves a {@code claimed} row behind and the idempotency key
 * stays consumed. Two things are pinned here: both refusal types are unwrapped, and exactly one layer is.
 */
class YudaoGovernedCallTest {

    @Test
    void aWrappedSecurityRefusalComesBackAsItself() {
        AccessDeniedException refusal = new AccessDeniedException("该行不在你的数据范围内");
        assertSame(refusal, YudaoGovernedCall.refusalInsideOneLayer(new RuntimeException(refusal)));
    }

    @Test
    void aWrappedRuntimeRefusalComesBackAsItself() {
        RuleDeniedException refusal = new RuleDeniedException(
                null, "该行不在你的数据范围内", "CrmCustomer", "update", null);
        assertSame(refusal, YudaoGovernedCall.refusalInsideOneLayer(new RuntimeException(refusal)));
    }

    @Test
    void onlyOneLayerIsUnwrapped() {
        // 两层包装时不拆：拆到底等于猜，而「只拆一层」正是这条规则的内容。
        // A refusal two wrappers deep stays wrapped — digging further would be guessing, and one layer is
        // exactly what the rule says.
        RuleDeniedException refusal = new RuleDeniedException(null, "该行不在你的数据范围内", "Customer", "update", null);
        RuntimeException twice = new RuntimeException(new RuntimeException(refusal));
        assertSame(twice, YudaoGovernedCall.refusalInsideOneLayer(twice));
    }

    @Test
    void aFailureThatIsNotARefusalIsHandedBackUnchanged() {
        RuntimeException failure = new RuntimeException(new IllegalStateException("boom"));
        assertSame(failure, YudaoGovernedCall.refusalInsideOneLayer(failure));
    }
}
