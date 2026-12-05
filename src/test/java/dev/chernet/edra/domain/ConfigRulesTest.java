package dev.chernet.edra.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfigRulesTest {

    private final CiscoConfigParser parser = new CiscoConfigParser();

    @Test
    void telnetRuleAcceptsOnlySshOnEveryVtyLine() {
        Rule rule = new TelnetRule();
        assertTrue(passes(rule, "line vty 0 4\n transport input ssh\nline vty 5 15\n transport input none"));
        assertFalse(passes(rule, "line vty 0 4\n transport input ssh\nline vty 5 15\n transport input telnet ssh"));
        assertFalse(passes(rule, "line vty 0 4\n login local"));
    }

    @Test
    void sshVersionRuleRequiresVersion2() {
        Rule rule = new SshVersionRule();
        assertTrue(passes(rule, "ip ssh version 2"));
        assertFalse(passes(rule, "ip ssh version 1"));
        assertFalse(passes(rule, "hostname R1"));
    }

    @Test
    void passwordRuleRejectsPlainEnablePassword() {
        Rule rule = new PasswordRule();
        assertTrue(passes(rule, "enable secret 9 $9$abc"));
        assertFalse(passes(rule, "enable password cisco"));
        assertFalse(passes(rule, "enable secret 9 $9$abc\nenable password cisco"));
        assertFalse(passes(rule, "hostname R1"));
    }

    @Test
    void passwordEncryptionRuleRequiresTheService() {
        Rule rule = new PasswordEncryptionRule();
        assertTrue(passes(rule, "service password-encryption"));
        assertFalse(passes(rule, "no service password-encryption"));
    }

    @Test
    void httpServerRuleFailsOnlyWhenTheServerIsOn() {
        Rule rule = new HttpServerRule();
        assertTrue(passes(rule, "no ip http server\nip http secure-server"));
        assertFalse(passes(rule, "ip http server"));
    }

    @Test
    void snmpRuleRejectsDefaultAndWritableCommunities() {
        Rule rule = new SnmpCommunityRule();
        assertTrue(passes(rule, "snmp-server community Xk29monitor RO 10"));
        assertTrue(passes(rule, "hostname R1"));
        assertFalse(passes(rule, "snmp-server community public RO"));
        assertFalse(passes(rule, "snmp-server community Xk29monitor RW"));
    }

    @Test
    void vtyAccessClassRuleRequiresAnAclOnEveryVtyLine() {
        Rule rule = new VtyAccessClassRule();
        assertTrue(passes(rule, "line vty 0 4\n access-class 10 in\nline vty 5 15\n access-class 10 in"));
        assertFalse(passes(rule, "line vty 0 4\n access-class 10 in\nline vty 5 15\n transport input ssh"));
    }

    @Test
    void execTimeoutRuleRejectsDisabledTimeouts() {
        Rule rule = new ExecTimeoutRule();
        assertTrue(passes(rule, "line con 0\n exec-timeout 5 0\nline vty 0 4\n login local"));
        assertFalse(passes(rule, "line con 0\n exec-timeout 0 0"));
    }

    @Test
    void remoteLoggingRuleRequiresALoggingHost() {
        Rule rule = new RemoteLoggingRule();
        assertTrue(passes(rule, "logging host 192.168.10.50"));
        assertFalse(passes(rule, "logging buffered 16384"));
    }

    @Test
    void cdpRuleRequiresCdpToBeTurnedOff() {
        Rule rule = new CdpRule();
        assertTrue(passes(rule, "no cdp run"));
        assertFalse(passes(rule, "hostname R1"));
    }

    @Test
    void findingCarriesTheRuleDetails() {
        Finding finding = new TelnetRule().evaluate(parser.parse("line vty 0 4\n transport input telnet"));
        assertEquals("VTY lines accept SSH only", finding.ruleName());
        assertEquals(Severity.CRITICAL, finding.severity());
        assertFalse(finding.passed());
        assertTrue(finding.remediation().contains("transport input ssh"));
    }

    private boolean passes(Rule rule, String config) {
        return rule.evaluate(parser.parse(config)).passed();
    }
}