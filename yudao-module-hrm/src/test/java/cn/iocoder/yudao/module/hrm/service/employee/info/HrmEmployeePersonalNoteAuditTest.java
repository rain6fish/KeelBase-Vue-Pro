package cn.iocoder.yudao.module.hrm.service.employee.info;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.hrm.controller.admin.employee.vo.personalnote.HrmEmployeePersonalNoteCreateReqVO;
import cn.iocoder.yudao.module.hrm.dal.mysql.employee.info.HrmEmployeePersonalNoteMapper;
import cn.iocoder.yudao.module.hrm.service.employee.info.HrmEmployeeService;
import cn.iocoder.yudao.module.system.api.logger.OperateLogApiImpl;
import cn.iocoder.yudao.module.system.dal.dataobject.logger.OperateLogDO;
import cn.iocoder.yudao.module.system.dal.mysql.logger.OperateLogMapper;
import cn.iocoder.yudao.module.system.service.logger.OperateLogServiceImpl;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * HRM personal-note create audit behaviour test: reads the actual row in {@code system_operate_log} and
 * proves the note text never reaches the action.
 *
 * HRM 员工个人备忘创建端点的业务审计行为测试：读 {@code system_operate_log} 的实际行，
 * 并断言备忘正文不进入 action。
 */
@Import({HrmEmployeePersonalNoteServiceImpl.class, OperateLogServiceImpl.class, OperateLogApiImpl.class,
        YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true) // 测试切片没有 Boot 的 AopAutoConfiguration
public class HrmEmployeePersonalNoteAuditTest extends BaseDbUnitTest {

    private static final Long LOGIN_USER_ID = 1024L;
    private static final Long EMPLOYEE_ID = 100L;

    @Resource
    private HrmEmployeePersonalNoteService personalNoteService;

    @Resource
    private HrmEmployeePersonalNoteMapper personalNoteMapper;

    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private HrmEmployeeService employeeService;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testCreatePersonalNote_writesOneAuditRowWithoutContent() {
        // 准备登录用户：审计行的 user_id 取它
        LoginUser loginUser = new LoginUser();
        loginUser.setId(LOGIN_USER_ID);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());

        // 调用新增个人备忘
        HrmEmployeePersonalNoteCreateReqVO reqVO = new HrmEmployeePersonalNoteCreateReqVO()
                .setContent("SECRET-NOTE-CONTENT")
                .setReminderTime(LocalDateTime.of(2027, 2, 1, 9, 0));
        Long noteId = personalNoteService.createPersonalNote(EMPLOYEE_ID, reqVO);

        // 断言 system_operate_log 真的落了一行，biz_id 指向新备忘
        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals("HRM 员工个人备忘", row.getType());
        assertEquals("新增个人备忘", row.getSubType());
        assertEquals(noteId, row.getBizId());
        assertEquals(LOGIN_USER_ID, row.getUserId());
        assertTrue(row.getAction().contains("员工【100】"));
        // 备忘正文一律不进 action
        assertFalse(row.getAction().contains("SECRET-NOTE-CONTENT"));
    }

}
