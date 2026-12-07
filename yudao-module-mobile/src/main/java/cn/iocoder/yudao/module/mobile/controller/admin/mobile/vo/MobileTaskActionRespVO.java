package cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Schema(description = "Mobile BFF - task action Response VO")
@Data
public class MobileTaskActionRespVO {

    @Schema(description = "Task id, as a string", requiredMode = Schema.RequiredMode.REQUIRED)
    private String taskId;

    @Schema(description = "Process instance id, as a string", requiredMode = Schema.RequiredMode.REQUIRED)
    private String processInstanceId;

    @Schema(description = "Action that was accepted", requiredMode = Schema.RequiredMode.REQUIRED)
    private String action;

    @Schema(description = "Whether the server accepted the action", requiredMode = Schema.RequiredMode.REQUIRED)
    private Boolean accepted;

}
