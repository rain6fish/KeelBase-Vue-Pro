package cn.iocoder.yudao.module.pms.service.kb.interaction;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.pms.dal.mysql.kb.interaction.PmsKnowledgeDocumentLikeMapper;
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
import java.util.Set;

import static java.util.stream.Collectors.toSet;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

/**
 * PMS document-like audit behaviour test: reads the actual rows in {@code system_operate_log} for liking
 * and un-liking a document, proving {@code @LogRecord} persists instead of only annotating.
 *
 * PMS 知识文档点赞与取消点赞的业务审计行为测试：读 {@code system_operate_log} 的实际行，
 * 证明 {@code @LogRecord} 真的落库，而不是只断言注解文本。
 */
@Import({PmsKnowledgeDocumentLikeServiceImpl.class, OperateLogServiceImpl.class, OperateLogApiImpl.class,
        YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true) // 测试切片没有 Boot 的 AopAutoConfiguration
public class PmsKnowledgeDocumentLikeAuditTest extends BaseDbUnitTest {

    private static final Long LOGIN_USER_ID = 1024L;
    private static final Long DOCUMENT_ID = 300L;

    @Resource
    private PmsKnowledgeDocumentLikeService likeService;

    @Resource
    private PmsKnowledgeDocumentLikeMapper likeMapper;

    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private PmsKnowledgeInteractionTargetService interactionTargetService;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testCreateAndDeleteLike_writeOneAuditRowEach() {
        // 准备登录用户：审计行的 user_id 取它
        LoginUser loginUser = new LoginUser();
        loginUser.setId(LOGIN_USER_ID);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());

        // 调用点赞与取消点赞
        likeService.createDocumentLike(DOCUMENT_ID, LOGIN_USER_ID);
        likeService.deleteDocumentLike(DOCUMENT_ID, LOGIN_USER_ID);

        // 断言 system_operate_log 真的落了两行，biz_id 指向该文档
        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(2, rows.size());
        assertTrue(rows.stream().allMatch(row -> DOCUMENT_ID.equals(row.getBizId())));
        assertEquals(Set.of("点赞知识文档", "取消点赞知识文档"),
                rows.stream().map(OperateLogDO::getSubType).collect(toSet()));
        rows.forEach(row -> {
            assertEquals("PMS 知识互动", row.getType());
            assertEquals(LOGIN_USER_ID, row.getUserId());
            assertEquals(UserTypeEnum.ADMIN.getValue(), row.getUserType());
        });
    }

}
