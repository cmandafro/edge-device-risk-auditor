package dev.chernet.edra.service;

import dev.chernet.edra.domain.Device;
import dev.chernet.edra.domain.ScanResult;
import dev.chernet.edra.domain.ScanState;

/**
 * Receives progress from a running scan. Calls arrive on scan worker threads, so a JavaFX
 * listener must pass them to the UI thread before touching the screen.
 */
public interface ScanListener {

    /** Called each time a device moves to a new state in Figure A4. */
    void onStateChanged(Device device, ScanState state);

    /** Called once per device when it reaches a final state and its result is recorded. */
    void onDeviceComplete(ScanResult result);
}