// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.module.ai1.harness.audit;

import cn.hutool.core.util.StrUtil;

import java.util.Locale;

/**
 * The action word and failure categories shared by the two connectivity probes (MCP and provider).
 *
 * <p>Both probes leave a row on the host's audit chain, and a reader filtering that chain must get the
 * same word for the same act no matter which probe produced the row. So the word and the category map
 * live here once instead of twice.
 *
 * <p>The action is {@value #ACTION}: `audit-payload`'s `action` is a closed enum with no word for a
 * connect test, and `analyze` is the nearest existing one — a diagnostic act that is neither a tool
 * call nor a write. What the row is really about is said at the start of `detail`, which calls it a
 * connectivity test, so a reader can tell it apart from the assistant's own analyses without
 * borrowing a word from outside the contract. The word is provisional: it changes only if the
 * vocabulary gains one of its own for a probe.
 *
 * 两条连通探测（MCP 与供应商）共用的动作词与失败类别。
 *
 * <p>两条探测都往宿主的审计链上写一行，而在链上筛行的读者，无论行由哪条探测产生，同一个动作都应读到
 * 同一个词。故这个词与类别映射放在这里一份，而不是两处各写一遍。
 *
 * <p>动作是 {@value #ACTION}：`audit-payload` 的 `action` 是闭枚举，没有连通测试的词，语义最近的是
 * `analyze` —— 一次诊断，既不是工具调用、也不是一次写。这一行真正说的是什么，写在 `detail` 开头：
 * 它自称一次连通测试，读者于是能把它与助手自己的分析分开，而不必往契约之外借一个词。这个词是**过渡**
 * 安排：只有词表将来为探测添了自己的词，才换。
 */
public final class Ai1ConnectAudit {

    public static final String ACTION = "analyze";

    /** The same "no identity" sentinel the runtime's own rows use. / 与运行时自己的行同一个「没有身份」哨兵。 */
    public static final String NO_IDENTITY = "0";

    private Ai1ConnectAudit() {
    }

    /**
     * The category of a failure, with the cause chain folded in. A wrapper's message can be a sentence
     * that names nothing ("Client failed to initialize by explicit API call"), while the chain's classes
     * say what happened; both are read, and the mapping below stays the same.
     *
     * 失败的类别，把因果链折进来。包装异常的消息可能是一句什么都不指名的话（「Client failed to
     * initialize by explicit API call」），而链上的类名说明了发生了什么；两者都读，下面的映射不变。
     */
    public static String errorCategory(Throwable failure) {
        StringBuilder words = new StringBuilder();
        Throwable cause = failure;
        for (int depth = 0; cause != null && depth < 5; depth++) {
            words.append(cause.getClass().getSimpleName()).append(' ');
            if (StrUtil.isNotBlank(cause.getMessage())) {
                words.append(cause.getMessage()).append(' ');
            }
            cause = cause.getCause() == cause ? null : cause.getCause();
        }
        return errorCategory(words.toString());
    }

    /**
     * The category, not the whole sentence: a reader filtering the chain asks "timeouts or refusals",
     * and the wording of an exception is the implementer's to change.
     *
     * 要的是类别、不是整句话：在链上筛行的读者问的是「超时还是拒绝」，而异常的措辞是实现方可改的东西。
     */
    public static String errorCategory(String message) {
        if (StrUtil.isBlank(message)) {
            return "unknown";
        }
        String lower = message.toLowerCase(Locale.ROOT);
        if (message.contains("配置不完整")) {
            return "config";
        }
        if (lower.contains("timed out") || lower.contains("timeout") || message.contains("超时")) {
            return "timeout";
        }
        // Class names count too: a JDK connect failure can carry no message at all, and the chain's
        // class is then the only word that says what happened.
        // 类名也算在内：JDK 的建连失败可能一个字的 message 都没有，链上的类名就是唯一说明发生了什么的东西。
        if (lower.contains("unknownhost") || lower.contains("unresolvedaddress")
                || lower.contains("name or service not known") || lower.contains("nodename nor servname")) {
            return "dns";
        }
        if (lower.contains("connection refused") || lower.contains("connection reset")
                || lower.contains("connectexception") || lower.contains("closedchannel")) {
            return "connect";
        }
        if (lower.contains("unauthorized") || lower.contains("forbidden")
                || lower.contains(" 401") || lower.contains(" 403")) {
            return "auth";
        }
        return "other";
    }

    /** One line, at most 160 characters: a wrapped exception message must not break the row. / 单行、至多 160 字符。 */
    public static String clip(String text) {
        String flat = text.replaceAll("\\s+", " ").trim();
        return flat.length() <= 160 ? flat : flat.substring(0, 160);
    }

}
