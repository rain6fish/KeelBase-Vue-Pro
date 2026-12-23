package cn.iocoder.yudao.module.infra.service.file;

import cn.hutool.core.map.MapUtil;
import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.infra.controller.admin.file.vo.config.FileConfigSaveReqVO;
import cn.iocoder.yudao.module.infra.dal.dataobject.file.FileConfigDO;
import cn.iocoder.yudao.module.infra.dal.mysql.file.FileConfigMapper;
import cn.iocoder.yudao.module.infra.framework.file.core.client.FileClientFactory;
import cn.iocoder.yudao.module.infra.framework.file.core.client.local.LocalFileClientConfig;
import cn.iocoder.yudao.module.infra.framework.file.core.enums.FileStorageEnum;
import cn.iocoder.yudao.module.infra.test.AuditLogTestRecorder;
import jakarta.annotation.Resource;
import jakarta.validation.Validator;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Audit behaviour test for the file-config write endpoints: asserts real rows in
 * {@code system_operate_log} and that the action never echoes the storage credentials.
 *
 * 文件配置写接口的业务审计行为测试：断言 {@code system_operate_log} 真落行，
 * 且 action 不回显存储凭据。
 */
@Import({FileConfigServiceImpl.class, AuditLogTestRecorder.class,
        YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true)
public class FileConfigServiceImplAuditTest extends BaseDbUnitTest {

    private static final String BASE_PATH = "/data/audit-files";
    private static final String DOMAIN = "https://files.audit.example.com";

    @Resource
    private FileConfigServiceImpl fileConfigService;

    @Resource
    private FileConfigMapper fileConfigMapper;

    @Resource
    private AuditLogTestRecorder auditRecorder;

    @MockitoBean
    private Validator validator;

    @MockitoBean
    private FileClientFactory fileClientFactory;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testCreateFileConfig_writesAuditRowWithoutCredentials() {
        FileConfigSaveReqVO reqVO = new FileConfigSaveReqVO();
        reqVO.setName("本地存储-审计");
        reqVO.setStorage(FileStorageEnum.LOCAL.getStorage());
        reqVO.setConfig(MapUtil.<String, Object>builder().put("basePath", BASE_PATH).put("domain", DOMAIN).build());
        mockLoginUser();

        Long id = fileConfigService.createFileConfig(reqVO);

        List<AuditLogTestRecorder.AuditRow> rows = auditRecorder.selectRows();
        assertEquals(1, rows.size());
        AuditLogTestRecorder.AuditRow row = rows.get(0);
        assertEquals(id, row.bizId());
        assertEquals(Long.valueOf(1024L), row.userId());
        assertEquals(UserTypeEnum.ADMIN.getValue(), row.userType());
        assertEquals("INFRA 文件配置", row.type());
        assertEquals("创建文件配置", row.subType());
        assertTrue(row.action().contains("本地存储-审计"), "action 应写明名称: " + row.action());
        assertTrue(row.action().contains(String.valueOf(reqVO.getStorage())),
                "action 应写明存储器编号: " + row.action());
        assertFalse(row.action().contains(BASE_PATH), "action 不应回显存储路径: " + row.action());
        assertFalse(row.action().contains(DOMAIN), "action 不应回显访问域名: " + row.action());
    }

    @Test
    public void testUpdateFileConfigMaster_writesAuditRow() {
        FileConfigDO oldMaster = buildFileConfig("旧主配置", true);
        fileConfigMapper.insert(oldMaster);
        FileConfigDO newMaster = buildFileConfig("新主配置", false);
        fileConfigMapper.insert(newMaster);
        mockLoginUser();

        fileConfigService.updateFileConfigMaster(newMaster.getId());

        assertTrue(fileConfigMapper.selectById(newMaster.getId()).getMaster());
        assertFalse(fileConfigMapper.selectById(oldMaster.getId()).getMaster());
        List<AuditLogTestRecorder.AuditRow> rows = auditRecorder.selectRows();
        assertEquals(1, rows.size());
        AuditLogTestRecorder.AuditRow row = rows.get(0);
        assertEquals(newMaster.getId(), row.bizId());
        assertEquals("INFRA 文件配置", row.type());
        assertEquals("更新文件配置为主配置", row.subType());
        assertEquals(Long.valueOf(1024L), row.userId());
        assertTrue(row.action().contains(String.valueOf(newMaster.getId())));
        assertFalse(row.action().contains(BASE_PATH), "action 不应回显存储路径: " + row.action());
        assertFalse(row.action().contains(DOMAIN), "action 不应回显访问域名: " + row.action());
    }

    private static FileConfigDO buildFileConfig(String name, boolean master) {
        return new FileConfigDO().setName(name)
                .setStorage(FileStorageEnum.LOCAL.getStorage())
                .setMaster(master)
                .setConfig(new LocalFileClientConfig().setBasePath(BASE_PATH).setDomain(DOMAIN));
    }

    private static void mockLoginUser() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(1024L);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
