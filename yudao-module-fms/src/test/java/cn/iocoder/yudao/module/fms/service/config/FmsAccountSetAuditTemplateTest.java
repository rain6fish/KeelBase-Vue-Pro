package cn.iocoder.yudao.module.fms.service.config;

import cn.iocoder.yudao.module.fms.controller.admin.config.vo.accountset.FmsAccountSetSaveReqVO;
import com.mzt.logapi.starter.annotation.DiffLogField;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Static guard on the account-set audit diff: the company profile must stay out of the action.
 * 账套审计的静态门：公司简介不得进入操作内容。
 */
public class FmsAccountSetAuditTemplateTest {

    @Test
    public void companyProfile_isNotDiffLogged() throws NoSuchFieldException {
        assertNull(FmsAccountSetSaveReqVO.class.getDeclaredField("companyProfile").getAnnotation(DiffLogField.class),
                "公司简介不得带 @DiffLogField，否则 500 字简介会把 action 推到列宽边缘");
    }

    @Test
    public void companyName_isStillDiffLogged() throws NoSuchFieldException {
        assertNotNull(FmsAccountSetSaveReqVO.class.getDeclaredField("companyName").getAnnotation(DiffLogField.class),
                "公司名称仍应参与差异记录");
    }

    @Test
    public void remark_isNotDiffLogged() throws NoSuchFieldException {
        assertNull(FmsAccountSetSaveReqVO.class.getDeclaredField("remark").getAnnotation(DiffLogField.class),
                "备注不得带 @DiffLogField");
    }

}
