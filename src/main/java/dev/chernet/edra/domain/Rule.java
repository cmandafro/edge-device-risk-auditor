package dev.chernet.edra.domain;

/** A single security check run against a device's parsed running configuration. */
public interface Rule {

    /** Returns the check's name as shown to the owner, such as "SSH version 2 enforced". */
    String name();

    /** Returns how serious a failure of this check is. */
    Severity severity();

    /** Runs the check and returns a finding that records whether it passed. */
    Finding evaluate(ParsedConfig config);
}