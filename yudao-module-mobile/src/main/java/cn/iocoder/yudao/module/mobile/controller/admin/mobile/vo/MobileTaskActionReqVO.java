package cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Schema(description = "Mobile BFF - task action Request VO")
@Data
public class MobileTaskActionReqVO {

    @Schema(description = "Action: approve, reject or transfer", requiredMode = Schema.RequiredMode.REQUIRED, example = "approve")
    @NotEmpty(message = "审批动作不能为空")
    private String action;

    @Schema(description = "Approval comment")
    private String reason;

    @Schema(description = "Signature image URL, required when the node asks for one")
    private String signPicUrl;

    @Schema(description = "Attachment URLs")
    private List<String> attachments;

    @Schema(description = "Dynamic form values for this node")
    private Map<String, Object> variables;

    @Schema(description = "Next node assignees, keyed by node id; values are user ids as strings")
    private Map<String, List<String>> nextAssignees;

    @Schema(description = "Transfer target user id, as a string")
    private String assigneeUserId;

}
