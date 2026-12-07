package cn.iocoder.yudao.module.mobile.service.message;

import cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo.MobileMessagePageRespVO;
import cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo.MobileMessageReadReqVO;
import cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo.MobileMessageReadRespVO;

/**
 * In-app messages of the current user. Reads and writes delegate to the host's notify-message service, whose row
 * filter is the caller's user id; no business rule is copied here.
 * 当前登录人的站内信。读与写都委托宿主的站内信服务，行过滤条件是调用方用户编号；本模块不复制业务规则。
 */
public interface MobileMessageService {

    MobileMessagePageRespVO getMyMessages(Long userId, Integer pageNo, Integer pageSize, Boolean readStatus);

    MobileMessageReadRespVO markRead(Long userId, MobileMessageReadReqVO reqVO, String idempotencyKey);

}
