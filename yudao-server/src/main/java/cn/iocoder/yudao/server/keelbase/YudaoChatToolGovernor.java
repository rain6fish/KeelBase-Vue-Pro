// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import cn.com.keelbase.runtime.engine.ExecutionOutcome;
import cn.com.keelbase.runtime.engine.GovernedExecutionEngine;
import cn.com.keelbase.runtime.governance.GovernancePolicyStore;
import cn.com.keelbase.runtime.identity.Principal;
import cn.com.keelbase.runtime.tool.AiTool;
import cn.com.keelbase.runtime.tool.ToolParameter;
import cn.com.keelbase.runtime.tool.ToolRegistry;
import cn.com.keelbase.runtime.tool.ToolResult;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.module.ai.framework.ai.core.ChatToolGovernor;
import cn.iocoder.yudao.module.ai.tool.method.Person;
import cn.iocoder.yudao.module.ai.tool.method.PersonService;
import cn.iocoder.yudao.module.ai1.harness.governance.Ai1GovernedOutcome;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.stereotype.Component;

/**
 * Puts the chat path's sample tools under the same engine as everything else.
 *
 * <p><b>The gap this closes.</b> {@code AiChatMessageServiceImpl} resolves a role's tool names and
 * hands the callbacks straight to the model. Until now that was latent — the AI HTTP surface answers
 * 404 — but the moment the surface is re-enabled, those eight {@code ps_*} tools run with no risk
 * level, no identity check, no confirmation and no audit row. This component is the host side of
 * {@link ChatToolGovernor}: the chat path keeps the delegate's own tool definition (so the model sees
 * exactly the schema it saw before), while every call is routed to {@link GovernedExecutionEngine}.
 *
 * <p><b>Reads run, writes do not.</b> The five query tools declare R1 and execute immediately, leaving
 * audit rows behind. The three write tools declare R2 and, once registered, get an {@code enabled:false}
 * policy entry through {@link GovernancePolicyStore#ensureDisabled}; an administrator enables them one
 * by one in the Policy Center. That entry is the switch — there is purposefully no second property
 * beside it, because a second switch would be a weaker copy of the decision the engine already makes.
 * No token is issued: the in-memory store has no durable result id, so a confirmation's later executor
 * would promise something it cannot deliver.
 *
 * <p><b>Host-assembled, never in the deployment catalogue.</b> The adapters register as
 * {@link ToolRegistry.Origin#HOST_ASSEMBLED}, so {@code catalogue()} — the list every ai1 agent gets —
 * does not gain them. No bean here hands a {@code ToolCallback} to Spring AI either; the governed
 * callback is built per prompt, which keeps the MCP surface at zero tools.
 *
 * <p><b>What the model sees when a write is refused.</b> The engine answers {@code blocked}; the
 * adapter body never runs, and the model is told the call did not run rather than being handed an empty
 * result that looks like success.
 *
 * 把聊天路径的示例工具纳入与其它一切相同的引擎。
 *
 * <p><b>它补的是哪个缺口。</b>{@code AiChatMessageServiceImpl} 解析角色的工具名，然后把回调直接交给模型。
 * 此前这是**潜在**的 —— AI 的 HTTP 面答 404 —— 但该面一旦重新打开，那八个 {@code ps_*} 工具就会在没有风险级、
 * 没有身份校验、没有确认、不写审计行的情况下运行。本组件是 {@link ChatToolGovernor} 的宿主侧实现：聊天路径
 * 保留 delegate 自己的工具定义（模型看到的 schema 与从前**一字不差**），而每次调用都落进
 * {@link GovernedExecutionEngine}。
 *
 * <p><b>读照跑，写不跑。</b>五个查询工具声明 R1、调用即执行并留下审计行。三个写工具声明 R2，注册后由
 * {@link GovernancePolicyStore#ensureDisabled} 落一条 {@code enabled:false} 策略；管理员在策略中心逐个放开。
 * 那条策略就是开关 —— 这里**刻意**不再加第二个配置项，因为第二个开关只会是引擎已经做出的判断的更弱一份。
 * 不发确认 token：内存表没有可持久化的结果 id，确认之后要执行它的人会给出一个兑现不了的承诺。
 *
 * <p><b>宿主装配，绝不出现在部署目录里。</b>适配器以 {@link ToolRegistry.Origin#HOST_ASSEMBLED} 注册，故
 * {@code catalogue()} —— 每个 ai1 agent 拿到的那份清单 —— 不会多出它们。这里也没有任何 bean 把
 * {@code ToolCallback} 交给 Spring AI：受治理的回调是每次装配 prompt 时现造的，MCP 面因此仍是零工具。
 *
 * <p><b>写被挡住时模型看到什么。</b>引擎答 {@code blocked}；适配器执行体根本不跑，模型被告知这次调用没有执行，
 * 而不是拿到一个看起来像成功的空结果。
 */
@Component
public class YudaoChatToolGovernor implements ChatToolGovernor {

    /** The same "no identity" sentinel the host's other governed paths use. / 与宿主其它受治理路径同一个「没有身份」哨兵。 */
    private static final String NO_IDENTITY = "0";
    private static final String READ = "R1";
    private static final String WRITE = "R2";
    /** Namespaces the chat conversation so a console trace cannot mistake it for its own numeric id. / 给聊天会话加前缀，控制台 trace 便不会把它当成自己的数字 id。 */
    private static final String CHAT_CONVERSATION_PREFIX = "yudao-chat:";
    /** The shape {@code GovernedTool.call} answers when the input is not a JSON object. / 入参不是 JSON 对象时 {@code GovernedTool.call} 的形状。 */
    private static final String INVALID_ARGUMENTS = "{\"status\":\"invalid_arguments\"}";
    private static final int MAX_LISTED_PERSONS = 50;
    private static final List<String> WRITE_TOOLS =
            List.of("ps_create_person", "ps_update_person", "ps_delete_person");
    /**
     * Every sample tool this governor is responsible for, whether or not it won the registration.
     * Kept as its own set so a name lost to another registrar still fails closed instead of running
     * raw.
     *
     * 本治理器负责的全部示例工具，无论它是否抢到注册。单独成集，使被别的注册方占走的名字仍然
     * 失败关闭，而不是原样运行。
     */
    static final Set<String> SAMPLE_TOOLS = Set.of(
            "ps_create_person", "ps_get_person_by_id", "ps_get_all_persons",
            "ps_update_person", "ps_delete_person", "ps_search_by_job_title",
            "ps_filter_by_sex", "ps_filter_by_age");

    private final GovernedExecutionEngine engine;
    private final ToolRegistry tools;
    private final GovernancePolicyStore policy;
    private final YudaoAdministrator administrators;
    private final PersonService persons;
    /** The names this component actually registered, so it never hijacks a name someone else owns. / 本组件真正注册成功的名字，故不会劫持别人的同名工具。 */
    private final Set<String> owned = new LinkedHashSet<>();

    public YudaoChatToolGovernor(GovernedExecutionEngine engine, ToolRegistry tools,
                                 GovernancePolicyStore policy, YudaoAdministrator administrators,
                                 PersonService persons) {
        this.engine = engine;
        this.tools = tools;
        this.policy = policy;
        this.administrators = administrators;
        this.persons = persons;
        register();
        List<String> writes = new ArrayList<>();
        for (String write : WRITE_TOOLS) {
            if (owned.contains(write)) {
                writes.add(write);
            }
        }
        if (!writes.isEmpty()) {
            policy.ensureDisabled(writes);
        }
    }

    /**
     * Wraps a resolved callback for the model. A sample name this governor did not win at registration
     * is refused, not passed through: the registry already carried that name, so the engine never saw
     * this adapter's body and a raw delegate would run with no policy, identity or audit. Names outside
     * the sample set are left untouched — they belong to someone else.
     *
     * 把解析出的回调包装后交给模型。本治理器在注册时没抢到的示例名会被拒绝，而不是原样透传：注册表里
     * 已有同名工具，引擎从未拿到本适配器的执行体，原始 delegate 会以无策略、无身份、无审计的方式运行。
     * 示例集之外的名字原样保留 —— 它们属于别人。
     */
    @Override
    public ToolCallback govern(String toolName, ToolCallback delegate, Long userId, Long conversationId) {
        if (toolName == null || !SAMPLE_TOOLS.contains(toolName)) {
            return delegate;
        }
        if (!owned.contains(toolName)) {
            return new RefusedSampleTool(delegate);
        }
        // Captured here, on the thread that assembled the prompt; the model's tool loop may run on a
        // thread that never had a caller.
        //
        // 在这里捕获 —— 这是装配 prompt 的那条线程；模型驱动的工具循环可能跑在一条从未有过调用方的线程上。
        Principal principal = principal(userId);
        String conversation = conversationId == null ? null : CHAT_CONVERSATION_PREFIX + conversationId;
        return new GovernedChatToolCallback(toolName, delegate, engine, principal, conversation);
    }

    /**
     * The chat path's fail-closed twin of {@link #govern}: a name this host does not govern is refused,
     * never handed back raw. The delegate's schema is kept so the model sees what it saw before; every
     * call answers with the engine's blocked sentence and the delegate body never runs.
     *
     * 聊天路径的失败关闭版本：本宿主不治理的名字会被拒绝，绝不原样交回。保留 delegate 的 schema，
     * 让模型看到的与从前一致；每次调用都答引擎的「被拦住」那句话，delegate 的执行体永不运行。
     */
    @Override
    public ToolCallback governOrRefuse(String toolName, ToolCallback delegate, Long userId,
                                       Long conversationId) {
        if (toolName == null || !SAMPLE_TOOLS.contains(toolName)) {
            return new RefusedUnknownTool(delegate);
        }
        return govern(toolName, delegate, userId, conversationId);
    }

    /**
     * Whether this governor registered the name. The MCP publisher reads it at assembly: publishing a
     * name this governor did not win would hand a client a tool the engine never registered.
     *
     * 本治理器是否注册了这个名字。MCP 发布器在装配时读它：发布一个本治理器没抢到的名字，等于把一个
     * 引擎从未注册过的工具交给客户端。
     */
    boolean owns(String toolName) {
        return toolName != null && owned.contains(toolName);
    }

    /**
     * Whether this host declares the name a write. The three sample writes run at R2 with no
     * {@code resultType}, so the runtime's own read/write switch cannot separate them from reads;
     * this set is the host's declaration, and the MCP keeper needs it to refuse publishing a write.
     *
     * 本宿主是否把该名字声明为写。三个示例写跑在 R2、没有 {@code resultType}，故运行时自己的读写开关
     * 无法把它们与读分开；这个集合是宿主的声明，MCP keeper 靠它拒绝发布写工具。
     */
    boolean isWrite(String toolName) {
        return toolName != null && WRITE_TOOLS.contains(toolName);
    }

    /**
     * Registers one adapter unless someone already owns the name, then remembers it as ours.
     *
     * 注册一个适配器；名字已被别人占用时跳过，并只在注册成功时记为本组件所有。
     */
    private void register(PersonTool tool) {
        if (tools.contains(tool.name())) {
            return;
        }
        tools.register(tool, ToolRegistry.Origin.HOST_ASSEMBLED);
        owned.add(tool.name());
    }

    private void register() {
        register(new PersonTool("ps_create_person",
                "Create a new person record in the in-memory store.", WRITE, false,
                args -> persons.createPerson(person(args.get("personData")))));
        register(new PersonTool("ps_get_person_by_id",
                "Retrieve a person record by ID from the in-memory store.", READ, false,
                args -> persons.getPersonById(integer(args.get("id"))).orElse(null)));
        register(new PersonTool("ps_get_all_persons",
                "Retrieve all person records from the in-memory store.", READ, false,
                args -> bounded(persons.getAllPersons())));
        register(new PersonTool("ps_update_person",
                "Update an existing person record by ID in the in-memory store.", WRITE, false,
                args -> persons.updatePerson(integer(args.get("id")), person(args.get("updatedPersonData")))));
        register(new PersonTool("ps_delete_person",
                "Delete a person record by ID from the in-memory store.", WRITE, true,
                args -> persons.deletePerson(integer(args.get("id")))));
        register(new PersonTool("ps_search_by_job_title",
                "Search for persons by job title in the in-memory store.", READ, false,
                args -> bounded(persons.searchByJobTitle(string(args.get("jobTitleQuery"))))));
        register(new PersonTool("ps_filter_by_sex",
                "Filters Persons by sex (case-insensitive).", READ, false,
                args -> bounded(persons.filterBySex(string(args.get("sex"))))));
        register(new PersonTool("ps_filter_by_age",
                "Filters Persons by age.", READ, false,
                args -> bounded(persons.filterByAge(integer(args.get("age"))))));
    }

    /**
     * The engine's identity for this call: the host's directory answers whether the caller is an
     * administrator, never the caller itself.
     *
     * 这次调用在引擎里的身份：是不是管理员由**宿主的名录**回答，从不由调用方自述。
     */
    private Principal principal(Long userId) {
        if (userId == null) {
            return new Principal(NO_IDENTITY, Principal.ROLE_USER);
        }
        return new Principal(String.valueOf(userId),
                administrators.isAdmin(userId) ? Principal.ROLE_ADMIN : Principal.ROLE_USER);
    }

    /**
     * Keeps a list result inside a size the model can use. The full store holds a hundred records; a
     * query that returns all of them is bounded here and reports its true count, so the truncation is
     * visible rather than silent.
     *
     * 把列表结果收在模型用得上的规模内。整个内存表有一百条记录；一次返回全部的查询在这里被截断，并报出真实
     * 总数，故截断是**看得见**的，不是悄悄发生的。
     */
    private static Object bounded(List<Person> people) {
        if (people == null || people.size() <= MAX_LISTED_PERSONS) {
            return people;
        }
        Map<String, Object> page = new LinkedHashMap<>();
        page.put("count", people.size());
        page.put("items", people.subList(0, MAX_LISTED_PERSONS));
        page.put("truncated", true);
        return page;
    }

    private static Person person(Object value) {
        if (!(value instanceof Map<?, ?> map)) {
            return null;
        }
        return new Person(
                integer(map.get("id")),
                string(map.get("firstName")),
                string(map.get("lastName")),
                string(map.get("email")),
                string(map.get("sex")),
                string(map.get("ipAddress")),
                string(map.get("jobTitle")),
                integer(map.get("age")));
    }

    private static int integer(Object value) {
        if (value instanceof Number number) {
            return number.intValue();
        }
        if (value instanceof String text && !text.isBlank()) {
            return Integer.parseInt(text);
        }
        throw new IllegalArgumentException("expected a whole number, got " + value);
    }

    private static String string(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    /**
     * One sample tool as the engine sees it: name, description, this deployment's risk level and the
     * body that runs only after the gate allows it. No {@code resultType} — the in-memory store has no
     * durable id, so no side-effect ledger row is claimed.
     *
     * 一个示例工具按引擎看到的样子：名字、描述、本部署给的风险级，以及只有闸放行之后才跑的执行体。没有
     * {@code resultType} —— 内存表没有可持久化的 id，故不主张副作用台账行。
     */
    private static final class PersonTool implements AiTool {

        private final String name;
        private final String description;
        private final String riskLevel;
        private final boolean adminOnly;
        private final Function<Map<String, Object>, Object> body;

        private PersonTool(String name, String description, String riskLevel, boolean adminOnly,
                           Function<Map<String, Object>, Object> body) {
            this.name = name;
            this.description = description;
            this.riskLevel = riskLevel;
            this.adminOnly = adminOnly;
            this.body = body;
        }

        @Override
        public String name() {
            return name;
        }

        @Override
        public String description() {
            return description;
        }

        @Override
        public String riskLevel() {
            return riskLevel;
        }

        @Override
        public boolean adminOnly() {
            return adminOnly;
        }

        /**
         * Declares no arguments on purpose: the model keeps the delegate's own schema, and the runtime
         * did not translate it. Declaring none is the honest statement that nothing is checked here,
         * not a claim that the tool takes no input.
         *
         * 刻意不声明入参：模型拿到的是 delegate 自己的 schema，而运行时并没有翻译它。什么都不声明是
         * 「这里不校验任何入参」的诚实说法，不是「工具不收参数」的主张。
         */
        @Override
        public List<ToolParameter> parameters() {
            return List.of();
        }

        @Override
        public String resultType() {
            return null;
        }

        @Override
        public ToolResult execute(Map<String, Object> arguments, Principal principal) {
            try {
                Object value = body.apply(arguments == null ? Map.of() : arguments);
                // JSON, because that is what the model saw from the original callback. A missing record
                // stays null so the model gets "no result" rather than the string "null".
                //
                // 用 JSON：那正是原先那个回调交给模型的东西。查不到的记录保持 null，模型拿到的是「没有结果」，
                // 而不是字符串 "null"。
                return value == null ? ToolResult.ok(null) : ToolResult.ok(JsonUtils.toJsonString(value));
            } catch (RuntimeException e) {
                return ToolResult.fail(e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());
            }
        }
    }

    /**
     * A sample tool name another registrar already owned. The delegate's schema is kept so the model
     * sees what it saw before; every call answers with the engine's blocked sentence and the delegate
     * body never runs.
     *
     * 已被别的注册方占走的示例工具名。保留 delegate 的 schema，让模型看到的与从前一致；每次调用都答
     * 引擎的「被拦住」那句话，delegate 的执行体永不运行。
     */
    private record RefusedSampleTool(ToolCallback delegate) implements ToolCallback {

        @Override
        public ToolDefinition getToolDefinition() {
            return delegate.getToolDefinition();
        }

        @Override
        public String call(String toolInput) {
            return new Ai1GovernedOutcome(
                    new ExecutionOutcome("blocked", null, null, null, "blocked")).forModel();
        }
    }

    /**
     * A chat callback outside the sample set. The delegate's schema is kept so the model sees what it
     * saw before; every call answers with the engine's blocked sentence and the delegate body never runs.
     *
     * 样本集之外的聊天回调。保留 delegate 的 schema，让模型看到的与从前一致；每次调用都答引擎的
     * 「被拦住」那句话，delegate 的执行体永不运行。
     */
    private record RefusedUnknownTool(ToolCallback delegate) implements ToolCallback {

        @Override
        public ToolDefinition getToolDefinition() {
            return delegate.getToolDefinition();
        }

        @Override
        public String call(String toolInput) {
            return new Ai1GovernedOutcome(
                    new ExecutionOutcome("blocked", null, null, null, "blocked")).forModel();
        }
    }

    /**
     * A resolved chat callback with its own definition kept and its call sent to the engine.
     *
     * 一个已解析的聊天回调：保留自己的工具定义，调用落进引擎。
     */
    private record GovernedChatToolCallback(String toolName, ToolCallback delegate,
                                            GovernedExecutionEngine engine, Principal principal,
                                            String conversationId) implements ToolCallback {

        @Override
        public ToolDefinition getToolDefinition() {
            return delegate.getToolDefinition();
        }

        @Override
        public String call(String toolInput) {
            Map<String, Object> arguments;
            if (toolInput == null || toolInput.isBlank()) {
                arguments = Map.of();
            } else {
                arguments = JsonUtils.parseMap(toolInput);
                if (arguments == null) {
                    return INVALID_ARGUMENTS;
                }
            }
            ExecutionOutcome outcome = engine.execute(toolName, arguments, principal, conversationId);
            return new Ai1GovernedOutcome(outcome).forModel();
        }
    }
}
