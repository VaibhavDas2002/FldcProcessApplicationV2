package com.nic.fldcprocessapplicationv2.enums;

public enum WorkflowStatus {
    ACCEPTED("ACCEPTED"),
    REJECTED("REJECTED"),
    REVERTED("REVERTED"),
    ON_HOLD("ON_HOLD");

    private final String value;

    WorkflowStatus(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }
}
