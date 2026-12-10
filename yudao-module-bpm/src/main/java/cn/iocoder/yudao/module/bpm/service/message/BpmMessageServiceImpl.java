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
     * system_sms_log.template_content / template_params are varchar(255). Keep the reject notification
     * inside that capacity so the log insert cannot fail and roll the reject back.
     *
     * system_sms_log.template_content / template_params 两列为 varchar(255)；把驳回通知控制在该容量内，
     * 避免日志插入失败而把驳回回滚。
     */
    private static final int SMS_TEMPLATE_PARAM_MAX_LENGTH = 255;

    private static final String TRUNCATED_ELLIPSIS = "…";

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
        Map<String, Object> templateParams = new HashMap<>();
        templateParams.put("processInstanceName", reqDTO.getProcessInstanceName());
        templateParams.put("detailUrl", getProcessInstanceDetailUrl(reqDTO.getProcessInstanceId()));
        templateParams.put("reason", clampReasonForSms(templateParams, reqDTO.getReason()));
        smsSendApi.sendSingleSmsToAdmin(BpmMessageConvert.INSTANCE.convert(reqDTO.getStartUserId(),
                BpmMessageEnum.PROCESS_INSTANCE_REJECT.getSmsTemplateCode(), templateParams));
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

    /**
     * Shrink the reason (head and tail preserved) until the serialized parameters fit the SMS log
     * column. The other parameters, such as the detail URL, are left untouched.
     *
     * 反复截断理由（保留首尾），直到序列化后的参数放得进短信日志列；详情链接等其它参数保持不动。
     */
    private String clampReasonForSms(Map<String, Object> templateParams, String reason) {
        Map<String, Object> params = new HashMap<>(templateParams);
        params.put("reason", reason);
        int jsonLength = JsonUtils.toJsonString(params).length();
        if (jsonLength <= SMS_TEMPLATE_PARAM_MAX_LENGTH) {
            return reason;
        }
        int target = reason.length();
        String clamped = reason;
        while (jsonLength > SMS_TEMPLATE_PARAM_MAX_LENGTH && target > 0) {
            target = Math.max(target - (jsonLength - SMS_TEMPLATE_PARAM_MAX_LENGTH), 0);
            clamped = truncateMiddle(reason, target);
            params.put("reason", clamped);
            jsonLength = JsonUtils.toJsonString(params).length();
        }
        return clamped;
    }

    private static String truncateMiddle(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) {
            return value;
        }
        if (maxLength <= 0) {
            return "";
        }
        if (maxLength <= TRUNCATED_ELLIPSIS.length()) {
            return value.substring(0, maxLength);
        }
        int keep = maxLength - TRUNCATED_ELLIPSIS.length();
        int headLength = (keep + 1) / 2;
        int tailLength = keep - headLength;
        if (headLength > 0 && Character.isHighSurrogate(value.charAt(headLength - 1))) {
            headLength--;
        }
        int tailStart = value.length() - tailLength;
        if (tailLength > 0 && Character.isLowSurrogate(value.charAt(tailStart))) {
            tailStart++;
        }
        return value.substring(0, headLength) + TRUNCATED_ELLIPSIS + value.substring(tailStart);
    }

}
