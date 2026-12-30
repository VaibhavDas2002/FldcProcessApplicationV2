package com.nic.fldcprocessapplicationv2.repository;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.sql.DataSource;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import com.nic.fldcprocessapplicationv2.config.DataSourceResolver;
import com.nic.fldcprocessapplicationv2.util.RoleIDMaster;

@Repository
public class APYBenStatus {

        private final DataSourceResolver dataSourceResolver;

        public APYBenStatus(DataSourceResolver dataSourceResolver) {
                this.dataSourceResolver = dataSourceResolver;
        }

        private NamedParameterJdbcTemplate getNamedJdbcTemplate(Integer lgd_district_code) {
                DataSource dataSource = dataSourceResolver.getDataSource(
                                lgd_district_code,
                                DataSourceResolver.OperationType.READ);
                return new NamedParameterJdbcTemplate(dataSource);
        }

        public boolean existsByDistrict(String family_id, Integer lgd_district_code) {

                String sql = """
                                SELECT EXISTS (
                                    SELECT 1
                                    FROM dbt_apy.families
                                    WHERE lgd_district_code = :lgd_district_code AND id = :family_id
                                )
                                """;

                MapSqlParameterSource params = new MapSqlParameterSource()
                                .addValue("lgd_district_code", lgd_district_code)
                                .addValue("family_id", UUID.fromString(family_id));

                Boolean exists = getNamedJdbcTemplate(lgd_district_code)
                                .queryForObject(sql, params, Boolean.class);

                return Boolean.TRUE.equals(exists);
        }

        public List<String> getMembersByFamilyId(String family_id, Integer lgd_district_code) {

                String sql = """
                                SELECT id
                                FROM dbt_apy.family_members
                                WHERE lgd_district_code = :lgd_district_code AND family_id = :family_id
                                """;

                MapSqlParameterSource params = new MapSqlParameterSource()
                                .addValue("lgd_district_code", lgd_district_code)
                                .addValue("family_id", UUID.fromString(family_id));

                return getNamedJdbcTemplate(lgd_district_code)
                                .queryForList(sql, params, String.class);
        }

        public List<String> getAnnapurnaByFamilyId(String family_id, Integer lgd_district_code) {

                String sql = """
                                SELECT id
                                FROM dbt_apy.family_members
                                WHERE lgd_district_code = :lgd_district_code AND family_id = :family_id
                                """;

                MapSqlParameterSource params = new MapSqlParameterSource()
                                .addValue("lgd_district_code", lgd_district_code)
                                .addValue("family_id", UUID.fromString(family_id));

                return getNamedJdbcTemplate(lgd_district_code)
                                .queryForList(sql, params, String.class);
        }

        public List<Map<String, Object>> getMemberStatusBySearchType(String search_type, String search_value,
                        Integer lgd_district_code) {

                search_value = search_value != null ? search_value.trim() : "";

                if (search_type.equalsIgnoreCase("APPID") || search_type.equalsIgnoreCase("MEMID")) {
                        if (search_value.length() == 12) {
                                search_value = search_value.substring(3);
                        }
                }

                String searchSql;
                MapSqlParameterSource params = new MapSqlParameterSource()
                                .addValue("lgd_district_code", lgd_district_code);

                if (search_type.equalsIgnoreCase("MOB")) {
                        searchSql = "fm.mobile_no = :search_value";
                        params.addValue("search_value", search_value);
                } else if (search_type.equalsIgnoreCase("AADHAR")) {
                        searchSql = "fm.aadhaar_no = :search_value";
                        params.addValue("search_value", search_value);
                } else if (search_type.equalsIgnoreCase("FID")) {
                        searchSql = "f.id = :search_value";
                        params.addValue("search_value", UUID.fromString(search_value));
                } else if (search_type.equalsIgnoreCase("MID")) {
                        searchSql = "fm.id = :search_value";
                        params.addValue("search_value", UUID.fromString(search_value));
                } else if (search_type.equalsIgnoreCase("APPID") || search_type.equalsIgnoreCase("MEMID")) {
                        searchSql = "CAST(f.app_serial AS text) = :search_value";
                        params.addValue("search_value", search_value);
                } else if (search_type.equalsIgnoreCase("ALL")) {
                        searchSql = "(CAST(fm.mobile_no AS text) = :search_value OR CAST(fm.aadhaar_no AS text) = :search_value OR CAST(f.id AS text) = :search_value OR CAST(fm.id AS text) = :search_value OR CAST(f.app_serial AS text) = :search_value)";
                        params.addValue("search_value", search_value);
                } else {
                        throw new IllegalArgumentException("Invalid search type: " + search_type);
                }

                String sql = "SELECT fm.id AS member_id, fm.next_level_role_id AS member_next_level_role_id, f.next_level_role_id AS family_next_level_role_id, f.id AS family_id "
                                + "FROM dbt_apy.families f "
                                + "JOIN dbt_apy.family_members fm ON f.lgd_district_code = fm.lgd_district_code AND f.id = fm.family_id "
                                + "WHERE f.lgd_district_code = :lgd_district_code AND "
                                + searchSql;

                List<Map<String, Object>> data = getNamedJdbcTemplate(lgd_district_code)
                                .queryForList(sql, params);

                data.forEach(d -> {
                        d.put("member_status",
                                        RoleIDMaster.getRoleStatus((Integer) d.get("member_next_level_role_id")));
                        d.put("member_data", getMemberData(lgd_district_code, (UUID) d.get("family_id"),
                                        (UUID) d.get("member_id")));
                        d.put("family_status",
                                        RoleIDMaster.getRoleStatus((Integer) d.get("family_next_level_role_id")));
                });

                return data;
        }

        public List<Map<String, Object>> getMemberData(Integer lgd_district_code, UUID family_id, UUID member_id) {

                String sql = "SELECT id, is_hof, member_name, date_of_birth, gender, relation_with_head_of_family, aadhaar_no, mobile_no, applying_for_annapurna_bhandar, bank_name, bank_account_no, ifsc_code, epic_no, assembly_constituency_no, part_no, social_category, has_digital_ration_card, digital_ration_card_no, digital_ration_card_type, lifting_monthly_ration, has_health_insurance, health_insurance_type, health_insurance_sum_assured, health_insurance_annual_premium, pays_income_or_professional_tax, has_pan_card, pan_name, pan_no, professional_tax_profession, is_registered_gst, gstin, holds_constitutional_post, constitutional_post_member_no, is_govt_pensioner, govt_pensioner_member_no, has_three_pucca_rooms, landholding_size_decimals, owns_land, has_four_wheeler, vehicle_registration_no, vehicle_model, vehicle_count, caa_application_status, caa_application_no, caa_certificate_no, sir2026tribunal_status, sir2026case_details, is_child, school_grade, school_name, school_type, school_type_other, vaccination_card_id, vaccination_status, vaccination_skip_reason_or_date, literacy_status, highest_educational_qualifications, lgd_district_code, lgd_block_mc_code, lgd_gp_ward_code, head_of_family_id, family_id, verification_datetime, verification_remarks, verification_doc_path, approval_datetime, approval_remarks, approval_doc_path, next_level_role_id, is_reverted, application_status, created_at, created_by, create_mode, created_by_dist_code, created_by_local_body_code, updated_at, updated_by, is_deleted, deleted_by, deleted_at, ip_address, insurance_no, kafka_updation_timestamp, family_serial, kafka_sl_no, is_disabled, disability_cert_no, disability_percentage, religion, tokenised_aadhaar, name_as_per_aadhaar, gender_as_per_aadhaar, date_of_birth_as_per_aadhaar, ration_card_member_id, not_in_asdd, appeal_tribunal, verified_by, approved_by, under_enquiry, is_eligible, aadhaar_seeding_status, ekyc_issue, detail_status, lb_data_paid_apy, july_payment, paid_aadhaar_no, jks_id, jks_date, govt_self_decl, govt_fd, govt_wbhs, govt_asha, govt_icds, three_room_urb, land_mu_corp, oth_madrassah, not_in_asdd_fd, lb_ben_sir, priority_add, aug_prep, transfer_in, transfer_out, is_claim, is_grievance, is_excluded, govt_fd_not_permanent, ekyc_status, match_type, govt_fd_sch, govt_fd_gpzp, priority_del, is_oap, jm_status, is_not_sir_mark, adv_token, priority_month, sep_priority, jks_phase, re_verification_status, exclution_remarks, is_asap, stop_payment_role, stop_payment_date FROM dbt_apy.family_members WHERE lgd_district_code = :lgd_district_code AND family_id  = :family_id AND   id = :member_id";

                MapSqlParameterSource params = new MapSqlParameterSource()
                                .addValue("lgd_district_code", lgd_district_code)
                                .addValue("family_id", family_id)
                                .addValue("member_id", member_id);

                return getNamedJdbcTemplate(lgd_district_code)
                                .queryForList(sql, params);
        }
}
