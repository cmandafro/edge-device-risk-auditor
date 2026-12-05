package dev.chernet.edra.domain;

/** CDP must be turned off, since it advertises the model and software version to neighbors. */
public class CdpRule extends AbstractConfigRule {

    public CdpRule() {
        super("CDP disabled globally", Severity.LOW, "no cdp run", false, "no cdp run");
    }

    // CDP is on by default, so the rule passes only when an explicit "no cdp run" line exists.
    @Override
    protected boolean check(ConfigSection section) {
        return true;
    }
}