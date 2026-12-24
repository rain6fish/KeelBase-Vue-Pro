package cn.iocoder.yudao.module.crm.service.customer;

import cn.iocoder.yudao.module.crm.controller.admin.business.vo.business.CrmBusinessSaveReqVO;
import cn.iocoder.yudao.module.crm.controller.admin.clue.vo.CrmClueSaveReqVO;
import cn.iocoder.yudao.module.crm.controller.admin.contact.vo.CrmContactSaveReqVO;
import cn.iocoder.yudao.module.crm.controller.admin.contract.vo.contract.CrmContractSaveReqVO;
import cn.iocoder.yudao.module.crm.controller.admin.customer.vo.customer.CrmCustomerSaveReqVO;
import cn.iocoder.yudao.module.crm.controller.admin.receivable.vo.plan.CrmReceivablePlanSaveReqVO;
import cn.iocoder.yudao.module.crm.controller.admin.receivable.vo.receivable.CrmReceivableSaveReqVO;
import com.mzt.logapi.starter.annotation.DiffLogField;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Static guard on the CRM audit diff: no 备注 field may enter the action.
 * CRM 审计的静态门：任何「备注」都不得进入操作内容。
 */
public class CrmRemarkAuditTemplateTest {

    private static final Class<?>[] SAVE_REQ_VOS = {
            CrmBusinessSaveReqVO.class, CrmClueSaveReqVO.class, CrmContactSaveReqVO.class,
            CrmContractSaveReqVO.class, CrmCustomerSaveReqVO.class, CrmReceivableSaveReqVO.class,
            CrmReceivablePlanSaveReqVO.class};

    @Test
    public void remark_isNotDiffLogged_onEverySaveReqVO() throws NoSuchFieldException {
        for (Class<?> vo : SAVE_REQ_VOS) {
            assertNull(vo.getDeclaredField("remark").getAnnotation(DiffLogField.class),
                    vo.getSimpleName() + " 的备注不得带 @DiffLogField");
        }
    }

}
