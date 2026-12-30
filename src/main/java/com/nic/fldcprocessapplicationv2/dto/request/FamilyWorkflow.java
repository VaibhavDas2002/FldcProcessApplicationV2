package com.nic.fldcprocessapplicationv2.dto.request;

import java.util.UUID;

import com.nic.fldcprocessapplicationv2.validation.NoSqlKeywords;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FamilyWorkflow {

    @NotBlank(message = "Workflow type is required")
    private String workflow_type;

    @NotNull(message = "Family id is required")
    private UUID family_id;

    @NotNull(message = "Lgd district code is required")
    @Min(value = 100, message = "District code is invalid")
    @Max(value = 999, message = "District code is invalid")
    private Integer lgd_district_code;

    // Required for rejectFamily and revertFamily (validated in service)
    private String reject_revert_cause_id;

    @NoSqlKeywords
    @Size(max = 1000, message = "Remarks cannot be more than 1000 characters")
    private String remarks;

}
