package cn.iocoder.yudao.module.crm.service.clue;

import cn.iocoder.yudao.module.crm.controller.admin.clue.vo.CrmClueSaveReqVO;
import com.mzt.logapi.starter.annotation.DiffLogField;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Static guard on the clue audit diff: the free-text description must stay out of the action.
 * 线索审计的静态门：客户描述不得进入操作内容。
 */
public class CrmClueDescriptionAuditTemplateTest {

    @Test
    public void description_isNotDiffLogged() throws NoSuchFieldException {
        assertNull(CrmClueSaveReqVO.class.getDeclaredField("description").getAnnotation(DiffLogField.class),
                "客户描述不得带 @DiffLogField，否则 4096 字描述会把 action 推到列宽之外");
    }

}
