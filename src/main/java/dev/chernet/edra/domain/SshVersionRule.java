package dev.chernet.edra.domain;

/** SSH must be limited to version 2, since version 1 has known weaknesses. */
public class SshVersionRule extends AbstractConfigRule {

    public SshVersionRule() {
        super("SSH version 2 enforced", Severity.HIGH, "ip ssh version", false, "ip ssh version 2");
    }

    @Override
    protected boolean check(ConfigSection section) {
        return section.header().equals("ip ssh version 2");
    }
}