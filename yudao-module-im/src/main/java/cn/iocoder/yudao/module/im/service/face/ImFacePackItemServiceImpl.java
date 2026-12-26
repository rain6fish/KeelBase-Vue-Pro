package cn.iocoder.yudao.module.im.service.face;

import cn.hutool.core.collection.CollUtil;
import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.module.im.controller.admin.manager.face.vo.item.ImFacePackItemPageReqVO;
import cn.iocoder.yudao.module.im.controller.admin.manager.face.vo.item.ImFacePackItemSaveReqVO;
import cn.iocoder.yudao.module.im.dal.dataobject.face.ImFacePackItemDO;
import cn.iocoder.yudao.module.im.dal.mysql.face.ImFacePackItemMapper;
import jakarta.annotation.Resource;
import com.mzt.logapi.context.LogRecordContext;
import com.mzt.logapi.starter.annotation.LogRecord;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.util.Collection;
import java.util.Collections;
import java.util.List;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.im.enums.ErrorCodeConstants.FACE_PACK_ITEM_NOT_EXISTS;
import static cn.iocoder.yudao.module.im.enums.LogRecordConstants.*;

/**
 * IM 表情包项 Service 实现类
 *
 * @author 芋道源码
 */
@Service
@Validated
public class ImFacePackItemServiceImpl implements ImFacePackItemService {

    @Resource
    private ImFacePackItemMapper facePackItemMapper;
    @Resource
    private ImFacePackService facePackService;

    // ==================== 用户端 ====================

    @Override
    public List<ImFacePackItemDO> getEnabledItemListByPackIds(Collection<Long> packIds) {
        if (CollUtil.isEmpty(packIds)) {
            return Collections.emptyList();
        }
        return facePackItemMapper.selectListByPackIdsAndStatus(packIds, CommonStatusEnum.ENABLE.getStatus());
    }

    @Override
    public Long getFacePackItemCount(Long packId) {
        return facePackItemMapper.selectCountByPackId(packId);
    }

    @Override
    public Long getFacePackItemCount(Collection<Long> packIds) {
        if (CollUtil.isEmpty(packIds)) {
            return 0L;
        }
        return facePackItemMapper.selectCountByPackIds(packIds);
    }

    // ==================== 管理后台 ====================

    @Override
    public PageResult<ImFacePackItemDO> getFacePackItemPage(ImFacePackItemPageReqVO reqVO) {
        return facePackItemMapper.selectPage(reqVO);
    }

    @Override
    public ImFacePackItemDO getFacePackItem(Long id) {
        return facePackItemMapper.selectById(id);
    }

    @Override
    @LogRecord(type = IM_FACE_PACK_ITEM_TYPE, subType = IM_FACE_PACK_ITEM_CREATE_SUB_TYPE,
            bizNo = "{{#facePackItemId}}", success = IM_FACE_PACK_ITEM_CREATE_SUCCESS)
    public Long createFacePackItem(ImFacePackItemSaveReqVO reqVO) {
        // 1. 校验所属表情包存在
        facePackService.validateFacePackExists(reqVO.getPackId());

        // 2. 入库
        ImFacePackItemDO item = BeanUtils.toBean(reqVO, ImFacePackItemDO.class);
        facePackItemMapper.insert(item);
        LogRecordContext.putVariable("facePackItemId", item.getId());
        return item.getId();
    }

    @Override
    @LogRecord(type = IM_FACE_PACK_ITEM_TYPE, subType = IM_FACE_PACK_ITEM_UPDATE_SUB_TYPE,
            bizNo = "{{#updateReqVO.id}}", success = IM_FACE_PACK_ITEM_UPDATE_SUCCESS)
    public void updateFacePackItem(ImFacePackItemSaveReqVO reqVO) {
        // 1.1 校验存在
        validateFacePackItemExists(reqVO.getId());
        // 1.2 校验所属表情包存在
        facePackService.validateFacePackExists(reqVO.getPackId());

        // 2. 更新
        ImFacePackItemDO updateObj = BeanUtils.toBean(reqVO, ImFacePackItemDO.class);
        facePackItemMapper.updateById(updateObj);
    }

    @Override
    @LogRecord(type = IM_FACE_PACK_ITEM_TYPE, subType = IM_FACE_PACK_ITEM_DELETE_SUB_TYPE,
            bizNo = "{{#id}}", success = IM_FACE_PACK_ITEM_DELETE_SUCCESS)
    public void deleteFacePackItem(Long id) {
        // 1. 校验存在
        validateFacePackItemExists(id);

        // 2. 删除
        facePackItemMapper.deleteById(id);
    }

    @Override
    @LogRecord(type = IM_FACE_PACK_ITEM_TYPE, subType = IM_FACE_PACK_ITEM_DELETE_LIST_SUB_TYPE,
            bizNo = "0", success = IM_FACE_PACK_ITEM_DELETE_LIST_SUCCESS)
    public void deleteFacePackItemList(List<Long> ids) {
        LogRecordContext.putVariable("deleteCount", ids == null ? 0 : ids.size());
        if (CollUtil.isEmpty(ids)) {
            return;
        }
        facePackItemMapper.deleteByIds(ids);
    }

    private void validateFacePackItemExists(Long id) {
        if (facePackItemMapper.selectById(id) == null) {
            throw exception(FACE_PACK_ITEM_NOT_EXISTS);
        }
    }

}
