package cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Schema(description = "Mobile BFF - my messages page Response VO")
@Data
public class MobileMessagePageRespVO {

    @Schema(description = "Messages on this page", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<MobileMessageItemVO> list;

    @Schema(description = "Total number of matching messages", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long total;

    @Schema(description = "Current page number, starting at 1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer pageNo;

    @Schema(description = "Page size after the server-side clamp", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer pageSize;

}
