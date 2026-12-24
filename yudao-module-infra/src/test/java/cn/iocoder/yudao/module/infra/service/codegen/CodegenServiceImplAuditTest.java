package cn.iocoder.yudao.module.infra.service.codegen;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.infra.controller.admin.codegen.vo.CodegenCreateListReqVO;
import cn.iocoder.yudao.module.infra.controller.admin.codegen.vo.CodegenUpdateReqVO;
import cn.iocoder.yudao.module.infra.controller.admin.codegen.vo.table.CodegenTableSaveReqVO;
import cn.iocoder.yudao.module.infra.dal.dataobject.codegen.CodegenColumnDO;
import cn.iocoder.yudao.module.infra.dal.dataobject.codegen.CodegenTableDO;
import cn.iocoder.yudao.module.infra.dal.mysql.codegen.CodegenTableMapper;
import cn.iocoder.yudao.module.infra.framework.codegen.config.CodegenProperties;
import cn.iocoder.yudao.module.infra.service.codegen.inner.CodegenBuilder;
import cn.iocoder.yudao.module.infra.service.codegen.inner.CodegenEngine;
import cn.iocoder.yudao.module.infra.service.db.DataSourceConfigService;
import cn.iocoder.yudao.module.infra.service.db.DatabaseTableService;
import cn.iocoder.yudao.module.infra.test.AuditLogTestRecorder;
import com.baomidou.mybatisplus.generator.config.po.TableField;
import com.baomidou.mybatisplus.generator.config.po.TableInfo;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.ArrayList;
import java.util.List;

import static cn.iocoder.yudao.framework.test.core.util.RandomUtils.randomPojo;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Audit behaviour test for the codegen write endpoints: asserts real rows in {@code system_operate_log}
 * and that create/sync only record the data source or table id, never the table structure.
 *
 * 代码生成写接口的业务审计行为测试：断言 {@code system_operate_log} 真落行，
 * 导入与同步只记数据源/表编号，不记表结构内容。
 */
@Import({CodegenServiceImpl.class, AuditLogTestRecorder.class, YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true)
public class CodegenServiceImplAuditTest extends BaseDbUnitTest {

    @Resource
    private CodegenServiceImpl codegenService;

    @Resource
    private CodegenTableMapper codegenTableMapper;

    @Resource
    private AuditLogTestRecorder auditRecorder;

    @MockitoBean
    private DatabaseTableService databaseTableService;
    @MockitoBean
    private DataSourceConfigService dataSourceConfigService;
    @MockitoBean
    private CodegenBuilder codegenBuilder;
    @MockitoBean
    private CodegenEngine codegenEngine;
    @MockitoBean
    private CodegenProperties codegenProperties;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testCreateCodegenList_writesAuditRow() {
        mockLoginUser();
        TableInfo tableInfo = buildTableInfo("demo_table");
        when(databaseTableService.getTable(55L, "demo_table")).thenReturn(tableInfo);
        when(codegenProperties.getFrontType()).thenReturn(1);
        when(codegenBuilder.buildTable(tableInfo)).thenReturn(newTable("demo_table"));
        when(codegenBuilder.buildColumns(anyLong(), anyList())).thenAnswer(invocation ->
                List.of(randomPojo(CodegenColumnDO.class, o -> o.setTableId(invocation.getArgument(0)))));

        List<Long> ids = codegenService.createCodegenList("tester",
                new CodegenCreateListReqVO().setDataSourceConfigId(55L).setTableNames(List.of("demo_table")));

        assertEquals(1, ids.size());
        List<AuditLogTestRecorder.AuditRow> rows = auditRecorder.selectRows();
        assertEquals(1, rows.size());
        AuditLogTestRecorder.AuditRow row = rows.get(0);
        assertEquals(55L, row.bizId());
        assertEquals(Long.valueOf(1024L), row.userId());
        assertEquals("INFRA 代码生成", row.type());
        assertEquals("导入代码生成表定义", row.subType());
        assertTrue(row.action().contains("55"), "action 应写明数据源编号: " + row.action());
        assertTrue(row.action().contains("1"), "action 应写明导入表数量: " + row.action());
    }

    @Test
    public void testUpdateCodegen_writesAuditRow() {
        CodegenTableDO table = newTable("demo_table");
        codegenTableMapper.insert(table);
        mockLoginUser();

        CodegenUpdateReqVO updateReqVO = new CodegenUpdateReqVO()
                .setTable(new CodegenTableSaveReqVO().setId(table.getId()).setTableName("demo_renamed"))
                .setColumns(List.of());
        codegenService.updateCodegen(updateReqVO);

        List<AuditLogTestRecorder.AuditRow> rows = auditRecorder.selectRows();
        assertEquals(1, rows.size());
        AuditLogTestRecorder.AuditRow row = rows.get(0);
        assertEquals(table.getId(), row.bizId());
        assertEquals("INFRA 代码生成", row.type());
        assertEquals("更新代码生成表定义", row.subType());
        assertTrue(row.action().contains("demo_renamed"), "action 应写明表名: " + row.action());
    }

    @Test
    public void testSyncCodegenFromDB_writesAuditRow() {
        CodegenTableDO table = newTable("demo_table");
        codegenTableMapper.insert(table);
        TableInfo tableInfo = buildTableInfo("demo_table");
        when(databaseTableService.getTable(table.getDataSourceConfigId(), "demo_table")).thenReturn(tableInfo);
        when(codegenBuilder.buildColumns(anyLong(), anyList())).thenAnswer(invocation ->
                List.of(randomPojo(CodegenColumnDO.class, o -> o.setTableId(invocation.getArgument(0)))));
        mockLoginUser();

        codegenService.syncCodegenFromDB(table.getId());

        List<AuditLogTestRecorder.AuditRow> rows = auditRecorder.selectRows();
        assertEquals(1, rows.size());
        AuditLogTestRecorder.AuditRow row = rows.get(0);
        assertEquals(table.getId(), row.bizId());
        assertEquals("INFRA 代码生成", row.type());
        assertEquals("从数据库同步代码生成表定义", row.subType());
    }

    @Test
    public void testDeleteCodegen_writesAuditRow() {
        CodegenTableDO table = newTable("demo_table");
        codegenTableMapper.insert(table);
        mockLoginUser();

        codegenService.deleteCodegen(table.getId());

        List<AuditLogTestRecorder.AuditRow> rows = auditRecorder.selectRows();
        assertEquals(1, rows.size());
        AuditLogTestRecorder.AuditRow row = rows.get(0);
        assertEquals(table.getId(), row.bizId());
        assertEquals("删除代码生成表定义", row.subType());
    }

    @Test
    public void testDeleteCodegenList_writesOneAuditRowWithCount() {
        mockLoginUser();

        codegenService.deleteCodegenList(List.of(901L, 902L));

        List<AuditLogTestRecorder.AuditRow> rows = auditRecorder.selectRows();
        assertEquals(1, rows.size());
        AuditLogTestRecorder.AuditRow row = rows.get(0);
        assertEquals(901L, row.bizId());
        assertEquals("批量删除代码生成表定义", row.subType());
        assertTrue(row.action().contains("2"), "action 应写明删除个数: " + row.action());
        assertTrue(row.action().contains("901"), "action 应写明首个编号: " + row.action());
    }

    private static CodegenTableDO newTable(String tableName) {
        // tinyint 列必须落在 -128..127，randomPojo 的随机 int 会越界，故字段逐个压到合法值
        // tinyint columns must stay in -128..127; randomPojo's random int would overflow H2 TINYINT.
        return randomPojo(CodegenTableDO.class, o -> o.setId(null).setTableName(tableName)
                .setScene(1).setTemplateType(1).setFrontType(1));
    }

    private static TableInfo buildTableInfo(String tableName) {
        TableInfo tableInfo = mock(TableInfo.class);
        when(tableInfo.getName()).thenReturn(tableName);
        when(tableInfo.getComment()).thenReturn("演示表");
        TableField field = mock(TableField.class);
        when(field.getComment()).thenReturn("编号");
        when(field.getName()).thenReturn("id");
        when(field.getColumnName()).thenReturn("id");
        when(field.isKeyFlag()).thenReturn(true);
        when(tableInfo.getFields()).thenReturn(new ArrayList<>(List.of(field)));
        when(tableInfo.isHavePrimaryKey()).thenReturn(true);
        return tableInfo;
    }

    private static void mockLoginUser() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(1024L);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
