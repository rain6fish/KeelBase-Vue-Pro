package cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Schema(description = "Mobile BFF - todo task item")
@Data
public class MobileTodoItemVO {

    @Schema(description = "Task id, as a string", requiredMode = Schema.RequiredMode.REQUIRED, example = "2048")
    private String taskId;

    @Schema(description = "Task name", requiredMode = Schema.RequiredMode.REQUIRED)
    private String name;

    @Schema(description = "Process instance id, as a string", requiredMode = Schema.RequiredMode.REQUIRED, example = "4096")
    private String processInstanceId;

    @Schema(description = "Process definition id", requiredMode = Schema.RequiredMode.REQUIRED)
    private String processDefinitionId;

    @Schema(description = "Task definition key", requiredMode = Schema.RequiredMode.REQUIRED, example = "Activity_one")
    private String taskDefinitionKey;

    @Schema(description = "Task creation time in ISO 8601 with offset", requiredMode = Schema.RequiredMode.REQUIRED)
    private String createTime;

}
