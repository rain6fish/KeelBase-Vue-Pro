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
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class BpmMessageServiceImplTest extends BaseMockitoUnitTest {

    private static final int SMS_LOG_COLUMN_MAX_LENGTH = 255;
    private static final String REJECT_TEMPLATE =
            "您的流程被审批不通过：{processInstanceName}，原因：{reason}，查看链接：{detailUrl}";
    private static final String ADMIN_UI_URL = "http://dashboard.yudao.iocoder.cn";
    private static final String PROCESS_INSTANCE_ID = "453fa237-f45d-11f1-824b-0a0027000012";
    private static final String DETAIL_URL =
            ADMIN_UI_URL + "/bpm/process-instance/detail?id=" + PROCESS_INSTANCE_ID;

    @InjectMocks
    private BpmMessageServiceImpl messageService;

    @Mock
    private SmsSendApi smsSendApi;
    @Mock
    private WebProperties webProperties;

    @BeforeEach
    void setUp() {
        WebProperties.Ui adminUi = new WebProperties.Ui();
        adminUi.setUrl(ADMIN_UI_URL);
        when(webProperties.getAdminUi()).thenReturn(adminUi);
    }

    /**
     * A 80-character reject reason: still within the legacy notification capacity, it must reach the
     * SMS API unchanged and both log columns must not overflow.
     *
     * 驳回理由 80 字符：仍在存量的通知容量内，必须原样送到短信接口，两个日志列都不溢出。
     */
    @Test
    public void testSendMessageWhenProcessInstanceReject_reason80() {
        assertRejectReasonFitsSmsLog(80);
    }

    /**
     * A 81-character reject reason: the original failure boundary, it must not overflow either.
     *
     * 驳回理由 81 字符：原缺陷的临界点，同样不能溢出。
     */
    @Test
    public void testSendMessageWhenProcessInstanceReject_reason81() {
        assertRejectReasonFitsSmsLog(81);
    }

    /**
     * A 2000-character reject reason: the mobile F1 upper bound, only the reason is shortened.
     *
     * 驳回理由 2000 字符：移动端 F1 的上限，只缩短理由本身。
     */
    @Test
    public void testSendMessageWhenProcessInstanceReject_reason2000() {
        assertRejectReasonFitsSmsLog(2000);
    }

    /**
     * A longer process name eats into the shared capacity, so the reason has to shrink further.
     *
     * 流程名更长会占用共享容量，理由必须再缩短一些。
     */
    @Test
    public void testSendMessageWhenProcessInstanceReject_longProcessNameShrinksReasonFurther() {
        String fullReason = "审批不通过任务，原因：" + "x".repeat(2000);
        String shortName = "epfix demo";
        String longName = "项".repeat(100);

        Map<String, Object> withShortName = captureRejectParams(shortName, fullReason);
        Map<String, Object> withLongName = captureRejectParams(longName, fullReason);

        assertFitsSmsLogColumns(withLongName);
        assertTrue(((String) withLongName.get("reason")).length()
                        < ((String) withShortName.get("reason")).length(),
                "a longer process name must leave less room for the reason");
    }

    private void assertRejectReasonFitsSmsLog(int userReasonLength) {
        String processInstanceName = "epfix demo";
        String fullReason = "审批不通过任务，原因：" + "x".repeat(userReasonLength);
        Map<String, Object> params = captureRejectParams(processInstanceName, fullReason);

        assertFitsSmsLogColumns(params);
        // The link and the process name are not the unbounded field and must survive intact.
        // 链接与流程名不是无界字段，必须原样保留。
        assertEquals(DETAIL_URL, params.get("detailUrl"));
        assertEquals(processInstanceName, params.get("processInstanceName"));
        String storedReason = (String) params.get("reason");
        assertTrue(storedReason.startsWith("审批不通过任务"));
        int originalJsonLength = JsonUtils.toJsonString(buildParams(processInstanceName, fullReason)).length();
        if (originalJsonLength <= SMS_LOG_COLUMN_MAX_LENGTH) {
            assertEquals(fullReason, storedReason);
        } else {
            // Truncation keeps the head and the tail; only the middle is dropped.
            // 截断保留首尾，只丢中间。
            assertTrue(storedReason.length() < fullReason.length());
            assertTrue(storedReason.contains("…"));
            assertTrue(storedReason.endsWith(fullReason.substring(fullReason.length() - 10)));
        }
    }

    private Map<String, Object> captureRejectParams(String processInstanceName, String reason) {
        clearInvocations(smsSendApi);
        BpmMessageSendWhenProcessInstanceRejectReqDTO reqDTO = new BpmMessageSendWhenProcessInstanceRejectReqDTO();
        reqDTO.setProcessInstanceId(PROCESS_INSTANCE_ID);
        reqDTO.setProcessInstanceName(processInstanceName);
        reqDTO.setStartUserId(1L);
        reqDTO.setReason(reason);

        messageService.sendMessageWhenProcessInstanceReject(reqDTO);

        // The DTO still carries the full business reason; only the SMS copy is shortened.
        // DTO 仍持有完整业务理由，只有短信副本被缩短。
        assertEquals(reason, reqDTO.getReason());

        ArgumentCaptor<SmsSendSingleToUserReqDTO> captor = ArgumentCaptor.forClass(SmsSendSingleToUserReqDTO.class);
        verify(smsSendApi).sendSingleSmsToAdmin(captor.capture());
        return captor.getValue().getTemplateParams();
    }

    private static void assertFitsSmsLogColumns(Map<String, Object> params) {
        String paramsJson = JsonUtils.toJsonString(params);
        assertTrue(paramsJson.length() <= SMS_LOG_COLUMN_MAX_LENGTH,
                "template_params must fit varchar(255), but was " + paramsJson.length());
        String content = StrUtil.format(REJECT_TEMPLATE, params);
        assertTrue(content.length() <= SMS_LOG_COLUMN_MAX_LENGTH,
                "template_content must fit varchar(255), but was " + content.length());
    }

    private static Map<String, Object> buildParams(String processInstanceName, String reason) {
        Map<String, Object> params = new HashMap<>();
        params.put("processInstanceName", processInstanceName);
        params.put("detailUrl", DETAIL_URL);
        params.put("reason", reason);
        return params;
    }

}
