package cn.iocoder.yudao.module.mobile.service.approval;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.bpm.controller.admin.task.vo.task.BpmTaskPageReqVO;
import cn.iocoder.yudao.module.bpm.service.task.BpmTaskService;
import cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo.MobileTodoItemVO;
import cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo.MobileTodoPageRespVO;
import cn.iocoder.yudao.module.mobile.util.MobileTimeUtils;
import jakarta.annotation.Resource;
import org.flowable.task.api.Task;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class MobileApprovalServiceImpl implements MobileApprovalService {

    private static final int DEFAULT_PAGE_SIZE = 20;
    private static final int MAX_PAGE_SIZE = 50;

    @Resource
    private BpmTaskService bpmTaskService;

    @Override
    public MobileTodoPageRespVO getTodoPage(Long userId, Integer pageNo, Integer pageSize) {
        int safePageNo = pageNo == null || pageNo < 1 ? 1 : pageNo;
        int safePageSize = pageSize == null || pageSize < 1 ? DEFAULT_PAGE_SIZE : Math.min(pageSize, MAX_PAGE_SIZE);

        BpmTaskPageReqVO reqVO = new BpmTaskPageReqVO();
        reqVO.setPageNo(safePageNo);
        reqVO.setPageSize(safePageSize);
        PageResult<Task> pageResult = bpmTaskService.getTaskTodoPage(userId, reqVO);

        List<MobileTodoItemVO> list = new ArrayList<>();
        if (pageResult.getList() != null) {
            for (Task task : pageResult.getList()) {
                list.add(convert(task));
            }
        }
        MobileTodoPageRespVO resp = new MobileTodoPageRespVO();
        resp.setList(list);
        resp.setTotal(pageResult.getTotal());
        resp.setPageNo(safePageNo);
        resp.setPageSize(safePageSize);
        return resp;
    }

    private MobileTodoItemVO convert(Task task) {
        MobileTodoItemVO item = new MobileTodoItemVO();
        item.setTaskId(task.getId());
        item.setName(task.getName());
        item.setProcessInstanceId(task.getProcessInstanceId());
        item.setProcessDefinitionId(task.getProcessDefinitionId());
        item.setTaskDefinitionKey(task.getTaskDefinitionKey());
        item.setCreateTime(MobileTimeUtils.toIsoOffset(task.getCreateTime()));
        return item;
    }

}
