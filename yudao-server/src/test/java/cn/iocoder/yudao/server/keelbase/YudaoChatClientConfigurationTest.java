// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import cn.com.keelbase.runtime.app.ApplicationProfileProperties;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The capabilities declaration follows the host's model wiring, rather than staying at the runtime's
 * "no provider bound" default while `/ai/chat` answers from a model.
 *
 * <p>能力声明跟随宿主的模型接线，而不是在 `/ai/chat` 已由模型作答时仍停在运行时的「未绑定 provider」默认值。
 */
class YudaoChatClientConfigurationTest {

    @Test
    void theModelLoopDeclaresAConfiguredProvider() {
        ApplicationProfileProperties profile = new ApplicationProfileProperties();

        YudaoChatClientConfiguration.declareProvider(profile);

        assertTrue(profile.getAi().isProviderConfigured());
        assertEquals("spring-ai", profile.getAi().getProvider());
        assertTrue(profile.getAi().isEnabled(), "the product-surface flag is not this declaration's to change");
    }

    @Test
    void aProviderLabelTheDeploymentChoseIsKept() {
        ApplicationProfileProperties profile = new ApplicationProfileProperties();
        profile.getAi().setProvider("deepseek");

        YudaoChatClientConfiguration.declareProvider(profile);

        assertTrue(profile.getAi().isProviderConfigured());
        assertEquals("deepseek", profile.getAi().getProvider());
    }
}
