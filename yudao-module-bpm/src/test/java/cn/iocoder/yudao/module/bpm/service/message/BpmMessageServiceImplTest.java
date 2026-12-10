package cn.iocoder.yudao.module.bpm.service.message;

import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.framework.web.config.WebProperties;
import cn.iocoder.yudao.module.bpm.service.message.dto.BpmMessageSendWhenProcessInstanceRejectReqDTO;
import cn.iocoder.yudao.module.system.api.sms.SmsSendApi;
import cn.iocoder.yudao.module.system.api.sms.dto.send.SmsSendSingleToUserReqDTO;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class BpmMessageServiceImplTest extends BaseMockitoUnitTest {

    @InjectMocks
    private BpmMessageServiceImpl messageService;

    @Mock
    private SmsSendApi smsSendApi;
    @Mock
    private WebProperties webProperties;

    /**
     * A 80-character reject reason: still within the legacy notification capacity, it must reach the
     * SMS API unchanged and the log insert must not overflow.
     *
     * 驳回理由 80 字符：仍在存量的通知容量内，必须原样送到短信接口，日志插入不溢出。
     */
    @Test
    public void testSendMessageWhenProcessInstanceReject_reason80() {
        assertRejectReasonFitsSmsLog(80);
    }

    /**
     * A 81-character reject reason: the original failure boundary, only the reason may be shortened.
     *
     * 驳回理由 81 字符：原缺陷的临界点，只允许缩短理由本身。
     */
    @Test
    public void testSendMessageWhenProcessInstanceReject_reason81() {
        assertRejectReasonFitsSmsLog(81);
    }

    /**
     * A 2000-character reject reason: the mobile F1 upper bound, it must be shortened to fit the log.
     *
     * 驳回理由 2000 字符：移动端 F1 的上限，必须缩短到能写进日志。
     */
    @Test
    public void testSendMessageWhenProcessInstanceReject_reason2000() {
        assertRejectReasonFitsSmsLog(2000);
    }

    @SuppressWarnings("unchecked")
    private void assertRejectReasonFitsSmsLog(int userReasonLength) {
        String processInstanceName = "epfix demo";
        String processInstanceId = "453fa237-f45d-11f1-824b-0a0027000012";
        String adminUiUrl = "http://dashboard.yudao.iocoder.cn";
        String detailUrl = adminUiUrl + "/bpm/process-instance/detail?id=" + processInstanceId;
        String fullReason = "审批不通过任务，原因：" + "x".repeat(userReasonLength);
        int originalJsonLength = JsonUtils.toJsonString(buildParams(processInstanceName, detailUrl, fullReason)).length();

        WebProperties.Ui adminUi = new WebProperties.Ui();
        adminUi.setUrl(adminUiUrl);
        when(webProperties.getAdminUi()).thenReturn(adminUi);

        BpmMessageSendWhenProcessInstanceRejectReqDTO reqDTO = new BpmMessageSendWhenProcessInstanceRejectReqDTO();
        reqDTO.setProcessInstanceId(processInstanceId);
        reqDTO.setProcessInstanceName(processInstanceName);
        reqDTO.setStartUserId(1L);
        reqDTO.setReason(fullReason);
        messageService.sendMessageWhenProcessInstanceReject(reqDTO);

        // The DTO still carries the full business reason; only the SMS copy is shortened.
        // DTO 仍持有完整业务理由，只有短信副本被缩短。
        assertEquals(fullReason, reqDTO.getReason());

        ArgumentCaptor<SmsSendSingleToUserReqDTO> captor = ArgumentCaptor.forClass(SmsSendSingleToUserReqDTO.class);
        verify(smsSendApi).sendSingleSmsToAdmin(captor.capture());
        Map<String, Object> params = captor.getValue().getTemplateParams();
        String storedJson = JsonUtils.toJsonString(params);
        assertTrue(storedJson.length() <= 255,
                "template_params must fit varchar(255), but was " + storedJson.length());
        // The link and the process name are not the unbounded field and must survive intact.
        // 链接与流程名不是无界字段，必须原样保留。
        assertEquals(detailUrl, params.get("detailUrl"));
        assertEquals(processInstanceName, params.get("processInstanceName"));
        String storedReason = (String) params.get("reason");
        assertTrue(storedReason.startsWith("审批不通过任务"));
        if (originalJsonLength <= 255) {
            assertEquals(fullReason, storedReason);
        } else {
            assertTrue(storedReason.length() < fullReason.length());
            assertTrue(storedReason.contains("…"));
            assertTrue(storedReason.endsWith(fullReason.substring(fullReason.length() - 10)));
        }
    }

    private static Map<String, Object> buildParams(String processInstanceName, String detailUrl, String reason) {
        Map<String, Object> params = new HashMap<>();
        params.put("processInstanceName", processInstanceName);
        params.put("detailUrl", detailUrl);
        params.put("reason", reason);
        return params;
    }

}
