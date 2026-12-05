package dev.chernet.edra.domain;

/** Stored passwords must be obscured so they cannot be read over a shoulder or in a backup. */
public class PasswordEncryptionRule extends AbstractConfigRule {

    public PasswordEncryptionRule() {
        super("Password encryption enabled", Severity.MEDIUM, "service password-encryption", false,
                "service password-encryption");
    }

    // The line only has to exist; the template already fails the rule when it is missing.
    @Override
    protected boolean check(ConfigSection section) {
        return true;
    }
}