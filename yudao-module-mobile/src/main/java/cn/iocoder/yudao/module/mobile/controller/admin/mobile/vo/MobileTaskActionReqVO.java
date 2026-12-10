package cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Schema(description = "Mobile BFF - task action Request VO")
@Data
public class MobileTaskActionReqVO {

    @Schema(description = "Action: approve, reject or transfer", requiredMode = Schema.RequiredMode.REQUIRED, example = "approve")
    @NotEmpty(message = "审批动作不能为空")
    @Pattern(regexp = "approve|reject|transfer", message = "审批动作只能是 approve、reject 或 transfer")
    private String action;

    @Schema(description = "Approval comment")
    @Size(max = 2000, message = "审批理由最长 2000 个字符")
    private String reason;

    @Schema(description = "Signature image URL, required when the node asks for one")
    @Size(max = 2048, message = "签名图地址最长 2048 个字符")
    @Pattern(regexp = "^(https?://\\S+)?$", message = "签名图地址必须是以 http:// 或 https:// 开头的 URL")
    private String signPicUrl;

    @Schema(description = "Attachment URLs")
    @Size(max = 20, message = "附件最多 20 条")
    private List<@Size(max = 2048, message = "单个附件地址最长 2048 个字符") String> attachments;

    @Schema(description = "Dynamic form values for this node")
    @Size(max = 100, message = "表单变量最多 100 项")
    private Map<String, Object> variables;

    @Schema(description = "Next node assignees, keyed by node id; values are user ids as strings")
    @Size(max = 64, message = "下一节点最多 64 个")
    private Map<@Size(max = 64, message = "节点编号最长 64 个字符") String,
            @Size(max = 64, message = "每个节点最多 64 名审批人") List<@Size(max = 64, message = "审批人编号最长 64 个字符") String>> nextAssignees;

    @Schema(description = "Transfer target user id, as a string")
    @Size(max = 64, message = "转办目标用户编号最长 64 个字符")
    private String assigneeUserId;

}
