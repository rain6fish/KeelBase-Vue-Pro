package cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Schema(description = "Mobile BFF - approval detail Response VO")
@Data
public class MobileApprovalDetailRespVO {

    @Schema(description = "Task id, as a string")
    private String taskId;

    @Schema(description = "Task name")
    private String name;

    @Schema(description = "Process instance id, as a string")
    private String processInstanceId;

    @Schema(description = "Process definition id")
    private String processDefinitionId;

    @Schema(description = "Task definition key")
    private String taskDefinitionKey;

    @Schema(description = "Task creation time in ISO 8601 with offset")
    private String createTime;

    @Schema(description = "Assignee user id, as a string")
    private String assigneeId;

    @Schema(description = "Owner user id, as a string")
    private String ownerId;

    @Schema(description = "Whether a signature is required")
    private Boolean signEnable;

    @Schema(description = "Whether a reason is required")
    private Boolean reasonRequire;

    @Schema(description = "Actions the client may offer; the server re-validates each one")
    private List<String> actions;

    @Schema(description = "Attachments on the current task")
    private List<String> attachments;

    @Schema(description = "Process instance summary")
    private ProcessInstance processInstance;

    @Schema(description = "Form schema subset and submitted values")
    private Form form;

    @Schema(description = "Approval history, flattened by activity node")
    private List<MobileApprovalHistoryItemVO> history;

    @Schema(description = "Server time in ISO 8601 with offset")
    private String serverTime;

    @Data
    @Schema(description = "Process instance summary")
    public static class ProcessInstance {

        @Schema(description = "Process instance id, as a string")
        private String id;

        @Schema(description = "Process instance name")
        private String name;

        @Schema(description = "Process instance status, see BpmProcessInstanceStatusEnum")
        private Integer status;

        @Schema(description = "Start time in ISO 8601 with offset")
        private String startTime;

        @Schema(description = "End time in ISO 8601 with offset")
        private String endTime;

        @Schema(description = "Business key")
        private String businessKey;

        @Schema(description = "Starter user id, as a string")
        private String startUserId;

        @Schema(description = "Starter nickname")
        private String startUserName;

    }

    @Data
    @Schema(description = "Form schema subset and submitted values")
    public static class Form {

        @Schema(description = "Form name")
        private String name;

        @Schema(description = "Field names visible to this node")
        private List<String> fields;

        @Schema(description = "Submitted form values")
        private Map<String, Object> variables;

        @Schema(description = "Field permissions, see BpmFormFieldPermissionEnum")
        private Map<String, String> permissions;

    }

}
