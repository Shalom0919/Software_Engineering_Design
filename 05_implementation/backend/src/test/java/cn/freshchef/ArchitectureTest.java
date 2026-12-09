package cn.freshchef;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.domain.Dependency;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import java.util.Map;
import java.util.Set;

/**
 * 架构约束（详细设计 2.1、2.4，U24）：
 * <ul>
 *   <li>模块之间只允许表中的调用方向，且只能依赖对方的 {@code api} 包（不得引用对方的 Mapper、实体）；</li>
 *   <li>所有模块都可以使用 {@code common}，{@code common} 不得依赖任何业务模块；</li>
 *   <li>模块内分层：domain 不依赖 application/infrastructure，api 不依赖 application/infrastructure，
 *       infrastructure 不依赖 application。</li>
 * </ul>
 * 这个测试在 CI 中必须保持通过：它保证四个人并行开发时模块边界不会被悄悄打破。
 */
@AnalyzeClasses(packages = "cn.freshchef", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    private static final String ROOT = "cn.freshchef.";

    /** 详细设计 2.4 节“允许的模块调用”（均不含对 common 的调用）。 */
    private static final Map<String, Set<String>> ALLOWED = Map.ofEntries(
            Map.entry("common", Set.of()),
            Map.entry("integration", Set.of()),
            Map.entry("profile", Set.of()),
            Map.entry("auth", Set.of("integration", "profile")),
            Map.entry("sysadmin", Set.of("auth")),
            Map.entry("ledger", Set.of()),
            Map.entry("inventory", Set.of("ledger", "profile", "sysadmin")),
            Map.entry("preentry", Set.of("integration", "inventory", "ledger", "sysadmin")),
            Map.entry("notify", Set.of("integration")),
            Map.entry("expiry", Set.of("inventory", "notify", "profile")),
            Map.entry("recipe", Set.of("inventory", "profile")),
            Map.entry("report", Set.of("inventory", "ledger")),
            Map.entry("shopping", Set.of("aichef", "inventory", "preentry", "profile", "recipe", "report", "sysadmin")),
            Map.entry("aichef", Set.of("integration", "inventory", "profile", "recipe")),
            Map.entry("community", Set.of("aichef", "notify", "recipe")));

    @ArchTest
    static final ArchRule modules_follow_call_direction_and_only_use_api_packages = classes()
            .that().resideInAPackage("cn.freshchef..")
            .should(new ArchCondition<JavaClass>("only depend on allowed modules through their api package") {
                @Override
                public void check(JavaClass item, ConditionEvents events) {
                    String from = moduleOf(item);
                    if (from == null) {
                        return;
                    }
                    for (Dependency d : item.getDirectDependenciesFromSelf()) {
                        JavaClass target = d.getTargetClass();
                        String to = moduleOf(target);
                        if (to == null || to.equals(from) || to.equals("common")) {
                            continue;
                        }
                        boolean allowed = ALLOWED.getOrDefault(from, Set.of()).contains(to);
                        boolean viaApi = target.getPackageName().startsWith(ROOT + to + ".api");
                        if (!allowed || !viaApi) {
                            events.add(SimpleConditionEvent.violated(item,
                                    d.getDescription() + (allowed ? "（只能依赖 " + to + ".api 包）"
                                            : "（" + from + " 不允许调用 " + to + "，见 U24）")));
                        }
                    }
                }
            });

    @ArchTest
    static final ArchRule domain_does_not_depend_on_upper_layers = noClasses()
            .that().resideInAPackage("..domain..")
            .should().dependOnClassesThat().resideInAnyPackage("..application..", "..infrastructure..");

    @ArchTest
    static final ArchRule api_does_not_depend_on_implementation_layers = noClasses()
            .that().resideInAPackage("..api..")
            .should().dependOnClassesThat().resideInAnyPackage("..application..", "..infrastructure..");

    @ArchTest
    static final ArchRule infrastructure_does_not_depend_on_application = noClasses()
            .that().resideInAPackage("..infrastructure..")
            .should().dependOnClassesThat().resideInAPackage("..application..");

    /** 包 {@code cn.freshchef.<module>.xxx} 的模块名；根包下的类（如启动类）返回 null。 */
    private static String moduleOf(JavaClass c) {
        String pkg = c.getPackageName();
        if (!pkg.startsWith(ROOT)) {
            return null;
        }
        String rest = pkg.substring(ROOT.length());
        int dot = rest.indexOf('.');
        return dot < 0 ? rest : rest.substring(0, dot);
    }
}
