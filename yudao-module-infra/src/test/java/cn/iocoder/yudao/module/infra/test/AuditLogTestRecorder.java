package cn.iocoder.yudao.module.infra.test;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.biz.system.logger.OperateLogCommonApi;
import cn.iocoder.yudao.framework.common.biz.system.logger.dto.OperateLogCreateReqDTO;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;
import java.util.List;

/**
 * Audit-row recorder for infra unit tests. The infra module cannot depend on yudao-module-system
 * (system already depends on infra), so this test-only {@link OperateLogCommonApi} writes the same
 * columns into {@code system_operate_log} through JdbcTemplate instead of the system API.
 *
 * infra 单元测试用的审计行记录器：infra 不能依赖 yudao-module-system（system 已依赖 infra），
 * 因此这个测试专用的 {@link OperateLogCommonApi} 用 JdbcTemplate 把相同字段写入
 * {@code system_operate_log}，替代 system 的 API 实现。
 */
public class AuditLogTestRecorder implements OperateLogCommonApi {

    private final JdbcTemplate jdbcTemplate;

    public AuditLogTestRecorder(DataSource dataSource) {
        this.jdbcTemplate = new JdbcTemplate(dataSource);
    }

    @Override
    public void createOperateLog(OperateLogCreateReqDTO reqDTO) {
        jdbcTemplate.update("INSERT INTO system_operate_log (trace_id, user_id, user_type, type, sub_type, biz_id,"
                        + " action, extra, request_method, request_url, user_ip, user_agent, creator, updater, tenant_id)"
                        + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, '', '', 0)",
                StrUtil.nullToEmpty(reqDTO.getTraceId()), reqDTO.getUserId(), reqDTO.getUserType(),
                reqDTO.getType(), reqDTO.getSubType(), reqDTO.getBizId(), reqDTO.getAction(),
                StrUtil.nullToEmpty(reqDTO.getExtra()), StrUtil.nullToEmpty(reqDTO.getRequestMethod()),
                StrUtil.nullToEmpty(reqDTO.getRequestUrl()), StrUtil.nullToEmpty(reqDTO.getUserIp()),
                StrUtil.nullToEmpty(reqDTO.getUserAgent()));
    }

    public List<AuditRow> selectRows() {
        return jdbcTemplate.query("SELECT biz_id, user_id, user_type, type, sub_type, action"
                        + " FROM system_operate_log ORDER BY id",
                (rs, rowNum) -> new AuditRow(rs.getLong("biz_id"), rs.getLong("user_id"),
                        rs.getInt("user_type"), rs.getString("type"), rs.getString("sub_type"),
                        rs.getString("action")));
    }

    public record AuditRow(Long bizId, Long userId, Integer userType, String type,
                           String subType, String action) {
    }

}
