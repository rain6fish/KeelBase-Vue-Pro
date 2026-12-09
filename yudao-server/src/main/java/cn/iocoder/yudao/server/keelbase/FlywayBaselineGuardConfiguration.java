// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import org.springframework.boot.flyway.autoconfigure.FlywayMigrationStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Puts the Flyway baseline preflight on the host's one Flyway instance.
 *
 * <p>Declared as a plain {@code @Configuration} rather than an auto-configuration so the component
 * scan registers it in the user phase. Spring Boot's {@code FlywayMigrationInitializer} asks the
 * context for a {@link FlywayMigrationStrategy} and, when one exists, calls it instead of {@code
 * flyway.migrate()}; this is the supported extension point, so it works on every start path — the dev
 * script, both compose files, and a customer's own {@code java -jar} — without editing any of them,
 * and without touching {@code baselineOnMigrate}, {@code baselineVersion}, or a migration file.
 *
 * 把 Flyway 基线预检挂到宿主唯一那个 Flyway 实例上。
 *
 * <p>刻意声明成普通 {@code @Configuration}、不是自动配置，好让组件扫描在**用户阶段**注册它。Spring Boot 的
 * {@code FlywayMigrationInitializer} 会向容器要一个 {@link FlywayMigrationStrategy}，有就改调它、不再直接调
 * {@code flyway.migrate()} —— 这是官方扩展点，故它对每条启动路径都生效：开发脚本、两份 compose、客户自己的
 * {@code java -jar}，三者都不必改动；也不碰 {@code baselineOnMigrate}、{@code baselineVersion} 或任何迁移文件。
 */
@Configuration(proxyBeanMethods = false)
class FlywayBaselineGuardConfiguration {

    @Bean
    FlywayMigrationStrategy keelbaseFlywayBaselineGuard() {
        return FlywayBaselineGuard::migrate;
    }
}
