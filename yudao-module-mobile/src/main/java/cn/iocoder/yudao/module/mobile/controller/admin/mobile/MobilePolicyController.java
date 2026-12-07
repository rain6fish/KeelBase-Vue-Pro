package cn.iocoder.yudao.module.mobile.controller.admin.mobile;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo.MobilePolicyRespVO;
import cn.iocoder.yudao.module.mobile.service.policy.MobilePolicyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@Tag(name = "Admin - Mobile BFF")
@RestController
@RequestMapping("/mobile/v1")
@Validated
public class MobilePolicyController {

    @Resource
    private MobilePolicyService mobilePolicyService;

    @GetMapping("/app/policy")
    @Operation(summary = "Get the mobile app policy")
    public CommonResult<MobilePolicyRespVO> getPolicy() {
        return success(mobilePolicyService.getPolicy());
    }

}
