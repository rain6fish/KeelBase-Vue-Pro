package cn.iocoder.yudao.module.mobile.web;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The 1 MiB body ceiling on mobile write requests.
 *
 * 移动端写请求的 1 MiB 正文上限。
 */
class MobileRequestBodyLimitFilterTest {

    private final MobileRequestBodyLimitFilter filter = new MobileRequestBodyLimitFilter();

    @Test
    void refusesDeclaredBodyOverOneMiBWithoutCallingTheChain() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/admin-api/mobile/v1/messages/read");
        request.setContent(new byte[MobileRequestBodyLimitFilter.BODY_MAX + 1]);
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean chainCalled = new AtomicBoolean(false);

        filter.doFilter(request, response, (req, res) -> chainCalled.set(true));

        assertThat(chainCalled).isFalse();
        assertThat(response.getStatus()).isEqualTo(400);
        assertThat(response.getContentAsString()).contains("\"code\":400");
    }

    @Test
    void refusesChunkedBodyOverOneMiBWithoutCallingTheChain() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/admin-api/mobile/v1/messages/read") {
            @Override
            public int getContentLength() {
                return -1;
            }

            @Override
            public long getContentLengthLong() {
                return -1;
            }
        };
        request.setContent(new byte[MobileRequestBodyLimitFilter.BODY_MAX + 1]);
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean chainCalled = new AtomicBoolean(false);

        filter.doFilter(request, response, (req, res) -> chainCalled.set(true));

        assertThat(chainCalled).isFalse();
        assertThat(response.getStatus()).isEqualTo(400);
    }

    @Test
    void passesABodyUnderTheCeilingWithItsBytesIntact() throws Exception {
        String json = "{\"ids\":[\"1\",\"2\"]}";
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/admin-api/mobile/v1/messages/read");
        request.setContentType("application/json");
        request.setContent(json.getBytes(StandardCharsets.UTF_8));
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<String> seen = new AtomicReference<>();
        FilterChain chain = (req, res) -> seen.set(new String(req.getInputStream().readAllBytes(), StandardCharsets.UTF_8));

        filter.doFilter(request, response, chain);

        assertThat(seen.get()).isEqualTo(json);
        assertThat(response.getStatus()).isEqualTo(200);
    }

    @Test
    void passesANonJsonBodyUnderTheCeilingWithoutWrappingIt() throws Exception {
        String body = "plain text";
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/admin-api/mobile/v1/messages/read");
        request.setContentType("text/plain");
        request.setContent(body.getBytes(StandardCharsets.UTF_8));
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<String> seen = new AtomicReference<>();
        FilterChain chain = (req, res) -> seen.set(new String(req.getInputStream().readAllBytes(), StandardCharsets.UTF_8));

        filter.doFilter(request, response, chain);

        assertThat(seen.get()).isEqualTo(body);
    }

    @Test
    void leavesAGetRequestAlone() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/admin-api/mobile/v1/messages");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean chainCalled = new AtomicBoolean(false);

        filter.doFilter(request, response, (req, res) -> chainCalled.set(true));

        assertThat(chainCalled).isTrue();
    }

}
