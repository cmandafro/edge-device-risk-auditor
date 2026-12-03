package dev.chernet.edra.domain;

import java.util.Optional;

/** The raw output of the four show commands collected from one device during a scan. */
public record DeviceSnapshot(String version, String inventory, String runningConfig, String interfaceBrief) {

    /** Returns the chassis product ID, such as CISCO2911/K9, from the first PID line of show inventory. */
    public Optional<String> model() {
        for (String line : inventory.lines().toList()) {
            int start = line.indexOf("PID:");
            if (start >= 0) {
                int end = line.indexOf(',', start);
                String pid = line.substring(start + 4, end < 0 ? line.length() : end).strip();
                return pid.isEmpty() ? Optional.empty() : Optional.of(pid);
            }
        }
        return Optional.empty();
    }
}