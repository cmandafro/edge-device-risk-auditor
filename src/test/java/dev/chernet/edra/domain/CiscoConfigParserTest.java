package dev.chernet.edra.domain;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CiscoConfigParserTest {

    private static final String CONFIG = """
            Building configuration...

            Current configuration : 1841 bytes
            !
            version 15.7
            service password-encryption
            !
            hostname R1
            !
            enable secret 9 $9$abc
            !
            ip ssh version 2
            !
            interface GigabitEthernet0/0
             description Uplink to ISP
             ip address 203.0.113.2 255.255.255.252
            !
            banner motd ^C
            Authorized access only
            line vty 0 4
            ^C
            !
            line con 0
             exec-timeout 5 0
            line vty 0 4
             access-class 10 in
             transport input ssh
            line vty 5 15
             transport input telnet ssh
            !
            end
            """;

    private final ParsedConfig config = new CiscoConfigParser().parse(CONFIG);

    @Test
    void topLevelCommandsBecomeSectionsWithTheirIndentedLines() {
        ConfigSection uplink = config.section("interface GigabitEthernet0/0").orElseThrow();
        assertEquals(List.of("description Uplink to ISP", "ip address 203.0.113.2 255.255.255.252"),
                uplink.lines());
        assertTrue(config.section("ip ssh version 2").isPresent());
    }

    @Test
    void headerAndSeparatorLinesAreIgnored() {
        assertTrue(config.section("end").isEmpty());
        assertTrue(config.sectionsStartingWith("Building").isEmpty());
        assertTrue(config.sectionsStartingWith("!").isEmpty());
    }

    @Test
    void sectionsCanBeFoundByPrefix() {
        List<ConfigSection> vty = config.sectionsStartingWith("line vty");
        assertEquals(2, vty.size());
        assertTrue(vty.get(0).hasLine("access-class"));
        assertFalse(vty.get(1).hasLine("access-class"));
    }

    @Test
    void bannerTextIsNotMistakenForCommands() {
        // The banner contains "line vty 0 4", which must not add lines to the real vty section.
        assertEquals(List.of("access-class 10 in", "transport input ssh"),
                config.section("line vty 0 4").orElseThrow().lines());
        assertTrue(config.sectionsStartingWith("Authorized").isEmpty());
    }

    @Test
    void singleLineBannerDoesNotSwallowTheRestOfTheConfig() {
        ParsedConfig parsed = new CiscoConfigParser().parse("banner motd ^CKeep out^C\nip ssh version 2\n");
        assertTrue(parsed.section("ip ssh version 2").isPresent());
    }

    @Test
    void emptyOutputGivesAnEmptyConfig() {
        assertTrue(new CiscoConfigParser().parse("").isEmpty());
    }
}