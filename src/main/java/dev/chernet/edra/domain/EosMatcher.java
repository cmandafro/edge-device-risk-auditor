package dev.chernet.edra.domain;

import dev.chernet.edra.infrastructure.EolDatabase;

import java.util.List;

/** Reports whether a device's hardware model is still supported by Cisco. */
public class EosMatcher implements Matcher {

    private final EolDatabase database;

    public EosMatcher(EolDatabase database) {
        this.database = database;
    }

    /** Returns the support status of the device's model, or UNKNOWN when the model is not in the data. */
    public SupportStatus statusOf(DeviceSnapshot snapshot) {
        return database.statusFor(snapshot.model().orElse(null));
    }

    /** Returns one finding about the model's support, or none when its status is unknown. */
    @Override
    public List<Finding> match(DeviceSnapshot snapshot) {
        SupportStatus status = statusOf(snapshot);
        if (status == SupportStatus.UNKNOWN) {
            return List.of();
        }
        String model = snapshot.model().orElseThrow();
        boolean supported = status == SupportStatus.SUPPORTED;
        String fix = supported ? "" : "Plan to replace this " + model + "; see Cisco's end-of-life bulletin";
        String name = "Hardware supported by Cisco (" + model + ")";
        return List.of(new Finding(name, severityOf(status), supported, fix));
    }

    // Losing security patches is what makes old hardware dangerous, so those milestones weigh the most.
    private static Severity severityOf(SupportStatus status) {
        return switch (status) {
            case END_OF_SUPPORT -> Severity.CRITICAL;
            case END_OF_VULN_SUPPORT -> Severity.HIGH;
            case END_OF_SW_MAINTENANCE -> Severity.MEDIUM;
            default -> Severity.LOW;
        };
    }
}