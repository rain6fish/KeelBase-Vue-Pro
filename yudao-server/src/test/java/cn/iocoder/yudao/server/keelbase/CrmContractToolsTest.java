// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;

import cn.iocoder.yudao.module.crm.service.contract.CrmContractService;
import org.junit.jupiter.api.Test;

/**
 * The create face is a governed write, but this host has no compensation path for it; this test holds
 * that declaration.
 *
 * 建面是受治理的写，但本宿主没有撤销它的路径；本测试钉住这条声明。
 */
class CrmContractToolsTest {

    @Test
    void aCreateDeclaresNoRevokePath() {
        CrmContractTools.CreateTool tool = new CrmContractTools.CreateTool(
                mock(CrmContractService.class), mock(YudaoToolPermissions.class));
        assertEquals("none", tool.revokeClass(),
                "no compensator is registered for crm_contract, so a revoke could only fail");
    }
}
