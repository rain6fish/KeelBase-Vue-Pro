package cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Schema(description = "Mobile BFF - mark messages read Response VO")
@Data
public class MobileMessageReadRespVO {

    @Schema(description = "Number of messages whose read status changed on this request", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer updated;

    @Schema(description = "Whether the request targeted every unread message", requiredMode = Schema.RequiredMode.REQUIRED)
    private Boolean all;

}
