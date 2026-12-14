// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

/**
 * <p>The authenticated caller of the MCP request currently being served. The gate
 * ({@link YudaoMcpAuthGate}) sets it after the super-administrator check and clears it in
 * {@code finally}; a governed MCP callback reads it at call time, because the publisher is assembled
 * once while every call belongs to a different request.
 *
 * <p>An absent value is not a caller: the callback then hands the engine the runtime's no-identity
 * sentinel, which the engine refuses. It never falls back to the host directory's owner.
 *
 * <p>MCP 请求当前服务的已认证调用方。闸（{@link YudaoMcpAuthGate}）在超管校验之后设置、在
 * {@code finally} 清除；受治理的 MCP 回调在调用时读取它，因为发布器只装配一次，而每次调用属于不同的请求。
 *
 * <p>没有值不等于「有调用方」：此时回调交给引擎的是运行时的无身份哨兵，引擎会拒绝。它绝不回落成宿主名录里
 * 的所有者。
 */
public final class YudaoMcpCaller {

    private static final ThreadLocal<String> CALLER = new ThreadLocal<>();

    private YudaoMcpCaller() {
    }

    static void set(String subject) {
        CALLER.set(subject);
    }

    static void clear() {
        CALLER.remove();
    }

    public static String current() {
        return CALLER.get();
    }
}
