package cn.iocoder.yudao.module.mobile.service.approval;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.DigestUtil;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.module.bpm.controller.admin.task.vo.instance.BpmApprovalDetailReqVO;
import cn.iocoder.yudao.module.bpm.controller.admin.task.vo.instance.BpmApprovalDetailRespVO;
import cn.iocoder.yudao.module.bpm.controller.admin.task.vo.instance.BpmProcessInstanceRespVO;
import cn.iocoder.yudao.module.bpm.controller.admin.task.vo.task.BpmTaskApproveReqVO;
import cn.iocoder.yudao.module.bpm.controller.admin.task.vo.task.BpmTaskPageReqVO;
import cn.iocoder.yudao.module.bpm.controller.admin.task.vo.task.BpmTaskRejectReqVO;
import cn.iocoder.yudao.module.bpm.controller.admin.task.vo.task.BpmTaskRespVO;
import cn.iocoder.yudao.module.bpm.controller.admin.task.vo.task.BpmTaskTransferReqVO;
import cn.iocoder.yudao.module.bpm.enums.task.BpmAttachmentTypeEnum;
import cn.iocoder.yudao.module.bpm.service.task.BpmProcessInstanceService;
import cn.iocoder.yudao.module.bpm.service.task.BpmTaskService;
import cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo.MobileApprovalDetailRespVO;
import cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo.MobileApprovalHistoryItemVO;
import cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo.MobileTaskActionReqVO;
import cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo.MobileTaskActionRespVO;
import cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo.MobileTodoItemVO;
import cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo.MobileTodoPageRespVO;
import cn.iocoder.yudao.module.mobile.util.MobileIdempotencyStore;
import cn.iocoder.yudao.module.mobile.util.MobileTimeUtils;
import jakarta.annotation.Resource;
import lombok.Data;
import org.flowable.engine.task.Attachment;
import org.flowable.task.api.Task;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Pattern;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.mobile.enums.ErrorCodeConstants.APPROVAL_ACTION_REASON_REQUIRED;
import static cn.iocoder.yudao.module.mobile.enums.ErrorCodeConstants.APPROVAL_ACTION_UNSUPPORTED;
import static cn.iocoder.yudao.module.mobile.enums.ErrorCodeConstants.APPROVAL_ARGUMENT_INVALID;
import static cn.iocoder.yudao.module.mobile.enums.ErrorCodeConstants.APPROVAL_TASK_NOT_FOUND;
import static cn.iocoder.yudao.module.mobile.enums.ErrorCodeConstants.IDEMPOTENCY_KEY_INVALID;
import static cn.iocoder.yudao.module.mobile.enums.ErrorCodeConstants.IDEMPOTENCY_KEY_MISSING;
import static cn.iocoder.yudao.module.mobile.enums.ErrorCodeConstants.IDEMPOTENCY_KEY_REUSED;
import static cn.iocoder.yudao.module.mobile.enums.ErrorCodeConstants.IDEMPOTENCY_REQUEST_IN_PROGRESS;

@Service
public class MobileApprovalServiceImpl implements MobileApprovalService {

    private static final int DEFAULT_PAGE_SIZE = 20;
    private static final int MAX_PAGE_SIZE = 50;

    private static final String ACTION_APPROVE = "approve";
    private static final String ACTION_REJECT = "reject";
    private static final String ACTION_TRANSFER = "transfer";
    private static final List<String> ACTIONS = List.of(ACTION_APPROVE, ACTION_REJECT, ACTION_TRANSFER);

    private static final String IDEMPOTENCY_SCOPE = "approval-action";
    private static final Pattern IDEMPOTENCY_KEY_PATTERN = Pattern.compile("[A-Za-z0-9._-]{1,128}");

    @Resource
    private BpmTaskService bpmTaskService;
    @Resource
    private BpmProcessInstanceService bpmProcessInstanceService;
    @Resource
    private MobileIdempotencyStore idempotencyStore;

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

    @Override
    public MobileApprovalDetailRespVO getDetail(Long userId, String taskId) {
        BpmTaskRespVO todoTask = bpmTaskService.getTodoTask(userId, taskId, null);
        if (todoTask == null) {
            throw exception(APPROVAL_TASK_NOT_FOUND);
        }
        BpmApprovalDetailReqVO reqVO = new BpmApprovalDetailReqVO();
        reqVO.setProcessInstanceId(todoTask.getProcessInstanceId());
        reqVO.setTaskId(todoTask.getId());
        BpmApprovalDetailRespVO detail = bpmProcessInstanceService.getApprovalDetail(userId, reqVO);
        if (detail.getTodoTask() == null) {
            // The task was completed or reassigned between the two reads.
            // 两次读取之间任务已办结或转走。
            throw exception(APPROVAL_TASK_NOT_FOUND);
        }
        return toDetailResp(todoTask, detail);
    }

    @Override
    public MobileTaskActionRespVO executeAction(Long userId, String taskId, MobileTaskActionReqVO reqVO,
                                                String idempotencyKey) {
        String key = requireIdempotencyKey(idempotencyKey);
        String fingerprint = fingerprint(taskId, reqVO);
        String redisKey = idempotencyStore.buildKey(IDEMPOTENCY_SCOPE, userId, key);

        String stored = idempotencyStore.get(redisKey);
        if (stored != null) {
            return replay(stored, fingerprint);
        }
        if (!idempotencyStore.tryBegin(redisKey)) {
            stored = idempotencyStore.get(redisKey);
            if (stored != null) {
                return replay(stored, fingerprint);
            }
            throw exception(IDEMPOTENCY_REQUEST_IN_PROGRESS);
        }
        try {
            BpmTaskRespVO todoTask = bpmTaskService.getTodoTask(userId, taskId, null);
            if (todoTask == null) {
                throw exception(APPROVAL_TASK_NOT_FOUND);
            }
            dispatch(userId, taskId, reqVO);
            MobileTaskActionRespVO resp = new MobileTaskActionRespVO();
            resp.setTaskId(taskId);
            resp.setProcessInstanceId(todoTask.getProcessInstanceId());
            resp.setAction(reqVO.getAction());
            resp.setAccepted(true);
            idempotencyStore.store(redisKey, JsonUtils.toJsonString(new IdempotencyRecord(fingerprint, resp)));
            return resp;
        } catch (RuntimeException ex) {
            idempotencyStore.delete(redisKey);
            throw ex;
        }
    }

    private MobileTaskActionRespVO replay(String stored, String fingerprint) {
        if (MobileIdempotencyStore.isProcessing(stored)) {
            throw exception(IDEMPOTENCY_REQUEST_IN_PROGRESS);
        }
        IdempotencyRecord record = JsonUtils.parseObject(stored, IdempotencyRecord.class);
        if (record == null || !fingerprint.equals(record.getFingerprint())) {
            throw exception(IDEMPOTENCY_KEY_REUSED);
        }
        return record.getResponse();
    }

    private String requireIdempotencyKey(String idempotencyKey) {
        if (StrUtil.isEmpty(idempotencyKey)) {
            throw exception(IDEMPOTENCY_KEY_MISSING);
        }
        if (!IDEMPOTENCY_KEY_PATTERN.matcher(idempotencyKey).matches()) {
            throw exception(IDEMPOTENCY_KEY_INVALID);
        }
        return idempotencyKey;
    }

    private String fingerprint(String taskId, MobileTaskActionReqVO reqVO) {
        // Sorted keys keep a retry with the same values but a different JSON key order on the same fingerprint.
        // 排序后的键让「值相同、JSON 键序不同」的重试仍落在同一指纹上。
        Map<String, Object> canonical = new TreeMap<>();
        canonical.put("taskId", taskId);
        canonical.put("action", reqVO.getAction());
        canonical.put("reason", reqVO.getReason());
        canonical.put("signPicUrl", reqVO.getSignPicUrl());
        canonical.put("attachments", reqVO.getAttachments());
        canonical.put("variables", reqVO.getVariables() != null ? new TreeMap<>(reqVO.getVariables()) : null);
        canonical.put("nextAssignees", reqVO.getNextAssignees() != null
                ? new TreeMap<>(reqVO.getNextAssignees()) : null);
        canonical.put("assigneeUserId", reqVO.getAssigneeUserId());
        return DigestUtil.sha256Hex(JsonUtils.toJsonString(canonical));
    }

    private void dispatch(Long userId, String taskId, MobileTaskActionReqVO reqVO) {
        String action = reqVO.getAction();
        if (ACTION_APPROVE.equals(action)) {
            BpmTaskApproveReqVO approveReqVO = new BpmTaskApproveReqVO();
            approveReqVO.setId(taskId);
            approveReqVO.setReason(reqVO.getReason());
            approveReqVO.setSignPicUrl(reqVO.getSignPicUrl());
            approveReqVO.setAttachments(reqVO.getAttachments());
            approveReqVO.setVariables(reqVO.getVariables());
            approveReqVO.setNextAssignees(parseNextAssignees(reqVO.getNextAssignees()));
            bpmTaskService.approveTask(userId, approveReqVO);
            return;
        }
        if (ACTION_REJECT.equals(action)) {
            requireReason(reqVO.getReason());
            BpmTaskRejectReqVO rejectReqVO = new BpmTaskRejectReqVO();
            rejectReqVO.setId(taskId);
            rejectReqVO.setReason(reqVO.getReason());
            rejectReqVO.setAttachments(reqVO.getAttachments());
            bpmTaskService.rejectTask(userId, rejectReqVO);
            return;
        }
        if (ACTION_TRANSFER.equals(action)) {
            requireReason(reqVO.getReason());
            BpmTaskTransferReqVO transferReqVO = new BpmTaskTransferReqVO();
            transferReqVO.setId(taskId);
            transferReqVO.setAssigneeUserId(parseUserId(reqVO.getAssigneeUserId()));
            transferReqVO.setReason(reqVO.getReason());
            bpmTaskService.transferTask(userId, transferReqVO);
            return;
        }
        throw exception(APPROVAL_ACTION_UNSUPPORTED);
    }

    private void requireReason(String reason) {
        if (StrUtil.isEmpty(reason)) {
            throw exception(APPROVAL_ACTION_REASON_REQUIRED);
        }
    }

    private Map<String, List<Long>> parseNextAssignees(Map<String, List<String>> source) {
        if (source == null) {
            return null;
        }
        Map<String, List<Long>> result = new LinkedHashMap<>();
        source.forEach((nodeId, userIds) -> {
            if (userIds == null) {
                result.put(nodeId, null);
                return;
            }
            List<Long> parsed = new ArrayList<>(userIds.size());
            for (String userId : userIds) {
                parsed.add(parseUserId(userId));
            }
            result.put(nodeId, parsed);
        });
        return result;
    }

    private Long parseUserId(String value) {
        if (StrUtil.isEmpty(value)) {
            throw exception(APPROVAL_ARGUMENT_INVALID);
        }
        try {
            return Long.valueOf(value);
        } catch (NumberFormatException ex) {
            throw exception(APPROVAL_ARGUMENT_INVALID);
        }
    }

    private MobileApprovalDetailRespVO toDetailResp(BpmTaskRespVO todoTask, BpmApprovalDetailRespVO detail) {
        MobileApprovalDetailRespVO resp = new MobileApprovalDetailRespVO();
        resp.setTaskId(todoTask.getId());
        resp.setName(todoTask.getName());
        resp.setProcessInstanceId(todoTask.getProcessInstanceId());
        resp.setProcessDefinitionId(detail.getProcessDefinition() != null
                ? detail.getProcessDefinition().getId() : null);
        resp.setTaskDefinitionKey(todoTask.getTaskDefinitionKey());
        resp.setCreateTime(MobileTimeUtils.toIsoOffset(todoTask.getCreateTime()));
        resp.setAssigneeId(Objects.toString(todoTask.getAssignee(), null));
        resp.setOwnerId(Objects.toString(todoTask.getOwner(), null));
        resp.setSignEnable(todoTask.getSignEnable());
        resp.setReasonRequire(todoTask.getReasonRequire());
        resp.setActions(ACTIONS);
        resp.setAttachments(currentTaskAttachments(todoTask));

        BpmProcessInstanceRespVO processInstance = detail.getProcessInstance();
        if (processInstance != null) {
            MobileApprovalDetailRespVO.ProcessInstance instance = new MobileApprovalDetailRespVO.ProcessInstance();
            instance.setId(processInstance.getId());
            instance.setName(processInstance.getName());
            instance.setStatus(processInstance.getStatus());
            instance.setStartTime(MobileTimeUtils.toIsoOffset(processInstance.getStartTime()));
            instance.setEndTime(MobileTimeUtils.toIsoOffset(processInstance.getEndTime()));
            instance.setBusinessKey(processInstance.getBusinessKey());
            if (processInstance.getStartUser() != null) {
                instance.setStartUserId(Objects.toString(processInstance.getStartUser().getId(), null));
                instance.setStartUserName(processInstance.getStartUser().getNickname());
            }
            resp.setProcessInstance(instance);

            MobileApprovalDetailRespVO.Form form = new MobileApprovalDetailRespVO.Form();
            form.setName(todoTask.getFormName());
            form.setFields(todoTask.getFormFields());
            form.setVariables(formVariables(processInstance.getFormVariables(), todoTask.getFormFields()));
            form.setPermissions(detail.getFormFieldsPermission());
            resp.setForm(form);
        }

        resp.setHistory(history(detail));
        resp.setServerTime(MobileTimeUtils.now());
        return resp;
    }

    // Keep only the form's declared fields, so engine-internal variables never reach the phone.
    // 只保留表单声明的字段，避免引擎内部变量下发到手机。
    private Map<String, Object> formVariables(Map<String, Object> variables, List<String> fields) {
        if (variables == null || CollUtil.isEmpty(fields)) {
            return variables;
        }
        Map<String, Object> trimmed = new LinkedHashMap<>();
        for (String field : fields) {
            if (variables.containsKey(field)) {
                trimmed.put(field, variables.get(field));
            }
        }
        return trimmed;
    }

    private List<String> currentTaskAttachments(BpmTaskRespVO todoTask) {
        List<Attachment> attachments = bpmTaskService.getAttachments(todoTask.getProcessInstanceId(),
                Set.of(todoTask.getId()), BpmAttachmentTypeEnum.TASK_ATTACHMENT);
        if (CollUtil.isEmpty(attachments)) {
            return new ArrayList<>();
        }
        List<String> urls = new ArrayList<>(attachments.size());
        for (Attachment attachment : attachments) {
            urls.add(attachment.getUrl());
        }
        return urls;
    }

    private List<MobileApprovalHistoryItemVO> history(BpmApprovalDetailRespVO detail) {
        List<MobileApprovalHistoryItemVO> history = new ArrayList<>();
        if (CollUtil.isEmpty(detail.getActivityNodes())) {
            return history;
        }
        for (BpmApprovalDetailRespVO.ActivityNode node : detail.getActivityNodes()) {
            if (CollUtil.isEmpty(node.getTasks())) {
                continue;
            }
            for (BpmApprovalDetailRespVO.ActivityNodeTask task : node.getTasks()) {
                MobileApprovalHistoryItemVO item = new MobileApprovalHistoryItemVO();
                item.setTaskId(task.getId());
                item.setNodeName(node.getName());
                item.setAssigneeId(Objects.toString(task.getAssignee(), null));
                item.setAssigneeName(task.getAssigneeUser() != null ? task.getAssigneeUser().getNickname() : null);
                item.setOwnerId(Objects.toString(task.getOwner(), null));
                item.setOwnerName(task.getOwnerUser() != null ? task.getOwnerUser().getNickname() : null);
                item.setStatus(task.getStatus());
                item.setReason(task.getReason());
                item.setAttachments(task.getAttachments());
                item.setStartTime(MobileTimeUtils.toIsoOffset(node.getStartTime()));
                item.setEndTime(MobileTimeUtils.toIsoOffset(node.getEndTime()));
                history.add(item);
            }
        }
        return history;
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

    @Data
    public static class IdempotencyRecord {

        private String fingerprint;
        private MobileTaskActionRespVO response;

        public IdempotencyRecord() {
        }

        public IdempotencyRecord(String fingerprint, MobileTaskActionRespVO response) {
            this.fingerprint = fingerprint;
            this.response = response;
        }

    }

}
