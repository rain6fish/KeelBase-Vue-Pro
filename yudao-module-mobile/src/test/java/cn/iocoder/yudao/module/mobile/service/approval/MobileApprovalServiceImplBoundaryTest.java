package cn.iocoder.yudao.module.mobile.service.approval;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.module.bpm.controller.admin.task.vo.task.BpmTaskApproveReqVO;
import cn.iocoder.yudao.module.bpm.controller.admin.task.vo.task.BpmTaskRespVO;
import cn.iocoder.yudao.module.bpm.service.task.BpmProcessInstanceService;
import cn.iocoder.yudao.module.bpm.service.task.BpmTaskService;
import cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo.MobileTaskActionReqVO;
import cn.iocoder.yudao.module.mobile.enums.ErrorCodeConstants;
import cn.iocoder.yudao.module.mobile.util.MobileIdempotencyStore;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Whitespace handling in the approval service.
 *
 * 审批服务里的空白字符处理。
 */
@ExtendWith(MockitoExtension.class)
class MobileApprovalServiceImplBoundaryTest {

    @Mock
    private BpmTaskService bpmTaskService;
    @Mock
    private BpmProcessInstanceService bpmProcessInstanceService;
    @Mock
    private MobileIdempotencyStore idempotencyStore;

    @InjectMocks
    private MobileApprovalServiceImpl service;

    @Test
    void rejectRejectsWhitespaceOnlyReason() {
        givenIdempotentExecution();
        when(bpmTaskService.getTodoTask(1L, "task-1", null)).thenReturn(new BpmTaskRespVO());

        MobileTaskActionReqVO vo = new MobileTaskActionReqVO();
        vo.setAction("reject");
        vo.setReason("   ");

        assertThatThrownBy(() -> service.executeAction(1L, "task-1", vo, "key"))
                .isInstanceOf(ServiceException.class)
                .extracting("code")
                .isEqualTo(ErrorCodeConstants.APPROVAL_ACTION_REASON_REQUIRED.getCode());
        verify(bpmTaskService, never()).rejectTaskByAdmin(any(), any());
    }

    @Test
    void transferRejectsWhitespaceOnlyReason() {
        givenIdempotentExecution();
        when(bpmTaskService.getTodoTask(1L, "task-1", null)).thenReturn(new BpmTaskRespVO());

        MobileTaskActionReqVO vo = new MobileTaskActionReqVO();
        vo.setAction("transfer");
        vo.setReason("  \t ");
        vo.setAssigneeUserId("2");

        assertThatThrownBy(() -> service.executeAction(1L, "task-1", vo, "key"))
                .isInstanceOf(ServiceException.class)
                .extracting("code")
                .isEqualTo(ErrorCodeConstants.APPROVAL_ACTION_REASON_REQUIRED.getCode());
        verify(bpmTaskService, never()).transferTaskByAdmin(any(), any());
    }

    @Test
    void transferRejectsWhitespaceOnlyAssignee() {
        givenIdempotentExecution();
        when(bpmTaskService.getTodoTask(1L, "task-1", null)).thenReturn(new BpmTaskRespVO());

        MobileTaskActionReqVO vo = new MobileTaskActionReqVO();
        vo.setAction("transfer");
        vo.setReason("hand over");
        vo.setAssigneeUserId("   ");

        assertThatThrownBy(() -> service.executeAction(1L, "task-1", vo, "key"))
                .isInstanceOf(ServiceException.class)
                .extracting("code")
                .isEqualTo(ErrorCodeConstants.APPROVAL_ARGUMENT_INVALID.getCode());
        verify(bpmTaskService, never()).transferTaskByAdmin(any(), any());
    }

    @Test
    void approveStillAcceptsAnEmptyReason() {
        givenIdempotentExecution();
        when(bpmTaskService.getTodoTask(1L, "task-1", null)).thenReturn(new BpmTaskRespVO());

        MobileTaskActionReqVO vo = new MobileTaskActionReqVO();
        vo.setAction("approve");
        vo.setReason(null);
        vo.setNextAssignees(Map.of("node-1", List.of("2")));

        assertThat(service.executeAction(1L, "task-1", vo, "key").getAccepted()).isTrue();
        verify(bpmTaskService).approveTaskByAdmin(any(), any());
        verify(bpmTaskService, never()).approveTask(any(), any());
    }

    @Test
    void approvePassesA2000CharacterReasonThroughUnchanged() {
        givenIdempotentExecution();
        when(bpmTaskService.getTodoTask(1L, "task-1", null)).thenReturn(new BpmTaskRespVO());

        String reason = "a".repeat(2000);
        MobileTaskActionReqVO vo = new MobileTaskActionReqVO();
        vo.setAction("approve");
        vo.setReason(reason);

        assertThat(service.executeAction(1L, "task-1", vo, "key").getAccepted()).isTrue();
        ArgumentCaptor<BpmTaskApproveReqVO> captor = ArgumentCaptor.forClass(BpmTaskApproveReqVO.class);
        verify(bpmTaskService).approveTaskByAdmin(any(), captor.capture());
        assertThat(captor.getValue().getReason()).isEqualTo(reason);
    }

    @Test
    void rejectAndTransferGoThroughTheAuditedAdminEntries() {
        givenIdempotentExecution();
        when(bpmTaskService.getTodoTask(1L, "task-1", null)).thenReturn(new BpmTaskRespVO());

        MobileTaskActionReqVO reject = new MobileTaskActionReqVO();
        reject.setAction("reject");
        reject.setReason("no");
        service.executeAction(1L, "task-1", reject, "key");

        MobileTaskActionReqVO transfer = new MobileTaskActionReqVO();
        transfer.setAction("transfer");
        transfer.setReason("hand over");
        transfer.setAssigneeUserId("2");
        service.executeAction(1L, "task-1", transfer, "key");

        verify(bpmTaskService).rejectTaskByAdmin(eq(1L), any());
        verify(bpmTaskService).transferTaskByAdmin(eq(1L), any());
        verify(bpmTaskService, never()).rejectTask(any(), any());
        verify(bpmTaskService, never()).transferTask(any(), any());
    }

    private void givenIdempotentExecution() {
        when(idempotencyStore.requireKey("key")).thenReturn("key");
        when(idempotencyStore.execute(anyString(), anyLong(), anyString(), anyString(), any(), any()))
                .thenAnswer(invocation -> ((Supplier<?>) invocation.getArgument(5)).get());
    }

}
