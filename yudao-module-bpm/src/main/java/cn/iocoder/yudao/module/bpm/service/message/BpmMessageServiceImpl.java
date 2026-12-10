package cn.iocoder.yudao.module.bpm.service.message;

import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.framework.web.config.WebProperties;
import cn.iocoder.yudao.module.bpm.convert.message.BpmMessageConvert;
import cn.iocoder.yudao.module.bpm.enums.message.BpmMessageEnum;
import cn.iocoder.yudao.module.bpm.service.message.dto.BpmMessageSendWhenProcessInstanceApproveReqDTO;
import cn.iocoder.yudao.module.bpm.service.message.dto.BpmMessageSendWhenProcessInstanceRejectReqDTO;
import cn.iocoder.yudao.module.bpm.service.message.dto.BpmMessageSendWhenTaskCreatedReqDTO;
import cn.iocoder.yudao.module.bpm.service.message.dto.BpmMessageSendWhenTaskTimeoutReqDTO;
import cn.iocoder.yudao.module.system.api.sms.SmsSendApi;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import jakarta.annotation.Resource;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * BPM 消息 Service 实现类
 *
 * @author 芋道源码
 */
@Service
@Validated
@Slf4j
public class BpmMessageServiceImpl implements BpmMessageService {

    /**
     * system_sms_log.template_content and template_params are varchar(255) in every seeded dialect.
     * <p>
     * system_sms_log 的 template_content 与 template_params 在所有方言的种子库里都是 varchar(255)。
     */
    private static final int SMS_LOG_TEXT_MAX_LENGTH = 255;
    private static final String TRUNCATION_MARKER = "…";

    @Resource
    private SmsSendApi smsSendApi;

    @Resource
    private WebProperties webProperties;

    @Override
    public void sendMessageWhenProcessInstanceApprove(BpmMessageSendWhenProcessInstanceApproveReqDTO reqDTO) {
        Map<String, Object> templateParams = new HashMap<>();
        templateParams.put("processInstanceName", reqDTO.getProcessInstanceName());
        templateParams.put("detailUrl", getProcessInstanceDetailUrl(reqDTO.getProcessInstanceId()));
        smsSendApi.sendSingleSmsToAdmin(BpmMessageConvert.INSTANCE.convert(reqDTO.getStartUserId(),
                BpmMessageEnum.PROCESS_INSTANCE_APPROVE.getSmsTemplateCode(), templateParams));
    }

    @Override
    public void sendMessageWhenProcessInstanceReject(BpmMessageSendWhenProcessInstanceRejectReqDTO reqDTO) {
        String detailUrl = getProcessInstanceDetailUrl(reqDTO.getProcessInstanceId());
        Map<String, Object> templateParams = new LinkedHashMap<>();
        templateParams.put("processInstanceName", reqDTO.getProcessInstanceName());
        templateParams.put("reason", reqDTO.getReason());
        templateParams.put("detailUrl", detailUrl);
        templateParams.put("reason", fitReasonToNotification(templateParams, reqDTO.getReason()));
        smsSendApi.sendSingleSmsToAdmin(BpmMessageConvert.INSTANCE.convert(reqDTO.getStartUserId(),
                BpmMessageEnum.PROCESS_INSTANCE_REJECT.getSmsTemplateCode(), templateParams));
    }

    // system_sms_log stores the rendered content and the params JSON in varchar(255) columns, so an
    // over-long reason used to throw inside the Flowable command context and roll the reject back.
    // Only the notification copy is trimmed; the full reason stays on the task variable and comment.
    // system_sms_log 的正文与参数 JSON 都是 varchar(255)，过长的理由会在 Flowable 命令上下文里抛错并回滚驳回；
    // 这里只裁剪通知副本，完整理由仍保留在任务变量与评论中。
    private String fitReasonToNotification(Map<String, Object> templateParams, String reason) {
        if (reason == null || fitsSmsLogColumn(templateParams)) {
            return reason;
        }
        int low = 0;
        int high = reason.length();
        while (low < high) {
            int mid = (low + high + 1) >>> 1;
            templateParams.put("reason", truncateReason(reason, mid));
            if (fitsSmsLogColumn(templateParams)) {
                low = mid;
            } else {
                high = mid - 1;
            }
        }
        String fitted = truncateReason(reason, low);
        templateParams.put("reason", fitted);
        return fitted;
    }

    private static boolean fitsSmsLogColumn(Map<String, Object> templateParams) {
        // The JSON is longer than the rendered content for the same values, so fitting it also fits the content.
        // 同样取值下 JSON 比渲染后的正文更长，因此 JSON 放得下，正文也放得下。
        return JsonUtils.toJsonString(templateParams).length() <= SMS_LOG_TEXT_MAX_LENGTH;
    }

    private static String truncateReason(String reason, int maxLength) {
        if (reason.length() <= maxLength) {
            return reason;
        }
        if (maxLength <= 0) {
            return "";
        }
        if (maxLength <= TRUNCATION_MARKER.length()) {
            return TRUNCATION_MARKER.substring(0, maxLength);
        }
        return reason.substring(0, maxLength - TRUNCATION_MARKER.length()) + TRUNCATION_MARKER;
    }

    @Override
    public void sendMessageWhenTaskAssigned(BpmMessageSendWhenTaskCreatedReqDTO reqDTO) {
        Map<String, Object> templateParams = new HashMap<>();
        templateParams.put("processInstanceName", reqDTO.getProcessInstanceName());
        templateParams.put("taskName", reqDTO.getTaskName());
        templateParams.put("startUserNickname", reqDTO.getStartUserNickname());
        templateParams.put("detailUrl", getProcessInstanceDetailUrl(reqDTO.getProcessInstanceId()));
        smsSendApi.sendSingleSmsToAdmin(BpmMessageConvert.INSTANCE.convert(reqDTO.getAssigneeUserId(),
                BpmMessageEnum.TASK_ASSIGNED.getSmsTemplateCode(), templateParams));
    }

    @Override
    public void sendMessageWhenTaskTimeout(BpmMessageSendWhenTaskTimeoutReqDTO reqDTO) {
        Map<String, Object> templateParams = new HashMap<>();
        templateParams.put("processInstanceName", reqDTO.getProcessInstanceName());
        templateParams.put("taskName", reqDTO.getTaskName());
        templateParams.put("detailUrl", getProcessInstanceDetailUrl(reqDTO.getProcessInstanceId()));
        smsSendApi.sendSingleSmsToAdmin(BpmMessageConvert.INSTANCE.convert(reqDTO.getAssigneeUserId(),
                BpmMessageEnum.TASK_TIMEOUT.getSmsTemplateCode(), templateParams));
    }

    private String getProcessInstanceDetailUrl(String taskId) {
        return webProperties.getAdminUi().getUrl() + "/bpm/process-instance/detail?id=" + taskId;
    }

}
