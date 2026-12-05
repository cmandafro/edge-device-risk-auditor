package dev.chernet.edra.domain;

/** Idle console and remote sessions must time out instead of staying logged in forever. */
public class ExecTimeoutRule extends AbstractConfigRule {

    public ExecTimeoutRule() {
        super("Idle sessions time out", Severity.LOW, "line ", true, "line vty 0 15\n exec-timeout 10 0");
    }

    // No exec-timeout line means the IOS default of 10 minutes, which is acceptable.
    @Override
    protected boolean check(ConfigSection section) {
        return !section.lines().contains("exec-timeout 0 0")
                && !section.lines().contains("exec-timeout 0")
                && !section.lines().contains("no exec-timeout");
    }
}