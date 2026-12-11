// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants;
import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.web.core.util.WebFrameworkUtils;
import jakarta.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * <p>Where the ledger's "who" column gets its names: one read-only endpoint that **requires no extra
 * permission** — any signed-in caller may ask, and {@link YudaoCallerDirectory} decides how far the answer
 * goes (only people this caller could already meet in a ledger).
 *
 * <p>Why a new endpoint rather than another grant for the readers: on 2026-10-27 the user chose the
 * server-side join — the id → name step moves to the server and no reader's grant changes (finding F-14,
 * M7's third reader session). The console side is `callerNames.ts`.
 *
 * 台账「谁」那一列的名字来源：一条只读端点，**不要求任何额外权限**——已登录即可问，问得到的范围由
 * {@link YudaoCallerDirectory} 按「这个调用方本来就能在台账里遇到的人」裁剪。
 *
 * <p>它为什么是一条新端点而不是给读者补权限：用户 2026-10-27 裁定走「服务端联名」，即把 id → 姓名这次
 * **联结**交给服务端，读者的授予一条不动（M7 第三位读者场 F-14）。控制台见 `callerNames.ts`。
 *
 * <p>英文：
 */
@RestController
public class YudaoCallerNamesController {

    private final YudaoCallerDirectory directory;
    private final YudaoCallerId callers;

    public YudaoCallerNamesController(YudaoCallerDirectory directory, YudaoCallerId callers) {
        this.directory = directory;
        this.callers = callers;
    }

    /**
     * <p>`GET .../caller-names?ids=...` → `[{id, name}]` for those this caller may name. An id that does not
     * parse is refused with a real HTTP 400 carrying the host's 400 envelope: the parameter is the caller's
     * input, and silently dropping a piece would let a malformed request look like a successful, partial
     * answer.
     *
     * `GET /admin-api/keelbase/caller-names?ids=9001,9002` → `[{id, name}]`，只含这个调用方可以知道名字的那些。
     *
     * <p>解析不出来的 id 得到真 HTTP 400，正文是宿主的 400 信封：这个参数是调用方的输入，静默丢掉一段会让
     * 一次畸形请求看起来像一次成功但不完整的答复。
     */
    @GetMapping("/admin-api/keelbase/caller-names")
    public ResponseEntity<CommonResult<List<Map<String, Object>>>> names(
            HttpServletRequest request,
            @RequestParam(value = "ids", required = false) String ids) {
        List<Long> parsed;
        try {
            parsed = parse(ids);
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
        Map<String, String> names = directory.namesFor(callers.current(), parsed);
        List<Map<String, Object>> body = new ArrayList<>(names.size());
        for (Map.Entry<String, String> entry : names.entrySet()) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", entry.getKey());
            row.put("name", entry.getValue());
            body.add(row);
        }
        return ResponseEntity.ok(CommonResult.success(body));
    }

    /**
     * Decimal ids only, deduplicated and capped at {@link YudaoCallerDirectory#MAX_IDS}; every other piece
     * answers 400. / 只收十进制 id，去重，最多 {@link YudaoCallerDirectory#MAX_IDS} 个；其余各段答 400。
     */
    static List<Long> parse(String ids) {
        List<Long> parsed = new ArrayList<>();
        if (ids == null || ids.isBlank()) {
            return parsed;
        }
        for (String piece : ids.split(",", -1)) {
            String trimmed = piece.trim();
            if (trimmed.isEmpty() || trimmed.length() > 18 || !trimmed.chars().allMatch(Character::isDigit)) {
                throw badRequest();
            }
            long id = Long.parseLong(trimmed);
            if (id <= 0) {
                throw badRequest();
            }
            if (parsed.size() < YudaoCallerDirectory.MAX_IDS && !parsed.contains(id)) {
                parsed.add(id);
            }
        }
        return parsed;
    }

    private static ServiceException badRequest() {
        return new ServiceException(GlobalErrorCodeConstants.BAD_REQUEST.getCode(),
                "ids 含有不合法的编号：每个编号须为不超过 18 位的正十进制整数");
    }
}
