package cn.iocoder.yudao.module.crm.service;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.crm.controller.admin.contact.vo.CrmContactBusiness2ReqVO;
import cn.iocoder.yudao.module.crm.controller.admin.contact.vo.CrmContactBusinessReqVO;
import cn.iocoder.yudao.module.crm.dal.dataobject.business.CrmBusinessDO;
import cn.iocoder.yudao.module.crm.dal.dataobject.contact.CrmContactDO;
import cn.iocoder.yudao.module.crm.dal.dataobject.followup.CrmFollowUpRecordDO;
import cn.iocoder.yudao.module.crm.dal.mysql.followup.CrmFollowUpRecordMapper;
import cn.iocoder.yudao.module.crm.enums.common.CrmBizTypeEnum;
import cn.iocoder.yudao.module.crm.service.business.CrmBusinessService;
import cn.iocoder.yudao.module.crm.service.contact.CrmContactBusinessServiceImpl;
import cn.iocoder.yudao.module.crm.service.contact.CrmContactService;
import cn.iocoder.yudao.module.crm.service.followup.CrmFollowUpRecordServiceImpl;
import cn.iocoder.yudao.module.crm.service.permission.CrmPermissionService;
import cn.iocoder.yudao.module.system.api.logger.OperateLogApiImpl;
import cn.iocoder.yudao.module.system.dal.dataobject.logger.OperateLogDO;
import cn.iocoder.yudao.module.system.dal.mysql.logger.OperateLogMapper;
import cn.iocoder.yudao.module.system.service.logger.OperateLogServiceImpl;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.lenient;

/**
 * CRM 联系人商机关联四条与跟进记录删除一条的业务审计行为测试：断言 {@code system_operate_log} 真落行。
 *
 * Audit behaviour test for the four CRM contact-business writes and the follow-up delete:
 * asserts real rows in system_operate_log.
 */
@Import({CrmContactBusinessServiceImpl.class, CrmFollowUpRecordServiceImpl.class,
        OperateLogServiceImpl.class, OperateLogApiImpl.class, YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true)
public class CrmRelationAuditTest extends BaseDbUnitTest {

    private static final Long CONTACT_ID = 11L;
    private static final Long BUSINESS_ID = 22L;

    @Resource
    private CrmContactBusinessServiceImpl contactBusinessService;
    @Resource
    private CrmFollowUpRecordServiceImpl followUpRecordService;
    @Resource
    private CrmFollowUpRecordMapper followUpRecordMapper;

    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private CrmContactService contactService;
    @MockitoBean
    private CrmBusinessService businessService;
    @MockitoBean
    private CrmPermissionService permissionService;

    @BeforeEach
    public void stubRelations() {
        lenient().when(contactService.getContact(anyLong())).thenReturn(new CrmContactDO().setId(CONTACT_ID));
        lenient().when(businessService.getBusiness(anyLong())).thenReturn(new CrmBusinessDO().setId(BUSINESS_ID));
        lenient().when(permissionService.hasPermission(any(), anyLong(), anyLong(), any())).thenReturn(true);
    }

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testContactBusinessWrites_writesFourRowsAnchoredOnEachEntry() {
        mockLoginUser();

        CrmContactBusinessReqVO byContact = new CrmContactBusinessReqVO();
        byContact.setContactId(CONTACT_ID);
        byContact.setBusinessIds(List.of(BUSINESS_ID));
        contactBusinessService.createContactBusinessListByAdmin(byContact);

        CrmContactBusiness2ReqVO byBusiness = new CrmContactBusiness2ReqVO();
        byBusiness.setBusinessId(BUSINESS_ID);
        byBusiness.setContactIds(List.of(CONTACT_ID));
        contactBusinessService.createContactBusinessList2(byBusiness);

        contactBusinessService.deleteContactBusinessList(byContact);
        contactBusinessService.deleteContactBusinessList2(byBusiness);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(4, rows.size());
        assertEquals(List.of(CONTACT_ID, BUSINESS_ID, CONTACT_ID, BUSINESS_ID),
                rows.stream().map(OperateLogDO::getBizId).collect(Collectors.toList()));
        assertEquals(Set.of("关联联系人与商机", "按商机关联联系人", "解除联系人与商机关联", "按商机解除联系人关联"),
                rows.stream().map(OperateLogDO::getSubType).collect(Collectors.toSet()));
    }

    @Test
    public void testCreateContactBusinessListReusedPath_writesNoRow() {
        mockLoginUser();
        CrmContactBusinessReqVO reqVO = new CrmContactBusinessReqVO();
        reqVO.setContactId(CONTACT_ID);
        reqVO.setBusinessIds(List.of(BUSINESS_ID));

        contactBusinessService.createContactBusinessList(reqVO);

        assertTrue(operateLogMapper.selectList(null).isEmpty(),
                "复用路径不应额外落审计行: " + operateLogMapper.selectList(null));
    }

    @Test
    public void testDeleteFollowUpRecord_writesOneRow() {
        mockLoginUser();
        CrmFollowUpRecordDO record = new CrmFollowUpRecordDO().setBizType(CrmBizTypeEnum.CRM_CUSTOMER.getType())
                .setBizId(33L).setType(1).setContent("note");
        followUpRecordMapper.insert(record);

        followUpRecordService.deleteFollowUpRecord(record.getId(), 1024L);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        assertEquals("删除跟进记录", rows.get(0).getSubType());
        assertEquals(record.getId(), rows.get(0).getBizId());
        assertNull(followUpRecordMapper.selectById(record.getId()));
    }

    private static void mockLoginUser() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(1024L);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
