package cn.iocoder.yudao.module.mobile.service;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.bpm.service.task.BpmProcessInstanceService;
import cn.iocoder.yudao.module.bpm.service.task.BpmTaskService;
import cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo.MobileMessagePageRespVO;
import cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo.MobileOrgSearchRespVO;
import cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo.MobileTodoPageRespVO;
import cn.iocoder.yudao.module.mobile.service.approval.MobileApprovalServiceImpl;
import cn.iocoder.yudao.module.mobile.service.message.MobileMessageServiceImpl;
import cn.iocoder.yudao.module.mobile.service.org.MobileOrgServiceImpl;
import cn.iocoder.yudao.module.mobile.util.MobileIdempotencyStore;
import cn.iocoder.yudao.module.system.api.dept.DeptApi;
import cn.iocoder.yudao.module.system.service.dept.DeptService;
import cn.iocoder.yudao.module.system.service.notify.NotifyMessageService;
import cn.iocoder.yudao.module.system.service.user.AdminUserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;

/**
 * The page-number ceiling on the mobile list endpoints.
 *
 * 移动端列表端点的页码上界。
 */
@ExtendWith(MockitoExtension.class)
class MobilePagingBoundaryTest {

    private static final int MAX_PAGE_NO = 10_000;

    @Mock
    private BpmTaskService bpmTaskService;
    @Mock
    private BpmProcessInstanceService bpmProcessInstanceService;
    @Mock
    private MobileIdempotencyStore idempotencyStore;
    @Mock
    private NotifyMessageService notifyMessageService;
    @Mock
    private DeptService deptService;
    @Mock
    private AdminUserService adminUserService;
    @Mock
    private DeptApi deptApi;

    @InjectMocks
    private MobileApprovalServiceImpl approvalService;
    @InjectMocks
    private MobileMessageServiceImpl messageService;
    @InjectMocks
    private MobileOrgServiceImpl orgService;

    @Test
    void approvalTodoClampsAnExtremePageNo() {
        when(bpmTaskService.getTaskTodoPage(anyLong(), any())).thenReturn(PageResult.empty());

        MobileTodoPageRespVO resp = approvalService.getTodoPage(1L, 20_000, 20);

        assertThat(resp.getPageNo()).isEqualTo(MAX_PAGE_NO);
        assertThat(resp.getPageSize()).isEqualTo(20);
    }

    @Test
    void approvalTodoClampsBothEnds() {
        when(bpmTaskService.getTaskTodoPage(anyLong(), any())).thenReturn(PageResult.empty());

        MobileTodoPageRespVO below = approvalService.getTodoPage(1L, -5, 0);
        assertThat(below.getPageNo()).isEqualTo(1);
        assertThat(below.getPageSize()).isEqualTo(20);

        MobileTodoPageRespVO atCeiling = approvalService.getTodoPage(1L, MAX_PAGE_NO, 50);
        assertThat(atCeiling.getPageNo()).isEqualTo(MAX_PAGE_NO);
        assertThat(atCeiling.getPageSize()).isEqualTo(50);
    }

    @Test
    void messagePageClampsAnExtremePageNo() {
        when(notifyMessageService.getMyMyNotifyMessagePage(any(), anyLong(), anyInt()))
                .thenReturn(PageResult.empty());

        MobileMessagePageRespVO resp = messageService.getMyMessages(1L, Integer.MAX_VALUE, 1000, null);

        assertThat(resp.getPageNo()).isEqualTo(MAX_PAGE_NO);
        assertThat(resp.getPageSize()).isEqualTo(50);
    }

    @Test
    void messagePageClampsBothEnds() {
        when(notifyMessageService.getMyMyNotifyMessagePage(any(), anyLong(), anyInt()))
                .thenReturn(PageResult.empty());

        MobileMessagePageRespVO below = messageService.getMyMessages(1L, 0, 0, null);
        assertThat(below.getPageNo()).isEqualTo(1);
        assertThat(below.getPageSize()).isEqualTo(20);
    }

    @Test
    void orgSearchClampsAnExtremePageNo() {
        when(adminUserService.getUserListByNickname("k")).thenReturn(List.of());

        MobileOrgSearchRespVO resp = orgService.searchUsers("k", 20_000, 20);

        assertThat(resp.getPageNo()).isEqualTo(MAX_PAGE_NO);
        assertThat(resp.getPageSize()).isEqualTo(20);
    }

    @Test
    void orgSearchClampsBothEnds() {
        when(adminUserService.getUserListByNickname("k")).thenReturn(List.of());

        MobileOrgSearchRespVO below = orgService.searchUsers("k", -3, 0);
        assertThat(below.getPageNo()).isEqualTo(1);
        assertThat(below.getPageSize()).isEqualTo(20);
    }

}
