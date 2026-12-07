package cn.iocoder.yudao.module.mobile.service.policy;

import cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo.MobilePolicyRespVO;

/**
 * Mobile app policy: minimum supported version, feature switches and server time.
 * 移动应用策略：最低支持版本、功能开关与服务端时间。
 */
public interface MobilePolicyService {

    MobilePolicyRespVO getPolicy();

}
