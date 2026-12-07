package cn.iocoder.yudao.module.mobile.service.approval;

import cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo.MobileApprovalDetailRespVO;
import cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo.MobileTaskActionReqVO;
import cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo.MobileTaskActionRespVO;
import cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo.MobileTodoPageRespVO;

/**
 * Approval reads and actions for the current user. Reads and writes delegate to BPM's public task service, which
 * already validates that the task is the caller's; no business rule is copied here.
 * 面向当前登录人的审批读取与动作。读与写都委托 BPM 的公开任务服务，后者已校验任务是调用方的；
 * 本模块不复制任何业务规则。
 */
public interface MobileApprovalService {

    MobileTodoPageRespVO getTodoPage(Long userId, Integer pageNo, Integer pageSize);

    MobileApprovalDetailRespVO getDetail(Long userId, String taskId);

    MobileTaskActionRespVO executeAction(Long userId, String taskId, MobileTaskActionReqVO reqVO,
                                         String idempotencyKey);

}
