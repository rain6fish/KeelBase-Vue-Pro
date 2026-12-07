package cn.iocoder.yudao.module.mobile.controller.admin.mobile;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo.MobileHomeRespVO;
import cn.iocoder.yudao.module.mobile.service.home.MobileHomeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;
import static cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils.getLoginUserId;

@Tag(name = "Admin - Mobile BFF")
@RestController
@RequestMapping("/mobile/v1")
@Validated
public class MobileHomeController {

    @Resource
    private MobileHomeService mobileHomeService;

    @GetMapping("/home")
    @Operation(summary = "Get the home aggregation for the current user")
    public CommonResult<MobileHomeRespVO> getHome() {
        return success(mobileHomeService.getHome(getLoginUserId()));
    }

}
