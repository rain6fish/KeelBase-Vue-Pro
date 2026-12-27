// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import cn.com.keelbase.runtime.audit.AuditLog;
import cn.com.keelbase.runtime.audit.AuditLogRepository;
import cn.com.keelbase.runtime.tool.AiTool;
import cn.com.keelbase.runtime.tool.ToolRegistry;
import cn.iocoder.yudao.module.ai1.service.session.Ai1SessionService;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

/**
 * The read-only tool calls of one assistant session, for the panel's tool card.
 *
 * <p><b>Where the rows come from.</b> The runtime's effect ledger records writes only — a read names
 * no `resultType`, so the engine never writes a `side_effects` row for it. The audit chain is the
 * complete record: every governed call leaves a `tool_call` row with its tool, outcome, conversation
 * and execution id, and a read leaves exactly two (attempted + executed). This service projects the
 * terminal rows of one session, narrowed to the caller, and keeps the ones whose tool is a read.
 *
 * <p><b>Why the kind is read off the risk level.</b> A deployment tool declares `resultType == null`
 * when it reads; but an external MCP/SKILL write also has no `resultType` (it has no business result id
 * to name), so `resultType` alone would dress an external write as a read. The protocol's risk level
 * is the classification that holds for both sides: **R1 is read**, and the host registers an external
 * read at R1 and an external write at R2 (see {@link Ai1ExternalToolAdapter}); deployment reads declare
 * R1 themselves. So a row counts as a read when its registered tool is R1 **and** names no result type
 * — the second half keeps a malformed R1 write out. A tool the registry does not know is not shown: an
 * unknown name is never guessed into "read".
 *
 * <p><b>Nothing here widens the audit read gate.</b> The rows are narrowed twice — by the AI1
 * session's owner ({@link Ai1SessionService#validateSessionMy}) and by the audit row's own caller —
 * and only the five fields a card draws are returned; the row's `detail` and its chain neighbours
 * stay out.
 *
 * 一条助手会话的**只读**工具调用，供面板的工具卡使用。
 *
 * <p><b>行从哪来。</b>运行时的效果台账只记写 —— 读不点 `resultType`，故引擎不会为它写 `side_effects` 行。
 * 审计链才是完整记录：每次受治理调用留一行 `tool_call`（工具、结局、会话、执行号），一次读恰留两行
 * （attempted + executed）。本服务把一条会话的**终态**行按调用方收窄后，只留下工具是读的那些。
 *
 * <p><b>为什么读/写从风险级读。</b>部署自己的工具读时声明 `resultType == null`；但外部 MCP/SKILL **写**
 * 同样没有 `resultType`（它没有可点名的业务结果 id），只看 `resultType` 会把外部写装扮成读。协议的风险级
 * 是对两边都成立的判据：**R1 就是读**，宿主把外部读注册成 R1、外部写注册成 R2（见
 * {@link Ai1ExternalToolAdapter}）；部署自己的读也声明 R1。故一行算读，要它注册的工具是 R1 **且**不点
 * 结果类型 —— 后一半把畸形的 R1 写挡在外面。注册表不认识的名字**不显示**：不认识绝不猜成「读」。
 *
 * <p><b>这里不扩大审计读闸。</b>行被收窄两次 —— 按 AI1 会话属主（
 * {@link Ai1SessionService#validateSessionMy}）与按审计行自己的调用方 —— 且只返回卡片要画的那五个字段；
 * 行里的 `detail` 与它在链上的邻居都不出去。
 */
@Service
public class AssistantToolCallService {

    /** How many rows the card reads when the caller names no limit. / 调用方没给上限时卡片读多少行。 */
    public static final int DEFAULT_LIMIT = 10;

    /** The largest page this face will serve; a larger ask is served at this cap. / 本条面最多答多少行；更大的要法按此上限作答。 */
    public static final int MAX_LIMIT = 50;

    private final Ai1SessionService sessions;
    private final AuditLogRepository audit;
    private final ToolRegistry tools;

    public AssistantToolCallService(Ai1SessionService sessions, AuditLogRepository audit,
                                    ToolRegistry tools) {
        this.sessions = sessions;
        this.audit = audit;
        this.tools = tools;
    }

    /**
     * The caller's own read tool calls in one of their own sessions, newest first.
     *
     * <p>The session is checked through the module's own rule first, so naming somebody else's session
     * answers the same "does not exist" it answers everywhere else. The query then narrows by the
     * session id as the engine writes it (`String.valueOf(sessionId)`), by the caller as the audit row
     * records it, and to terminal tool-call rows. Writes, blocked attempts and pending decisions are
     * not in the answer: a block is not a call that ran, and a write is the other card's subject.
     *
     * 调用方**在自己的会话里**的只读工具调用，最新的在前。
     *
     * <p>先过模块自己的会话规则，故点名别人的会话得到与别处一致的「不存在」。查询再按引擎写下的会话号
     * （`String.valueOf(sessionId)`）、按审计行记下的调用方收窄，并只取**终态**的工具调用行。写、被拦下的
     * 尝试与待决都不在答案里：拦截不是跑过的调用，而写是另一张卡的主题。
     */
    public List<ReadCall> listReadCalls(Long caller, Long sessionId, Integer limit) {
        sessions.validateSessionMy(caller, sessionId);
        int size = limit == null ? DEFAULT_LIMIT : Math.min(Math.max(limit, 1), MAX_LIMIT);
        Specification<AuditLog> mine = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("conversationId"), String.valueOf(sessionId)));
            predicates.add(cb.equal(root.get("userId"), String.valueOf(caller)));
            predicates.add(cb.equal(root.get("action"), "tool_call"));
            predicates.add(root.get("outcome").in("executed", "failed"));
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        Pageable page = PageRequest.of(0, size, Sort.by(Sort.Direction.DESC, "id"));
        return audit.findAll(mine, page).stream()
                .filter(row -> "executed".equals(row.getOutcome()) || "failed".equals(row.getOutcome()))
                .filter(row -> isRead(row.getTool()))
                .map(row -> new ReadCall(row.getId(), row.getTool(), row.getOutcome(), !row.isError(),
                        row.getCreatedAt().toString()))
                .toList();
    }

    private boolean isRead(String tool) {
        if (tool == null || !tools.contains(tool)) {
            return false;
        }
        AiTool registered = tools.require(tool);
        return "R1".equals(registered.riskLevel()) && registered.resultType() == null;
    }

    /**
     * One read call, as the card draws it. No `detail`: that is the auditor's sentence, not the
     * caller's line. `createdAt` is the row's own instant, serialized as ISO-8601 so the page never
     * depends on the host's date format for a value it only draws as a time.
     *
     * 一次读调用，按卡片画的形状。不带 `detail`：那是审计员的句子，不是调用方的一行。`createdAt` 是这一行
     * 自己的时刻，按 ISO-8601 序列化，页面便不必为一个只画成时间的值依赖宿主的日期格式。
     */
    public record ReadCall(Long id, String toolName, String outcome, boolean success, String createdAt) {
    }
}
