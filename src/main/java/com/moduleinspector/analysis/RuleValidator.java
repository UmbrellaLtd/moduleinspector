package com.moduleinspector.analysis;

import com.moduleinspector.model.Module;
import com.moduleinspector.model.ProjectModel;
import com.moduleinspector.model.Role;

import java.util.ArrayList;
import java.util.List;

/**
 * Checks module dependencies against the architectural rules of the inspected project:
 * <ol>
 *   <li>Only {@code testhelper} modules may depend on an {@code impl} module.</li>
 *   <li>A {@code domain} module may depend only on other {@code domain} modules and
 *       low-level utilities (modules with no known suffix).</li>
 *   <li>An {@code spi} module should be consumed only by {@code impl} modules (its own
 *       component's, or another component's as a controlled exception).</li>
 * </ol>
 */
public final class RuleValidator {

    public List<Violation> validate(ProjectModel model) {
        List<Violation> violations = new ArrayList<>();

        for (Module from : model.modules()) {
            for (String depPath : from.dependencies()) {
                Module to = model.module(depPath);
                if (to == null) {
                    continue;
                }
                checkImplConsumers(from, to, violations);
                checkDomainDependencies(from, to, violations);
                checkSpiConsumers(from, to, violations);
            }
        }
        return violations;
    }

    private void checkImplConsumers(Module from, Module to, List<Violation> out) {
        if (to.role() == Role.IMPL && from.role() != Role.TESTHELPER) {
            out.add(new Violation(
                    Violation.Rule.IMPL_CONSUMED_ONLY_BY_TESTHELPER,
                    Violation.Severity.ERROR,
                    from.path(), to.path(),
                    from.name() + " (" + from.role() + ") depends on impl module " + to.name()
                            + "; only testhelper modules may depend on impl"));
        }
    }

    private void checkDomainDependencies(Module from, Module to, List<Violation> out) {
        if (from.role() == Role.DOMAIN && to.role() != Role.DOMAIN && to.role() != Role.UNKNOWN) {
            out.add(new Violation(
                    Violation.Rule.DOMAIN_DEPENDS_ONLY_ON_DOMAIN_OR_UTIL,
                    Violation.Severity.ERROR,
                    from.path(), to.path(),
                    "domain module " + from.name() + " depends on " + to.name() + " (" + to.role()
                            + "); domain may depend only on domain modules and low-level utilities"));
        }
    }

    private void checkSpiConsumers(Module from, Module to, List<Violation> out) {
        if (to.role() == Role.SPI && from.role() != Role.IMPL) {
            out.add(new Violation(
                    Violation.Rule.SPI_CONSUMED_ONLY_BY_IMPL,
                    Violation.Severity.WARNING,
                    from.path(), to.path(),
                    from.name() + " (" + from.role() + ") depends on spi module " + to.name()
                            + "; spi is normally consumed only by impl modules"));
        }
    }
}
