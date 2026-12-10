package cn.iocoder.yudao.module.mobile.web;

import cn.iocoder.yudao.framework.common.biz.infra.logger.ApiErrorLogCommonApi;
import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.web.core.handler.GlobalExceptionHandler;
import cn.iocoder.yudao.module.mobile.controller.admin.mobile.MobileApprovalController;
import cn.iocoder.yudao.module.mobile.controller.admin.mobile.MobileMessageController;
import cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo.MobileTaskActionReqVO;
import cn.iocoder.yudao.module.mobile.enums.ErrorCodeConstants;
import cn.iocoder.yudao.module.mobile.service.approval.MobileApprovalService;
import cn.iocoder.yudao.module.mobile.service.message.MobileMessageService;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validation;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.nio.charset.StandardCharsets;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The wire status of a rejected mobile request.
 *
 * 被拒移动端请求的线缆状态。
 */
@ExtendWith(MockitoExtension.class)
class MobileResponseStatusFilterTest {

    @Mock
    private MobileApprovalService approvalService;
    @Mock
    private MobileMessageService messageService;
    @Mock
    private ApiErrorLogCommonApi apiErrorLogApi;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        MobileApprovalController approvalController = new MobileApprovalController();
        ReflectionTestUtils.setField(approvalController, "mobileApprovalService", approvalService);
        MobileMessageController messageController = new MobileMessageController();
        ReflectionTestUtils.setField(messageController, "mobileMessageService", messageService);
        mockMvc = MockMvcBuilders.standaloneSetup(approvalController, messageController)
                .setControllerAdvice(new GlobalExceptionHandler("mobile-test", apiErrorLogApi))
                .addFilters(new MobileResponseStatusFilter())
                .build();
    }

    @Test
    void mapsTheThreeNamedClientErrorCodesToTheirOwnStatus() {
        assertThat(MobileResponseStatusFilter.httpStatusFor(400)).isEqualTo(400);
        assertThat(MobileResponseStatusFilter.httpStatusFor(403)).isEqualTo(403);
        assertThat(MobileResponseStatusFilter.httpStatusFor(404)).isEqualTo(404);
        assertThat(MobileResponseStatusFilter.httpStatusFor(401)).isNull();
        assertThat(MobileResponseStatusFilter.httpStatusFor(429)).isNull();
    }

    @Test
    void mapsMobileValidationCodesTo400AndTaskNotFoundTo404() {
        assertThat(MobileResponseStatusFilter.httpStatusFor(
                ErrorCodeConstants.APPROVAL_ACTION_UNSUPPORTED.getCode())).isEqualTo(400);
        assertThat(MobileResponseStatusFilter.httpStatusFor(
                ErrorCodeConstants.MESSAGE_READ_TARGET_INVALID.getCode())).isEqualTo(400);
        assertThat(MobileResponseStatusFilter.httpStatusFor(
                ErrorCodeConstants.APPROVAL_TASK_NOT_FOUND.getCode())).isEqualTo(404);
    }

    @Test
    void mapsTheTwoIdempotencyConflictsTo409() {
        assertThat(MobileResponseStatusFilter.httpStatusFor(
                ErrorCodeConstants.IDEMPOTENCY_KEY_REUSED.getCode())).isEqualTo(409);
        assertThat(MobileResponseStatusFilter.httpStatusFor(
                ErrorCodeConstants.IDEMPOTENCY_REQUEST_IN_PROGRESS.getCode())).isEqualTo(409);
        assertThat(MobileResponseStatusFilter.httpStatusFor(
                ErrorCodeConstants.IDEMPOTENCY_KEY_MISSING.getCode())).isEqualTo(400);
    }

    @Test
    void leavesSuccessAndServerErrorsAlone() {
        assertThat(MobileResponseStatusFilter.httpStatusFor(0)).isNull();
        assertThat(MobileResponseStatusFilter.httpStatusFor(500)).isNull();
        assertThat(MobileResponseStatusFilter.httpStatusFor(null)).isNull();
    }

    @Test
    void readsTheCodeFromAnEnvelopeOnly() {
        assertThat(MobileResponseStatusFilter.envelopeCode(
                "{\"code\":400,\"msg\":\"bad\"}".getBytes(StandardCharsets.UTF_8))).isEqualTo(400);
        assertThat(MobileResponseStatusFilter.envelopeCode("not json".getBytes(StandardCharsets.UTF_8))).isNull();
        assertThat(MobileResponseStatusFilter.envelopeCode(new byte[0])).isNull();
    }

    @Test
    void illegalActionIs400AndNeverReachesTheService() throws Exception {
        mockMvc.perform(post("/mobile/v1/approvals/task-1/actions")
                        .header("Idempotency-Key", "key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"delete\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));

        verifyNoInteractions(approvalService);
    }

    @Test
    void overlongReasonIs400AndNeverReachesTheService() throws Exception {
        String body = "{\"action\":\"reject\",\"reason\":\"" + "a".repeat(2001) + "\"}";

        mockMvc.perform(post("/mobile/v1/approvals/task-1/actions")
                        .header("Idempotency-Key", "key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));

        verifyNoInteractions(approvalService);
    }

    @Test
    void moreThan200MessageIdsIs400AndNeverReachesTheService() throws Exception {
        String ids = IntStream.rangeClosed(1, 201).mapToObj(String::valueOf)
                .collect(Collectors.joining("\",\"", "\"", "\""));
        String body = "{\"ids\":[" + ids + "]}";

        mockMvc.perform(post("/mobile/v1/messages/read")
                        .header("Idempotency-Key", "key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));

        verifyNoInteractions(messageService);
    }

    @Test
    void moreThan20AttachmentsIs400AndNeverReachesTheService() throws Exception {
        String attachments = IntStream.rangeClosed(1, 21)
                .mapToObj((i) -> "\"https://files.example.com/" + i + ".png\"")
                .collect(Collectors.joining(",", "[", "]"));
        String body = "{\"action\":\"approve\",\"attachments\":" + attachments + "}";

        mockMvc.perform(post("/mobile/v1/approvals/task-1/actions")
                        .header("Idempotency-Key", "key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));

        verifyNoInteractions(approvalService);
    }

    @Test
    void serviceSideValidationIsAlsoAReal400() throws Exception {
        when(approvalService.executeAction(any(), anyString(), any(), anyString()))
                .thenThrow(new ServiceException(ErrorCodeConstants.APPROVAL_ACTION_REASON_REQUIRED.getCode(),
                        ErrorCodeConstants.APPROVAL_ACTION_REASON_REQUIRED.getMsg()));

        mockMvc.perform(post("/mobile/v1/approvals/task-1/actions")
                        .header("Idempotency-Key", "key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"reject\",\"reason\":\"why\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(
                        ErrorCodeConstants.APPROVAL_ACTION_REASON_REQUIRED.getCode()));
    }

    @Test
    void serviceSideIdempotencyConflictIsAReal409() throws Exception {
        when(approvalService.executeAction(any(), anyString(), any(), anyString()))
                .thenThrow(new ServiceException(ErrorCodeConstants.IDEMPOTENCY_KEY_REUSED.getCode(),
                        ErrorCodeConstants.IDEMPOTENCY_KEY_REUSED.getMsg()));

        mockMvc.perform(post("/mobile/v1/approvals/task-1/actions")
                        .header("Idempotency-Key", "key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"reject\",\"reason\":\"different\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(
                        ErrorCodeConstants.IDEMPOTENCY_KEY_REUSED.getCode()));
    }

    @Test
    void constraintViolationHandlerProducesEnvelope400() {
        ConstraintViolationException violation = new ConstraintViolationException(
                Validation.buildDefaultValidatorFactory().getValidator()
                        .validateValue(MobileTaskActionReqVO.class, "reason", "a".repeat(2001)));

        CommonResult<?> result = new GlobalExceptionHandler("mobile-test", apiErrorLogApi)
                .constraintViolationExceptionHandler(violation);

        assertThat(result.getCode()).isEqualTo(400);
    }

    @Test
    void successStays200() throws Exception {
        when(approvalService.executeAction(any(), anyString(), any(), anyString())).thenReturn(null);

        mockMvc.perform(post("/mobile/v1/approvals/task-1/actions")
                        .header("Idempotency-Key", "key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"approve\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));
    }

}
