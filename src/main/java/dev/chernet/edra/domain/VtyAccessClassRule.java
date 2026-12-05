package dev.chernet.edra.domain;

/** Remote logins must be limited to trusted addresses with an access list. */
public class VtyAccessClassRule extends AbstractConfigRule {

    public VtyAccessClassRule() {
        super("VTY access restricted by ACL", Severity.MEDIUM, "line vty", true,
                "access-list 10 permit <admin-subnet> <wildcard>\nline vty 0 15\n access-class 10 in");
    }

    @Override
    protected boolean check(ConfigSection section) {
        return section.hasLine("access-class");
    }
}