package cn.iocoder.yudao.module.mobile.controller.admin.mobile;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo.MobileMessagePageRespVO;
import cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo.MobileMessageReadReqVO;
import cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo.MobileMessageReadRespVO;
import cn.iocoder.yudao.module.mobile.service.message.MobileMessageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;
import static cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils.getLoginUserId;

@Tag(name = "Admin - Mobile BFF")
@RestController
@RequestMapping("/mobile/v1")
@Validated
public class MobileMessageController {

    @Resource
    private MobileMessageService mobileMessageService;

    @GetMapping("/messages")
    @Operation(summary = "Get the current user's in-app message page")
    @Parameter(name = "pageNo", description = "Page number, starting at 1", example = "1")
    @Parameter(name = "pageSize", description = "Page size, clamped by the server", example = "20")
    @Parameter(name = "readStatus", description = "Filter by read status when present", example = "false")
    public CommonResult<MobileMessagePageRespVO> getMyMessages(
            @RequestParam(value = "pageNo", required = false) Integer pageNo,
            @RequestParam(value = "pageSize", required = false) Integer pageSize,
            @RequestParam(value = "readStatus", required = false) Boolean readStatus) {
        return success(mobileMessageService.getMyMessages(getLoginUserId(), pageNo, pageSize, readStatus));
    }

    @PostMapping("/messages/read")
    @Operation(summary = "Mark the current user's messages read")
    @Parameter(name = "Idempotency-Key", description = "Client-generated idempotency key", required = true)
    public CommonResult<MobileMessageReadRespVO> markRead(
            @Valid @RequestBody MobileMessageReadReqVO reqVO,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
        return success(mobileMessageService.markRead(getLoginUserId(), reqVO, idempotencyKey));
    }

}
