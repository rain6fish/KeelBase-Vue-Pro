package cn.iocoder.yudao.module.mobile.service.message;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo.MobileMessageReadReqVO;
import cn.iocoder.yudao.module.mobile.enums.ErrorCodeConstants;
import cn.iocoder.yudao.module.mobile.util.MobileIdempotencyStore;
import cn.iocoder.yudao.module.system.service.notify.NotifyMessageService;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The read-target bounds of the message endpoint.
 *
 * 站内信已读目标的边界。
 */
@ExtendWith(MockitoExtension.class)
class MobileMessageBoundaryTest {

    private static final Validator VALIDATOR =
            Validation.buildDefaultValidatorFactory().getValidator();

    @Mock
    private NotifyMessageService notifyMessageService;
    @Mock
    private MobileIdempotencyStore idempotencyStore;

    @InjectMocks
    private MobileMessageServiceImpl service;

    @Test
    void voRejectsMoreThan200Ids() {
        MobileMessageReadReqVO vo = new MobileMessageReadReqVO();
        vo.setIds(ids(201));

        Set<ConstraintViolation<MobileMessageReadReqVO>> violations = VALIDATOR.validate(vo);

        assertThat(violations).extracting(v -> v.getPropertyPath().toString())
                .anyMatch(path -> path.startsWith("ids"));
    }

    @Test
    void voAcceptsExactly200Ids() {
        MobileMessageReadReqVO vo = new MobileMessageReadReqVO();
        vo.setIds(ids(200));

        assertThat(VALIDATOR.validate(vo)).isEmpty();
    }

    @Test
    void serviceRefuses201IdsBeforeTheIdempotencyExecution() {
        when(idempotencyStore.requireKey("key")).thenReturn("key");

        MobileMessageReadReqVO vo = new MobileMessageReadReqVO();
        vo.setIds(ids(201));

        assertThatThrownBy(() -> service.markRead(1L, vo, "key"))
                .isInstanceOf(ServiceException.class)
                .extracting("code")
                .isEqualTo(ErrorCodeConstants.MESSAGE_READ_TARGET_INVALID.getCode());
        verify(idempotencyStore, never()).execute(anyString(), anyLong(), anyString(), anyString(), any(), any());
        verify(notifyMessageService, never()).updateNotifyMessageRead(any(), anyLong(), any());
    }

    @Test
    void parseRejectsWhitespaceOnlyId() {
        when(idempotencyStore.requireKey("key")).thenReturn("key");
        when(idempotencyStore.execute(anyString(), anyLong(), anyString(), anyString(), any(), any()))
                .thenAnswer(invocation -> ((java.util.function.Supplier<?>) invocation.getArgument(5)).get());

        MobileMessageReadReqVO vo = new MobileMessageReadReqVO();
        vo.setIds(List.of("   "));

        assertThatThrownBy(() -> service.markRead(1L, vo, "key"))
                .isInstanceOf(ServiceException.class)
                .extracting("code")
                .isEqualTo(ErrorCodeConstants.MESSAGE_ID_INVALID.getCode());
    }

    private static List<String> ids(int count) {
        List<String> ids = new ArrayList<>(count);
        for (int i = 1; i <= count; i++) {
            ids.add(String.valueOf(i));
        }
        return ids;
    }

}
