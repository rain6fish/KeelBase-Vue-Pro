package cn.iocoder.yudao.module.mobile.web;

import cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants;
import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.util.servlet.ServletUtils;
import cn.iocoder.yudao.framework.web.core.filter.CacheRequestBodyWrapper;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Set;

/**
 * Refuses a mobile write request whose body exceeds 1 MiB, before the body is buffered.
 *
 * <p>Bean Validation bounds the individual fields, but only after Spring has read and parsed the
 * whole body. A ceiling at the servlet layer stops an oversized body from being buffered at all.
 * The declared {@code Content-Length} is checked before a byte is read; a chunked body is read
 * with the same ceiling. A valid body is wrapped so the handler reads exactly the bytes this
 * filter read. The refusal is a real HTTP 400 carrying the host's {@link CommonResult} envelope.
 *
 * <p>This mirrors the cached-body pattern of {@code YudaoMcpAuthGate}. That class lives in the
 * server module, which depends on this one, so the small wrapper is reproduced here rather than
 * making this module depend upwards.
 *
 * 在正文被缓冲之前拒绝超过 1 MiB 的移动端写请求。
 *
 * <p>Bean Validation 只约束单个字段，而且要等 Spring 读完、解析完整个正文才生效；服务容器层的上限
 * 让超大正文根本不会被整体缓冲。声明的 {@code Content-Length} 先于任何字节读取被检查；块传输正文
 * 按同一上界有界读取。合法正文经包装后，处理器读到的正是本过滤器读过的字节。拒绝是真 HTTP 400，
 * 携带宿主的 {@link CommonResult} 信封。
 *
 * <p>这里沿用 {@code YudaoMcpAuthGate} 的正文缓存做法。那个类在 server 模块、且 server 依赖本模块，
 * 故这里复刻了这点包装代码，而不是让本模块反向依赖上层。
 */
public class MobileRequestBodyLimitFilter implements Filter {

    /** The body ceiling: 1 MiB. / 正文字节上限：1 MiB。 */
    static final int BODY_MAX = 1024 * 1024;

    private static final Set<String> BODY_METHODS = Set.of("POST", "PUT", "PATCH");

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        if (!(request instanceof HttpServletRequest httpRequest)
                || !(response instanceof HttpServletResponse httpResponse)
                || !BODY_METHODS.contains(httpRequest.getMethod())) {
            chain.doFilter(request, response);
            return;
        }
        long declaredLength = httpRequest.getContentLengthLong();
        if (declaredLength > BODY_MAX) {
            refuse(httpResponse);
            return;
        }
        if (declaredLength >= 0) {
            // CacheRequestBodyWrapper only caches a JSON body; for any other content type the
            // request is passed through as it is, the ceiling already checked.
            // CacheRequestBodyWrapper 只缓存 JSON 正文；其它 content type 原样放行，上限已判过。
            chain.doFilter(ServletUtils.isJsonRequest(httpRequest)
                    ? new CacheRequestBodyWrapper(httpRequest) : request, response);
            return;
        }
        byte[] body = readBoundedBody(httpRequest);
        if (body == null) {
            refuse(httpResponse);
            return;
        }
        chain.doFilter(new InMemoryBodyRequest(httpRequest, body), response);
    }

    private static void refuse(HttpServletResponse response) {
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        ServletUtils.writeJSON(response, CommonResult.error(GlobalErrorCodeConstants.BAD_REQUEST.getCode(),
                "请求正文超过 " + BODY_MAX + " 字节上限"));
    }

    /**
     * Reads at most {@link #BODY_MAX} + 1 bytes, or returns {@code null} the moment the stream
     * offers one byte past the ceiling. / 最多读 {@link #BODY_MAX} + 1 个字节；一旦流多给一个字节就
     * 返回 {@code null}。
     */
    private static byte[] readBoundedBody(HttpServletRequest request) throws IOException {
        ServletInputStream input = request.getInputStream();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int total = 0;
        while (total <= BODY_MAX) {
            int read = input.read(buffer, 0, Math.min(buffer.length, BODY_MAX + 1 - total));
            if (read == -1) {
                break;
            }
            out.write(buffer, 0, read);
            total += read;
        }
        return total > BODY_MAX ? null : out.toByteArray();
    }

    /**
     * Replays a body the filter read itself, so a chunked request whose length was unknown still
     * reaches the handler with the exact bytes that were judged. / 重放本过滤器自己读过的正文，使长度
     * 未知的块传输请求仍以被判过的那份字节抵达处理器。
     */
    private static final class InMemoryBodyRequest extends HttpServletRequestWrapper {

        private final byte[] body;

        InMemoryBodyRequest(HttpServletRequest request, byte[] body) {
            super(request);
            this.body = body;
        }

        @Override
        public BufferedReader getReader() {
            return new BufferedReader(new InputStreamReader(getInputStream(), StandardCharsets.UTF_8));
        }

        @Override
        public int getContentLength() {
            return body.length;
        }

        @Override
        public long getContentLengthLong() {
            return body.length;
        }

        @Override
        public ServletInputStream getInputStream() {
            ByteArrayInputStream input = new ByteArrayInputStream(body);
            return new ServletInputStream() {

                @Override
                public int read() {
                    return input.read();
                }

                @Override
                public int read(byte[] target, int offset, int length) {
                    return input.read(target, offset, length);
                }

                @Override
                public int available() {
                    return input.available();
                }

                @Override
                public boolean isFinished() {
                    return input.available() == 0;
                }

                @Override
                public boolean isReady() {
                    return true;
                }

                @Override
                public void setReadListener(ReadListener listener) {
                }
            };
        }
    }

}
