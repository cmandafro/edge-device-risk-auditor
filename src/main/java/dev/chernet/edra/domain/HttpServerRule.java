package dev.chernet.edra.domain;

/** The unencrypted web management server must be turned off. */
public class HttpServerRule extends AbstractConfigRule {

    public HttpServerRule() {
        super("HTTP server disabled", Severity.HIGH, "ip http server", true, "no ip http server");
    }

    // Any "ip http server" line means the server is on; "no ip http server" does not match the scope.
    @Override
    protected boolean check(ConfigSection section) {
        return false;
    }
}