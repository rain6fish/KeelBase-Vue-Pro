package cn.iocoder.yudao.module.ai1.util;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.ConnectException;
import java.nio.channels.ClosedChannelException;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * {@link Ai1Utils} 的单元测试
 *
 * @author 芋道源码
 */
public class Ai1UtilsTest {

    @Test
    public void testDescribeFailure_rootCauseIsAppended() {
        // Prepare: an SDK-style wrapper — the top names the call, the cause is a ConnectException with no message.
        // 准备参数：SDK 式的包装 —— 顶层说的是哪次调用失败，根因是一个没有消息的 ConnectException
        RuntimeException wrapper = new RuntimeException("Client failed to initialize by explicit API call",
                new ConnectException());

        // Call, and assert the root-cause class enters the sentence — which is how the classifier sees a refusal.
        // 调用，并断言：根因类名进入句子，分类器据此认出「连接被拒」
        assertEquals("Client failed to initialize by explicit API call (caused by ConnectException)",
                Ai1Utils.describeFailure(wrapper));
    }

    @Test
    public void testDescribeFailure_wholeChainIsListed() {
        // Prepare: a three-deep cause chain — the informative link is not always the last one.
        // 准备参数：三层因果链 —— 有信息的那一节不总是最后一节
        Exception deep = new IOException("Connection refused");
        Exception mid = new IllegalStateException("middle", deep);
        Exception top = new RuntimeException("top", mid);

        // Call, and assert the whole chain travels, outermost first.
        // 调用，并断言：整条链自外向内带走
        assertEquals("top (caused by IllegalStateException: middle -> IOException: Connection refused)",
                Ai1Utils.describeFailure(top));
    }

    @Test
    public void testDescribeFailure_refusedConnectChainKeepsTheConnectSignal() {
        // Prepare the chain the MCP SDK produces when the endpoint refuses, as seen on the real stack:
        // ConnectException sits in the middle and a closed channel is its own symptom at the end.
        // 准备参数：端点拒绝连接时 MCP SDK 产出的链（真栈所见的形状）：ConnectException 在中间，
        // 链尾是它自身的症状 ClosedChannelException。
        ConnectException refused = new ConnectException();
        refused.initCause(new ClosedChannelException());
        RuntimeException top = new RuntimeException("Client failed to initialize by explicit API call", refused);

        // Call, and assert the connect signal survives in the sentence even though the chain goes deeper.
        // 调用，并断言：链更深时「连接被拒」的信号仍在句子里
        assertEquals("Client failed to initialize by explicit API call"
                        + " (caused by ConnectException -> ClosedChannelException)",
                Ai1Utils.describeFailure(top));
    }

    @Test
    public void testDescribeFailure_withoutCauseKeepsTheTopMessage() {
        // Call, and assert nothing is appended without a cause.
        // 调用，并断言：没有根因时一字不加
        assertEquals("dial failed", Ai1Utils.describeFailure(new IllegalStateException("dial failed")));
    }

}
