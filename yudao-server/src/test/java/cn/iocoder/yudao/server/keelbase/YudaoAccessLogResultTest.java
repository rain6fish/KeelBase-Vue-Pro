// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cn.iocoder.yudao.framework.apilog.core.filter.ApiAccessLogFilter;
import cn.iocoder.yudao.framework.common.biz.infra.logger.ApiAccessLogCommonApi;
import cn.iocoder.yudao.framework.common.biz.infra.logger.dto.ApiAccessLogCreateReqDTO;
import cn.iocoder.yudao.framework.web.config.WebProperties;
import cn.iocoder.yudao.framework.web.core.handler.GlobalResponseBodyHandler;
import cn.iocoder.yudao.framework.web.core.util.WebFrameworkUtils;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

/**
 * What the access log records for the two name-lookup endpoints: a real HTTP 400 must be handed over as
 * result code 400, not as a success, and a valid request must stay a success. The filter, the response advice
 * and the controller are wired into a real MVC dispatch, so the attribute the refusal writes is the one the
 * filter reads.
 *
 * <p>这两条补名端点交给访问日志的是什么：真 HTTP 400 必须以结果码 400 交出，不能被记成成功；合法请求仍记成功。
 * 过滤器、响应通知与控制器走一次真实的 MVC 派发，故拒绝写入的那个属性正是过滤器读到的那个。
 */
class YudaoAccessLogResultTest {

    private final List<ApiAccessLogCreateReqDTO> logged = new ArrayList<>();

    private WebProperties properties;

    @BeforeEach
    void setUp() {
        properties = new WebProperties();
        // The filter resolves the user type from the API prefix, so the static properties must be bound.
        // 过滤器按 API 前缀解析用户类型，故先绑定这份静态属性。
        new WebFrameworkUtils(properties);
        logged.clear();
    }

    @Test
    void aMalformedIdIsLoggedAsFourHundred() throws Exception {
        MockMvc mvc = mvc(new YudaoCallerNamesController(mock(YudaoCallerDirectory.class), mock(YudaoCallerId.class)));

        mvc.perform(get("/admin-api/keelbase/caller-names").param("ids", "abc"))
                .andExpect(status().isBadRequest());

        assertEquals(1, logged.size(), "one request, one access-log row");
        assertEquals(400, logged.get(0).getResultCode(),
                "the access log must record the 400, not the success it used to record");
    }

    @Test
    void aValidIdIsStillLoggedAsSuccess() throws Exception {
        YudaoCallerDirectory directory = mock(YudaoCallerDirectory.class);
        when(directory.namesFor(any(), anyList())).thenReturn(new LinkedHashMap<>());
        MockMvc mvc = mvc(new YudaoCallerNamesController(directory, mock(YudaoCallerId.class)));

        mvc.perform(get("/admin-api/keelbase/caller-names").param("ids", "1"))
                .andExpect(status().isOk());

        assertEquals(1, logged.size(), "one request, one access-log row");
        assertEquals(0, logged.get(0).getResultCode(), "a valid request is still a success in the access log");
    }

    @Test
    void aMalformedReferenceIsLoggedAsFourHundred() throws Exception {
        MockMvc mvc = mvc(new YudaoRecordNamesController(mock(YudaoRecordNames.class), mock(YudaoCallerId.class)));

        mvc.perform(get("/admin-api/keelbase/record-names").param("refs", "bad"))
                .andExpect(status().isBadRequest());

        assertEquals(1, logged.size(), "one request, one access-log row");
        assertEquals(400, logged.get(0).getResultCode(),
                "the record-names 400 must be recorded as 400 as well");
    }

    private MockMvc mvc(Object controller) {
        ApiAccessLogFilter filter = new ApiAccessLogFilter(properties, "test", new ApiAccessLogCommonApi() {

            @Override
            public void createApiAccessLog(ApiAccessLogCreateReqDTO createDTO) {
                logged.add(createDTO);
            }
        });
        return MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalResponseBodyHandler())
                .addFilter(filter, "/*")
                .build();
    }
}
