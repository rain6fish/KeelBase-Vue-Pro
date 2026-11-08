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
import cn.iocoder.yudao.module.pms.dal.dataobject.pm.project.PmsProjectAnnouncementDO;
import cn.iocoder.yudao.module.pms.service.pm.project.PmsProjectAnnouncementService;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import static cn.iocoder.yudao.module.pms.enums.ErrorCodeConstants.PROJECT_ACCESS_DENIED;
import static cn.iocoder.yudao.module.pms.enums.ErrorCodeConstants.PROJECT_NOT_EXISTS;

/**
 * pms 工具面：**一个项目的公告**。
 *
 * <p><b>只答调用方读得到的项目。</b>本面只收项目编号，不收「替谁看」。能不能读由切面
 * （{@link PmsProjectAnnouncementGovernance}）在工具路径上把调用方钉进去、再由模块按项目成员判：不属于调用方的项目与
 * 不存在的项目**同一个答案**——空表。故这条路不区分「读不到」与「没有」，也不给模型一个探测别的项目是否存在的地方。
 *
 * <p><b>投影去身份。</b>公告行只带编号、项目、内容、附件地址与创建时间；发布人姓名与头像来自 controller 的拼接
 * （`AdminUserApi`），不在 service 的返回里，本面也不去找它们。行上的 `creator` 同样不发出去：一条公告的内容是
 * 业务事实，**谁发的**是边缘要遮的身份字段。
 *
 * <p><b>不提供分页。</b>模块这个读口按项目取整列表，没有页码。本面用 `limit` 只做**返回条数上限**（默认 20、上限 50），
 * 并在截断时如实给出 `truncated=true`——它不是分页：没有下一页，也没有表级 `total`。
 *
 * <p><b>只吞两种错。</b>`PROJECT_ACCESS_DENIED` 与 `PROJECT_NOT_EXISTS` 都交回空表（同一个答案）；其余异常照旧抛出——
 * 一次数据库故障不该被读成「这个项目没有公告」。
 *
 * pms's tool face: **one project's announcements**.
 *
 * <p><b>Only projects the caller may read are answered.</b> The face takes a project id and no "for whom". Whether it
 * may be read is decided by the aspect ({@link PmsProjectAnnouncementGovernance}) pinning the caller on the tool path,
 * and then by the module's project-membership check: a project outside the caller's reach and a missing one answer
 * alike — an empty list. So this path neither separates "not readable" from "nothing there", nor gives a model a place
 * to probe whether another project exists.
 *
 * <p><b>The projection drops identity.</b> A row carries its id, project, content, attachment URLs and creation time;
 * the publisher's name and avatar are joined by the controller (`AdminUserApi`), are not part of the service's return,
 * and are not fetched here. The row's `creator` is not sent either: an announcement's content is a business fact,
 * **who published it** is an identity field the edge masks.
 *
 * <p><b>No page.</b> The module's read returns a whole project's announcements with no page number. The `limit` here is
 * a **row cap** (default 20, at most 50) and says so with `truncated=true` when it bites — it is not a page: there is
 * no next page and no table-wide `total`.
 *
 * <p><b>Only two failures are swallowed.</b> `PROJECT_ACCESS_DENIED` and `PROJECT_NOT_EXISTS` both come back as an
 * empty list (the same answer); anything else is rethrown — a database failure must not read as "this project has no
 * announcements".
 */
@Configuration
public class PmsProjectAnnouncementTools {

    static final int DEFAULT_LIMIT = 20;
    static final int MAX_LIMIT = 50;

    @Bean
    AiTool listProjectAnnouncements(PmsProjectAnnouncementService service) {
        return new ProjectAnnouncementsTool(service);
    }

    @Bean
    ModuleRoute projectAnnouncementsRoute() {
        return new ProjectAnnouncementsRoute();
    }

    private static Map<String, Object> announcement(PmsProjectAnnouncementDO row) {
        Map<String, Object> safe = new LinkedHashMap<>();
        safe.put("id", row.getId());
        safe.put("projectId", row.getProjectId());
        safe.put("content", row.getContent());
        safe.put("fileUrls", row.getFileUrls());
        safe.put("createTime", String.valueOf(row.getCreateTime()));
        return safe;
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

    /** R1 — 调用方读得到的那个项目的公告。 / R1 — the announcements of a project the caller may read. */
    static final class ProjectAnnouncementsTool implements AiTool {

        private final PmsProjectAnnouncementService service;

        ProjectAnnouncementsTool(PmsProjectAnnouncementService service) {
            this.service = service;
        }

        @Override
        public String name() {
            return "list_project_announcements";
        }

        @Override
        public String description() {
            return "List the announcements of one project (read-only), newest first. Returns at most "
                    + MAX_LIMIT + " rows with id, project id, content, attachment URLs and creation time. The"
                    + " project id is required. A project the caller cannot read answers with an empty list, the"
                    + " same as one that does not exist.";
        }

        @Override
        public String riskLevel() {
            return "R1";
        }

        @Override
        public List<ToolParameter> parameters() {
            return List.of(
                    ToolParameter.required("projectId", ToolParameter.NUMBER, "项目编号"),
                    ToolParameter.optional("limit", ToolParameter.NUMBER, "最多返回多少行，默认 20，上限 50"));
        }

        @Override
        public ToolResult execute(Map<String, Object> args, Principal principal) {
            Long projectId = asLong(args.get("projectId"));
            if (projectId == null) {
                return ToolResult.fail("projectId must be a number");
            }
            Long caller = asLong(principal.userId());
            List<PmsProjectAnnouncementDO> rows = ActingCaller.as(principal.userId(),
                    () -> TenantUtils.execute(YudaoCallerTenant.current(),
                            () -> readableAnnouncements(service, projectId, caller)));
            int limit = limitOf(args);
            List<Map<String, Object>> safe = rows.stream()
                    .limit(limit)
                    .map(PmsProjectAnnouncementTools::announcement)
                    .toList();
            Map<String, Object> answer = new LinkedHashMap<>();
            answer.put("count", safe.size());
            answer.put("truncated", rows.size() > safe.size());
            answer.put("announcements", safe);
            return ToolResult.ok(answer);
        }

        private static boolean isCannotRead(ServiceException failure) {
            return failure.getCode() != null
                    && (failure.getCode().equals(PROJECT_ACCESS_DENIED.getCode())
                            || failure.getCode().equals(PROJECT_NOT_EXISTS.getCode()));
        }
    }

    /**
     * 读一个项目的公告；「不是你的」与「不存在」交回空表，其余失败照旧抛出。
     *
     * <p>这段要在 {@code TenantUtils.execute} 的 lambda **里面**：那个壳会把受检与非受检异常一并包成
     * {@code RuntimeException}，在外面接 {@link ServiceException} 永远接不到。
     *
     * Reads one project's announcements; "not yours" and "not there" come back as an empty list, anything else is
     * rethrown. This must sit **inside** the {@code TenantUtils.execute} lambda: that wrapper turns every exception
     * into a {@code RuntimeException}, so a {@link ServiceException} catch placed outside never fires.
     */
    static List<PmsProjectAnnouncementDO> readableAnnouncements(PmsProjectAnnouncementService service,
                                                                Long projectId, Long caller) {
        try {
            return service.getProjectAnnouncementList(projectId, caller);
        } catch (ServiceException refused) {
            if (!ProjectAnnouncementsTool.isCannotRead(refused)) {
                throw refused;
            }
            // 不是你的、不存在：同一个答案。 / Not yours, not there: the same answer.
            return List.of();
        }
    }

    /** 本读所回答的短语。 / The phrases this read answers to. */
    static final class ProjectAnnouncementsRoute implements ModuleRoute {

        /** 「项目编号 / 项目号 / 项目」后面那个数字。 */
        private static final Pattern ID =
                Pattern.compile("项目(?:编号|号)?\\s*[=:：]?\\s*(\\d+)");

        @Override
        public String toolName() {
            return "list_project_announcements";
        }

        @Override
        public List<String> triggers() {
            return List.of("项目公告", "项目通知");
        }

        @Override
        public Map<String, Object> args(Map<String, Object> context) {
            Map<String, Object> args = new LinkedHashMap<>();
            if (context.get("targetId") != null) {
                args.put("projectId", context.get("targetId"));
            }
            if (context.get("message") instanceof String typed && !typed.isBlank()) {
                Matcher matcher = ID.matcher(typed);
                if (matcher.find()) {
                    args.put("projectId", matcher.group(1));
                }
            }
            return args;
        }
    }
}
