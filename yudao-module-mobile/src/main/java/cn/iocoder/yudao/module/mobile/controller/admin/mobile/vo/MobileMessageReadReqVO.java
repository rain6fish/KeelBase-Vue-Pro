package cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Schema(description = "Mobile BFF - mark messages read Request VO")
@Data
public class MobileMessageReadReqVO {

    @Schema(description = "Message ids to mark read, as strings; at most 200")
    private List<String> ids;

    @Schema(description = "Mark every unread message of the current user read")
    private Boolean all;

}
