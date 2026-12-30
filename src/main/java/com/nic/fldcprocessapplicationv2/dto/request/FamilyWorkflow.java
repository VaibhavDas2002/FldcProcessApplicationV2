package com.nic.fldcprocessapplicationv2.dto.request;

import java.util.UUID;

import com.nic.fldcprocessapplicationv2.validation.NoSqlKeywords;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FamilyWorkflow {

    @NotNull(message = "Family id is required")
    private UUID family_id;

    @NotNull(message = "Lgd district code is required")
    @Min(value = 100, message = "District code is invalid")
    @Max(value = 999, message = "District code is invalid")
    private Integer lgd_district_code;

    @NoSqlKeywords
    @Size(max = 1000, message = "Remarks cannot be more than 1000 characters")
    private String remarks;

}
