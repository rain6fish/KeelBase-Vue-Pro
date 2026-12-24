package cn.iocoder.yudao.module.crm.service.product;

import cn.iocoder.yudao.module.crm.controller.admin.product.vo.product.CrmProductSaveReqVO;
import com.mzt.logapi.starter.annotation.DiffLogField;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Static guard on the product audit diff: the free-text description must stay out of the action.
 * 产品审计的静态门：产品描述不得进入操作内容。
 */
public class CrmProductDescriptionAuditTemplateTest {

    @Test
    public void description_isNotDiffLogged() throws NoSuchFieldException {
        assertNull(CrmProductSaveReqVO.class.getDeclaredField("description").getAnnotation(DiffLogField.class),
                "产品描述不得带 @DiffLogField");
    }

    @Test
    public void name_isStillDiffLogged() throws NoSuchFieldException {
        assertNotNull(CrmProductSaveReqVO.class.getDeclaredField("name").getAnnotation(DiffLogField.class),
                "产品名称仍应参与差异记录");
    }

}
