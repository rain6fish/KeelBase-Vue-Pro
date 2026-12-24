package cn.iocoder.yudao.module.mobile.service.message;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.DigestUtil;
import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo.MobileMessageItemVO;
import cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo.MobileMessagePageRespVO;
import cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo.MobileMessageReadReqVO;
import cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo.MobileMessageReadRespVO;
import cn.iocoder.yudao.module.mobile.util.MobileIdempotencyStore;
import cn.iocoder.yudao.module.mobile.util.MobileTimeUtils;
import cn.iocoder.yudao.module.system.controller.admin.notify.vo.message.NotifyMessageMyPageReqVO;
import cn.iocoder.yudao.module.system.dal.dataobject.notify.NotifyMessageDO;
import cn.iocoder.yudao.module.system.service.notify.NotifyMessageService;
import com.mzt.logapi.starter.annotation.LogRecord;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.TreeSet;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.mobile.enums.ErrorCodeConstants.MESSAGE_ID_INVALID;
import static cn.iocoder.yudao.module.mobile.enums.ErrorCodeConstants.MESSAGE_READ_TARGET_INVALID;
import static cn.iocoder.yudao.module.mobile.enums.ErrorCodeConstants.MESSAGE_READ_TARGET_REQUIRED;
import static cn.iocoder.yudao.module.mobile.enums.LogRecordConstants.*;

@Service
public class MobileMessageServiceImpl implements MobileMessageService {

    private static final int DEFAULT_PAGE_SIZE = 20;
    private static final int MAX_PAGE_SIZE = 50;
    private static final int MAX_PAGE_NO = 10_000;
    private static final int MAX_READ_IDS = 200;

    private static final String IDEMPOTENCY_SCOPE = "message-read";

    @Resource
    private NotifyMessageService notifyMessageService;
    @Resource
    private MobileIdempotencyStore idempotencyStore;

    @Override
    public MobileMessagePageRespVO getMyMessages(Long userId, Integer pageNo, Integer pageSize, Boolean readStatus) {
        int safePageNo = pageNo == null || pageNo < 1 ? 1 : Math.min(pageNo, MAX_PAGE_NO);
        int safePageSize = pageSize == null || pageSize < 1 ? DEFAULT_PAGE_SIZE : Math.min(pageSize, MAX_PAGE_SIZE);

        NotifyMessageMyPageReqVO reqVO = new NotifyMessageMyPageReqVO();
        reqVO.setPageNo(safePageNo);
        reqVO.setPageSize(safePageSize);
        reqVO.setReadStatus(readStatus);
        PageResult<NotifyMessageDO> pageResult = notifyMessageService.getMyMyNotifyMessagePage(
                reqVO, userId, UserTypeEnum.ADMIN.getValue());

        List<MobileMessageItemVO> list = new ArrayList<>();
        if (pageResult.getList() != null) {
            for (NotifyMessageDO message : pageResult.getList()) {
                list.add(convert(message));
            }
        }
        MobileMessagePageRespVO resp = new MobileMessagePageRespVO();
        resp.setList(list);
        resp.setTotal(pageResult.getTotal());
        resp.setPageNo(safePageNo);
        resp.setPageSize(safePageSize);
        return resp;
    }

    @Override
    @LogRecord(type = MOBILE_MESSAGE_TYPE, subType = MOBILE_MESSAGE_MARK_READ_SUB_TYPE, bizNo = "{{#userId}}",
            success = MOBILE_MESSAGE_MARK_READ_SUCCESS)
    public MobileMessageReadRespVO markRead(Long userId, MobileMessageReadReqVO reqVO, String idempotencyKey) {
        String key = idempotencyStore.requireKey(idempotencyKey);
        // Refuse an oversized batch before the fingerprint builds anything from the list.
        // 在指纹用列表构造任何东西之前先拒绝超量批次。
        requireIdsWithinLimit(reqVO.getIds());
        String fingerprint = fingerprint(reqVO);
        return idempotencyStore.execute(IDEMPOTENCY_SCOPE, userId, key, fingerprint,
                MobileMessageReadRespVO.class, () -> {
                    boolean all = Boolean.TRUE.equals(reqVO.getAll());
                    List<Long> ids = parseIds(reqVO.getIds());
                    if (all && !ids.isEmpty()) {
                        throw exception(MESSAGE_READ_TARGET_INVALID);
                    }
                    if (!all && ids.isEmpty()) {
                        throw exception(MESSAGE_READ_TARGET_REQUIRED);
                    }
                    int updated = all
                            ? notifyMessageService.updateAllNotifyMessageRead(userId, UserTypeEnum.ADMIN.getValue())
                            : notifyMessageService.updateNotifyMessageRead(
                                    ids, userId, UserTypeEnum.ADMIN.getValue());
                    MobileMessageReadRespVO resp = new MobileMessageReadRespVO();
                    resp.setUpdated(updated);
                    resp.setAll(all);
                    return resp;
                });
    }

    private String fingerprint(MobileMessageReadReqVO reqVO) {
        // A set keeps an ids-only retry in a different order on the same fingerprint.
        // 用集合让「同一批 ids 但顺序不同」的重试仍落在同一指纹上。
        Map<String, Object> canonical = new TreeMap<>();
        canonical.put("all", Boolean.TRUE.equals(reqVO.getAll()));
        canonical.put("ids", reqVO.getIds() != null ? new TreeSet<>(reqVO.getIds()) : null);
        return DigestUtil.sha256Hex(JsonUtils.toJsonString(canonical));
    }

    private List<Long> parseIds(List<String> ids) {
        if (CollUtil.isEmpty(ids)) {
            return List.of();
        }
        requireIdsWithinLimit(ids);
        List<Long> result = new ArrayList<>(ids.size());
        for (String id : ids) {
            if (StrUtil.isBlank(id)) {
                throw exception(MESSAGE_ID_INVALID);
            }
            try {
                result.add(Long.valueOf(id));
            } catch (NumberFormatException ex) {
                throw exception(MESSAGE_ID_INVALID);
            }
        }
        return result;
    }

    private void requireIdsWithinLimit(List<String> ids) {
        if (ids != null && ids.size() > MAX_READ_IDS) {
            throw exception(MESSAGE_READ_TARGET_INVALID);
        }
    }

    private MobileMessageItemVO convert(NotifyMessageDO message) {
        MobileMessageItemVO item = new MobileMessageItemVO();
        item.setId(Objects.toString(message.getId(), null));
        item.setTemplateCode(message.getTemplateCode());
        item.setTitle(message.getTemplateNickname());
        item.setContent(message.getTemplateContent());
        item.setReadStatus(message.getReadStatus());
        item.setReadTime(MobileTimeUtils.toIsoOffset(message.getReadTime()));
        item.setCreateTime(MobileTimeUtils.toIsoOffset(message.getCreateTime()));
        return item;
    }

}
