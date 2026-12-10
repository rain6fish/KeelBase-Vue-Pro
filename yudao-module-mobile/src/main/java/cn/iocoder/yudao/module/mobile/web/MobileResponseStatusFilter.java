package cn.iocoder.yudao.module.mobile.web;

import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.module.mobile.enums.ErrorCodeConstants;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.util.ContentCachingResponseWrapper;
import tools.jackson.databind.JsonNode;

import java.io.IOException;

/**
 * Turns a mobile BFF error envelope into a matching wire status, and leaves every other response
 * untouched.
 *
 * <p>Yudao answers every handler outcome with HTTP 200 and carries the error in the envelope
 * {@code code}. The user-facing rule for the public mobile surface is an explicit 4xx, so this
 * filter reads the envelope it is about to send and rewrites the status. It is registered only on
 * the mobile path prefix, so the console convention everywhere else does not change. A 5xx
 * envelope keeps its existing shape; only codes the caller can correct are promoted.
 *
 * 把移动 BFF 的错误信封映射为对应的线缆状态，其余响应一律不动。
 *
 * <p>芋道对所有处理结果都答 HTTP 200，错误放在信封的 {@code code} 里。对外移动端要的是明确的 4xx，
 * 故本过滤器读取即将发出的信封并改写状态。它只挂在移动端路径前缀上，控制台其它地方的惯例不变。
 * 5xx 信封保持原样：只有调用方能自行纠正的错误才升级为 4xx。
 */
public class MobileResponseStatusFilter implements Filter {

    private static final int MOBILE_CODE_MIN = 1_098_000_001;
    private static final int MOBILE_CODE_MAX = 1_098_000_013;
    private static final int MOBILE_TASK_NOT_FOUND = ErrorCodeConstants.APPROVAL_TASK_NOT_FOUND.getCode();
    private static final int MOBILE_IDEMPOTENCY_KEY_REUSED = ErrorCodeConstants.IDEMPOTENCY_KEY_REUSED.getCode();
    private static final int MOBILE_REQUEST_IN_PROGRESS = ErrorCodeConstants.IDEMPOTENCY_REQUEST_IN_PROGRESS.getCode();

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        if (!(request instanceof HttpServletRequest) || !(response instanceof HttpServletResponse httpResponse)) {
            chain.doFilter(request, response);
            return;
        }
        ContentCachingResponseWrapper wrapper = new ContentCachingResponseWrapper(httpResponse);
        chain.doFilter(request, wrapper);
        if (wrapper.getStatus() == HttpServletResponse.SC_OK) {
            Integer mapped = httpStatusFor(envelopeCode(wrapper.getContentAsByteArray()));
            if (mapped != null) {
                wrapper.setStatus(mapped);
            }
        }
        wrapper.copyBodyToResponse();
    }

    /**
     * The {@code code} of a JSON envelope, or {@code null} when the body is not one.
     * / JSON 信封的 {@code code}；正文不是信封时返回 {@code null}。
     */
    static Integer envelopeCode(byte[] body) {
        if (body == null || body.length == 0) {
            return null;
        }
        try {
            JsonNode node = JsonUtils.getObjectMapper().readTree(body);
            JsonNode code = node == null ? null : node.get("code");
            return code != null && code.isNumber() ? code.asInt() : null;
        } catch (RuntimeException notAnEnvelope) {
            // A non-JSON or malformed body is not this filter's to judge. / 非 JSON 或畸形正文不归本过滤器判。
            return null;
        }
    }

    /**
     * The wire status for an envelope code, or {@code null} to keep the response as it is.
     * The three client-error codes the rule names — 400, 403 and 404 — map to themselves; the mobile
     * BFF's own input-validation codes map to 400, except "task not found" (404) and the two
     * idempotency conflicts — a reused key or a request still in progress — which map to 409. Every
     * other code keeps the host's existing wire shape.
     *
     * 返回信封码对应的线缆状态；返回 {@code null} 表示保持原状。规则点名的三个客户端错误码
     * 400、403、404 映射为自身；移动 BFF 自己的入参校验码映射为 400，例外是「任务不存在」（404）
     * 与两个幂等冲突——键被复用、同键请求仍在处理中——映射为 409。
     * 其余码保持宿主原有的线缆形状。
     */
    static Integer httpStatusFor(Integer code) {
        if (code == null) {
            return null;
        }
        if (code == 400 || code == 403 || code == 404) {
            return code;
        }
        if (code >= MOBILE_CODE_MIN && code <= MOBILE_CODE_MAX) {
            if (code == MOBILE_TASK_NOT_FOUND) {
                return 404;
            }
            if (code == MOBILE_IDEMPOTENCY_KEY_REUSED || code == MOBILE_REQUEST_IN_PROGRESS) {
                return 409;
            }
            return 400;
        }
        return null;
    }

}
