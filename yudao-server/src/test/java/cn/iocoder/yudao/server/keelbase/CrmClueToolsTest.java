// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cn.com.keelbase.runtime.effect.SideEffect;
import cn.iocoder.yudao.module.crm.service.clue.CrmClueService;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * The create face stays locally revocable because the module declares a compensator: a create is undone
 * by deleting the row it made, under the effect owner's caller and tenant; another tool on the same
 * result type is refused.
 *
 * 建面保持本地可撤，因为模块声明了补偿器：撤销一次建 = 删掉它建的那一行，跑在 effect 属主的调用方与租户下；
 * 同一结果类型上的别的工具会被拒。
 */
class CrmClueToolsTest {

    @Test
    void aCreateStaysLocallyRevocableAndItsCompensatorDeletesTheRow() {
        CrmClueService service = mock(CrmClueService.class);
        CrmClueTools.CreateTool tool = new CrmClueTools.CreateTool(
                service, mock(YudaoToolPermissions.class));
        installOwnerTenant();

        assertEquals("local_compensate", tool.revokeClass(),
                "the module registers a compensator for crm_clue, so a create can be taken back");
        new CrmClueGovernance.CrmClueCompensator(service).compensate(effect("create_crm_clue"));

        verify(service).deleteClue(7L);
        assertThrows(IllegalStateException.class,
                () -> new CrmClueGovernance.CrmClueCompensator(service)
                        .compensate(effect("update_crm_clue")),
                "another tool on the same result type is not a create this compensator can undo");
        verify(service).deleteClue(7L);
    }

    private static SideEffect effect(String tool) {
        return new SideEffect("bl53-" + UUID.randomUUID(), "42", tool,
                "crm_clue", "7", "local_compensate", "hash", null);
    }

    private static void installOwnerTenant() {
        YudaoEffectTenant tenants = mock(YudaoEffectTenant.class);
        when(tenants.of(any())).thenReturn(1L);
        new YudaoLocalCompensators(tenants); // installs the resolver
    }
}
