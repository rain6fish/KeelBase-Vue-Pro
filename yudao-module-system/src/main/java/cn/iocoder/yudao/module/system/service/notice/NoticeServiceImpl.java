package cn.iocoder.yudao.module.system.service.notice;

import cn.hutool.core.lang.Assert;
import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.framework.websocket.core.session.WebSocketSessionManager;
import cn.iocoder.yudao.module.infra.api.websocket.WebSocketSenderApi;
import cn.iocoder.yudao.module.system.controller.admin.notice.vo.NoticePageReqVO;
import cn.iocoder.yudao.module.system.controller.admin.notice.vo.NoticeSaveReqVO;
import cn.iocoder.yudao.module.system.dal.dataobject.notice.NoticeDO;
import cn.iocoder.yudao.module.system.dal.mysql.notice.NoticeMapper;
import com.google.common.annotations.VisibleForTesting;
import com.mzt.logapi.context.LogRecordContext;
import com.mzt.logapi.service.impl.DiffParseFunction;
import com.mzt.logapi.starter.annotation.LogRecord;
import jakarta.annotation.Resource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.system.enums.ErrorCodeConstants.NOTICE_NOT_FOUND;
import static cn.iocoder.yudao.module.system.enums.LogRecordConstants.*;

/**
 * 通知公告 Service 实现类
 *
 * @author 芋道源码
 */
@Service
public class NoticeServiceImpl implements NoticeService {

    @Resource
    private NoticeMapper noticeMapper;

    @Resource
    private WebSocketSenderApi webSocketSenderApi;

    @Autowired(required = false) // 由于 yudao.websocket.enable 配置项，可以关闭 WebSocket 的功能，所以这里只能不强制注入
    private WebSocketSessionManager webSocketSessionManager;

    @Override
    @LogRecord(type = SYSTEM_NOTICE_TYPE, subType = SYSTEM_NOTICE_CREATE_SUB_TYPE, bizNo = "{{#notice.id}}",
            success = SYSTEM_NOTICE_CREATE_SUCCESS)
    public Long createNotice(NoticeSaveReqVO createReqVO) {
        NoticeDO notice = BeanUtils.toBean(createReqVO, NoticeDO.class);
        noticeMapper.insert(notice);
        LogRecordContext.putVariable("notice", notice);
        return notice.getId();
    }

    @Override
    @LogRecord(type = SYSTEM_NOTICE_TYPE, subType = SYSTEM_NOTICE_UPDATE_SUB_TYPE, bizNo = "{{#updateReqVO.id}}",
            success = SYSTEM_NOTICE_UPDATE_SUCCESS)
    public void updateNotice(NoticeSaveReqVO updateReqVO) {
        // 校验是否存在
        NoticeDO notice = validateNoticeExists(updateReqVO.getId());
        // 更新通知公告
        NoticeDO updateObj = BeanUtils.toBean(updateReqVO, NoticeDO.class);
        noticeMapper.updateById(updateObj);
        LogRecordContext.putVariable(DiffParseFunction.OLD_OBJECT, BeanUtils.toBean(notice, NoticeSaveReqVO.class));
        LogRecordContext.putVariable("notice", notice);
    }

    @Override
    @LogRecord(type = SYSTEM_NOTICE_TYPE, subType = SYSTEM_NOTICE_DELETE_SUB_TYPE, bizNo = "{{#id}}",
            success = SYSTEM_NOTICE_DELETE_SUCCESS)
    public void deleteNotice(Long id) {
        // 校验是否存在
        NoticeDO notice = validateNoticeExists(id);
        // 删除通知公告
        noticeMapper.deleteById(id);
        LogRecordContext.putVariable("notice", notice);
    }

    @Override
    @LogRecord(type = SYSTEM_NOTICE_TYPE, subType = SYSTEM_NOTICE_DELETE_LIST_SUB_TYPE, bizNo = "{{#ids[0]}}",
            success = SYSTEM_NOTICE_DELETE_LIST_SUCCESS)
    public void deleteNoticeList(List<Long> ids) {
        noticeMapper.deleteByIds(ids);
    }

    @Override
    public PageResult<NoticeDO> getNoticePage(NoticePageReqVO reqVO) {
        return noticeMapper.selectPage(reqVO);
    }

    @Override
    public NoticeDO getNotice(Long id) {
        return noticeMapper.selectById(id);
    }

    @Override
    @LogRecord(type = SYSTEM_NOTICE_TYPE, subType = SYSTEM_NOTICE_PUSH_SUB_TYPE, bizNo = "{{#id}}",
            success = SYSTEM_NOTICE_PUSH_SUCCESS)
    public Integer pushNotice(Long id) {
        NoticeDO notice = getNotice(id);
        Assert.notNull(notice, "公告不能为空");
        // 接收范围：全部在线管理后台用户的会话；WebSocket 关闭时无从统计，记为 0
        int receiverCount = webSocketSessionManager == null ? 0
                : webSocketSessionManager.getSessionList(UserTypeEnum.ADMIN.getValue()).size();
        // 通过 websocket 推送给在线的用户
        webSocketSenderApi.sendObject(UserTypeEnum.ADMIN.getValue(), "notice-push", notice);
        LogRecordContext.putVariable("notice", notice);
        return receiverCount;
    }

    @VisibleForTesting
    public NoticeDO validateNoticeExists(Long id) {
        if (id == null) {
            return null;
        }
        NoticeDO notice = noticeMapper.selectById(id);
        if (notice == null) {
            throw exception(NOTICE_NOT_FOUND);
        }
        return notice;
    }

}
