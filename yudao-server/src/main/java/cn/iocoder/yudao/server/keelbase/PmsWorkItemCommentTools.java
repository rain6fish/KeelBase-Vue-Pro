// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import cn.com.keelbase.runtime.identity.ActingCaller;
import cn.com.keelbase.runtime.identity.Principal;
import cn.com.keelbase.runtime.pipeline.ModuleRoute;
import cn.com.keelbase.runtime.tool.AiTool;
import cn.com.keelbase.runtime.tool.ToolParameter;
import cn.com.keelbase.runtime.tool.ToolResult;
import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.tenant.core.util.TenantUtils;
import cn.iocoder.yudao.module.pms.dal.dataobject.pm.workitem.PmsWorkItemCommentDO;
import cn.iocoder.yudao.module.pms.service.pm.workitem.PmsWorkItemCommentService;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import static cn.iocoder.yudao.module.pms.enums.ErrorCodeConstants.PROJECT_ACCESS_DENIED;
import static cn.iocoder.yudao.module.pms.enums.ErrorCodeConstants.PROJECT_NOT_EXISTS;
import static cn.iocoder.yudao.module.pms.enums.ErrorCodeConstants.WORK_ITEM_NOT_EXISTS;

/**
 * pms 工作项评论的工具面：**只有一读**（一个工作项的评论与回复，按工作项编号点名），没有写。
 *
 * <p><b>为什么参数是工作项编号，而不是「谁的评论」。</b>评论行不带可见性——它由 {@code work_item_id} 指向的
 * 工作项所在的**项目成员表**回答。让模型报一个人的编号去问评论，就是把「这个工作项你看不看得到」换成「这是编号 42 的」；
 * 调用方报出它本来就知道的东西（工作项编号），工具拿它去换一页评论。可见性由 {@link PmsProjectGovernance} 把 userId
 * 实参钉成行动调用方、再由模块自己的 {@code getWorkItem(workItemId, userId)} 判定：读不到的工作项与不存在的那个
 * **交回同一个答案**。
 *
 * <p><b>为什么读得到一页、却列不出一页。</b>评论没有分页口：模块给的是「一个工作项的全部评论与回复」，过滤位是
 * 工作项本身，不是属主位。本面因此只开这一个读；明细行只作上限截断，截断不改变总数（`commentCount` 是全部行数，
 * 不是被截断那段的行数）。
 *
 * <p><b>投影。</b>出去的是这次讨论说了什么：评论编号、主评论编号（用于看串接关系）、内容与发表时间。
 * 身份（{@code userId} / {@code replyUserId}，控制台的 {@code userName} / {@code replyUserName}）不出去——
 * 身份是问题的主语，不是答案的字段。
 *
 * <p>pms's tool face over work-item comments: **one read only** (one work item's comments and replies, named by
 * the work item id), no write.
 *
 * <p><b>Why the parameter is a work item id, not "whose comments".</b> A comment row does not carry its audience;
 * the work item its {@code work_item_id} names decides, through the **project membership** table. Letting the
 * model name a user id would turn "may you see this work item" into "this is number 42's". The caller names
 * something it already knows, and the tool turns it into one page of comments. Visibility is decided by
 * {@link PmsProjectGovernance}, which pins the user-id argument to the acting caller, and then by the module's own
 * {@code getWorkItem(workItemId, userId)}: a work item the caller cannot read and one that does not exist get the
 * **same answer**.
 *
 * <p><b>Why it can read a page but not list one.</b> Comments have no page: the module offers "one work item's
 * comments and replies", and the filter is the work item itself, not an owner slot. The rows are capped here, and
 * the cap does not distort the total (`commentCount` is every row, not the kept ones).
 *
 * <p><b>Projection.</b> What leaves is what the discussion says: comment id, main-comment id (so threading stays
 * legible), content and posted time. Identity ({@code userId} / {@code replyUserId}, and the console's
 * {@code userName} / {@code replyUserName}) stays in — identity is the question's subject, not the answer's field.
 */
@Configuration
public class PmsWorkItemCommentTools {

    static final int DEFAULT_LIMIT = 50;
    static final int MAX_LIMIT = 100;

    /**
     * 读不到的理由与读不到的行**同一个答案**：这几条错误码都只说「没一个你能看的工作项」，不区分「不存在」与「不该你看」。
     *
     * The reasons a read comes back empty share **one answer** with a missing row: these codes all say "no work
     * item you may read", never distinguishing "absent" from "not yours".
     */
    private static final List<Integer> NOT_YOURS_OR_MISSING = List.of(
            WORK_ITEM_NOT_EXISTS.getCode(), PROJECT_ACCESS_DENIED.getCode(), PROJECT_NOT_EXISTS.getCode());

    @Bean
    AiTool listWorkItemComments(PmsWorkItemCommentService service) {
        return new WorkItemCommentsTool(service);
    }

    @Bean
    ModuleRoute listWorkItemCommentsRoute() {
        return new WorkItemCommentsRoute();
    }

    private static Long asLong(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        if (value == null) {
            return null;
        }
        try {
            return Long.valueOf(String.valueOf(value).trim());
        } catch (NumberFormatException notAnId) {
            return null;
        }
    }

    private static int limitOf(Map<String, Object> args) {
        Long asked = asLong(args.get("limit"));
        return asked == null ? DEFAULT_LIMIT : (int) Math.max(1, Math.min(MAX_LIMIT, asked));
    }

    private static String time(LocalDateTime moment) {
        return moment == null ? null : moment.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
    }

    /** R1——读：无需确认、无可撤销。 / R1 — a read: no confirmation, nothing to revoke. */
    static final class WorkItemCommentsTool implements AiTool {

        private final PmsWorkItemCommentService service;

        WorkItemCommentsTool(PmsWorkItemCommentService service) {
            this.service = service;
        }

        @Override
        public String name() {
            return "list_work_item_comments";
        }

        @Override
        public String description() {
            return "Read one work item's comments and replies (read-only): at most " + MAX_LIMIT
                    + " entries (id, main comment id, content, posted time) plus the total count. The work item id"
                    + " is required; a work item the caller may not read answers exactly like one that does not"
                    + " exist.";
        }

        @Override
        public String riskLevel() {
            return "R1";
        }

        @Override
        public List<ToolParameter> parameters() {
            return List.of(
                    ToolParameter.required("workItemId", ToolParameter.NUMBER, "工作项编号"),
                    ToolParameter.optional("limit", ToolParameter.NUMBER, "最多返回多少条评论，默认 50，上限 100"));
        }

        @Override
        public ToolResult execute(Map<String, Object> args, Principal principal) {
            Long caller = asLong(principal.userId());
            if (caller == null) {
                return ToolResult.fail("there is no local caller to ask about");
            }
            Long workItemId = asLong(args.get("workItemId"));
            if (workItemId == null) {
                return ToolResult.fail("give a work item id (workItemId)");
            }
            int limit = limitOf(args);
            return ActingCaller.as(principal.userId(),
                    () -> TenantUtils.execute(YudaoCallerTenant.current(),
                            () -> run(workItemId, caller, limit)));
        }

        private ToolResult run(Long workItemId, Long caller, int limit) {
            List<PmsWorkItemCommentDO> all;
            try {
                all = service.getWorkItemCommentList(workItemId, caller);
            } catch (ServiceException refused) {
                if (NOT_YOURS_OR_MISSING.contains(refused.getCode())) {
                    // 别人的工作项与不存在的工作项在这里同一个答案——这正是本接缝的可证伪面。
                    // Another's work item and a missing one give the same answer here — the seam's falsifiable face.
                    return ToolResult.ok(Map.of("hasWorkItem", false));
                }
                throw refused;
            }
            return ToolResult.ok(project(all, workItemId, limit));
        }

        /** 出去的那些字段——投影就是这个决定可读的地方。 Fields that leave this face — the projection is where the decision is legible. */
        private static Map<String, Object> project(List<PmsWorkItemCommentDO> all, Long workItemId, int limit) {
            List<PmsWorkItemCommentDO> rows = all == null ? List.of() : all;
            List<Map<String, Object>> comments = rows.stream().limit(limit).map(comment -> {
                Map<String, Object> safe = new LinkedHashMap<>();
                safe.put("id", comment.getId());
                safe.put("mainId", comment.getMainId());
                safe.put("content", comment.getContent());
                safe.put("createTime", time(comment.getCreateTime()));
                return safe;
            }).toList();
            Map<String, Object> answer = new LinkedHashMap<>();
            answer.put("hasWorkItem", true);
            answer.put("workItemId", workItemId);
            answer.put("commentCount", rows.size());
            answer.put("truncated", rows.size() > limit);
            answer.put("comments", comments);
            return answer;
        }
    }

    /**
     * 本读所回答的短语。刻意**避开**既有的「工作项动态」「工作项活动」「工作项历史」「我的任务」「我的工作项」
     * 与「工时」那几条：路由按声明顺序取第一个「消息包含其触发词」的路由，`contains` 会让一个短词吃掉包含它的长词。
     *
     * The phrases this read answers to. They deliberately steer clear of the existing 「工作项动态」/「工作项活动」/
     * 「工作项历史」/「我的任务」/「我的工作项」 and the work-log phrases: routes are taken in declaration order with
     * {@code contains}, so a short trigger swallows any longer one that includes it.
     */
    static final class WorkItemCommentsRoute implements ModuleRoute {

        /** 「工作项 / 任务」后面那个整数——本宿主的路由只做确定性抽取，不是语义解析。 */
        private static final Pattern IDENTIFIER =
                Pattern.compile("(?:工作项|任务)(?:编号|号)?\\s*[=:：]?\\s*(\\d{1,19})");

        @Override
        public String toolName() {
            return "list_work_item_comments";
        }

        @Override
        public List<String> triggers() {
            return List.of("工作项评论", "工作项留言", "评论列表", "讨论内容");
        }

        @Override
        public Map<String, Object> args(Map<String, Object> context) {
            Map<String, Object> args = new LinkedHashMap<>();
            // 运行时若已把这一轮点到的行解析出来，它走唯一的通用结构化槽位。
            // If the runtime already resolved the row this turn named, it arrives on the one generic structured slot.
            if (context.get("targetId") != null) {
                args.put("workItemId", context.get("targetId"));
            }
            if (context.get("message") instanceof String typed && !typed.isBlank()) {
                Matcher matcher = IDENTIFIER.matcher(typed);
                if (matcher.find()) {
                    args.put("workItemId", matcher.group(1));
                }
            }
            return args;
        }
    }
}
