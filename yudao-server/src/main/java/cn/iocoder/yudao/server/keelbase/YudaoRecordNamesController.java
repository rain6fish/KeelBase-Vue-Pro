// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants;
import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.web.core.util.WebFrameworkUtils;
import jakarta.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * <p>Where the ledger's "which business object" cell gets its record names: one read-only endpoint that
 * **requires no extra permission** — any signed-in caller may ask, and {@link YudaoRecordNames} bounds the
 * answer to references that already appear in a ledger, with names masked server-side. A new endpoint
 * rather than another grant for the reader, for the same reason as F-14: the join moves to the server and
 * no reader's grant changes. The other road — granting `crm:customer:query` — would open
 * `/crm/customer/get` too, which applies **no data scope** and answers "any record in the table" instead of
 * "the record this operation touched". This face answers only the latter.
 *
 * 台账「哪个业务对象」那一格的名字来源：一条只读端点，**不要求任何额外权限**——已登录即可问，问得到的范围由
 * {@link YudaoRecordNames} 按「这个引用本来就在账本里出现过」裁剪，名字在服务端就掩码。
 *
 * <p>它为什么是一条新端点而不是给读者补权限：与 F-14（人名）同一个裁定——把引用 → 名字这次**联结**交给服务端，
 * 读者的授予一条不动。给 `audit_reader` 补 `crm:customer:query` 的另一条路，会连 `/crm/customer/get` 一起打开：
 * 那条端点**不做数据范围检查**，答的是「库里任何一条记录」，不是「这次操作涉及的那一条」。本条只答后者。
 *
 * <p><b>English</b>
 */
@RestController
public class YudaoRecordNamesController {

    /** 记录的引用：`类型:主键`，与运行时自己的形状一致（`crm_customer:9005`）。 / `type:key`, the runtime's own shape. */
    private static final Pattern TYPE = Pattern.compile("[a-z][a-z0-9_]{0,63}");

    private final YudaoRecordNames directory;
    private final YudaoCallerId callers;

    public YudaoRecordNamesController(YudaoRecordNames directory, YudaoCallerId callers) {
        this.directory = directory;
        this.callers = callers;
    }

    /**
     * <p>`GET .../record-names?refs=...` → `[{type, id, name}]` for those this caller may name, names
     * masked. A piece that does not parse is refused with a real HTTP 400 carrying the host's 400 envelope:
     * the parameter is the caller's input, and silently dropping a piece would let a malformed request look
     * like a successful, partial answer.
     *
     * `GET /admin-api/keelbase/record-names?refs=crm_customer:9005` → `[{type, id, name}]`，只含这个调用方
     * 可以知道名字的那些，名字已掩码。
     *
     * <p>解析不出来的那几段得到真 HTTP 400，正文是宿主的 400 信封：这个参数是调用方的输入，静默丢掉一段会
     * 让一次畸形请求看起来像一次成功但不完整的答复。
     */
    @GetMapping("/admin-api/keelbase/record-names")
    public ResponseEntity<CommonResult<List<Map<String, Object>>>> names(
            HttpServletRequest request,
            @RequestParam(value = "refs", required = false) String refs) {
        List<YudaoRecordNames.Ref> parsed;
        try {
            parsed = parse(refs);
        } catch (ServiceException malformed) {
            CommonResult<List<Map<String, Object>>> refusal =
                    CommonResult.error(malformed.getCode(), malformed.getMessage());
            // GlobalResponseBodyHandler only records a result when the method returns CommonResult itself, so a
            // ResponseEntity would leave the access log reporting success for this 400; record the refusal here.
            // GlobalResponseBodyHandler 只在返回类型恰为 CommonResult 时记录结果，返回 ResponseEntity 时访问日志
            // 会把这次 400 记成成功；故在这里显式写入拒绝结果。
            WebFrameworkUtils.setCommonResult(request, refusal);
            return ResponseEntity.badRequest().body(refusal);
        }
        List<YudaoRecordNames.Named> named = directory.namesFor(callers.current(), parsed);
        List<Map<String, Object>> body = new ArrayList<>(named.size());
        for (YudaoRecordNames.Named row : named) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("type", row.type());
            item.put("id", row.id());
            item.put("name", row.name());
            body.add(item);
        }
        return ResponseEntity.ok(CommonResult.success(body));
    }

    /**
     * <p>`type:decimal-key` only, deduplicated and capped at {@link YudaoRecordNames#MAX_REFS}; a piece of
     * any other shape answers 400.
     *
     * 只收 `类型:十进制主键`，去重，最多 {@link YudaoRecordNames#MAX_REFS} 个；形状不对的那段答 400。
     */
    static List<YudaoRecordNames.Ref> parse(String refs) {
        List<YudaoRecordNames.Ref> parsed = new ArrayList<>();
        if (refs == null || refs.isBlank()) {
            return parsed;
        }
        Set<String> seen = new LinkedHashSet<>();
        for (String piece : refs.split(",", -1)) {
            String trimmed = piece.trim();
            int colon = trimmed.indexOf(':');
            if (colon <= 0 || colon == trimmed.length() - 1) {
                throw badRequest();
            }
            String type = trimmed.substring(0, colon).trim();
            String key = trimmed.substring(colon + 1).trim();
            if (!TYPE.matcher(type).matches()
                    || key.length() > 18
                    || !key.chars().allMatch(Character::isDigit)) {
                throw badRequest();
            }
            long id = Long.parseLong(key);
            if (id <= 0) {
                throw badRequest();
            }
            if (parsed.size() >= YudaoRecordNames.MAX_REFS) {
                continue;
            }
            if (seen.add(type + "#" + id)) {
                parsed.add(new YudaoRecordNames.Ref(type, id));
            }
        }
        return parsed;
    }

    private static ServiceException badRequest() {
        return new ServiceException(GlobalErrorCodeConstants.BAD_REQUEST.getCode(),
                "refs 含有不合法的引用：每条须为 类型:不超过 18 位的正十进制主键");
    }
}
