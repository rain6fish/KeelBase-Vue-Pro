package cn.iocoder.yudao.module.bpm.service.definition;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.bpm.controller.admin.definition.vo.category.BpmCategorySaveReqVO;
import cn.iocoder.yudao.module.bpm.controller.admin.definition.vo.form.BpmFormSaveReqVO;
import cn.iocoder.yudao.module.bpm.controller.admin.definition.vo.group.BpmUserGroupSaveReqVO;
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

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;

/**
 * bpm 流程分类、表单与用户组十条写接口的业务审计行为测试：断言 {@code system_operate_log} 真落行。
 *
 * Audit behaviour test for the ten bpm category, form and user-group writes:
 * asserts real rows in system_operate_log.
 */
@Import({BpmCategoryServiceImpl.class, BpmFormServiceImpl.class, BpmUserGroupServiceImpl.class,
        OperateLogServiceImpl.class, OperateLogApiImpl.class, YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true)
public class BpmConfigAuditTest extends BaseDbUnitTest {

    @Resource
    private BpmCategoryServiceImpl categoryService;
    @Resource
    private BpmFormServiceImpl formService;
    @Resource
    private BpmUserGroupServiceImpl userGroupService;

    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private BpmModelService modelService;

    @org.junit.jupiter.api.BeforeEach
    public void stubModelCount() {
        // 分类删除会先查「该分类是否被流程模型使用」
        lenient().when(modelService.getModelCountByCategory(any())).thenReturn(0L);
    }

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testCategoryLifecycle_writesThreeRows() {
        mockLoginUser();

        Long id = categoryService.createCategory(category("cat-a", "code-a"));
        categoryService.updateCategory(category("cat-b", "code-a").setId(id));
        categoryService.deleteCategory(id);

        List<OperateLogDO> rows = operateLogMapper.selectList(null).stream()
                .filter(row -> row.getSubType() != null && row.getSubType().contains("分类")).toList();
        assertEquals(3, rows.size());
        assertEquals(Set.of("创建流程分类", "更新流程分类", "删除流程分类"),
                rows.stream().map(OperateLogDO::getSubType).collect(Collectors.toSet()));
        assertTrue(rows.stream().allMatch(row -> id.equals(row.getBizId())));
        assertTrue(rows.stream().anyMatch(row -> row.getAction().contains("cat-b")));
        assertNull(categoryService.getCategory(id));
    }

    @Test
    public void testCategorySortBatch_writesOneRowAnchoredOnFirstId() {
        mockLoginUser();
        Long id1 = categoryService.createCategory(category("cat-1", "code-1"));
        Long id2 = categoryService.createCategory(category("cat-2", "code-2"));

        categoryService.updateCategorySortBatch(List.of(id1, id2));

        List<OperateLogDO> rows = operateLogMapper.selectList(null).stream()
                .filter(row -> "批量更新流程分类排序".equals(row.getSubType())).toList();
        assertEquals(1, rows.size());
        assertEquals(id1, rows.get(0).getBizId());
        assertTrue(rows.get(0).getAction().contains("2"), "action 应含数量: " + rows.get(0).getAction());
    }

    @Test
    public void testFormLifecycle_writesThreeRows() {
        mockLoginUser();

        Long id = formService.createForm(form("form-a"));
        formService.updateForm(form("form-b").setId(id));
        formService.deleteForm(id);

        List<OperateLogDO> rows = operateLogMapper.selectList(null).stream()
                .filter(row -> row.getSubType() != null && row.getSubType().contains("表单")).toList();
        assertEquals(3, rows.size());
        assertEquals(Set.of("创建流程表单", "更新流程表单", "删除流程表单"),
                rows.stream().map(OperateLogDO::getSubType).collect(Collectors.toSet()));
        assertTrue(rows.stream().allMatch(row -> id.equals(row.getBizId())));
        assertTrue(rows.stream().anyMatch(row -> row.getAction().contains("form-b")));
        assertNull(formService.getForm(id));
    }

    @Test
    public void testUserGroupLifecycle_writesThreeRows() {
        mockLoginUser();

        Long id = userGroupService.createUserGroup(group("group-a"));
        userGroupService.updateUserGroup(group("group-b").setId(id));
        userGroupService.deleteUserGroup(id);

        List<OperateLogDO> rows = operateLogMapper.selectList(null).stream()
                .filter(row -> row.getSubType() != null && row.getSubType().contains("用户组")).toList();
        assertEquals(3, rows.size());
        assertEquals(Set.of("创建用户组", "更新用户组", "删除用户组"),
                rows.stream().map(OperateLogDO::getSubType).collect(Collectors.toSet()));
        assertTrue(rows.stream().allMatch(row -> id.equals(row.getBizId())));
        assertTrue(rows.stream().anyMatch(row -> row.getAction().contains("group-b")));
        assertNull(userGroupService.getUserGroup(id));
    }

    private static BpmCategorySaveReqVO category(String name, String code) {
        return new BpmCategorySaveReqVO().setName(name).setCode(code).setDescription("d").setStatus(0).setSort(0);
    }

    private static BpmFormSaveReqVO form(String name) {
        return new BpmFormSaveReqVO().setName(name).setStatus(0).setConf("{}")
                .setFields(Collections.emptyList());
    }

    private static BpmUserGroupSaveReqVO group(String name) {
        return new BpmUserGroupSaveReqVO().setName(name).setDescription("d").setStatus(0)
                .setUserIds(Collections.emptySet());
    }

    private static void mockLoginUser() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(1024L);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
