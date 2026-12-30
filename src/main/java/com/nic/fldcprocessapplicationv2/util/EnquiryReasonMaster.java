package com.nic.fldcprocessapplicationv2.util;

import java.util.Map;

public class EnquiryReasonMaster {

    public static final String REVERT_OTHER_CODE = "REO";
    public static final String REJECT_OTHER_CODE = "RJO";

    private static final Map<String, String> REVERT_REASONS = Map.of(
            "RE1", "Name/ Gender/ DOB Not matched with Aadhaar Data",
            "RE2", "Member has not been included in the form",
            "REO", "Others");

    private static final Map<String, String> REJECT_REASONS = Map.of(
            "RJ1", "Does not reside at the given address",
            "RJ2", "HoF has been declared as wrong",
            "RJ3", "False information given",
            "RJO", "Others");

    private EnquiryReasonMaster() {
    }

    public static String getRevertReason(String causeId) {
        return causeId != null ? REVERT_REASONS.get(causeId) : null;
    }

    public static String getRejectReason(String causeId) {
        return causeId != null ? REJECT_REASONS.get(causeId) : null;
    }

    public static Map<String, String> getAllRevertReasons() {
        return REVERT_REASONS;
    }

    public static Map<String, String> getAllRejectReasons() {
        return REJECT_REASONS;
    }
}
