package dev.chernet.edra.domain;

/** Remote logins must use SSH only, because Telnet sends passwords in clear text. */
public class TelnetRule extends AbstractConfigRule {

    public TelnetRule() {
        super("VTY lines accept SSH only", Severity.CRITICAL, "line vty", true,
                "line vty 0 15\n transport input ssh");
    }

    // A vty line with no transport input command accepts Telnet on older IOS releases, so it fails too.
    @Override
    protected boolean check(ConfigSection section) {
        return section.lines().contains("transport input ssh")
                || section.lines().contains("transport input none");
    }
}