package com.nic.fldcprocessapplicationv2.util;

import java.util.Map;

public class RoleIDMaster {

    private static final Map<Integer, String> ROLE_STATUS_MAP = Map.ofEntries(
            Map.entry(0, "Draft Entry"),
            Map.entry(3, "Revert Application / Family Claim Processed"),
            Map.entry(4, "Revert Application / Family (Citizen Entry) - Approver"),
            Map.entry(5, "Revert Application / Family (Citizen Entry) - Enquiry"),
            Map.entry(6, "Revert Application / Family (Citizen Entry) - Verifier"),
            Map.entry(7, "Revert Application / Family (Office Entry) - Enquiry"),
            Map.entry(8, "Revert Application / Family (Office Entry) - Verifier"),
            Map.entry(9, "Revert Application / Family (Office Entry) - Approver"),
            Map.entry(10, "Final Submission"),
            Map.entry(11, "Recommend for enquiry - Verifier"),
            Map.entry(13, "Recommend For Rejection - Enquiry Officer"),
            Map.entry(15, "Recommend For Accept - Enquiry Officer"),
            Map.entry(17, "Verifier Hold - Verifier"),
            Map.entry(18, "Accept Application / Family Details - Verifier"),
            Map.entry(20, "Verify Member (Annapurna) Accepted Application - Verifier"),
            Map.entry(25, "Hold Member / Family Details - Approver"),
            Map.entry(26, "Approver Hold - Approver"),
            Map.entry(27, "Recommend Approved Member (Annapurna) For Rejection - Verifier"),
            Map.entry(30, "Approve Member (Annapurna) - Approver"),
            Map.entry(-100, "Reject Application / Family"),
            Map.entry(-101, "Reject Accepted Member (Annapurna)"),
            Map.entry(-102, "Reject Member (Annapurna)"),
            Map.entry(-103, "Reject Approved / Recommended Member (Annapurna)"),
            Map.entry(-104, "Approver End (Exclusive Cases)"));

    private RoleIDMaster() {
    }

    public static String getRoleStatus(Integer roleId) {
        if (roleId == null) {
            return "Unknown";
        }
        return ROLE_STATUS_MAP.getOrDefault(roleId, "Unknown Role Status (" + roleId + ")");
    }

}
