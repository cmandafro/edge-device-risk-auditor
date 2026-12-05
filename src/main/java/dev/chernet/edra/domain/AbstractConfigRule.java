package dev.chernet.edra.domain;

import java.util.List;

/**
 * Template for rules that inspect one kind of configuration section. A subclass names the sections
 * it inspects and implements {@link #check}; this class finds those sections and builds the finding.
 */
public abstract class AbstractConfigRule implements Rule {

    private final String name;
    private final Severity severity;
    private final String scope;
    private final boolean passesWhenMissing;
    protected final String remediation;

    /**
     * @param scope the header prefix of the sections this rule inspects, such as "line vty"
     * @param passesWhenMissing whether a configuration without any such section is secure; true for
     *     "ip http server", which is safe when absent, and false for "ip ssh version 2", which must exist
     * @param remediation the configuration commands that fix a failure
     */
    protected AbstractConfigRule(String name, Severity severity, String scope,
                                 boolean passesWhenMissing, String remediation) {
        this.name = name;
        this.severity = severity;
        this.scope = scope;
        this.passesWhenMissing = passesWhenMissing;
        this.remediation = remediation;
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public Severity severity() {
        return severity;
    }

    /** Passes when every matching section passes {@link #check}, or when none exist and that is secure. */
    @Override
    public final Finding evaluate(ParsedConfig config) {
        List<ConfigSection> sections = config.sectionsStartingWith(scope);
        boolean passed = sections.isEmpty() ? passesWhenMissing : sections.stream().allMatch(this::check);
        return new Finding(name, severity, passed, remediation);
    }

    /** Returns true if this section is configured securely. */
    protected abstract boolean check(ConfigSection section);
}