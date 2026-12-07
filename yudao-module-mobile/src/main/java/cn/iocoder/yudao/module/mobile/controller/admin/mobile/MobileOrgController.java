package cn.iocoder.yudao.module.mobile.controller.admin.mobile;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo.MobileOrgSearchRespVO;
import cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo.MobileOrgTreeRespVO;
import cn.iocoder.yudao.module.mobile.service.org.MobileOrgService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@Tag(name = "Admin - Mobile BFF")
@RestController
@RequestMapping("/mobile/v1")
@Validated
public class MobileOrgController {

    @Resource
    private MobileOrgService mobileOrgService;

    @GetMapping("/org/tree")
    @Operation(summary = "Get the enabled department tree for the directory")
    public CommonResult<MobileOrgTreeRespVO> getDeptTree() {
        return success(mobileOrgService.getDeptTree());
    }

    @GetMapping("/org/search")
    @Operation(summary = "Search enabled users by nickname for the directory")
    @Parameter(name = "keyword", description = "Nickname keyword, 1-50 characters", required = true)
    @Parameter(name = "pageNo", description = "Page number, starting at 1", example = "1")
    @Parameter(name = "pageSize", description = "Page size, clamped by the server", example = "20")
    public CommonResult<MobileOrgSearchRespVO> searchUsers(
            @RequestParam("keyword") String keyword,
            @RequestParam(value = "pageNo", required = false) Integer pageNo,
            @RequestParam(value = "pageSize", required = false) Integer pageSize) {
        return success(mobileOrgService.searchUsers(keyword, pageNo, pageSize));
    }

}
