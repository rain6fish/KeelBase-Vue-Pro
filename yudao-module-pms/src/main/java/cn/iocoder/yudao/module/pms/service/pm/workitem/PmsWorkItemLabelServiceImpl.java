package cn.iocoder.yudao.module.pms.service.pm.workitem;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.module.pms.controller.admin.pm.workitem.vo.label.PmsWorkItemLabelSaveReqVO;
import cn.iocoder.yudao.module.pms.dal.dataobject.pm.workitem.PmsWorkItemLabelDO;
import cn.iocoder.yudao.module.pms.dal.mysql.pm.workitem.PmsWorkItemLabelMapper;
import com.mzt.logapi.context.LogRecordContext;
import com.mzt.logapi.starter.annotation.LogRecord;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.pms.enums.ErrorCodeConstants.WORK_ITEM_LABELS_INVALID;
import static cn.iocoder.yudao.module.pms.enums.ErrorCodeConstants.WORK_ITEM_LABEL_NOT_EXISTS;
import static cn.iocoder.yudao.module.pms.enums.LogRecordConstants.*;

/**
 * PMS 工作项标签 Service 实现类
 *
 * @author 芋道源码
 */
@Service
@Validated
public class PmsWorkItemLabelServiceImpl implements PmsWorkItemLabelService {

    @Resource
    private PmsWorkItemLabelMapper labelMapper;

    @Override
    @LogRecord(type = PMS_WORK_ITEM_LABEL_TYPE, subType = PMS_WORK_ITEM_LABEL_CREATE_SUB_TYPE,
            bizNo = "{{#labelId}}", success = PMS_WORK_ITEM_LABEL_CREATE_SUCCESS)
    public Long createWorkItemLabel(PmsWorkItemLabelSaveReqVO saveReqVO) {
        PmsWorkItemLabelDO label = BeanUtils.toBean(saveReqVO, PmsWorkItemLabelDO.class)
                .setName(StrUtil.trim(saveReqVO.getName())).setColor(StrUtil.trim(saveReqVO.getColor()));
        labelMapper.insert(label);
        LogRecordContext.putVariable("labelId", label.getId());
        return label.getId();
    }

    @Override
    @LogRecord(type = PMS_WORK_ITEM_LABEL_TYPE, subType = PMS_WORK_ITEM_LABEL_UPDATE_SUB_TYPE,
            bizNo = "{{#saveReqVO.id}}", success = PMS_WORK_ITEM_LABEL_UPDATE_SUCCESS)
    public void updateWorkItemLabel(PmsWorkItemLabelSaveReqVO saveReqVO) {
        // 1. 校验标签存在
        validateLabelExists(saveReqVO.getId());

        // 2. 更新标签
        labelMapper.updateById(BeanUtils.toBean(saveReqVO, PmsWorkItemLabelDO.class)
                .setName(StrUtil.trim(saveReqVO.getName())).setColor(StrUtil.trim(saveReqVO.getColor())));
    }

    @Override
    @LogRecord(type = PMS_WORK_ITEM_LABEL_TYPE, subType = PMS_WORK_ITEM_LABEL_DELETE_SUB_TYPE,
            bizNo = "{{#id}}", success = PMS_WORK_ITEM_LABEL_DELETE_SUCCESS)
    public void deleteWorkItemLabel(Long id) {
        // 1. 校验标签存在
        validateLabelExists(id);

        // 2. 删除标签；工作项中的历史编号在展示时自动忽略
        labelMapper.deleteById(id);
    }

    @Override
    public List<PmsWorkItemLabelDO> getWorkItemLabelList(String name) {
        return labelMapper.selectListByName(name);
    }

    @Override
    public List<PmsWorkItemLabelDO> getWorkItemLabelList(Collection<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return Collections.emptyList();
        }
        return labelMapper.selectByIds(ids);
    }

    @Override
    public void validateWorkItemLabelIds(Collection<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return;
        }
        if (labelMapper.selectByIds(ids).size() != ids.size()) {
            throw exception(WORK_ITEM_LABELS_INVALID);
        }
    }

    /**
     * 校验工作项标签存在
     *
     * @param id 标签编号
     */
    private void validateLabelExists(Long id) {
        if (labelMapper.selectById(id) == null) {
            throw exception(WORK_ITEM_LABEL_NOT_EXISTS);
        }
    }

}
