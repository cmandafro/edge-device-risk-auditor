package dev.chernet.edra.domain;

/** The outcome of one security check on a device, with the command that fixes it if it failed. */
public record Finding(String ruleName, Severity severity, boolean passed, String remediation) {
}