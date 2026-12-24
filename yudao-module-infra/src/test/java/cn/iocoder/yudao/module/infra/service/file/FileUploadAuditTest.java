package cn.iocoder.yudao.module.infra.service.file;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.infra.dal.dataobject.file.FileDO;
import cn.iocoder.yudao.module.infra.dal.mysql.file.FileMapper;
import cn.iocoder.yudao.module.infra.framework.file.core.client.FileClient;
import cn.iocoder.yudao.module.infra.test.AuditLogTestRecorder;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Audit behaviour test for the file upload endpoint: the byte[] overload must leave one
 * system_operate_log row anchored on the inserted file id.
 * 文件上传接口的审计行为测试：byte[] 重载必须按新文件 id 落一行审计。
 */
@Import({FileServiceImpl.class, AuditLogTestRecorder.class, YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true)
public class FileUploadAuditTest extends BaseDbUnitTest {

    @Resource
    private FileServiceImpl fileService;
    @Resource
    private FileMapper fileMapper;
    @Resource
    private AuditLogTestRecorder auditRecorder;

    @MockitoBean
    private FileConfigService fileConfigService;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testUpload_writesOneAuditRowWithFileId() throws Exception {
        byte[] content = new byte[]{1, 2, 3};
        FileClient client = mock(FileClient.class);
        when(fileConfigService.getMasterFileClient()).thenReturn(client);
        when(client.getId()).thenReturn(10L);
        when(client.upload(any(byte[].class), anyString(), eq("image/jpeg"))).thenReturn("http://test/a.jpg");
        mockLoginUser();

        fileService.createFile(content, "a.jpg", null, "image/jpeg");

        FileDO file = fileMapper.selectOne(FileDO::getUrl, "http://test/a.jpg");
        List<AuditLogTestRecorder.AuditRow> rows = auditRecorder.selectRows();
        assertEquals(1, rows.size());
        AuditLogTestRecorder.AuditRow row = rows.get(0);
        assertEquals(file.getId(), row.bizId(), "审计行应绑定新文件 id");
        assertEquals(Long.valueOf(1024L), row.userId());
        assertEquals("INFRA 文件", row.type());
        assertEquals("上传文件", row.subType());
        assertTrue(row.action().contains("a.jpg"));
    }

    private static void mockLoginUser() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(1024L);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
