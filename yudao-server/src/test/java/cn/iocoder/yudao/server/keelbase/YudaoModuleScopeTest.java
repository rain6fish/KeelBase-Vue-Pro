// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import cn.com.keelbase.runtime.authz.RuleDeniedException;
import cn.com.keelbase.runtime.web.WireExceptionAdvice;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

/**
 * <p>The four answers to "hold this caller?", and the three primitives used when holding. Every module
 * aspect shares this class, so one mistake here widens several modules at once. Holding (a non-null
 * answer) appears only when it should: no caller, the seed administrator, and a scope of every row are
 * left alone; everyone else is held. The direction that matters is the fourth — <b>a missing scope
 * lands on the holding side</b>: a caller whose range cannot be read gets "own rows only", never "sees
 * everything".
 *
 * 「要不要收束这个人」的四种答案、以及收束时的三个原语。所有模块切面共用这一份，故它错一次会同时放宽好几个模块。
 *
 * <p>收束（非 null）只在**该收束**时出现：无调用方、种子管理员、范围是全部行，三者都不收束；其余一律收束。
 * 关键方向是第四条——**缺范围落在收束那一侧**：一个读不出范围的调用方，得到的是「只看见自己的行」，
 * 而不是「什么都能看」。
 */
class YudaoModuleScopeTest {

    private static final long CALLER = 42L;

    private YudaoCallerId callers;
    private YudaoRowScope scopes;
    private YudaoAdministrator administrators;
    private YudaoModuleScope scope;

    @BeforeEach
    void setUp() {
        callers = mock(YudaoCallerId.class);
        scopes = mock(YudaoRowScope.class);
        administrators = mock(YudaoAdministrator.class);
        scope = new YudaoModuleScope(callers, scopes, administrators);
        when(callers.current()).thenReturn(CALLER);
    }

    @Test
    void withNoCallerNothingIsHeld() {
        when(callers.current()).thenReturn(null);

        assertNull(scope.callerToEnforce());
    }

    @Test
    void theSeedAdministratorIsLeftAlone() {
        when(administrators.isAdmin(CALLER)).thenReturn(true);

        assertNull(scope.callerToEnforce());
    }

    @Test
    void aScopeOfEveryRowIsLeftAlone() {
        when(scopes.widestFor(CALLER)).thenReturn(YudaoRowScope.EVERY_ROW);

        assertNull(scope.callerToEnforce(), "the host's own table says every row — nothing to hold");
    }

    @Test
    void anOrdinaryCallerIsHeld() {
        when(scopes.widestFor(CALLER)).thenReturn("5");

        assertEquals(CALLER, scope.callerToEnforce());
    }

    @Test
    void aScopeThatCannotBeReadIsHeld() {
        when(scopes.widestFor(CALLER)).thenReturn(null);

        assertEquals(CALLER, scope.callerToEnforce(), "a missing scope narrows, it never widens");
    }

    @Test
    void aCreateIsStampedWithTheCallerEvenForAnAdministrator() {
        when(administrators.isAdmin(CALLER)).thenReturn(true);

        // Creating has no administrator exemption: the owner column records who created it.
        // 创建没有管理员豁免：属主列写的是**谁建的**，不是谁被放过。
        assertEquals(CALLER, scope.creatingCaller());
    }

    @Test
    void ownershipComparesTheOwnerAsText() {
        assertTrue(scope.belongsToCaller("42", CALLER));
        assertFalse(scope.belongsToCaller("43", CALLER));
        assertFalse(scope.belongsToCaller(null, CALLER), "nothing there is not yours");
        assertFalse(scope.belongsToCaller("42", null));
    }

    @Test
    @SuppressWarnings("unchecked")
    void anothersRowIsRefused() {
        RuleDeniedException refused = assertThrows(RuleDeniedException.class,
                () -> scope.requireOwned("43", CALLER, "Customer", "update"));
        // What the caller can act on: which action on which subject was refused, and that no basis is
        // claimed — the frozen permission-decision defines none for a row denial.
        // 调用方能据以行动的部分：对哪个主体、哪个动作被拒；以及**不声称依据**——冻结的
        // permission-decision 对行拒绝没有定义依据。
        assertEquals("Customer", refused.subject());
        assertEquals("update", refused.action());
        assertNull(refused.deniedBy(), "a row denial claims no basis");

        // The exception alone is not the deliverable: the runtime renders it into the frozen error body,
        // and that body is where a caller reads the two fields. Rendering here pins that end of the wire
        // without needing a running stack, so a renderer that stopped writing the subject or the action
        // would turn this red rather than leave the two assertions above passing on a field nobody sees.
        // 异常本身不是交付物：运行时把它渲染进冻结错误体，而调用方读到的两个字段在那个 body 里。此处直接渲染，
        // 不开栈就钉住线缆那端 —— 渲染器若不再写 subject 或 action，本用例就红，而不是让上面两条断言停在
        // 一个没人看得见的字段上继续绿。
        ResponseEntity<Map<String, Object>> answer = new WireExceptionAdvice().ruleDenied(refused);
        assertEquals(403, answer.getStatusCode().value());
        Map<String, Object> body = answer.getBody();
        assertEquals("ROW_OUT_OF_SCOPE", body.get("errorCode"));
        Map<String, Object> explanation = (Map<String, Object>) body.get("explanation");
        assertEquals("Customer", explanation.get("subject"));
        assertEquals("update", explanation.get("action"));
        assertFalse(explanation.containsKey("deniedBy"), "the body says no basis is claimed");
        // The frozen error-body closes its top level to unknown keys, so the two fields ride under
        // explanation rather than becoming top-level keys of their own.
        // 冻结的 error-body 对顶层未知键是关闭的，故这两个字段放在 explanation 之下、不另立顶层键。
        assertFalse(body.containsKey("subject"), "no top-level subject");
        assertFalse(body.containsKey("action"), "no top-level action");
    }

    @Test
    @SuppressWarnings("unchecked")
    void aRefusalThatClaimsABasisStillNamesIt() {
        // The reverse case: the renderer's existing basis-claiming shape must not change while a row
        // denial starts naming what it refused. A rule denial keeps `deniedBy` — its absence on a row
        // denial is a statement ("no basis claimed"), not a key the renderer stopped writing.
        // 反向用例：在行拒绝开始点名「拒了什么」的同时，渲染器既有的「声称依据」形状必须不变。规则拒绝仍带
        // `deniedBy` —— 行拒绝那边它的缺席是一句陈述（「不声称依据」），不是渲染器不再写这个键。
        RuleDeniedException refused =
                new RuleDeniedException("casl", "缺少读取权限", "Customer", "read", null);

        Map<String, Object> body = new WireExceptionAdvice().ruleDenied(refused).getBody();
        assertEquals("FORBIDDEN_RULE", body.get("errorCode"));
        Map<String, Object> explanation = (Map<String, Object>) body.get("explanation");
        assertEquals("casl", explanation.get("deniedBy"));
        assertEquals("Customer", explanation.get("subject"));
        assertEquals("read", explanation.get("action"));
    }

    @Test
    void aRefusalWithNothingToNameAddsNoExplanation() {
        // The other existing shape: nothing to name — no basis, no subject, no action — writes no
        // `explanation` at all. Making a row denial explain itself must not turn this into an empty one.
        // 既有的另一种形状：没有可点名的东西 —— 无依据、无主体、无动作 —— 就完全不写 `explanation`。
        // 让行拒绝能自解释，不得把这一支变成一条空 explanation。
        ResponseEntity<Map<String, Object>> answer =
                new WireExceptionAdvice().ruleDenied(new RuleDeniedException(null, "forbidden"));
        assertFalse(answer.getBody().containsKey("explanation"));
    }

    @Test
    void theCallersOwnRowAndAMissingRowBothPass() {
        assertDoesNotThrow(() -> scope.requireOwned("42", CALLER, "Customer", "update"));
        // A row that is not there is left to the module; the aspect cannot tell it from "not yours".
        // 一行不存在时交给模块自己答 —— 切面分不出「没有」与「不是你的」，也不该去分。
        assertDoesNotThrow(() -> scope.requireOwned(null, CALLER, "Customer", "update"));
    }

    @Test
    void idsAreCollectedFromTheThreeShapesTheHostUses() {
        assertEquals(List.of(1L, 2L), scope.asIds(new Long[]{1L, null, 2L}));
        assertEquals(List.of(7L), scope.asIds(7L));
        assertEquals(List.of(1L, 2L), scope.asIds(Arrays.asList(1L, "x", 2L)));
        assertEquals(List.of(), scope.asIds("not ids"));
        assertEquals(List.of(), scope.asIds(null));
    }
}
