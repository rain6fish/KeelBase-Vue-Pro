package cn.iocoder.yudao.module.oa.support;

import com.baomidou.mybatisplus.core.toolkit.PluginUtils;
import org.apache.ibatis.executor.statement.StatementHandler;
import org.apache.ibatis.plugin.Interceptor;
import org.apache.ibatis.plugin.Intercepts;
import org.apache.ibatis.plugin.Invocation;
import org.apache.ibatis.plugin.Signature;

import java.sql.Connection;
import java.util.regex.Pattern;

/**
 * Rewrites the PostgreSQL jsonb containment predicate into an H2 alias call for unit tests.
 *
 * Why: the mapper's booking-user filter is written for PostgreSQL
 * ({@code CAST(col AS jsonb) @> CAST(? AS jsonb)}), while the unit-test store is H2, which
 * supports neither the {@code jsonb} type nor the {@code @>} operator in any compatibility mode.
 * Rewriting the statement to {@code JSONB_CONTAINS(col, ?)} lets the same mapper code run on H2
 * once the test registers a H2 alias with that name.
 *
 * 将 PostgreSQL 的 jsonb 包含谓词改写为 H2 别名函数调用，仅用于单元测试。
 *
 * 原因：mapper 的预定人过滤按 PostgreSQL 编写（{@code CAST(col AS jsonb) @> CAST(? AS jsonb)}），
 * 而单测库是 H2，任何兼容模式都不支持 {@code jsonb} 类型与 {@code @>} 运算符。把语句改写成
 * {@code JSONB_CONTAINS(col, ?)}，只要测试里注册同名 H2 别名，同一份 mapper 代码就能在 H2 上运行。
 */
@Intercepts(@Signature(type = StatementHandler.class, method = "prepare", args = {Connection.class, Integer.class}))
public class H2JsonbContainsInterceptor implements Interceptor {

    private static final Pattern JSONB_CONTAINS = Pattern.compile(
            "CAST\\(\\s*([\\w\".]+)\\s+AS\\s+jsonb\\s*\\)\\s*@>\\s*CAST\\(\\s*\\?\\s+AS\\s+jsonb\\s*\\)",
            Pattern.CASE_INSENSITIVE);

    @Override
    public Object intercept(Invocation invocation) throws Throwable {
        PluginUtils.MPBoundSql boundSql = PluginUtils
                .mpStatementHandler((StatementHandler) invocation.getTarget()).mPBoundSql();
        String sql = boundSql.sql();
        String rewritten = JSONB_CONTAINS.matcher(sql).replaceAll("JSONB_CONTAINS($1, ?)");
        if (!rewritten.equals(sql)) {
            boundSql.sql(rewritten);
        }
        return invocation.proceed();
    }

}
