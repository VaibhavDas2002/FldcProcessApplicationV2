package com.nic.fldcprocessapplicationv2.dto.request;

import java.util.UUID;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class FamilyDistrictRequest {

    @NotNull(message = "Family ID is required")
    private UUID family_id;

    @NotNull(message = "District code is required")
    @Min(value = 100, message = "District code is invalid")
    @Max(value = 999, message = "District code is invalid")
    private Integer lgd_district_code;

}
