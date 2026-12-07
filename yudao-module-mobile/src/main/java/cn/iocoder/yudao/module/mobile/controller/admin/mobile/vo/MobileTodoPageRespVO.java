package cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Schema(description = "Mobile BFF - todo task page Response VO")
@Data
public class MobileTodoPageRespVO {

    @Schema(description = "Todo tasks on this page", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<MobileTodoItemVO> list;

    @Schema(description = "Total number of todo tasks", requiredMode = Schema.RequiredMode.REQUIRED, example = "12")
    private Long total;

    @Schema(description = "Current page number, starting at 1", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    private Integer pageNo;

    @Schema(description = "Page size after the server-side clamp", requiredMode = Schema.RequiredMode.REQUIRED, example = "20")
    private Integer pageSize;

}
