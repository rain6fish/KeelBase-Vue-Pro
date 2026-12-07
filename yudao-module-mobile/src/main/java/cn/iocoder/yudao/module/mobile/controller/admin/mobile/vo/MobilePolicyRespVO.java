package cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Map;

@Schema(description = "Mobile BFF - app policy Response VO")
@Data
public class MobilePolicyRespVO {

    @Schema(description = "Lowest client version the server still supports", requiredMode = Schema.RequiredMode.REQUIRED, example = "1.0.0")
    private String minSupportedVersion;

    @Schema(description = "Feature switches keyed by mobile feature", requiredMode = Schema.RequiredMode.REQUIRED)
    private Map<String, Boolean> features;

    @Schema(description = "Server time in ISO 8601 with offset", requiredMode = Schema.RequiredMode.REQUIRED)
    private String serverTime;

}
