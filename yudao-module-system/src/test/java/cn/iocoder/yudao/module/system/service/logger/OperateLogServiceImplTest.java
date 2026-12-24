package cn.iocoder.yudao.module.system.service.logger;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.framework.test.core.util.RandomUtils;
import cn.iocoder.yudao.framework.common.biz.system.logger.dto.OperateLogCreateReqDTO;
import cn.iocoder.yudao.module.system.api.logger.dto.OperateLogPageReqDTO;
import cn.iocoder.yudao.module.system.controller.admin.logger.vo.operatelog.OperateLogPageReqVO;
import cn.iocoder.yudao.module.system.dal.dataobject.logger.OperateLogDO;
import cn.iocoder.yudao.module.system.dal.mysql.logger.OperateLogMapper;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Import;

import static cn.iocoder.yudao.framework.common.util.date.LocalDateTimeUtils.buildBetweenTime;
import static cn.iocoder.yudao.framework.common.util.date.LocalDateTimeUtils.buildTime;
import static cn.iocoder.yudao.framework.common.util.object.ObjectUtils.cloneIgnoreId;
import static cn.iocoder.yudao.framework.test.core.util.AssertUtils.assertPojoEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Import({OperateLogServiceImpl.class})
public class OperateLogServiceImplTest extends BaseDbUnitTest {

    @Resource
    private OperateLogService operateLogServiceImpl;

    @Resource
    private OperateLogMapper operateLogMapper;

    @Test
    public void testCreateOperateLog() {
        OperateLogCreateReqDTO reqVO = RandomUtils.randomPojo(OperateLogCreateReqDTO.class);

        // 调研
        operateLogServiceImpl.createOperateLog(reqVO);
        // 断言
        OperateLogDO operateLogDO = operateLogMapper.selectOne(null);
        assertPojoEquals(reqVO, operateLogDO);
    }

    @Test
    public void testCreateOperateLog_longAction_truncatedToColumnWidth() {
        OperateLogCreateReqDTO reqVO = RandomUtils.randomPojo(OperateLogCreateReqDTO.class,
                o -> o.setAction("a".repeat(3000)));

        operateLogServiceImpl.createOperateLog(reqVO);

        OperateLogDO operateLogDO = operateLogMapper.selectOne(null);
        assertEquals(2000, operateLogDO.getAction().length());
        assertTrue(operateLogDO.getAction().endsWith("…（已截断）"));
    }

    @Test
    public void testCreateOperateLog_longExtra_truncatedToColumnWidth() {
        OperateLogCreateReqDTO reqVO = RandomUtils.randomPojo(OperateLogCreateReqDTO.class,
                o -> o.setExtra("x".repeat(3000)));

        operateLogServiceImpl.createOperateLog(reqVO);

        OperateLogDO operateLogDO = operateLogMapper.selectOne(null);
        assertEquals(2000, operateLogDO.getExtra().length());
        assertTrue(operateLogDO.getExtra().endsWith("…（已截断）"));
    }

    @Test
    public void testCreateOperateLog_longShortColumns_truncatedToColumnWidth() {
        OperateLogCreateReqDTO reqVO = RandomUtils.randomPojo(OperateLogCreateReqDTO.class, o -> {
            o.setTraceId("t".repeat(100));
            o.setType("类".repeat(60));
            o.setSubType("子".repeat(60));
            o.setRequestMethod("M".repeat(30));
            o.setUserIp("1".repeat(60));
        });

        operateLogServiceImpl.createOperateLog(reqVO);

        OperateLogDO operateLogDO = operateLogMapper.selectOne(null);
        assertEquals(64, operateLogDO.getTraceId().length());
        assertEquals(50, operateLogDO.getType().length());
        assertEquals(50, operateLogDO.getSubType().length());
        assertEquals(16, operateLogDO.getRequestMethod().length());
        assertEquals(50, operateLogDO.getUserIp().length());
        for (String value : new String[]{operateLogDO.getTraceId(), operateLogDO.getType(),
                operateLogDO.getSubType(), operateLogDO.getRequestMethod(), operateLogDO.getUserIp()}) {
            assertTrue(value.endsWith("…（已截断）"), value);
        }
    }

    @Test
    public void testCreateOperateLog_longRequestUrl_truncatedToColumnWidth() {
        OperateLogCreateReqDTO reqVO = RandomUtils.randomPojo(OperateLogCreateReqDTO.class,
                o -> o.setRequestUrl("/admin-api/system/user?" + "a".repeat(400)));

        operateLogServiceImpl.createOperateLog(reqVO);

        OperateLogDO operateLogDO = operateLogMapper.selectOne(null);
        assertEquals(255, operateLogDO.getRequestUrl().length());
        assertTrue(operateLogDO.getRequestUrl().endsWith("…（已截断）"));
    }

    @Test
    public void testCreateOperateLog_longUserAgent_truncatedToColumnWidth() {
        OperateLogCreateReqDTO reqVO = RandomUtils.randomPojo(OperateLogCreateReqDTO.class,
                o -> o.setUserAgent("Mozilla/5.0 " + "a".repeat(700)));

        operateLogServiceImpl.createOperateLog(reqVO);

        OperateLogDO operateLogDO = operateLogMapper.selectOne(null);
        assertEquals(512, operateLogDO.getUserAgent().length());
        assertTrue(operateLogDO.getUserAgent().endsWith("…（已截断）"));
    }

    @Test
    public void testCreateOperateLog_surrogatePairAtCut_isNotSplit() {
        // 截断点正好落在 emoji 的两个 char 之间，必须整体舍弃而不是留下半个代理对
        OperateLogCreateReqDTO reqVO = RandomUtils.randomPojo(OperateLogCreateReqDTO.class,
                o -> o.setAction("a".repeat(1993) + "😀" + "b".repeat(1000)));

        operateLogServiceImpl.createOperateLog(reqVO);

        String action = operateLogMapper.selectOne(null).getAction();
        assertTrue(action.length() <= 2000);
        for (int i = 0; i < action.length(); i++) {
            char c = action.charAt(i);
            if (Character.isHighSurrogate(c)) {
                assertTrue(i + 1 < action.length() && Character.isLowSurrogate(action.charAt(i + 1)),
                        "高位代理后必须是低位代理: index " + i);
                i++;
            } else {
                assertFalse(Character.isLowSurrogate(c), "不得出现孤立的低位代理: index " + i);
            }
        }
    }

    @Test
    public void testGetOperateLogPage_vo() {
        // 构造操作日志
        OperateLogDO operateLogDO = RandomUtils.randomPojo(OperateLogDO.class, o -> {
            o.setUserId(2048L);
            o.setBizId(999L);
            o.setType("订单");
            o.setSubType("创建订单");
            o.setAction("修改编号为 1 的用户信息");
            o.setCreateTime(buildTime(2021, 3, 6));
        });
        operateLogMapper.insert(operateLogDO);
        // 测试 userId 不匹配
        operateLogMapper.insert(cloneIgnoreId(operateLogDO, o -> o.setUserId(1024L)));
        // 测试 bizId 不匹配
        operateLogMapper.insert(cloneIgnoreId(operateLogDO, o -> o.setBizId(888L)));
        // 测试 type 不匹配
        operateLogMapper.insert(cloneIgnoreId(operateLogDO, o -> o.setType("退款")));
        // 测试 subType 不匹配
        operateLogMapper.insert(cloneIgnoreId(operateLogDO, o -> o.setSubType("创建退款")));
        // 测试 action 不匹配
        operateLogMapper.insert(cloneIgnoreId(operateLogDO, o -> o.setAction("修改编号为 1 退款信息")));
        // 测试 createTime 不匹配
        operateLogMapper.insert(cloneIgnoreId(operateLogDO, o -> o.setCreateTime(buildTime(2021, 2, 6))));

        // 构造调用参数
        OperateLogPageReqVO reqVO = new OperateLogPageReqVO();
        reqVO.setUserId(2048L);
        reqVO.setBizId(999L);
        reqVO.setType("订");
        reqVO.setSubType("订单");
        reqVO.setAction("用户信息");
        reqVO.setCreateTime(buildBetweenTime(2021, 3, 5, 2021, 3, 7));

        // 调用
        PageResult<OperateLogDO> pageResult = operateLogServiceImpl.getOperateLogPage(reqVO);
        // 断言，只查到了一条符合条件的
        assertEquals(1, pageResult.getTotal());
        assertEquals(1, pageResult.getList().size());
        assertPojoEquals(operateLogDO, pageResult.getList().get(0));
    }

    @Test
    public void testGetOperateLogPage_dto() {
        // 构造操作日志
        OperateLogDO operateLogDO = RandomUtils.randomPojo(OperateLogDO.class, o -> {
            o.setUserId(2048L);
            o.setBizId(999L);
            o.setType("订单");
        });
        operateLogMapper.insert(operateLogDO);
        // 测试 userId 不匹配
        operateLogMapper.insert(cloneIgnoreId(operateLogDO, o -> o.setUserId(1024L)));
        // 测试 bizId 不匹配
        operateLogMapper.insert(cloneIgnoreId(operateLogDO, o -> o.setBizId(888L)));
        // 测试 type 不匹配
        operateLogMapper.insert(cloneIgnoreId(operateLogDO, o -> o.setType("退款")));

        // 构造调用参数
        OperateLogPageReqDTO reqDTO = new OperateLogPageReqDTO();
        reqDTO.setUserId(2048L);
        reqDTO.setBizId(999L);
        reqDTO.setType("订单");

        // 调用
        PageResult<OperateLogDO> pageResult = operateLogServiceImpl.getOperateLogPage(reqDTO);
        // 断言，只查到了一条符合条件的
        assertEquals(1, pageResult.getTotal());
        assertEquals(1, pageResult.getList().size());
        assertPojoEquals(operateLogDO, pageResult.getList().get(0));
    }

}
