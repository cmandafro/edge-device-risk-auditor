package dev.chernet.edra.domain;

/** Logs must be sent to a remote syslog server so they survive a reboot or tampering. */
public class RemoteLoggingRule extends AbstractConfigRule {

    public RemoteLoggingRule() {
        super("Remote logging configured", Severity.LOW, "logging host", false,
                "logging host <syslog-server-address>");
    }

    // The line only has to exist; the template already fails the rule when it is missing.
    @Override
    protected boolean check(ConfigSection section) {
        return true;
    }
}