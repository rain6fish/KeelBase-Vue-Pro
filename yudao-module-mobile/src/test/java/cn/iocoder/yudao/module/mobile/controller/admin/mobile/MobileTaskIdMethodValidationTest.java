package cn.iocoder.yudao.module.mobile.controller.admin.mobile;

import cn.iocoder.yudao.module.mobile.service.approval.MobileApprovalService;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.validation.beanvalidation.MethodValidationPostProcessor;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * The task id bound is enforced by the same method-validation proxy the host uses, before the service
 * runs.
 *
 * 任务编号的边界由宿主所用的方法校验代理执行，且先于 service。
 */
class MobileTaskIdMethodValidationTest {

    @Test
    void overlongTaskIdIsRejectedBeforeTheServiceRuns() {
        MobileApprovalService service = mock(MobileApprovalService.class);
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
            context.registerBean(MobileApprovalController.class);
            context.registerBean(MobileApprovalService.class, () -> service);
            context.registerBean(MethodValidationPostProcessor.class);
            context.refresh();

            MobileApprovalController controller = context.getBean(MobileApprovalController.class);

            assertThatThrownBy(() -> controller.getDetail("t".repeat(65)))
                    .isInstanceOf(ConstraintViolationException.class);
            verifyNoInteractions(service);
        }
    }

}
