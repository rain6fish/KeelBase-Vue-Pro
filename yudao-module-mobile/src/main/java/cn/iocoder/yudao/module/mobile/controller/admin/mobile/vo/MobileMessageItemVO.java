package cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Schema(description = "Mobile BFF - in-app message item")
@Data
public class MobileMessageItemVO {

    @Schema(description = "Message id, as a string", requiredMode = Schema.RequiredMode.REQUIRED)
    private String id;

    @Schema(description = "Template code")
    private String templateCode;

    @Schema(description = "Sender nickname carried by the template")
    private String title;

    @Schema(description = "Rendered content")
    private String content;

    @Schema(description = "Whether the message has been read", requiredMode = Schema.RequiredMode.REQUIRED)
    private Boolean readStatus;

    @Schema(description = "Read time in ISO 8601 with offset")
    private String readTime;

    @Schema(description = "Creation time in ISO 8601 with offset", requiredMode = Schema.RequiredMode.REQUIRED)
    private String createTime;

}
