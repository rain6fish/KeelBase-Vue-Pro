package cn.iocoder.yudao.module.ai1.service.skill;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.ai1.controller.admin.skill.vo.file.Ai1SkillFileContentReqVO;
import cn.iocoder.yudao.module.ai1.controller.admin.skill.vo.file.Ai1SkillFileCreateReqVO;
import cn.iocoder.yudao.module.ai1.controller.admin.skill.vo.file.Ai1SkillFileMoveReqVO;
import cn.iocoder.yudao.module.ai1.controller.admin.skill.vo.file.Ai1SkillFileRenameReqVO;
import cn.iocoder.yudao.module.ai1.dal.dataobject.skill.Ai1SkillFileDO;
import cn.iocoder.yudao.module.ai1.dal.mysql.skill.Ai1SkillFileMapper;
import cn.iocoder.yudao.module.ai1.enums.skill.Ai1SkillFileTypeEnum;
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

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * AI1 技能文件写接口的业务审计行为测试：断言 {@code system_operate_log} 真落行。
 *
 * Audit behaviour test for the ai1 skill-file writes: asserts real rows in system_operate_log.
 */
@Import({Ai1SkillFileServiceImpl.class, OperateLogServiceImpl.class, OperateLogApiImpl.class,
        YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true)
public class Ai1SkillFileAuditTest extends BaseDbUnitTest {

    @Resource
    private Ai1SkillFileServiceImpl skillFileService;
    @Resource
    private Ai1SkillFileMapper skillFileMapper;
    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private Ai1SkillService skillService;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testCreateSkillFile_writesAuditRow() {
        mockLoginUser();

        Long id = skillFileService.createSkillFile(new Ai1SkillFileCreateReqVO().setSkillId(1L)
                .setParentId(Ai1SkillFileDO.PARENT_ID_ROOT).setName("readme.md")
                .setType(Ai1SkillFileTypeEnum.FILE.getType()));

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals(id, row.getBizId());
        assertEquals("AI1 技能文件", row.getType());
        assertEquals("创建技能文件", row.getSubType());
        assertEquals(Long.valueOf(1024L), row.getUserId());
        assertTrue(row.getAction().contains("readme.md"), "action 应含文件名: " + row.getAction());
    }

    @Test
    public void testRenameSkillFile_writesAuditRow() {
        mockLoginUser();
        Ai1SkillFileDO file = insertFile("old.md", Ai1SkillFileTypeEnum.FILE.getType(),
                Ai1SkillFileDO.PARENT_ID_ROOT);

        skillFileService.renameSkillFile(new Ai1SkillFileRenameReqVO().setId(file.getId()).setName("new.md"));

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals(file.getId(), row.getBizId());
        assertEquals("重命名技能文件", row.getSubType());
        assertTrue(row.getAction().contains("old.md"), "action 应含旧名: " + row.getAction());
        assertTrue(row.getAction().contains("new.md"), "action 应含新名: " + row.getAction());
    }

    @Test
    public void testMoveSkillFile_writesAuditRow() {
        mockLoginUser();
        Ai1SkillFileDO directory = insertFile("docs", Ai1SkillFileTypeEnum.DIRECTORY.getType(),
                Ai1SkillFileDO.PARENT_ID_ROOT);
        Ai1SkillFileDO file = insertFile("a.md", Ai1SkillFileTypeEnum.FILE.getType(),
                Ai1SkillFileDO.PARENT_ID_ROOT);

        skillFileService.moveSkillFile(new Ai1SkillFileMoveReqVO().setId(file.getId())
                .setParentId(directory.getId()));

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals(file.getId(), row.getBizId());
        assertEquals("移动技能文件", row.getSubType());
        assertTrue(row.getAction().contains("a.md"), "action 应含文件名: " + row.getAction());
        assertTrue(row.getAction().contains("到目录 " + directory.getId()), "action 应含目标目录: " + row.getAction());
    }

    @Test
    public void testUpdateSkillFileContent_writesAuditRowWithoutContent() {
        mockLoginUser();
        Ai1SkillFileDO file = insertFile("skill.md", Ai1SkillFileTypeEnum.FILE.getType(),
                Ai1SkillFileDO.PARENT_ID_ROOT);
        String content = "TOP-SECRET-CONTENT-XYZ";

        skillFileService.updateSkillFileContent(new Ai1SkillFileContentReqVO().setId(file.getId())
                .setContent(content));

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals(file.getId(), row.getBizId());
        assertEquals("保存技能文件内容", row.getSubType());
        assertFalse(row.getAction().contains(content), "action 不得写入文件内容: " + row.getAction());
        assertTrue(row.getAction().contains(content.length() + " 字符"),
                "action 应含内容长度: " + row.getAction());
    }

    @Test
    public void testDeleteSkillFile_writesAuditRow() {
        mockLoginUser();
        Ai1SkillFileDO file = insertFile("gone.md", Ai1SkillFileTypeEnum.FILE.getType(),
                Ai1SkillFileDO.PARENT_ID_ROOT);

        skillFileService.deleteSkillFile(file.getId());

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals(file.getId(), row.getBizId());
        assertEquals("删除技能文件", row.getSubType());
        assertTrue(row.getAction().contains("gone.md"), "action 应含文件名: " + row.getAction());
        assertTrue(row.getAction().contains("共 1 个节点"), "action 应含节点数: " + row.getAction());
    }

    private Ai1SkillFileDO insertFile(String name, Integer type, Long parentId) {
        Ai1SkillFileDO file = Ai1SkillFileDO.builder().skillId(1L).parentId(parentId).name(name)
                .type(type).fileType("md").content(Ai1SkillFileTypeEnum.isFile(type) ? "x" : null)
                .locked(false).sort(1).build();
        skillFileMapper.insert(file);
        return file;
    }

    private static void mockLoginUser() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(1024L);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
