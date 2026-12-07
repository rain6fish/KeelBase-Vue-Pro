package cn.iocoder.yudao.module.mobile.service.approval;

import cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo.MobileTodoPageRespVO;

/**
 * Approval reads for the current user, trimmed to the mobile field set.
 * 面向当前登录人的审批读取，按手机字段集裁剪。
 */
public interface MobileApprovalService {

    MobileTodoPageRespVO getTodoPage(Long userId, Integer pageNo, Integer pageSize);

}
