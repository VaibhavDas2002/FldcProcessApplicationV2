package com.nic.fldcprocessapplicationv2.controller;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.nic.fldcprocessapplicationv2.dto.request.ApyBenStatus;
import com.nic.fldcprocessapplicationv2.dto.request.FamilyDistrictRequest;
import com.nic.fldcprocessapplicationv2.dto.response.ApiResponse;
import com.nic.fldcprocessapplicationv2.service.APYBenStatusService;
import com.nic.fldcprocessapplicationv2.util.ValidAadhaarChecker;

import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@Slf4j
@RestController
@RequestMapping("/api/v1/workflow/status")
public class APYBenCurrentStatus {

        private final APYBenStatusService apyBenStatusService;

        public APYBenCurrentStatus(APYBenStatusService apyBenStatusService) {
                this.apyBenStatusService = apyBenStatusService;
        }

        @PostMapping("/get-member-annapurna-count")
        public ResponseEntity<ApiResponse<List<String>>> getMemberAnnapurnaCount(
                        @Valid @RequestBody FamilyDistrictRequest familyDistrictRequest) {

                UUID family_id = familyDistrictRequest.getFamily_id();
                Integer lgd_district_code = familyDistrictRequest.getLgd_district_code();

                log.info("getMemberAnnapurnaCount requested: family_id={}, dist_code={}",
                                family_id, lgd_district_code);

                boolean is_exists = apyBenStatusService.existsByDistrict(family_id.toString(), lgd_district_code);

                if (!is_exists) {
                        log.warn("Family not found in district: family_id={}, dist_code={}",
                                        family_id, lgd_district_code);
                        return ResponseEntity.status(HttpStatus.OK)
                                        .body(ApiResponse.error(HttpStatus.OK,
                                                        "The Family Doesn't Exist on District " + lgd_district_code));
                }

                List<String> member_ids = apyBenStatusService.getAllMembersListByFamilyID(family_id.toString(),
                                lgd_district_code);

                if (member_ids == null || member_ids.isEmpty()) {
                        return ResponseEntity.status(HttpStatus.OK)
                                        .body(ApiResponse.error(HttpStatus.OK, "The Family Doesn't Have Any Members"));
                }

                Integer total_member = member_ids.size();

                List<String> annapura_member_ids = apyBenStatusService.getAllAnnapurnaListByFamilyID(
                                family_id.toString(),
                                lgd_district_code);

                if (annapura_member_ids == null || annapura_member_ids.isEmpty()) {
                        return ResponseEntity.status(HttpStatus.OK)
                                        .body(ApiResponse.error(HttpStatus.OK,
                                                        "The Family Doesn't Have Any Members in Annapurna"));
                }

                Integer annapurna_member_count = annapura_member_ids.size();

                return ResponseEntity.status(HttpStatus.OK)
                                .body(ApiResponse
                                                .success(HttpStatus.OK,
                                                                "There are total " + total_member
                                                                                + " members in the family and "
                                                                                + annapurna_member_count
                                                                                + " members in Annapurna",
                                                                member_ids, annapura_member_ids));

        }

        @PostMapping("/get-member-status")
        public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getAPYBenCurrentStatus(
                        @Valid @RequestBody ApyBenStatus apyBenStatusRequest) {
                Integer lgd_district_code = apyBenStatusRequest.getLgd_district_code();
                String search_type = apyBenStatusRequest.getSearch_type();
                String search_value = apyBenStatusRequest.getSearch_value() != null
                                ? apyBenStatusRequest.getSearch_value().trim()
                                : null;

                log.info("getAPYBenCurrentStatus requested: dist_code={}, search_type={}",
                                lgd_district_code, search_type);

                // Validations in Search Field
                if (search_type.equalsIgnoreCase("MOB")) {
                        if (search_value == null || !search_value.matches("\\d{10}")) {
                                return ResponseEntity.status(HttpStatus.OK)
                                                .body(ApiResponse.error(HttpStatus.OK, "Invalid Mobile Number"));
                        }
                } else if (search_type.equalsIgnoreCase("AADHAR")) {
                        if (search_value == null || search_value.length() != 12
                                        || !ValidAadhaarChecker.validate(search_value)) {
                                return ResponseEntity.status(HttpStatus.OK)
                                                .body(ApiResponse.error(HttpStatus.OK, "Invalid Aadhaar Number"));
                        }
                } else if (search_type.equalsIgnoreCase("FID")) {
                        if (!isValidUuid(search_value)) {
                                return ResponseEntity.status(HttpStatus.OK)
                                                .body(ApiResponse.error(HttpStatus.OK, "Invalid Family ID Number"));
                        }
                } else if (search_type.equalsIgnoreCase("MID")) {
                        if (!isValidUuid(search_value)) {
                                return ResponseEntity.status(HttpStatus.OK)
                                                .body(ApiResponse.error(HttpStatus.OK, "Invalid Member ID Number"));
                        }
                } else if (search_type.equalsIgnoreCase("APPID")) {
                        if (search_value == null || search_value.length() != 12) {
                                return ResponseEntity.status(HttpStatus.OK)
                                                .body(ApiResponse.error(HttpStatus.OK,
                                                                "Invalid Application ID Number"));
                        }
                } else if (search_type.equalsIgnoreCase("MEMID")) {
                        if (search_value == null || search_value.length() != 12) {
                                return ResponseEntity.status(HttpStatus.OK)
                                                .body(ApiResponse.error(HttpStatus.OK, "Invalid Member ID Number"));
                        }
                } else if (search_type.equalsIgnoreCase("ALL")) {
                        if (search_value == null || search_value.isEmpty()) {
                                return ResponseEntity.status(HttpStatus.OK)
                                                .body(ApiResponse.error(HttpStatus.OK, "Invalid Search Value"));
                        }
                }

                List<Map<String, Object>> result = apyBenStatusService.getMemberStatusBySearchType(
                                search_type, search_value, lgd_district_code);

                if (result == null || result.isEmpty()) {
                        log.info("No member status found: dist_code={}, search_type={}",
                                        lgd_district_code, search_type);
                        return ResponseEntity.status(HttpStatus.OK)
                                        .body(ApiResponse.error(HttpStatus.OK,
                                                        "No member found for " + search_type + ": " + search_value));
                }

                log.info("Member status fetched: dist_code={}, search_type={}, result_count={}",
                                lgd_district_code, search_type, result.size());

                return ResponseEntity.status(HttpStatus.OK)
                                .body(ApiResponse.success(HttpStatus.OK, "Member status fetched successfully", result));
        }

        private boolean isValidUuid(String value) {
                if (value == null || value.isEmpty()) {
                        return false;
                }
                try {
                        UUID.fromString(value);
                        return true;
                } catch (IllegalArgumentException ex) {
                        return false;
                }
        }

}
