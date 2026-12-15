// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;

import cn.iocoder.yudao.module.crm.service.receivable.CrmReceivablePlanService;
import org.junit.jupiter.api.Test;

/**
 * The create face is a governed write, but this host has no compensation path for it; this test holds
 * that declaration.
 *
 * 建面是受治理的写，但本宿主没有撤销它的路径；本测试钉住这条声明。
 */
class CrmReceivablePlanToolsTest {

    @Test
    void aCreateDeclaresNoRevokePath() {
        CrmReceivablePlanTools.CreateTool tool = new CrmReceivablePlanTools.CreateTool(
                mock(CrmReceivablePlanService.class), mock(YudaoToolPermissions.class));
        assertEquals("none", tool.revokeClass(),
                "no compensator is registered for crm_receivable_plan, so a revoke could only fail");
    }
}
