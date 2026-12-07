package cn.iocoder.yudao.module.mobile.service.home;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.module.bpm.controller.admin.task.vo.task.BpmTaskPageReqVO;
import cn.iocoder.yudao.module.bpm.service.task.BpmTaskService;
import cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo.MobileHomeRespVO;
import cn.iocoder.yudao.module.mobile.util.MobileTimeUtils;
import cn.iocoder.yudao.module.system.service.notify.NotifyMessageService;
import cn.iocoder.yudao.module.system.service.permission.PermissionService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
public class MobileHomeServiceImpl implements MobileHomeService {

    private static final String PERMISSION_BPM_TASK_QUERY = "bpm:task:query";

    @Resource
    private BpmTaskService bpmTaskService;
    @Resource
    private NotifyMessageService notifyMessageService;
    @Resource
    private PermissionService permissionService;

    @Override
    public MobileHomeRespVO getHome(Long userId) {
        MobileHomeRespVO resp = new MobileHomeRespVO();
        List<String> degraded = new ArrayList<>();

        try {
            if (permissionService.hasAnyPermissions(userId, PERMISSION_BPM_TASK_QUERY)) {
                BpmTaskPageReqVO reqVO = new BpmTaskPageReqVO();
                reqVO.setPageNo(1);
                reqVO.setPageSize(1);
                resp.setTodoCount(bpmTaskService.getTaskTodoPage(userId, reqVO).getTotal());
            } else {
                degraded.add("approvals");
            }
        } catch (Exception ex) {
            log.warn("[getHome] approvals section degraded for user {}", userId, ex);
            degraded.add("approvals");
        }

        try {
            resp.setUnreadMessageCount(notifyMessageService.getUnreadNotifyMessageCount(
                    userId, UserTypeEnum.ADMIN.getValue()));
        } catch (Exception ex) {
            log.warn("[getHome] messages section degraded for user {}", userId, ex);
            degraded.add("messages");
        }

        resp.setDegraded(degraded);
        resp.setServerTime(MobileTimeUtils.now());
        return resp;
    }

}
