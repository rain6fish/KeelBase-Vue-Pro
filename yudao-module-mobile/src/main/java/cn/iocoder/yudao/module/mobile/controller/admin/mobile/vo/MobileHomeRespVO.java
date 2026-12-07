package cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Schema(description = "Mobile BFF - home aggregation Response VO")
@Data
public class MobileHomeRespVO {

    @Schema(description = "Todo task count of the current user; null when that section degraded", example = "3")
    private Long todoCount;

    @Schema(description = "Unread in-app message count of the current user; null when that section degraded", example = "12")
    private Long unreadMessageCount;

    @Schema(description = "Sections that failed and were degraded", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<String> degraded;

    @Schema(description = "Server time in ISO 8601 with offset", requiredMode = Schema.RequiredMode.REQUIRED)
    private String serverTime;

}
