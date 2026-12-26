package cn.iocoder.yudao.module.mes.service.tm.tool;

import cn.hutool.core.collection.CollUtil;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.module.mes.controller.admin.tm.tool.vo.type.MesTmToolTypePageReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.tm.tool.vo.type.MesTmToolTypeSaveReqVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.tm.tool.MesTmToolTypeDO;
import cn.iocoder.yudao.module.mes.dal.mysql.tm.tool.MesTmToolTypeMapper;
import cn.iocoder.yudao.module.mes.service.md.workstation.MesMdWorkstationToolService;
import jakarta.annotation.Resource;
import com.mzt.logapi.context.LogRecordContext;
import com.mzt.logapi.starter.annotation.LogRecord;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import cn.hutool.core.util.ObjUtil;

import java.util.Collection;
import java.util.Collections;
import java.util.List;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.*;
import static cn.iocoder.yudao.module.mes.enums.LogRecordConstants.*;

/**
 * MES 工具类型 Service 实现类
 *
 * @author 芋道源码
 */
@Service
@Validated
public class MesTmToolTypeServiceImpl implements MesTmToolTypeService {

    @Resource
    private MesTmToolTypeMapper toolTypeMapper;

    @Resource
    @Lazy
    private MesTmToolService toolService;
    @Resource
    @Lazy
    private MesMdWorkstationToolService workstationToolService;

    @Override
    @LogRecord(type = MES_TM_TOOL_TYPE_TYPE, subType = MES_TM_TOOL_TYPE_CREATE_SUB_TYPE,
            bizNo = "{{#toolTypeId}}", success = MES_TM_TOOL_TYPE_CREATE_SUCCESS)
    public Long createToolType(MesTmToolTypeSaveReqVO createReqVO) {
        // 校验数据
        validateToolTypeSaveData(null, createReqVO);

        // 插入
        MesTmToolTypeDO toolType = BeanUtils.toBean(createReqVO, MesTmToolTypeDO.class);
        toolTypeMapper.insert(toolType);
        LogRecordContext.putVariable("toolTypeId", toolType.getId());
        return toolType.getId();
    }

    @Override
    @LogRecord(type = MES_TM_TOOL_TYPE_TYPE, subType = MES_TM_TOOL_TYPE_UPDATE_SUB_TYPE,
            bizNo = "{{#updateReqVO.id}}", success = MES_TM_TOOL_TYPE_UPDATE_SUCCESS)
    public void updateToolType(MesTmToolTypeSaveReqVO updateReqVO) {
        // 校验存在
        validateToolTypeExists(updateReqVO.getId());
        // 校验数据
        validateToolTypeSaveData(updateReqVO.getId(), updateReqVO);

        // 更新
        MesTmToolTypeDO updateObj = BeanUtils.toBean(updateReqVO, MesTmToolTypeDO.class);
        toolTypeMapper.updateById(updateObj);
    }

    private void validateToolTypeSaveData(Long id, MesTmToolTypeSaveReqVO saveReqVO) {
        // 校验编码唯一
        validateToolTypeCodeUnique(id, saveReqVO.getCode());
        // 校验名称唯一
        validateToolTypeNameUnique(id, saveReqVO.getName());
    }

    @Override
    @LogRecord(type = MES_TM_TOOL_TYPE_TYPE, subType = MES_TM_TOOL_TYPE_DELETE_SUB_TYPE,
            bizNo = "{{#id}}", success = MES_TM_TOOL_TYPE_DELETE_SUCCESS)
    public void deleteToolType(Long id) {
        // 校验存在
        validateToolTypeExists(id);
        // 校验是否被工具引用
        if (toolService.getToolCountByToolTypeId(id) > 0) {
            throw exception(TM_TOOL_TYPE_HAS_TOOL);
        }
        // 校验是否被工作站工装资源引用
        if (workstationToolService.getWorkstationToolCountByToolTypeId(id) > 0) {
            throw exception(TM_TOOL_TYPE_HAS_WORKSTATION_TOOL);
        }

        // 删除
        toolTypeMapper.deleteById(id);
    }

    @Override
    public void validateToolTypeExists(Long id) {
        if (toolTypeMapper.selectById(id) == null) {
            throw exception(TM_TOOL_TYPE_NOT_EXISTS);
        }
    }

    private void validateToolTypeCodeUnique(Long id, String code) {
        MesTmToolTypeDO toolType = toolTypeMapper.selectByCode(code);
        if (toolType == null) {
            return;
        }
        if (ObjUtil.notEqual(toolType.getId(), id)) {
            throw exception(TM_TOOL_TYPE_CODE_DUPLICATE);
        }
    }

    private void validateToolTypeNameUnique(Long id, String name) {
        MesTmToolTypeDO toolType = toolTypeMapper.selectByName(name);
        if (toolType == null) {
            return;
        }
        if (ObjUtil.notEqual(toolType.getId(), id)) {
            throw exception(TM_TOOL_TYPE_NAME_DUPLICATE);
        }
    }

    @Override
    public MesTmToolTypeDO getToolType(Long id) {
        return toolTypeMapper.selectById(id);
    }

    @Override
    public PageResult<MesTmToolTypeDO> getToolTypePage(MesTmToolTypePageReqVO pageReqVO) {
        return toolTypeMapper.selectPage(pageReqVO);
    }

    @Override
    public List<MesTmToolTypeDO> getToolTypeList() {
        return toolTypeMapper.selectList();
    }

    @Override
    public List<MesTmToolTypeDO> getToolTypeList(Collection<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return Collections.emptyList();
        }
        return toolTypeMapper.selectByIds(ids);
    }

}
