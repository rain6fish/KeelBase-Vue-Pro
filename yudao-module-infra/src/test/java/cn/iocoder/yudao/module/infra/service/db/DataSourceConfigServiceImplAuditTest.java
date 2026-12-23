package cn.iocoder.yudao.module.infra.service.db;

import cn.hutool.core.map.MapUtil;
import cn.hutool.core.util.ReflectUtil;
import cn.hutool.crypto.symmetric.AES;
import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.mybatis.core.type.EncryptTypeHandler;
import cn.iocoder.yudao.framework.mybatis.core.util.JdbcUtils;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.infra.controller.admin.db.vo.DataSourceConfigSaveReqVO;
import cn.iocoder.yudao.module.infra.dal.dataobject.db.DataSourceConfigDO;
import cn.iocoder.yudao.module.infra.dal.mysql.db.DataSourceConfigMapper;
import cn.iocoder.yudao.module.infra.test.AuditLogTestRecorder;
import com.baomidou.dynamic.datasource.creator.DataSourceProperty;
import com.baomidou.dynamic.datasource.spring.boot.autoconfigure.DynamicDataSourceProperties;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.stubbing.Answer;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/**
 * Audit behaviour test for the data-source-config write endpoints: asserts real rows in
 * {@code system_operate_log} and that the action never echoes the connection string or credentials.
 *
 * 数据源配置写接口的业务审计行为测试：断言 {@code system_operate_log} 真落行，
 * 且 action 不回显连接串与账号口令。
 */
@Import({DataSourceConfigServiceImpl.class, AuditLogTestRecorder.class,
        YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true)
public class DataSourceConfigServiceImplAuditTest extends BaseDbUnitTest {

    private static final String SECRET_PASSWORD = "s3cr3t-pa55word";

    @Resource
    private DataSourceConfigServiceImpl dataSourceConfigService;

    @Resource
    private DataSourceConfigMapper dataSourceConfigMapper;

    @Resource
    private AuditLogTestRecorder auditRecorder;

    @MockitoBean
    private AES aes;

    @MockitoBean
    private DynamicDataSourceProperties dynamicDataSourceProperties;

    @BeforeEach
    public void setUp() {
        // mock 一个空实现的 StringEncryptor，避免 EncryptTypeHandler 报错
        ReflectUtil.setFieldValue(EncryptTypeHandler.class, "aes", aes);
        when(aes.encryptBase64(anyString())).then((Answer<String>) invocation -> invocation.getArgument(0));
        when(aes.decryptStr(anyString())).then((Answer<String>) invocation -> invocation.getArgument(0));

        when(dynamicDataSourceProperties.getPrimary()).thenReturn("primary");
        DataSourceProperty dataSourceProperty = new DataSourceProperty();
        dataSourceProperty.setUrl("http://localhost:3306");
        dataSourceProperty.setUsername("yunai");
        dataSourceProperty.setPassword("tudou");
        when(dynamicDataSourceProperties.getDatasource()).thenReturn(MapUtil.of("primary", dataSourceProperty));
    }

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testCreateDataSourceConfig_writesAuditRowWithoutCredentials() {
        DataSourceConfigSaveReqVO reqVO = buildReqVO(null, "测试数据源");
        mockLoginUser();

        Long id;
        try (MockedStatic<JdbcUtils> databaseUtilsMock = mockStatic(JdbcUtils.class)) {
            databaseUtilsMock.when(() -> JdbcUtils.isConnectionOK(eq(reqVO.getUrl()),
                    eq(reqVO.getUsername()), eq(reqVO.getPassword()))).thenReturn(true);
            id = dataSourceConfigService.createDataSourceConfig(reqVO);
        }

        List<AuditLogTestRecorder.AuditRow> rows = auditRecorder.selectRows();
        assertEquals(1, rows.size());
        AuditLogTestRecorder.AuditRow row = rows.get(0);
        assertEquals(id, row.bizId());
        assertEquals(Long.valueOf(1024L), row.userId());
        assertEquals(UserTypeEnum.ADMIN.getValue(), row.userType());
        assertEquals("INFRA 数据源", row.type());
        assertEquals("创建数据源配置", row.subType());
        assertTrue(row.action().contains("测试数据源"), "action 应写明名称: " + row.action());
        assertFalse(row.action().contains(reqVO.getUrl()), "action 不应回显连接串: " + row.action());
        assertFalse(row.action().contains(reqVO.getUsername()), "action 不应回显用户名: " + row.action());
        assertFalse(row.action().contains(SECRET_PASSWORD), "action 不应回显口令: " + row.action());
    }

    @Test
    public void testDeleteDataSourceConfig_writesAuditRow() {
        DataSourceConfigDO config = new DataSourceConfigDO();
        config.setName("待删除数据源");
        config.setUrl("jdbc:mysql://127.0.0.1:3306/demo");
        config.setUsername("db-user");
        config.setPassword(SECRET_PASSWORD);
        dataSourceConfigMapper.insert(config);
        mockLoginUser();

        dataSourceConfigService.deleteDataSourceConfig(config.getId());

        List<AuditLogTestRecorder.AuditRow> rows = auditRecorder.selectRows();
        assertEquals(1, rows.size());
        AuditLogTestRecorder.AuditRow row = rows.get(0);
        assertEquals(config.getId(), row.bizId());
        assertEquals("INFRA 数据源", row.type());
        assertEquals("删除数据源配置", row.subType());
        assertEquals(Long.valueOf(1024L), row.userId());
        assertTrue(row.action().contains(String.valueOf(config.getId())));
        assertFalse(row.action().contains(SECRET_PASSWORD), "action 不应回显口令: " + row.action());
    }

    private static DataSourceConfigSaveReqVO buildReqVO(Long id, String name) {
        DataSourceConfigSaveReqVO reqVO = new DataSourceConfigSaveReqVO();
        reqVO.setId(id);
        reqVO.setName(name);
        reqVO.setUrl("jdbc:mysql://127.0.0.1:3306/demo");
        reqVO.setUsername("db-user");
        reqVO.setPassword(SECRET_PASSWORD);
        return reqVO;
    }

    private static void mockLoginUser() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(1024L);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
