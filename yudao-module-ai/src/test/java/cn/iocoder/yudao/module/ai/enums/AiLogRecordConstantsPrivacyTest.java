package cn.iocoder.yudao.module.ai.enums;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * Guards the AI audit templates against interpolating request bodies or secrets:
 * a prompt, message, content, password, token or key value must never be rendered
 * into system_operate_log.action (it can be long enough to lose the whole row).
 * 守卫 AI 审计模板：提示词、消息、正文、口令、令牌或密钥值不得进入 action。
 */
public class AiLogRecordConstantsPrivacyTest {

    private static final Pattern BODY_OR_SECRET_FIELD = Pattern.compile(
            "#[\\w.]*\\.(prompt|content|text|message|password|secret|token|apikey|accesskey|privatekey)\\b",
            Pattern.CASE_INSENSITIVE);

    @Test
    public void testTemplatesDoNotInterpolateBodiesOrSecrets() throws IllegalAccessException {
        for (Field field : LogRecordConstants.class.getFields()) {
            if (field.getType() != String.class) {
                continue;
            }
            String value = (String) field.get(null);
            assertFalse(BODY_OR_SECRET_FIELD.matcher(value).find(),
                    field.getName() + " 插值了正文或密钥字段: " + value);
        }
    }

}
