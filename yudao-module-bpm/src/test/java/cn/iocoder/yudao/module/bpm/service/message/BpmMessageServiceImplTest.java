package cn.iocoder.yudao.module.bpm.service.message;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.framework.web.config.WebProperties;
import cn.iocoder.yudao.module.bpm.service.message.dto.BpmMessageSendWhenProcessInstanceRejectReqDTO;
import cn.iocoder.yudao.module.system.api.sms.SmsSendApi;
import cn.iocoder.yudao.module.system.api.sms.dto.send.SmsSendSingleToUserReqDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.verify;

/**
 * Trim behaviour of the reject notification against the system_sms_log column limits.
 *
 * 驳回通知按 system_sms_log 列宽进行的裁剪行为。
 */
class BpmMessageServiceImplTest extends BaseMockitoUnitTest {

    private static final int SMS_LOG_TEXT_MAX_LENGTH = 255;
    private static final String ADMIN_UI_URL = "http://admin.local";
    // The seeded template: 您的流程被审批不通过：{processInstanceName}，原因：{reason}，查看链接：{detailUrl}
    private static final String REJECT_TEMPLATE =
            "您的流程被审批不通过：{processInstanceName}，原因：{reason}，查看链接：{detailUrl}";

    @Mock
    private SmsSendApi smsSendApi;

    private BpmMessageServiceImpl service;

    @BeforeEach
    void setUp() {
        WebProperties.Ui ui = new WebProperties.Ui();
        ui.setUrl(ADMIN_UI_URL);
        WebProperties webProperties = new WebProperties();
        webProperties.setAdminUi(ui);

        service = new BpmMessageServiceImpl();
        ReflectionTestUtils.setField(service, "smsSendApi", smsSendApi);
        ReflectionTestUtils.setField(service, "webProperties", webProperties);
    }

    @Test
    void rejectTrimsA2000CharacterReasonToFitTheSmsLogColumns() {
        Map<String, Object> params = captureRejectParams("审批流程", "x".repeat(2000));

        String stored = (String) params.get("reason");
        assertThat(stored.length()).isLessThan(2000);
        assertThat(stored).startsWith("xxx").endsWith("…");
        assertTemplatesFitSmsLogColumns(params);
    }

    @Test
    void rejectKeepsAShortReasonUntouched() {
        Map<String, Object> params = captureRejectParams("审批流程", "材料不全");

        assertThat(params.get("reason")).isEqualTo("材料不全");
        assertTemplatesFitSmsLogColumns(params);
    }

    @Test
    void rejectTrimsFurtherWhenTheProcessNameIsLong() {
        Map<String, Object> shortName = captureRejectParams("审批流程", "x".repeat(2000));
        Map<String, Object> longName = captureRejectParams("项".repeat(100), "x".repeat(2000));

        assertThat(((String) longName.get("reason")).length())
                .isLessThan(((String) shortName.get("reason")).length());
        assertTemplatesFitSmsLogColumns(longName);
    }

    private Map<String, Object> captureRejectParams(String processInstanceName, String reason) {
        clearInvocations(smsSendApi);
        BpmMessageSendWhenProcessInstanceRejectReqDTO reqDTO = new BpmMessageSendWhenProcessInstanceRejectReqDTO();
        reqDTO.setProcessInstanceId("proc-1");
        reqDTO.setProcessInstanceName(processInstanceName);
        reqDTO.setStartUserId(1L);
        reqDTO.setReason(reason);

        service.sendMessageWhenProcessInstanceReject(reqDTO);

        ArgumentCaptor<SmsSendSingleToUserReqDTO> captor =
                ArgumentCaptor.forClass(SmsSendSingleToUserReqDTO.class);
        verify(smsSendApi).sendSingleSmsToAdmin(captor.capture());
        return captor.getValue().getTemplateParams();
    }

    private static void assertTemplatesFitSmsLogColumns(Map<String, Object> params) {
        assertThat(JsonUtils.toJsonString(params).length()).isLessThanOrEqualTo(SMS_LOG_TEXT_MAX_LENGTH);
        assertThat(StrUtil.format(REJECT_TEMPLATE, params).length()).isLessThanOrEqualTo(SMS_LOG_TEXT_MAX_LENGTH);
    }

}
