// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import cn.com.keelbase.runtime.authz.RuleDeniedException;
import cn.com.keelbase.runtime.identity.ActingCaller;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

/**
 * pms 在**项目公告**上的接缝——本线的**第三种形态**：沿外键（公告 → 项目）判属主，可见性由模块自己回答。
 *
 * <p><b>为什么这一处要接。</b>公告行上没有收件人列，也没有属主列：谁能读到一条公告，由它所属**项目**的可见性回答
 * （`PmsProjectMemberServiceImpl.validateProjectReadable`：公开项目人人可读，私有项目要成员或超级管理员）。两个读口
 * ——`getProjectAnnouncement(id, userId)` 与 `getProjectAnnouncementList(projectId, userId)`——都已经把调用方当实参收进来、
 * 再交给成员表判权。控制台安全，是因为 controller 点名了 `getLoginUserId()`；**工具路径没有 controller**，那个实参
 * 由模型填得出，于是模型可以拿别人的编号去问。本切面只做一件事：把它换成**正在行动的人**。
 *
 * <p><b>四问的答案，逐条读自模块自己的代码。</b>
 *
 * <ol>
 *   <li><b>属主是谁。</b>不是某一列。`PmsProjectAnnouncementDO` 只有 `projectId`、`content` 与 `fileUrls`，
 *       行上的 `creator`（BaseDO）记的是谁发的，**不是**谁能看。故 {@link #ownerField()} 报的不是某一列。</li>
 *   <li><b>分页怎么收。</b>没有分页。列表口按项目取整列表（`selectListByProjectId`），没有页码、没有 `total`。</li>
 *   <li><b>按 id 读是否收窄。</b>收窄——`getProjectAnnouncement(id, userId)` 先读行、再把它的 `projectId` 交给
 *       `validateProjectReadable(projectId, userId)`。收窄的口径是**项目成员**，不是公告行本身。</li>
 *   <li><b>写查什么权限。</b>`pms:pm:project:update`，且服务内再 `validateProjectWritable`。本面是**只读**的：
 *       写口不给工具面，也不在此点切——写一个公告是管理动作，不是一次查询。</li>
 * </ol>
 *
 * <p><b>别人的公告与不存在的公告由工具面归一，而不是这里。</b>模块自己会分别抛 `PROJECT_ACCESS_DENIED` 与
 * `PROJECT_ANNOUNCEMENT_NOT_EXISTS`；REST 路径照旧把它们报出来（那是控制台该知道的区别）。工具面把两者都交回
 * **空表**，不给模型一个探测「另一条公告存不存在」的地方。切面只管「它问的是谁」。
 *
 * <p><b>请求路径原样放行。</b>`ActingCaller` 为空时直接 `proceed()`：controller 已经判过，本切面一字不加。有行动调用方
 * 却指不出本地用户编号时**拒绝**——读不出来的判据不会变成许可。
 *
 * <p><b>为什么不点切批量删除。</b>`deleteProjectAnnouncementListByProjectId(projectId)` 不收调用方，只在项目被删除的
 * 内部调用链里跑；它没有「谁在删」可判，本面也不给它工具。将来若加一条工具用它，点切与清单必须一起长。
 *
 * pms's seam over **project announcements** — this line's **third form**: ownership decided along the foreign key
 * (announcement → project), visibility answered by the module itself.
 *
 * <p><b>Why this has to be connected.</b> An announcement row has no recipient column and no owner column: who may
 * read one is answered by the visibility of its **project** (`PmsProjectMemberServiceImpl.validateProjectReadable`:
 * an open project is readable by anyone, a private one needs membership or the super administrator). Both reads —
 * `getProjectAnnouncement(id, userId)` and `getProjectAnnouncementList(projectId, userId)` — already take the caller
 * as an argument and hand it to the membership table. The console is safe because the controller names
 * `getLoginUserId()`; a tool path has no controller, that argument can be filled by a model, and so a model can ask
 * with someone else's id. This aspect does one thing: it becomes **the person acting**.
 *
 * <p><b>The four answers, read out of the module's own code.</b> (1) Not a column: the DO carries only `projectId`,
 * `content` and `fileUrls`; the row's `creator` records who published it, not who may see it. (2) There is no page —
 * the list read returns a whole project's announcements, with no page number and no `total`. (3) The read by id does
 * narrow: it loads the row and hands its `projectId` to `validateProjectReadable(projectId, userId)`; the criterion is
 * **project membership**, not the row. (4) Writes sit behind `pms:pm:project:update` plus the service's own
 * `validateProjectWritable`; this face is **read-only** and does not point at them.
 *
 * <p><b>Another's announcement and a missing one are made alike by the tool face, not here.</b> The module throws
 * `PROJECT_ACCESS_DENIED` and `PROJECT_ANNOUNCEMENT_NOT_EXISTS` separately, and the REST path keeps telling them apart
 * — that is what a console should know. The tool face turns both into an **empty list**, so a model has no place to
 * probe whether another announcement exists. The aspect only settles *who is asked*.
 *
 * <p><b>The request path passes through.</b> With no acting caller it calls `proceed()` untouched; the controller
 * already checked. A caller that cannot be read as a local user id is refused — a check that cannot be read is not
 * permission. The batch delete takes no caller and runs only inside the project-deletion chain; it is neither pointed
 * at nor given a tool face.
 */
@Aspect
@Component
public class PmsProjectAnnouncementGovernance implements GovernedModule {

    /**
     * 本类治理的模块，按构建的叫法。 / The module this class governs, as the build names it.
     */
    @Override
    public String module() {
        return "pms";
    }

    /**
     * 公告没有属主列：一行归谁看，由它所属**项目**的成员关系回答。 / No owner column: a row's audience is answered
     * by the membership of the **project** it belongs to.
     */
    @Override
    public String ownerField() {
        return "none (an announcement's audience is its project's membership, not a column)";
    }

    /**
     * 把最后一个实参钉成行动调用方——两个读口都以 userId 收尾。请求路径原样放行。
     *
     * Pins the last argument to the acting caller — both reads end with the user id. The request path passes through.
     */
    @Around("execution(* cn.iocoder.yudao.module.pms.service.pm.project.PmsProjectAnnouncementService.getProjectAnnouncement(..))"
            + " || execution(* cn.iocoder.yudao.module.pms.service.pm.project.PmsProjectAnnouncementService.getProjectAnnouncementList(..))")
    public Object pinTheUserIdArgument(ProceedingJoinPoint call) throws Throwable {
        String caller = ActingCaller.current();
        if (caller == null) {
            // 宿主自己的请求路径：controller 已经点名了登录用户。
            // The host's own request path: the controller has already named the login user.
            return call.proceed();
        }
        Long acting = asId(caller);
        if (acting == null) {
            // 有行动调用方却指不出本地编号 ⇒ 拒绝。读不出来的判据不会变成许可。
            // An acting caller whose id is not a local user is refused: a check that cannot be read is not permission.
            throw new RuleDeniedException(null,
                    "not permitted: the acting caller is not a local user id",
                    "PmsProjectAnnouncement", call.getSignature().getName(),
                    "该读要求一个本宿主的用户编号；请让持有该身份的调用方重试");
        }
        Object[] args = call.getArgs();
        if (args.length == 0 || !(args[args.length - 1] instanceof Long)) {
            // 形状变了就放行而不是猜：猜一个实参的位置，比不做更坏。
            // A changed shape passes through rather than being guessed: guessing an argument's position is worse.
            return call.proceed();
        }
        Object[] pinned = args.clone();
        pinned[pinned.length - 1] = acting;
        return call.proceed(pinned);
    }

    private static Long asId(String value) {
        try {
            return Long.valueOf(value);
        } catch (NumberFormatException notAnId) {
            return null;
        }
    }
}
