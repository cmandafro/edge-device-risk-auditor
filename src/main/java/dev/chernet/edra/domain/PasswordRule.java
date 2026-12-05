package dev.chernet.edra.domain;

/** Privileged mode must be protected by a hashed enable secret, never a plain enable password. */
public class PasswordRule extends AbstractConfigRule {

    public PasswordRule() {
        super("Enable secret used instead of enable password", Severity.HIGH, "enable ", false,
                "no enable password\nenable algorithm-type scrypt secret <password>");
    }

    @Override
    protected boolean check(ConfigSection section) {
        return section.header().startsWith("enable secret")
                || section.header().startsWith("enable algorithm-type");
    }
}