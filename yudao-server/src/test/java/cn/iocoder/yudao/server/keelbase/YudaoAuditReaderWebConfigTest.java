// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cn.com.keelbase.runtime.identity.AuthenticatedSubject;
import cn.iocoder.yudao.framework.common.biz.system.logger.OperateLogCommonApi;
import cn.iocoder.yudao.framework.common.biz.system.logger.dto.OperateLogCreateReqDTO;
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
import org.springframework.context.annotation.AnnotationConfigUtils;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockServletContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.support.GenericWebApplicationContext;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

/**
 * <p>Whether production hangs the AI operation log where it must, and in the order it must: after the
 * execution guard, <b>before</b> the confirmation tenant guard. The other thirteen readings in
 * {@code YudaoAiOperateLogInterceptorTest} either call {@code afterCompletion} directly or register
 * the interceptor themselves, so deleting its registration in {@code YudaoAuditReaderWebConfig} left
 * every one of them green while production stopped writing any line.
 *
 * <p>This reading dispatches through a real MVC context whose only {@code WebMvcConfigurer} is the
 * production one. It goes red when the registration is removed, when its path list stops covering
 * {@code /ai/confirmations/*} (approve-by included), or when the logger is moved behind the tenant
 * guard — a guard that refuses inside {@code preHandle} keeps every interceptor behind it from running
 * {@code afterCompletion}, so the refused attempt would lose its line.
 *
 * <p>生产到底把 AI 操作日志挂在哪、顺序对不对：在执行守卫之后、确认租户守卫**之前**。
 * {@code YudaoAiOperateLogInterceptorTest} 里另外十三条要么直调 {@code afterCompletion}、要么自己注册，
 * 所以把 {@code YudaoAuditReaderWebConfig} 里那段注册删掉，它们全绿而生产一行不写。
 *
 * <p>本条走一个真 MVC 上下文，其中唯一的 {@code WebMvcConfigurer} 就是生产那个。删掉注册、路径清单不再覆盖
 * {@code /ai/confirmations/*}（含 approve-by）、或把日志挪到租户守卫之后（在 {@code preHandle} 里拒绝的守卫
 * 会让排在它后面的拦截器都跑不到 {@code afterCompletion}），本条都会红。
 */
class YudaoAuditReaderWebConfigTest {

    private final List<OperateLogCreateReqDTO> logged = new ArrayList<>();
    private DataSource dataSource;
    private YudaoCallerAuthenticator authenticator;
    private YudaoAiOperateLogInterceptor interceptor;

    @BeforeEach
    void setUp() throws Exception {
        dataSource = new DriverManagerDataSource("jdbc:h2:mem:auditreaderwebconfig;DB_CLOSE_DELAY=-1", "sa", "");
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
                    + " (8, 'card', 'create_crm_customer', 'approval', 'R4', '111', 'pending'),"
                    + " (9, 'mine', 'create_crm_customer', 'approval', 'R4', '1', 'pending')");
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
    void theProductionRegistrationWiresTheLoggerAheadOfTheTenantGuard() throws Exception {
        ApprovalStub stub = new ApprovalStub();
        MockMvc mvc = productionMvc(stub);

        mvc.perform(post("/ai/confirmations/mine/approve-by")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"approve\"}")
                        .header("Authorization", "Bearer 1"))
                .andExpect(status().isOk());

        mvc.perform(post("/ai/confirmations/card/approve-by")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"approve\"}")
                        .header("Authorization", "Bearer 1"))
                .andExpect(status().isForbidden());

        assertEquals(2, logged.size(),
                "one accepted line and one refused line; a deleted registration, a narrower path list, "
                        + "or the logger placed behind the tenant guard leaves fewer");
        assertEquals(1L, logged.get(0).getUserId());
        assertEquals(9L, logged.get(0).getBizId().longValue(), "the accepted line names its own card");
        assertTrue(logged.get(0).getExtra().contains("\"outcome\":\"accepted\""));
        assertEquals(1L, logged.get(1).getUserId());
        assertEquals(8L, logged.get(1).getBizId().longValue());
        assertTrue(logged.get(1).getExtra().contains("\"outcome\":\"refused\""),
                "the cross-tenant attempt still belongs in the caller's log");
        assertTrue(logged.get(1).getExtra().contains("\"httpStatus\":403"));
        assertEquals(1, stub.calls, "only the same-tenant approval reached the controller");
    }

    private MockMvc productionMvc(ApprovalStub stub) throws Exception {
        YudaoAuditReaderWebConfig config = new YudaoAuditReaderWebConfig(
                passThrough(YudaoAuditReaderExecutionGuard.class),
                interceptor,
                passThrough(YudaoAuditReadParamsGuard.class),
                passThrough(YudaoAiModuleSurfaceGuard.class),
                new YudaoConfirmationTenantGuard(authenticator, dataSource));

        GenericWebApplicationContext context = new GenericWebApplicationContext(new MockServletContext());
        AnnotationConfigUtils.registerAnnotationConfigProcessors(context);
        context.registerBean(MvcSupport.class);
        context.registerBean(YudaoAuditReaderWebConfig.class, () -> config);
        context.registerBean(ApprovalStub.class, () -> stub);
        context.refresh();
        return MockMvcBuilders.webAppContextSetup(context).build();
    }

    private static <T extends HandlerInterceptor> T passThrough(Class<T> type) throws Exception {
        T mock = mock(type);
        // A Mockito mock answers preHandle with false, which would cut the chain short before the
        // logger's afterCompletion — these three guards are not what this reading is about.
        // Mockito 的默认 preHandle 答 false，会在日志的 afterCompletion 之前截断链；这三个守卫不是本条的主角。
        when(mock.preHandle(any(), any(), any())).thenReturn(true);
        return mock;
    }

    @Configuration
    @EnableWebMvc
    static class MvcSupport {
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
