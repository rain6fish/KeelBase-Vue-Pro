package cn.iocoder.yudao.module.mobile.controller.admin.mobile;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo.MobileApprovalDetailRespVO;
import cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo.MobileTaskActionReqVO;
import cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo.MobileTaskActionRespVO;
import cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo.MobileTodoPageRespVO;
import cn.iocoder.yudao.module.mobile.service.approval.MobileApprovalService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;
import static cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils.getLoginUserId;

@Tag(name = "Admin - Mobile BFF")
@RestController
@RequestMapping("/mobile/v1")
@Validated
public class MobileApprovalController {

    @Resource
    private MobileApprovalService mobileApprovalService;

    @GetMapping("/approvals/todo")
    @Operation(summary = "Get the todo task page of the current user")
    @PreAuthorize("@ss.hasPermission('bpm:task:query')")
    @Parameter(name = "pageNo", description = "Page number, starting at 1", example = "1")
    @Parameter(name = "pageSize", description = "Page size, clamped by the server", example = "20")
    public CommonResult<MobileTodoPageRespVO> getTodoPage(
            @RequestParam(value = "pageNo", required = false) Integer pageNo,
            @RequestParam(value = "pageSize", required = false) Integer pageSize) {
        return success(mobileApprovalService.getTodoPage(getLoginUserId(), pageNo, pageSize));
    }

    @GetMapping("/approvals/{taskId}")
    @Operation(summary = "Get the approval detail of the current user's task")
    @PreAuthorize("@ss.hasPermission('bpm:task:query')")
    @Parameter(name = "taskId", description = "Task id", required = true)
    public CommonResult<MobileApprovalDetailRespVO> getDetail(
            @PathVariable("taskId") @Size(max = 64, message = "任务编号最长 64 个字符") String taskId) {
        return success(mobileApprovalService.getDetail(getLoginUserId(), taskId));
    }

    @PostMapping("/approvals/{taskId}/actions")
    @Operation(summary = "Approve, reject or transfer the current user's task")
    @PreAuthorize("@ss.hasPermission('bpm:task:update')")
    @Parameter(name = "taskId", description = "Task id", required = true)
    @Parameter(name = "Idempotency-Key", description = "Client-generated idempotency key", required = true)
    public CommonResult<MobileTaskActionRespVO> executeAction(
            @PathVariable("taskId") @Size(max = 64, message = "任务编号最长 64 个字符") String taskId,
            @Valid @RequestBody MobileTaskActionReqVO reqVO,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
        return success(mobileApprovalService.executeAction(getLoginUserId(), taskId, reqVO, idempotencyKey));
    }

}
