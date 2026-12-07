package cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Schema(description = "Mobile BFF - department tree node")
@Data
public class MobileOrgDeptVO {

    @Schema(description = "Department id, as a string", requiredMode = Schema.RequiredMode.REQUIRED)
    private String id;

    @Schema(description = "Parent department id, as a string; 0 for the root")
    private String parentId;

    @Schema(description = "Department name", requiredMode = Schema.RequiredMode.REQUIRED)
    private String name;

    @Schema(description = "Display order")
    private Integer sort;

    @Schema(description = "Leader user id, as a string")
    private String leaderUserId;

    @Schema(description = "Child departments", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<MobileOrgDeptVO> children;

}
