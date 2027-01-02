// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import cn.com.keelbase.runtime.pipeline.ModuleRoute;
import cn.com.keelbase.runtime.tool.AiTool;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.AnnotatedBeanDefinitionReader;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.mock.web.MockServletContext;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.support.GenericWebApplicationContext;

/**
 * <p>The governance layer's context test: every Spring declaration in this package is put into a real
 * container, and the result is asserted. Why it exists: this layer (aspects, tool faces, compensators,
 * the registry — 47 classes, about 1,500 countable lines) was guarded only by the scenario gate, which
 * exercises <em>behaviour</em>; nothing asked whether these beans can be wired at all. A duplicated
 * tool name, a route pointing at a tool nobody declared, or a constructor missing a dependency would
 * only surface when a real host starts. This test moves that moment into the build.
 *
 * <p>How: scan the package for {@code @Component} (which includes {@code @Configuration}), register a
 * mock for every dependency they declare — constructor parameters, {@code @Bean} method parameters and
 * {@code @Autowired} fields — then refresh. No database, no web server, no model: a wiring failure is
 * a wiring failure, independent of runtime data.
 *
 * 治理层的上下文测试：把本包里的每一个 Spring 声明装进一个**真容器**，看它们能不能装配起来。
 *
 * <p>为什么需要它。这一层（切面、工具面、补偿器、登记处，共 47 个类、约 1,500 行）此前只有场景门禁在保 ——
 * 门禁跑的是**行为**，而「这些 bean 能不能被容器装起来」从来没有一条单测问过：一个重复的工具名、一条指向
 * 没人声明过的工具的路由、一个漏了依赖的构造器，都要等到真宿主启动时才炸。这条测试把那个时刻提前到构建里。
 *
 * <p>做法：扫描本包所有 {@code @Component}（含 {@code @Configuration}），按它们的构造器、{@code @Bean}
 * 方法参数与 {@code @Autowired} 字段**逐个注册 mock**，然后刷新容器。它不连数据库、不起 Web 容器、不碰
 * 模型 —— 装配失败就是装配失败，与运行期数据无关。
 */
class YudaoGovernanceContextTest {

    private static GenericWebApplicationContext context;

    @BeforeAll
    static void bootTheGovernanceLayer() {
        List<Class<?>> declarations = governanceDeclarations();
        assertFalse(declarations.isEmpty(), "the scan found no governance declarations at all");

        // A web-aware container, because a @Configuration in this package enables MVC: without a
        // servlet context its handler mappings cannot be built, and the route layer this test exists to
        // check would silently be absent.
        // 用 web 容器：本包有一个 @Configuration 开启 MVC，没有 servlet 上下文时它的映射建不出来，
        // 这条测试要检查的那一层就会静默缺席。
        context = new GenericWebApplicationContext(new MockServletContext());
        // The deployment writes `spring.ai.mcp.server.enabled: false` in application.yaml. This test
        // only wires the governance layer, so it pins that default: without it, the MCP declaration
        // guard would see Spring AI's default-on and refuse a context that is never started.
        //
        // 本部署在 application.yaml 里写的是 `spring.ai.mcp.server.enabled: false`。这个测试只装配治理层，
        // 故把该默认值钉在这里：否则 MCP 声明守卫会读到 Spring AI 的默认启用，进而拒绝一个从不启动的上下文。
        context.getEnvironment().getPropertySources().addFirst(new MapPropertySource(
                "deployment-default", Map.of("spring.ai.mcp.server.enabled", "false")));
        // Register through the annotated reader, not registerBean: the reader also installs the
        // annotation processors (@Autowired, @Value, @Bean), which a bare registerBean call does not.
        // 经注解 reader 注册而不是 registerBean：reader 会一并装上注解处理器（@Autowired、@Value、
        // @Bean），裸调 registerBean 不会。
        var reader = new AnnotatedBeanDefinitionReader(context);
        declarations.forEach(reader::register);
        registerMocksFor(context, declarations);
        context.refresh();
    }

    @AfterAll
    static void closeTheContext() {
        if (context != null) {
            context.close();
        }
    }

    @Test
    void theRegistryStarts() {
        assertNotNull(context.getBean(GovernedModuleRegistry.class));
    }

    /**
     * <p>The scan is a package scan, so it also sees what the tests put in that package. A MockMvc stub
     * is a fixture and must not join the container: two tests declaring the same route red the build
     * with an ambiguous mapping, and neither of them did anything wrong on its own.
     *
     * <p>The exclusion is narrow on purpose. It must not become a way to stop the container from
     * mapping anything: the {@code @Configuration} that enables MVC is itself declared inside a test,
     * and it stays in — as do the layer's own production controllers, so a real duplicate route among
     * them still makes {@code refresh()} throw.
     *
     * <p>扫描是按包扫的，测试塞进这个包的东西也会被看见。MockMvc 桩是夹具、不该进容器；但排除必须窄：
     * 那份开启 MVC 的 {@code @Configuration} 同样声明在测试类里，它必须留下；这一层自己的生产控制器
     * 也必须留下，否则真正的重复路由就没人发现了。
     */
    @Test
    void theScanTakesTheLayerAndNotTheControllerFixturesInsideTests() {
        Set<Class<?>> declarations = new LinkedHashSet<>(governanceDeclarations());
        for (Class<?> type : declarations) {
            assertFalse(type.getEnclosingClass() != null && type.isAnnotationPresent(RestController.class),
                    type.getName() + " is a controller fixture declared inside a test; it must not join "
                            + "this container, or two tests carrying the same route red the build");
        }
        assertTrue(declarations.contains(YudaoAuditReaderWebConfigTest.MvcSupport.class),
                "the MVC-enabling configuration fixture must still be scanned, or nothing is mapped here");
        assertTrue(declarations.contains(AssistantAgentController.class),
                "a production controller must still be scanned, or a real duplicate route would go unnoticed");
        assertTrue(declarations.contains(YudaoAuditReaderWebConfig.class),
                "a production @Configuration must still be scanned");
        assertTrue(YudaoAuditReaderWebConfigTest.ApprovalStub.class
                        .isAnnotationPresent(RestController.class),
                "the excluded fixtures are real @RestController classes: the filter is doing work");
        assertTrue(YudaoAiOperateLogInterceptorTest.ApprovalStub.class
                        .isAnnotationPresent(RestController.class),
                "both colliding fixtures are real @RestController classes");
    }

    @Test
    void everyToolFaceDeclaresItselfConsistently() {
        var tools = context.getBeansOfType(AiTool.class);
        assertFalse(tools.isEmpty(), "no AiTool bean was produced — the tool faces are not wired");

        Set<String> names = new LinkedHashSet<>();
        for (var entry : tools.entrySet()) {
            AiTool tool = entry.getValue();
            assertFalse(tool.name() == null || tool.name().isBlank(), entry.getKey() + " has no name");
            assertFalse(tool.description() == null || tool.description().isBlank(),
                    tool.name() + " has no description");
            assertFalse(tool.riskLevel() == null || tool.riskLevel().isBlank(),
                    tool.name() + " has no risk level");
            assertTrue(names.add(tool.name()),
                    "two tools answer to the same name: " + tool.name());
        }
    }

    @Test
    void everyRoutePointsAtAToolThatExists() {
        var tools = context.getBeansOfType(AiTool.class).values().stream()
                .map(AiTool::name)
                .collect(Collectors.toSet());
        var routes = context.getBeansOfType(ModuleRoute.class);
        assertFalse(routes.isEmpty(), "no ModuleRoute bean was produced");

        for (var entry : routes.entrySet()) {
            String toolName = entry.getValue().toolName();
            assertFalse(toolName == null || toolName.isBlank(), entry.getKey() + " names no tool");
            assertTrue(tools.contains(toolName),
                    entry.getKey() + " proposes \"" + toolName + "\", which no tool face declares");
        }
    }

    /**
     * Two **different tool faces** must not claim the same phrase. Routing takes the first matching bean and
     * matches by substring; across configuration classes the order comes from scanning, not intent. The
     * real-stack gates found three such groups on 2026-11-02 — the generated module's `添加产品` losing to
     * the hand-written `加产品`, the demo module's write triggers identical to `CrmContactTools`, and the
     * receivable-plan phrases containing the receivable face's short ones. All three are disjoint now, and
     * this assertion pins the rule. Overlaps **within one configuration class** are out of scope: there the
     * declaration order answers (BPM's cancel/list, infra's delete/list).
     *
     * 两个**不同工具面**不得认同一个短语。
     *
     * <p>路由按 bean 顺序取第一个命中、且匹配是子串包含：跨配置文件时顺序由扫描决定，不是作者的本意。
     * 2026-11-02 的真栈门先后抓到三组——生成模块 `添加产品` 被手写 `加产品` 抢走、示例模块的写词与
     * `CrmContactTools` 完全同名、回款计划各短语包含回款面的短词。这三组已改成互不包含；本断言把规则固定下来。
     * 同一配置类内的重叠不在此列：那由类里的声明次序回答（如 BPM 的撤回/列出、infra 的删除/列出）。
     */
    @Test
    void noTwoToolFacesClaimTheSamePhrase() {
        List<ModuleRoute> routes = new ArrayList<>(context.getBeansOfType(ModuleRoute.class).values());
        assertFalse(routes.isEmpty(), "no ModuleRoute bean was produced");
        for (ModuleRoute left : routes) {
            for (ModuleRoute right : routes) {
                if (left == right || left.toolName().equals(right.toolName())
                        || toolFaceOf(left) == toolFaceOf(right)) {
                    continue;
                }
                for (String claimed : left.triggers()) {
                    for (String taken : right.triggers()) {
                        assertFalse(claimed.contains(taken) || taken.contains(claimed),
                                left.toolName() + " claims \"" + claimed + "\", which overlaps "
                                        + right.toolName() + "'s \"" + taken + "\"");
                    }
                }
            }
        }
    }

    private static Class<?> toolFaceOf(ModuleRoute route) {
        Class<?> enclosing = route.getClass().getEnclosingClass();
        return enclosing != null ? enclosing : route.getClass();
    }

    private static List<Class<?>> governanceDeclarations() {
        var scanner = new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter(new AnnotationTypeFilter(Component.class));
        List<Class<?>> found = new ArrayList<>();
        for (BeanDefinition definition : scanner.findCandidateComponents("cn.iocoder.yudao.server.keelbase")) {
            try {
                Class<?> type = Class.forName(definition.getBeanClassName());
                if (isAControllerFixtureInsideATest(type)) {
                    continue;
                }
                found.add(type);
            } catch (ClassNotFoundException e) {
                throw new IllegalStateException(
                        "scanned a class that cannot be loaded: " + definition.getBeanClassName(), e);
            }
        }
        return found;
    }

    /**
     * <p>{@code @RestController} is a {@code @Component}, so this package scan also sees the MockMvc
     * stubs the package's tests declare as nested classes. Two tests each declared an {@code ApprovalStub}
     * mapped to {@code POST /ai/confirmations/{token}/approve-by}, and the container refused to start
     * with an ambiguous mapping — a build red that neither test caused on its own.
     *
     * <p>Only controller fixtures nested in a test are skipped. Everything else the tests declare stays,
     * in particular the {@code @Configuration} that enables MVC: dropping it would leave this context
     * with no handler mapping at all, and the ambiguity this test exists to catch would stop firing.
     * A top-level class is never skipped, fixture or not, so a duplicate route among the layer's own
     * declarations still makes {@code refresh()} throw.
     *
     * <p>只跳过嵌在测试类里、且是 {@code @RestController} 的控制器夹具。测试声明的其它东西照旧保留 ——
     * 尤其是那份开启 MVC 的 {@code @Configuration}：把它滤掉，这个上下文里一条路由都不会注册，这条
     * 测试要抓的重复路由也就不再触发。顶层类（含夹具）一律不跳过，故这一层自己的声明之间若出现重复
     * 路由，{@code refresh()} 仍会抛错。
     */
    private static boolean isAControllerFixtureInsideATest(Class<?> type) {
        Class<?> enclosing = type.getEnclosingClass();
        return enclosing != null
                && enclosing.getSimpleName().endsWith("Test")
                && type.isAnnotationPresent(RestController.class);
    }

    /**
     * <p>Registers a mock for every dependency the declarations ask for, taken from three places:
     * constructor parameters, {@code @Bean} method parameters and {@code @Autowired} fields. Types
     * that are themselves declarations are skipped — the container supplies those; JDK and Spring
     * types are skipped too, because the container supplies them and a mock would shadow the real one.
     *
     * 为每个声明类所需的依赖注册一个 mock。依赖来自三处：构造器参数、{@code @Bean} 方法参数、
     * {@code @Autowired} 字段。已经作为声明注册过的类型跳过 —— 那一个由容器自己提供；JDK 与 Spring
     * 自带类型也跳过 —— 容器自己会给（{@code Environment} 之类），mock 它们反而会盖掉真实现。
     */
    private static void registerMocksFor(GenericWebApplicationContext ctx, List<Class<?>> declarations) {
        Set<Class<?>> declared = new LinkedHashSet<>(declarations);
        Set<Class<?>> dependencies = new LinkedHashSet<>();
        for (Class<?> type : declarations) {
            for (Constructor<?> constructor : type.getDeclaredConstructors()) {
                dependencies.addAll(List.of(constructor.getParameterTypes()));
            }
            for (Method method : type.getDeclaredMethods()) {
                if (method.isAnnotationPresent(Bean.class)) {
                    dependencies.addAll(List.of(method.getParameterTypes()));
                }
            }
            for (Field field : type.getDeclaredFields()) {
                if (field.isAnnotationPresent(Autowired.class)) {
                    dependencies.add(field.getType());
                }
            }
        }

        Set<Class<?>> properties = configurationPropertiesTypes(declarations);
        Set<Class<?>> produced = beanMethodReturnTypes(declarations);
        int index = 0;
        for (Class<?> dependency : dependencies) {
            if (dependency.isPrimitive() || dependency.isArray()
                    || dependency == List.class || dependency == Set.class
                    || suppliedByTheContainer(dependency)
                    || aDeclarationSupplies(dependency, declared)
                    || properties.contains(dependency)
                    || produced.contains(dependency)) {
                continue;
            }
            Object configuration = configurationPojo(dependency);
            if (configuration != null) {
                ctx.getBeanFactory().registerSingleton("configuration" + index++, configuration);
                continue;
            }
            ctx.getBeanFactory().registerSingleton("mockDependency" + index++, mock(dependency));
        }
    }

    /**
     * <p>The types named by `@EnableConfigurationProperties` are registered by the container during refresh and must
     * not be mocked. They cannot be asked for: the definitions are imported by `ConfigurationClassPostProcessor` during
     * refresh, and this runs **before** it — the bean factory answers "none" and the context throws "not refreshed yet".
     * Reading the annotation is the only answer available here; the bypass audit's `Properties` is what collided.
     *
     * `@EnableConfigurationProperties` 点名的类型由容器在 refresh 时注册，**不**该被 mock。
     *
     * <p>为什么只能从注解读、不能问容器：那些 bean 由 `ConfigurationClassPostProcessor` 在 refresh 阶段导入，
     * 本方法跑在 refresh **之前**——问 bean factory 会答「没有」（问 context 更会直接抛「尚未 refresh」）。
     * 读注解是唯一在此时可得的答案。丁的 `YudaoBypassAudit.Properties` 就是这样撞出两个候选的。
     */
    /**
     * <p>A `@ConfigurationProperties` class is **not** an external service: it carries defaults, and a mock leaves
     * every field null — which blows up any `@Bean` method that reads one while wiring (a null `adminApi` on
     * `WebProperties` did exactly that). A real instance is the right dependency here.
     *
     * `@ConfigurationProperties` 的类**不是外部服务**，它自带默认值；给 mock 会让它的字段全为 null，而某个 `@Bean`
     * 方法在装配时读这些字段就会炸（`WebProperties.getAdminApi()` 返回 null 就这样让本测试红过）。故给**真实实例**。
     */
    private static Object configurationPojo(Class<?> dependency) {
        if (!dependency.isAnnotationPresent(ConfigurationProperties.class)) {
            return null;
        }
        try {
            return dependency.getDeclaredConstructor().newInstance();
        } catch (ReflectiveOperationException notAConfigurationPojo) {
            return null;
        }
    }

    /**
     * <p>A type that some `@Bean` method **returns** is supplied by the package too and must not be mocked; the
     * parameter type and the produced type otherwise collide into two candidates (the bypass audit's writer did).
     *
     * 某个 `@Bean` 方法**返回**的类型也由本包提供，不该再 mock —— 参数类型与返回类型会撞成两个候选
     * （丁的 `YudaoBypassAuditWriter` 就是这样）。
     */
    private static Set<Class<?>> beanMethodReturnTypes(List<Class<?>> declarations) {
        Set<Class<?>> types = new LinkedHashSet<>();
        for (Class<?> type : declarations) {
            for (Method method : type.getDeclaredMethods()) {
                if (method.isAnnotationPresent(Bean.class)) {
                    types.add(method.getReturnType());
                }
            }
        }
        return types;
    }

    private static Set<Class<?>> configurationPropertiesTypes(List<Class<?>> declarations) {
        Set<Class<?>> types = new LinkedHashSet<>();
        for (Class<?> type : declarations) {
            EnableConfigurationProperties declared = type.getAnnotation(EnableConfigurationProperties.class);
            if (declared != null) {
                types.addAll(List.of(declared.value()));
            }
        }
        return types;
    }


    /**
     * <p>When a declaration implements or extends the dependency type, that bean supplies it; mocking
     * the interface as well would leave two candidates — which is exactly how {@code IdentityResolver}
     * collided the first time this test ran.
     *
     * 依赖类型**被某个声明类实现/继承**时，由那一个 bean 提供，不再给接口塞 mock ——
     * 否则同一个接口会有两个候选（{@code IdentityResolver} 就这样撞上过）。
     */
    private static boolean aDeclarationSupplies(Class<?> dependency, Set<Class<?>> declared) {
        for (Class<?> candidate : declared) {
            if (dependency.isAssignableFrom(candidate)) {
                return true;
            }
        }
        return false;
    }

    /**
     * <p>English: only JDK {@code java.*} types are skipped. {@code javax.*} is not container-supplied —
     * a bare context has no {@code javax.sql.DataSource}, and skipping it leaves the declaring bean
     * unwired (which is how F-14's {@code YudaoCallerDirectory} turned this test red). {@code javax.*}
     * dependencies therefore get a mock like any other.
     *
     * 只有这几样是容器**自己**一定给的（环境、上下文、事件总线、资源加载、消息源）；其余 Spring 类型
     * 例如 {@code PlatformTransactionManager} 在空容器里并不存在，必须 mock，否则装配直接失败。
     *
     * <p>跳过只看 JDK 的 {@code java.*}：{@code javax.*} **不是**容器自带 —— 空容器里没有
     * {@code javax.sql.DataSource}，跳过它会让声明的那个 bean 装配不上（F-14 的
     * {@code YudaoCallerDirectory} 就这样让本测试红过）。所以 {@code javax.*} 一律照常 mock。
     */
    private static final Set<String> SUPPLIED_BY_THE_CONTAINER = Set.of(
            "org.springframework.core.env.Environment",
            "org.springframework.context.ApplicationContext",
            "org.springframework.context.ApplicationEventPublisher",
            "org.springframework.context.MessageSource",
            "org.springframework.beans.factory.BeanFactory",
            "org.springframework.core.io.ResourceLoader");

    private static boolean suppliedByTheContainer(Class<?> type) {
        String name = type.getName();
        return name.startsWith("java.")
                || SUPPLIED_BY_THE_CONTAINER.contains(name);
    }
}
