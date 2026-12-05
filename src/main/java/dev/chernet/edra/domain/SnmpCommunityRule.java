package dev.chernet.edra.domain;

/** SNMP must not use the well-known public or private communities or allow write access. */
public class SnmpCommunityRule extends AbstractConfigRule {

    public SnmpCommunityRule() {
        super("No default or read-write SNMP communities", Severity.HIGH, "snmp-server community", true,
                "no snmp-server community <name>\nUse SNMPv3 with authentication and encryption instead");
    }

    @Override
    protected boolean check(ConfigSection section) {
        String[] words = section.header().split("\\s+");
        String community = words.length > 2 ? words[2] : "";
        boolean defaultName = community.equalsIgnoreCase("public") || community.equalsIgnoreCase("private");
        boolean writeAccess = section.header().matches(".*\\bRW\\b.*");
        return !defaultName && !writeAccess;
    }
}