// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.module.system.service.logger;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.system.api.logger.OperateLogApiImpl;
import cn.iocoder.yudao.module.system.dal.dataobject.logger.OperateLogDO;
import cn.iocoder.yudao.module.system.dal.mysql.logger.OperateLogMapper;
import com.mzt.logapi.context.LogRecordContext;
import com.mzt.logapi.service.impl.DiffParseFunction;
import com.mzt.logapi.starter.annotation.DiffLogField;
import com.mzt.logapi.starter.annotation.LogRecord;
import jakarta.annotation.Resource;
import lombok.Data;
import lombok.experimental.Accessors;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Behaviour test for the whole audit chain when a {@code _DIFF} template renders past the column width:
 * the row must still land, with the action clamped to 2000 chars and marked as truncated.
 * {@code _DIFF} 模板渲染超过列宽时的整链行为测试：行仍必须落库，action 截到 2000 字符并带截断标记。
 *
 * <p>This exercises bizlog rendering → {@code LogRecordServiceImpl} → {@code OperateLogApiImpl} →
 * {@code OperateLogServiceImpl} truncation → insert, not a hand-built DTO. Without the clamp, H2 (like
 * PostgreSQL) rejects the value and the whole row disappears.
 * <p>本测试走 bizlog 渲染 → {@code LogRecordServiceImpl} → {@code OperateLogApiImpl} →
 * {@code OperateLogServiceImpl} 截断 → 落库，而不是手工构造 DTO。去掉截断时，H2（与 PostgreSQL 一样）
 * 会拒绝该值、整行消失。
 */
@Import({OperateLogServiceImpl.class, OperateLogApiImpl.class, YudaoOperateLogConfiguration.class,
        LongDiffAuditTruncationTest.DiffSubjectService.class})
@EnableAspectJAutoProxy(proxyTargetClass = true) // 测试切片没有 Boot 的 AopAutoConfiguration
public class LongDiffAuditTruncationTest extends BaseDbUnitTest {

    private static final Long LOGIN_USER_ID = 1024L;
    private static final int COLUMN_WIDTH = 2000;

    @Resource
    private DiffSubjectService diffSubjectService;
    @Resource
    private OperateLogMapper operateLogMapper;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testDiffOverColumnWidth_landsOneTruncatedRow() {
        mockLoginUser();
        // 1. 旧值 → 新值：名称 3000 字，_DIFF 渲染结果远超 2000
        DiffSubjectVO before = new DiffSubjectVO().setId(1L).setName("旧名称");

        // 2. 走真实的 @LogRecord + _DIFF 链路
        diffSubjectService.update(new DiffSubjectVO().setId(1L).setName("新".repeat(3000)), before);

        // 3. 行必须在，action 截到列宽并带标记，前缀与字段名保留
        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size(), "超长 _DIFF 仍必须落一行审计");
        OperateLogDO row = rows.get(0);
        assertEquals(1L, row.getBizId());
        assertEquals("测试对象", row.getType());
        assertEquals("更新测试对象", row.getSubType());
        assertEquals(COLUMN_WIDTH, row.getAction().length(), "action 必须截到列宽");
        assertTrue(row.getAction().startsWith("更新了测试对象"), "截断必须保留模板前缀: " + row.getAction());
        assertTrue(row.getAction().contains("【名称】"), "截断必须保留差异字段名: " + row.getAction());
        assertTrue(row.getAction().endsWith("…（已截断）"), "截断必须带标记: " + row.getAction());
    }

    private void mockLoginUser() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(LOGIN_USER_ID);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

    /**
     * A real {@code @LogRecord} method whose success template diffs the whole VO. It puts the old object
     * into the record context inside the method, exactly like the production services do.
     * 真实的 {@code @LogRecord} 方法，成功模板对整个 VO 做 diff；与前值注入一样，在方法体内放入旧对象。
     */
    public static class DiffSubjectService {

        @LogRecord(type = "测试对象", subType = "更新测试对象", bizNo = "{{#vo.id}}",
                success = "更新了测试对象: {_DIFF{#vo}}")
        public void update(DiffSubjectVO vo, DiffSubjectVO before) {
            LogRecordContext.putVariable(DiffParseFunction.OLD_OBJECT, before);
        }

    }

    @Data
    @Accessors(chain = true)
    public static class DiffSubjectVO {

        private Long id;

        @DiffLogField(name = "名称")
        private String name;

    }

}
