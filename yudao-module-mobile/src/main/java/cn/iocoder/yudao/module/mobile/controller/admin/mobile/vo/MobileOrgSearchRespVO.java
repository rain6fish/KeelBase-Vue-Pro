package cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Schema(description = "Mobile BFF - directory search Response VO")
@Data
public class MobileOrgSearchRespVO {

    @Schema(description = "Users on this page", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<MobileOrgUserVO> list;

    @Schema(description = "Total number of matching users the server is willing to page through", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long total;

    @Schema(description = "Current page number, starting at 1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer pageNo;

    @Schema(description = "Page size after the server-side clamp", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer pageSize;

    @Schema(description = "Whether the server capped the matching set", requiredMode = Schema.RequiredMode.REQUIRED)
    private Boolean truncated;

    @Schema(description = "Server time in ISO 8601 with offset", requiredMode = Schema.RequiredMode.REQUIRED)
    private String serverTime;

}
