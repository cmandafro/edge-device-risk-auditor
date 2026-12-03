package dev.chernet.edra.domain;

/** Where a device model sits in Cisco's end-of-life timeline, from newest to oldest milestone. */
public enum SupportStatus {
    SUPPORTED,
    END_OF_SALE,
    END_OF_SW_MAINTENANCE,
    // No more security patches from Cisco.
    END_OF_VULN_SUPPORT,
    END_OF_SUPPORT,
    // The model is missing from the end-of-life data, so it is never assumed to be supported.
    UNKNOWN
}