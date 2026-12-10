package cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo;

import cn.iocoder.yudao.module.mobile.controller.admin.mobile.MobileApprovalController;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.executable.ExecutableValidator;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Boundary rules of the approval action VO and the task id path variable.
 *
 * 审批动作 VO 与任务编号路径变量的边界规则。
 */
class MobileTaskActionReqVOValidationTest {

    private static final Validator VALIDATOR =
            Validation.buildDefaultValidatorFactory().getValidator();

    private static final ExecutableValidator EXECUTABLE_VALIDATOR = VALIDATOR.forExecutables();

    @Test
    void legalBodyPasses() {
        assertThat(validate(legalBody())).isEmpty();
    }

    @Test
    void rejectsReasonOver2000Characters() {
        MobileTaskActionReqVO vo = legalBody();
        vo.setReason("a".repeat(2001));

        assertThat(validate(vo)).extracting(v -> v.getPropertyPath().toString())
                .anyMatch(path -> path.startsWith("reason"));
    }

    @Test
    void rejectsInvalidSignPicUrlShape() {
        MobileTaskActionReqVO vo = legalBody();
        vo.setSignPicUrl("javascript:alert(1)");

        assertThat(validate(vo)).extracting(v -> v.getPropertyPath().toString())
                .anyMatch(path -> path.startsWith("signPicUrl"));
    }

    @Test
    void rejectsSignPicUrlOver2048Characters() {
        MobileTaskActionReqVO vo = legalBody();
        vo.setSignPicUrl("https://files.example.com/" + "a".repeat(2049));

        assertThat(validate(vo)).extracting(v -> v.getPropertyPath().toString())
                .anyMatch(path -> path.startsWith("signPicUrl"));
    }

    @Test
    void rejectsMoreThan20Attachments() {
        MobileTaskActionReqVO vo = legalBody();
        List<String> attachments = new ArrayList<>();
        for (int i = 0; i < 21; i++) {
            attachments.add("https://files.example.com/" + i + ".png");
        }
        vo.setAttachments(attachments);

        assertThat(validate(vo)).extracting(v -> v.getPropertyPath().toString())
                .anyMatch(path -> path.startsWith("attachments"));
    }

    @Test
    void rejectsOversizedAttachmentUrl() {
        MobileTaskActionReqVO vo = legalBody();
        vo.setAttachments(List.of("https://files.example.com/" + "a".repeat(2048) + ".png"));

        assertThat(validate(vo)).extracting(v -> v.getPropertyPath().toString())
                .anyMatch(path -> path.startsWith("attachments"));
    }

    @Test
    void rejectsMoreThan100Variables() {
        MobileTaskActionReqVO vo = legalBody();
        Map<String, Object> variables = new LinkedHashMap<>();
        for (int i = 0; i < 101; i++) {
            variables.put("field-" + i, i);
        }
        vo.setVariables(variables);

        assertThat(validate(vo)).extracting(v -> v.getPropertyPath().toString())
                .anyMatch(path -> path.startsWith("variables"));
    }

    @Test
    void rejectsMoreThan64NextNodes() {
        MobileTaskActionReqVO vo = legalBody();
        Map<String, List<String>> nextAssignees = new LinkedHashMap<>();
        for (int i = 0; i < 65; i++) {
            nextAssignees.put("node-" + i, List.of("1"));
        }
        vo.setNextAssignees(nextAssignees);

        assertThat(validate(vo)).extracting(v -> v.getPropertyPath().toString())
                .anyMatch(path -> path.startsWith("nextAssignees"));
    }

    @Test
    void rejectsMoreThan64AssigneesPerNode() {
        MobileTaskActionReqVO vo = legalBody();
        List<String> userIds = new ArrayList<>();
        for (int i = 0; i < 65; i++) {
            userIds.add(String.valueOf(i + 1));
        }
        vo.setNextAssignees(Map.of("node-1", userIds));

        assertThat(validate(vo)).extracting(v -> v.getPropertyPath().toString())
                .anyMatch(path -> path.startsWith("nextAssignees"));
    }

    @Test
    void rejectsAnAssigneeIdOver64Characters() {
        MobileTaskActionReqVO vo = legalBody();
        vo.setNextAssignees(Map.of("node-1", List.of("1".repeat(65))));

        assertThat(validate(vo)).extracting(v -> v.getPropertyPath().toString())
                .anyMatch(path -> path.startsWith("nextAssignees"));
    }

    @Test
    void rejectsIllegalActionAtTheBoundary() {
        MobileTaskActionReqVO vo = legalBody();
        vo.setAction("delete");

        assertThat(validate(vo)).extracting(v -> v.getPropertyPath().toString())
                .anyMatch(path -> path.startsWith("action"));
    }

    @Test
    void rejectsEmptyActionAtTheBoundary() {
        MobileTaskActionReqVO vo = legalBody();
        vo.setAction(" ");

        assertThat(validate(vo)).extracting(v -> v.getPropertyPath().toString())
                .anyMatch(path -> path.startsWith("action"));
    }

    @Test
    void rejectsTaskIdOver64CharactersOnBothApprovalEndpoints() throws Exception {
        MobileApprovalController controller = new MobileApprovalController();
        String taskId = "t".repeat(65);

        Method getDetail = MobileApprovalController.class.getMethod("getDetail", String.class);
        Set<ConstraintViolation<MobileApprovalController>> detailViolations =
                EXECUTABLE_VALIDATOR.validateParameters(controller, getDetail, new Object[]{taskId});
        assertThat(detailViolations).extracting(v -> v.getPropertyPath().toString())
                .anyMatch(path -> path.contains("taskId"));

        Method executeAction = MobileApprovalController.class.getMethod("executeAction",
                String.class, MobileTaskActionReqVO.class, String.class);
        Set<ConstraintViolation<MobileApprovalController>> actionViolations =
                EXECUTABLE_VALIDATOR.validateParameters(controller, executeAction,
                        new Object[]{taskId, legalBody(), "key"});
        assertThat(actionViolations).extracting(v -> v.getPropertyPath().toString())
                .anyMatch(path -> path.contains("taskId"));
    }

    private static Set<ConstraintViolation<MobileTaskActionReqVO>> validate(MobileTaskActionReqVO vo) {
        return VALIDATOR.validate(vo);
    }

    private static MobileTaskActionReqVO legalBody() {
        MobileTaskActionReqVO vo = new MobileTaskActionReqVO();
        vo.setAction("approve");
        vo.setReason("ok");
        vo.setSignPicUrl("https://files.example.com/sign.png");
        vo.setAttachments(List.of("https://files.example.com/a.png"));
        vo.setVariables(Map.of("days", 2));
        vo.setNextAssignees(Map.of("node-1", List.of("1", "2")));
        vo.setAssigneeUserId("1");
        return vo;
    }

}
