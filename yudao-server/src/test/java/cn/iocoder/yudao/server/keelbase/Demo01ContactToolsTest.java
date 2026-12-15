// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import cn.com.keelbase.runtime.identity.Principal;
import cn.com.keelbase.runtime.tool.ToolResult;
import cn.iocoder.yudao.module.infra.controller.admin.demo.demo01.vo.Demo01ContactSaveReqVO;
import cn.iocoder.yudao.module.infra.dal.dataobject.demo.demo01.Demo01ContactDO;
import cn.iocoder.yudao.module.infra.service.demo.demo01.Demo01ContactService;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

/**
 * The write half of the demo contact tool face. The one thing this test measures is the before-snapshot:
 * a tool called "rename" also sets {@code sex} and {@code description}, and the earlier shape is the only
 * thing that lets a trace show those three changes rather than a new name alone. The snapshot carries the
 * read tool's projection and is read before the write.
 *
 * demo 联系人工具面的写侧。本测试量的是 before 快照：一个名叫「改名」的工具同时写下 `sex` 与 `description`，
 * 而早先的样子正是让轨迹看得见这三处改动、而不只是一个新名字的唯一东西。快照走读工具那份投影，且在写之前读出。
 */
class Demo01ContactToolsTest {

    private static final String CALLER = "42";

    private Demo01ContactService service;
    private Demo01ContactTools.CreateTool createTool;
    private Demo01ContactTools.RenameTool renameTool;

    @BeforeEach
    void setUp() {
        service = mock(Demo01ContactService.class);
        createTool = new Demo01ContactTools.CreateTool(service);
        renameTool = new Demo01ContactTools.RenameTool(service);
    }

    @Test
    void aRenameDeclaresNoRevokePathWhileACreateStaysRevocable() {
        assertEquals("none", renameTool.revokeClass(),
                "the compensator only deletes a create, so a rename cannot be undone here");
        assertEquals("local_compensate", createTool.revokeClass(),
                "a create on the same result type stays locally revocable");
    }

    @Test
    void theRenameHandsBackTheRowAsItWasBeforeItWrites() {
        Demo01ContactDO existing = new Demo01ContactDO();
        existing.setId(9L);
        existing.setName("旧名字");
        existing.setSex(0);
        existing.setDescription("旧简介");
        when(service.getDemo01Contact(9L)).thenReturn(existing);

        ToolResult result = renameTool.execute(Map.of("id", 9, "name", "新名字"), caller());

        assertTrue(result.success());
        assertTrue(result.beforeSnapshot().contains("旧名字"), "the ledger answers what changed");
        assertTrue(result.beforeSnapshot().contains("\"sex\":0"),
                "the rename also writes sex; the snapshot has to cover it");
        assertTrue(result.beforeSnapshot().contains("\"description\":\"旧简介\""),
                "the rename also writes description; the snapshot has to cover it");
        assertFalse(result.beforeSnapshot().contains("新名字"),
                "the snapshot is the earlier shape, not the written one");
        assertFalse(result.beforeSnapshot().contains("renamed by tool"),
                "the snapshot is the earlier shape, not the written one");
    }

    @Test
    void theSnapshotIsReadBeforeTheWrite() {
        Demo01ContactDO existing = new Demo01ContactDO();
        existing.setId(9L);
        existing.setName("旧名字");
        when(service.getDemo01Contact(9L)).thenReturn(existing);

        renameTool.execute(Map.of("id", 9, "name", "新名字"), caller());

        InOrder order = inOrder(service);
        order.verify(service).getDemo01Contact(9L);
        order.verify(service).updateDemo01Contact(any(Demo01ContactSaveReqVO.class));
    }

    private static Principal caller() {
        return new Principal(CALLER, Principal.ROLE_USER);
    }
}
