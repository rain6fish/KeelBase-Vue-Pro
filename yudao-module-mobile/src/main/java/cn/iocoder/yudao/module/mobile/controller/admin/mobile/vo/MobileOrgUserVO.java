package cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Schema(description = "Mobile BFF - directory user item")
@Data
public class MobileOrgUserVO {

    @Schema(description = "User id, as a string", requiredMode = Schema.RequiredMode.REQUIRED)
    private String userId;

    @Schema(description = "Nickname", requiredMode = Schema.RequiredMode.REQUIRED)
    private String nickname;

    @Schema(description = "Avatar URL")
    private String avatar;

    @Schema(description = "Department id, as a string")
    private String deptId;

    @Schema(description = "Department name")
    private String deptName;

    @Schema(description = "Mobile number, already masked by the server")
    private String mobile;

}
