package cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Schema(description = "Mobile BFF - approval history item")
@Data
public class MobileApprovalHistoryItemVO {

    @Schema(description = "Task id, as a string")
    private String taskId;

    @Schema(description = "Approval node name")
    private String nodeName;

    @Schema(description = "Assignee user id, as a string")
    private String assigneeId;

    @Schema(description = "Assignee nickname")
    private String assigneeName;

    @Schema(description = "Owner user id, as a string")
    private String ownerId;

    @Schema(description = "Owner nickname")
    private String ownerName;

    @Schema(description = "Task status, see BpmTaskStatusEnum")
    private Integer status;

    @Schema(description = "Approval comment")
    private String reason;

    @Schema(description = "Attachment URLs")
    private List<String> attachments;

    @Schema(description = "Node start time in ISO 8601 with offset")
    private String startTime;

    @Schema(description = "Node end time in ISO 8601 with offset")
    private String endTime;

}
