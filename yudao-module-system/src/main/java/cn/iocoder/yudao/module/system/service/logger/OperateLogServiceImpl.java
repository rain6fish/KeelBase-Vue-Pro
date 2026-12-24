package cn.iocoder.yudao.module.system.service.logger;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.framework.common.biz.system.logger.dto.OperateLogCreateReqDTO;
import cn.iocoder.yudao.module.system.api.logger.dto.OperateLogPageReqDTO;
import cn.iocoder.yudao.module.system.controller.admin.logger.vo.operatelog.OperateLogPageReqVO;
import cn.iocoder.yudao.module.system.dal.dataobject.logger.OperateLogDO;
import cn.iocoder.yudao.module.system.dal.mysql.logger.OperateLogMapper;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

/**
 * 操作日志 Service 实现类
 *
 * @author 芋道源码
 */
@Service
@Validated
@Slf4j
public class OperateLogServiceImpl implements OperateLogService {

    /**
     * Match the column widths of system_operate_log.
     * 与 system_operate_log 的列宽一致。
     */
    private static final int MAX_TRACE_ID_LENGTH = 64;
    private static final int MAX_TYPE_LENGTH = 50;
    private static final int MAX_REQUEST_METHOD_LENGTH = 16;
    private static final int MAX_USER_IP_LENGTH = 50;
    private static final int MAX_REQUEST_URL_LENGTH = 255;
    private static final int MAX_USER_AGENT_LENGTH = 512;
    private static final int MAX_TEXT_LENGTH = 2000;
    private static final String TRUNCATED_SUFFIX = "…（已截断）";

    @Resource
    private OperateLogMapper operateLogMapper;

    @Override
    public void createOperateLog(OperateLogCreateReqDTO createReqDTO) {
        OperateLogDO log = BeanUtils.toBean(createReqDTO, OperateLogDO.class);
        log.setTraceId(truncate(log.getTraceId(), MAX_TRACE_ID_LENGTH));
        log.setType(truncate(log.getType(), MAX_TYPE_LENGTH));
        log.setSubType(truncate(log.getSubType(), MAX_TYPE_LENGTH));
        log.setRequestMethod(truncate(log.getRequestMethod(), MAX_REQUEST_METHOD_LENGTH));
        log.setRequestUrl(truncate(log.getRequestUrl(), MAX_REQUEST_URL_LENGTH));
        log.setUserIp(truncate(log.getUserIp(), MAX_USER_IP_LENGTH));
        log.setUserAgent(truncate(log.getUserAgent(), MAX_USER_AGENT_LENGTH));
        log.setAction(truncate(log.getAction(), MAX_TEXT_LENGTH));
        log.setExtra(truncate(log.getExtra(), MAX_TEXT_LENGTH));
        operateLogMapper.insert(log);
    }

    private static String truncate(String text, int maxLength) {
        if (text == null || text.length() <= maxLength) {
            return text;
        }
        int end = maxLength - TRUNCATED_SUFFIX.length();
        if (Character.isHighSurrogate(text.charAt(end - 1))) {
            end--; // 不把代理对切成半个字符
        }
        return text.substring(0, end) + TRUNCATED_SUFFIX;
    }

    @Override
    public OperateLogDO getOperateLog(Long id) {
        return operateLogMapper.selectById(id);
    }

    @Override
    public PageResult<OperateLogDO> getOperateLogPage(OperateLogPageReqVO pageReqVO) {
        return operateLogMapper.selectPage(pageReqVO);
    }

    @Override
    public PageResult<OperateLogDO> getOperateLogPage(OperateLogPageReqDTO pageReqDTO) {
        return operateLogMapper.selectPage(pageReqDTO);
    }

}
