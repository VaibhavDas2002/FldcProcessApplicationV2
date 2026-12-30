package com.nic.fldcprocessapplicationv2.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class ApyBenStatus {

    @NotNull(message = "District code is required")
    @Min(value = 100, message = "District code is invalid")
    @Max(value = 999, message = "District code is invalid")
    private Integer lgd_district_code;

    @NotNull(message = "Search type is required")
    @Pattern(regexp = "(MOB|AADHAR|FID|MID|APPID|MEMID|ALL)", message = "Invalid search type")
    private String search_type;

    @NotNull(message = "Search value is required")
    private String search_value;

}
