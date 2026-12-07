package cn.iocoder.yudao.module.mobile.service.home;

import cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo.MobileHomeRespVO;

/**
 * Home aggregation for the current user. A failing section degrades on its own.
 * 当前登录人的首页聚合；单个分区失败时按分区降级，不拖垮整页。
 */
public interface MobileHomeService {

    MobileHomeRespVO getHome(Long userId);

}
