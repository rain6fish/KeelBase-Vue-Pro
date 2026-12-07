package cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Schema(description = "Mobile BFF - department tree Response VO")
@Data
public class MobileOrgTreeRespVO {

    @Schema(description = "Root departments", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<MobileOrgDeptVO> list;

    @Schema(description = "Whether the server capped the tree size", requiredMode = Schema.RequiredMode.REQUIRED)
    private Boolean truncated;

    @Schema(description = "Server time in ISO 8601 with offset", requiredMode = Schema.RequiredMode.REQUIRED)
    private String serverTime;

}
