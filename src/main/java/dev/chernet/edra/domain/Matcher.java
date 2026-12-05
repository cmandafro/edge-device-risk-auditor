package dev.chernet.edra.domain;

import java.util.List;

/** Checks a device's collected data against an outside source, such as end-of-life dates. */
public interface Matcher {

    /** Returns the findings for this device, or an empty list when the source has nothing to say. */
    List<Finding> match(DeviceSnapshot snapshot);
}