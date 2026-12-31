// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cn.com.keelbase.runtime.identity.AuthenticatedSubject;
import cn.iocoder.yudao.framework.common.biz.system.logger.OperateLogCommonApi;
import cn.iocoder.yudao.framework.common.biz.system.logger.dto.OperateLogCreateReqDTO;
import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.framework.web.core.util.WebFrameworkUtils;
import java.sql.Connection;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.sql.DataSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * <p>These readings pin D-3: the AI runtime's human actions must leave a line in the host's own
 * {@code system_operate_log}. One line for a chat request, one per decision, retry, and approve-by —
 * and the line must name the <b>approver</b>, not the initiator the action was executed for.
 *
 * <p>The reverse readings matter as much: without the registration no line appears, a cross-tenant
 * approval refused with 403 still leaves its attempt in the caller's own log while the business write
 * does not happen, and a request without a verified token writes nothing at all rather than inventing
 * an operator.
 *
 * <p>What these unit readings cannot answer is whether a real request reaches the interceptor at all
 * (the runtime's security chain answers 401 before MVC), and whether the tenant plugin files the row
 * under the token's tenant. Those need the real stack and are marked 待真栈 in the hand-off.
 *
 * 这些读数钉住 D-3：AI 运行时上人的动作必须在宿主自己的 {@code system_operate_log} 里留下一行。一次助手对话
 * 一行，裁决、再执行、批准各一行 —— 而且这一行必须记**审批人**，不是被代执行的发起人。
 *
 * <p>反向读数同样重要：去掉注册就没有行；跨租户批准被 403 拒绝后，尝试仍留在**调用方自己的**日志里，而业务写
 * 没有发生；没有已验证令牌的请求**一行都不写**，而不是编一个操作者。
 *
 * <p>这些单元读数回答不了的：真实请求是否真能走到拦截器（运行时的安全链会在 MVC 之前答 401）、以及租户插件
 * 是否把行落进令牌租户。这两条要真栈，hand-off 里标「待真栈」。
 */
class YudaoAiOperateLogInterceptorTest {

    private static final String TYPE = "SERVER AI 治理";

    private final List<OperateLogCreateReqDTO> logged = new ArrayList<>();
    private DataSource dataSource;
    private YudaoCallerAuthenticator authenticator;
    private YudaoAiOperateLogInterceptor interceptor;

    @BeforeEach
    void setUp() throws Exception {
        dataSource = new DriverManagerDataSource("jdbc:h2:mem:aioperatelog;DB_CLOSE_DELAY=-1", "sa", "");
        try (Connection connection = dataSource.getConnection(); Statement statement = connection.createStatement()) {
            statement.execute("drop all objects");
            statement.execute("create table confirmation_requests (id bigint auto_increment primary key,"
                    + " token varchar(64), tool_name varchar(128), mode varchar(32), risk_level varchar(16),"
                    + " operator_id varchar(64), status varchar(32))");
            statement.execute("create table system_users (id bigint primary key, tenant_id bigint,"
                    + " deleted smallint default 0)");
            statement.execute("insert into system_users (id, tenant_id, deleted) values (1, 1, 0), (111, 121, 0)");
            statement.execute("insert into confirmation_requests (id, token, tool_name, mode, risk_level,"
                    + " operator_id, status) values"
                    + " (8, 'card', 'create_crm_customer', 'approval', 'R4', '111', 'pending')");
        }
        authenticator = mock(YudaoCallerAuthenticator.class);
        when(authenticator.authenticate(any())).thenAnswer(call -> {
            MockHttpServletRequest request = call.getArgument(0);
            String header = request.getHeader("Authorization");
            if (header == null || !header.startsWith("Bearer ")) {
                return null;
            }
            String token = header.substring("Bearer ".length());
            return "bad".equals(token) ? null : new AuthenticatedSubject(token, null);
        });
        OperateLogCommonApi api = new OperateLogCommonApi() {
            @Override
            public void createOperateLog(OperateLogCreateReqDTO createReqDTO) {
                logged.add(createReqDTO);
            }
        };
        interceptor = new YudaoAiOperateLogInterceptor(authenticator, api, dataSource);
        TenantContextHolder.setTenantId(1L);
    }

    @AfterEach
    void tearDown() {
        TenantContextHolder.clear();
        logged.clear();
    }

    @Test
    void approveByWritesTheApproversLineAndNamesTheInitiatorOnlyInExtra() throws Exception {
        record("POST", "/ai/confirmations/card/approve-by",
                "{\"decision\":\"approve\"}", "Bearer 1", 200);

        assertEquals(1, logged.size());
        OperateLogCreateReqDTO row = logged.get(0);
        assertEquals(1L, row.getUserId(), "the line belongs to the approver (1), not the initiator (111)");
        assertEquals(TYPE, row.getType());
        assertEquals("确认批准", row.getSubType());
        assertEquals(8L, row.getBizId().longValue(), "the numeric confirmation id, never the token");
        assertTrue(row.getAction().contains("create_crm_customer"));
        assertTrue(row.getExtra().contains("\"operatorId\":\"111\""),
                "the initiator travels in extra while the line stays the approver's");
        assertEquals("POST", row.getRequestMethod());
    }

    @Test
    void declineWritesADeclineLine() throws Exception {
        record("POST", "/ai/confirmations/card/approve-by",
                "{\"decision\":\"decline\"}", "Bearer 1", 200);

        assertEquals(1, logged.size());
        OperateLogCreateReqDTO row = logged.get(0);
        assertEquals("确认拒绝", row.getSubType());
        assertEquals(1L, row.getUserId(), "the line belongs to the caller (1), not the initiator (111)");
        assertEquals(8L, row.getBizId().longValue(), "the card the decline names");
        assertTrue(row.getAction().contains("declined"));
    }

    @Test
    void chatWritesOneLinePerRequest() throws Exception {
        record("POST", "/ai/chat", "{\"message\":\"hi\",\"conversationId\":\"conv-9\"}", "Bearer 1", 200);
        record("POST", "/ai/chat", "{\"message\":\"again\",\"conversationId\":\"conv-9\"}", "Bearer 1", 200);

        assertEquals(2, logged.size(),
                "two requests, two lines — a second turn in the same conversation included");
        OperateLogCreateReqDTO row = logged.get(1);
        assertEquals("助手对话", row.getSubType());
        assertEquals(0L, row.getBizId(), "chat has no confirmation row");
        assertEquals(1L, row.getUserId());
        assertTrue(row.getSuccess(), "an accepted turn stays successful");
        assertTrue(row.getExtra().contains("\"conversationId\":\"conv-9\""));
    }

    @Test
    void theStreamingChatWritesTheSameLine() throws Exception {
        record("POST", "/ai/chat/stream",
                "{\"message\":\"hi\",\"conversationId\":\"conv-9\"}", "Bearer 1", 200);

        assertEquals(1, logged.size());
        OperateLogCreateReqDTO row = logged.get(0);
        assertEquals("助手对话", row.getSubType());
        assertEquals(1L, row.getUserId());
        assertEquals(0L, row.getBizId().longValue(), "streaming chat has no confirmation row");
        assertTrue(row.getExtra().contains("\"conversationId\":\"conv-9\""));
    }

    @Test
    void aRetryWritesARetryLine() throws Exception {
        record("POST", "/ai/confirmations/card/retry-execution", null, "Bearer 1", 200);

        assertEquals(1, logged.size());
        OperateLogCreateReqDTO row = logged.get(0);
        assertEquals("确认重试", row.getSubType());
        assertEquals(1L, row.getUserId(), "the retry belongs to the caller (1), not the initiator (111)");
        assertEquals(8L, row.getBizId().longValue(), "the card the retry names");
        assertTrue(row.getAction().contains("retried execution"));
    }

    @Test
    void theOwnersDecideNamesTheOperatorHimself() throws Exception {
        record("POST", "/ai/my/confirmations/card/decide",
                "{\"decision\":\"approve\"}", "Bearer 111", 200);

        assertEquals(1, logged.size());
        assertEquals(111L, logged.get(0).getUserId());
        assertEquals("确认批准", logged.get(0).getSubType());
    }

    @Test
    void aGetWritesNothing() throws Exception {
        record("GET", "/ai/confirmations/card/approve-by", null, "Bearer 1", 200);

        assertTrue(logged.isEmpty());
    }

    @Test
    void withoutTheRegistrationTheSameRequestWritesNothing() throws Exception {
        ApprovalStub stub = new ApprovalStub();
        MockMvc registered = MockMvcBuilders.standaloneSetup(stub)
                .addInterceptors(interceptor)
                .build();
        registered.perform(post("/ai/confirmations/card/approve-by")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"approve\"}")
                        .header("Authorization", "Bearer 1"))
                .andExpect(status().isOk());
        assertEquals(1, logged.size(), "the line comes from this interceptor");

        logged.clear();
        ApprovalStub unregisteredStub = new ApprovalStub();
        MockMvc unregistered = MockMvcBuilders.standaloneSetup(unregisteredStub).build();
        unregistered.perform(post("/ai/confirmations/card/approve-by")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"approve\"}")
                        .header("Authorization", "Bearer 1"))
                .andExpect(status().isOk());

        assertTrue(logged.isEmpty(), "with no registration the same request leaves no line");
        assertEquals(1, unregisteredStub.calls, "the controller still ran — the row was the only difference");
    }

    @Test
    void aCrossTenantApprovalIsRefusedAndStillLeavesItsAttempt() throws Exception {
        // Tenant 1 approving tenant 121's card: the tenant guard refuses inside preHandle. The logger is
        // registered before it, so afterCompletion still runs — that ordering is the thing under test.
        // 租户 1 批租户 121 的卡：租户守卫在 preHandle 里拒绝。日志拦截器排在它之前，故 afterCompletion
        // 仍会跑 —— 这个顺序正是本条要测的东西。
        // The production registration puts the logger *before* the tenant guard (see
        // YudaoAuditReaderWebConfig); this test repeats that order, because the order is the property.
        // 生产注册里日志拦截器排在租户守卫*之前*（见 YudaoAuditReaderWebConfig）；本条照此顺序，因为顺序正是被测的性质。
        ApprovalStub stub = new ApprovalStub();
        YudaoConfirmationTenantGuard guard = new YudaoConfirmationTenantGuard(authenticator, dataSource);
        MockMvc mvc = MockMvcBuilders.standaloneSetup(stub)
                .addInterceptors(interceptor, guard)
                .build();

        mvc.perform(post("/ai/confirmations/card/approve-by")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"approve\"}")
                        .header("Authorization", "Bearer 1"))
                .andExpect(status().isForbidden());

        assertEquals(0, stub.calls, "the business write must not happen");
        assertEquals(1, logged.size(), "the refused attempt still belongs in the caller's log");
        OperateLogCreateReqDTO row = logged.get(0);
        assertEquals(1L, row.getUserId());
        assertTrue(row.getAction().contains("refused"), "the action says the attempt was refused");
        assertTrue(row.getExtra().contains("\"httpStatus\":403"));
        assertTrue(row.getExtra().contains("\"outcome\":\"refused\""));
    }

    @Test
    void noTokenWritesNothing() throws Exception {
        record("POST", "/ai/confirmations/card/approve-by", "{\"decision\":\"approve\"}", null, 401);

        assertTrue(logged.isEmpty(), "no verified token means no operator — the runtime answers 401");
    }

    @Test
    void aBadTokenWritesNothing() throws Exception {
        record("POST", "/ai/confirmations/card/approve-by", "{\"decision\":\"approve\"}", "Bearer bad", 401);

        assertTrue(logged.isEmpty());
    }

    @Test
    void aBusinessRefusalAnsweredOverHttp200IsRecordedAsRefused() {
        // The host answers a business failure as HTTP 200 + a body code (GlobalExceptionHandler has no
        // @ResponseStatus), so the wire status says nothing about success. The envelope that
        // GlobalResponseBodyHandler leaves on the request is the only place the failure is said, and this
        // line must read it — while still recording the wire status truthfully.
        // 宿主把业务失败答成 HTTP 200 + 正文里的 code（GlobalExceptionHandler 没有 @ResponseStatus），线缆状态
        // 不携带成败。GlobalResponseBodyHandler 留在请求上的信封是唯一说失败的地方，这一行必须读它 —— 同时仍
        // 如实记下线缆状态。
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/ai/chat/stream");
        request.setContentType(MediaType.APPLICATION_JSON_VALUE);
        request.setContent("{\"message\":\"hi\"}".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        request.addHeader("Authorization", "Bearer 1");
        WebFrameworkUtils.setCommonResult(request,
                CommonResult.error(400, "请求参数类型错误: 请求体不是合法的 JSON（须 UTF-8 编码）"));
        MockHttpServletResponse response = new MockHttpServletResponse();
        response.setStatus(200);

        interceptor.afterCompletion(request, response, new Object(), null);

        assertEquals(1, logged.size());
        OperateLogCreateReqDTO row = logged.get(0);
        assertTrue(row.getExtra().contains("\"outcome\":\"refused\""),
                "a code=400 envelope is a refusal, not an acceptance");
        assertTrue(row.getExtra().contains("\"businessCode\":400"),
                "the business code is recorded next to it");
        assertTrue(row.getExtra().contains("\"httpStatus\":200"),
                "the wire status stays 200: that is what went over the wire");
        assertTrue(row.getAction().contains("refused"), "the action text says refused");
        assertFalse(row.getSuccess(), "success must be false: the column can no longer claim this was fine");
    }

    @Test
    void aFailedLogWriteIsSwallowedAfterTheWriteWasAttempted() {
        OperateLogCommonApi broken = mock(OperateLogCommonApi.class);
        doThrow(new IllegalStateException("db down")).when(broken).createOperateLog(any());
        YudaoAiOperateLogInterceptor failing =
                new YudaoAiOperateLogInterceptor(authenticator, broken, dataSource);

        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/ai/chat");
        request.setContentType(MediaType.APPLICATION_JSON_VALUE);
        request.setContent("{\"message\":\"hi\"}".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        request.addHeader("Authorization", "Bearer 1");
        MockHttpServletResponse response = new MockHttpServletResponse();
        // Deliberately not 200: the failure path must leave the response exactly as it found it.
        // 故意不是 200：失败路径必须原封不动地留下响应。
        response.setStatus(202);

        assertDoesNotThrow(() -> failing.afterCompletion(request, response, new Object(), null),
                "a failed log line may never escape as an exception");

        ArgumentCaptor<OperateLogCreateReqDTO> wrote = ArgumentCaptor.forClass(OperateLogCreateReqDTO.class);
        verify(broken, times(1)).createOperateLog(wrote.capture());
        assertEquals(1L, wrote.getValue().getUserId(),
                "the write was really attempted for the caller (1); a silent early return never calls the writer");
        assertEquals("助手对话", wrote.getValue().getSubType());
        assertEquals(202, response.getStatus(), "the failure path does not touch the response");
    }

    private void record(String method, String path, String body, String authorization, int status)
            throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest(method, path);
        request.setContentType(MediaType.APPLICATION_JSON_VALUE);
        if (body != null) {
            request.setContent(body.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        }
        if (authorization != null) {
            request.addHeader("Authorization", authorization);
        }
        MockHttpServletResponse response = new MockHttpServletResponse();
        response.setStatus(status);

        interceptor.afterCompletion(request, response, new Object(), null);
    }

    @RestController
    static class ApprovalStub {

        int calls;

        @PostMapping("/ai/confirmations/{token}/approve-by")
        Map<String, Object> approve(@PathVariable String token) {
            calls++;
            return Map.of("token", token);
        }
    }
}
