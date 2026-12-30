package com.nic.fldcprocessapplicationv2.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.stereotype.Repository;

import com.nic.fldcprocessapplicationv2.config.DataSourceResolver;
import com.nic.fldcprocessapplicationv2.config.DataSourceResolver.OperationType;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Repository
public class FldcApplicationWorkflow {

        private static final int APPROVED_MEMBER_ROLE_ID = 30;

        private final DataSourceResolver dataSourceResolver;

        public FldcApplicationWorkflow(DataSourceResolver dataSourceResolver) {
                this.dataSourceResolver = dataSourceResolver;
        }

        public record FamilySnapshot(
                        UUID id,
                        Object tmpApplicationId,
                        Object appSerial,
                        Integer lgdDistrictCode,
                        Integer lgdBlockMcCode,
                        Integer lgdGpWardCode,
                        Integer createdByLocalBodyCode,
                        Integer createdByDistCode,
                        Integer nextLevelRoleId,
                        String applicationStatus,
                        String createMode) {
        }

        public record MemberSnapshot(
                        UUID id,
                        UUID familyId,
                        Object familySerial,
                        Integer lgdDistrictCode,
                        Integer lgdBlockMcCode,
                        Integer lgdGpWardCode,
                        Integer createdByLocalBodyCode,
                        Integer createdByDistCode,
                        Integer nextLevelRoleId,
                        String applicationStatus,
                        String createMode) {
        }

        public record AffectedMember(
                        UUID id,
                        Object familySerial,
                        Integer lgdDistrictCode) {
        }

        public record FamilyTransitionFields(
                        String applicationStatus,
                        int targetRoleId,
                        String verificationRemarks,
                        boolean setVerificationDatetime,
                        Integer detailStatus) {
        }

        public FamilySnapshot snapshotFamilyData(UUID familyId, Integer distCode) {
                String sql = """
                                SELECT id,
                                       tmp_application_id,
                                       app_serial,
                                       lgd_district_code,
                                       lgd_block_mc_code,
                                       lgd_gp_ward_code,
                                       created_by_local_body_code,
                                       created_by_dist_code,
                                       next_level_role_id,
                                       application_status,
                                       create_mode
                                FROM dbt_apy.families
                                WHERE lgd_district_code = :distCode
                                  AND id = :familyId
                                  AND is_deleted = false
                                LIMIT 1
                                """;

                List<FamilySnapshot> rows = dataSourceResolver
                                .getNamedJdbcTemplate(distCode, OperationType.READ)
                                .query(
                                                sql,
                                                familyKeyParams(familyId, distCode),
                                                (rs, rowNum) -> new FamilySnapshot(
                                                                rs.getObject("id", UUID.class),
                                                                rs.getObject("tmp_application_id"),
                                                                rs.getObject("app_serial"),
                                                                rs.getObject("lgd_district_code", Integer.class),
                                                                rs.getObject("lgd_block_mc_code", Integer.class),
                                                                rs.getObject("lgd_gp_ward_code", Integer.class),
                                                                rs.getObject("created_by_local_body_code",
                                                                                Integer.class),
                                                                rs.getObject("created_by_dist_code", Integer.class),
                                                                rs.getObject("next_level_role_id", Integer.class),
                                                                rs.getString("application_status"),
                                                                rs.getString("create_mode")));

                FamilySnapshot result = rows.isEmpty() ? null : rows.get(0);
                log.debug("snapshotFamilyData: family_id={}, dist_code={}, found={}",
                                familyId, distCode, result != null);
                return result;
        }

        public MemberSnapshot snapshotMemberData(UUID familyId, Integer distCode) {
                String sql = """
                                SELECT id,
                                       family_id,
                                       family_serial,
                                       lgd_district_code,
                                       lgd_block_mc_code,
                                       lgd_gp_ward_code,
                                       created_by_local_body_code,
                                       created_by_dist_code,
                                       next_level_role_id,
                                       application_status,
                                       create_mode
                                FROM dbt_apy.family_members
                                WHERE lgd_district_code = :distCode
                                  AND family_id = :familyId
                                  AND is_deleted = false
                                LIMIT 1
                                """;

                List<MemberSnapshot> rows = dataSourceResolver
                                .getNamedJdbcTemplate(distCode, OperationType.READ)
                                .query(
                                                sql,
                                                familyKeyParams(familyId, distCode),
                                                (rs, rowNum) -> new MemberSnapshot(
                                                                rs.getObject("id", UUID.class),
                                                                rs.getObject("family_id", UUID.class),
                                                                rs.getObject("family_serial"),
                                                                rs.getObject("lgd_district_code", Integer.class),
                                                                rs.getObject("lgd_block_mc_code", Integer.class),
                                                                rs.getObject("lgd_gp_ward_code", Integer.class),
                                                                rs.getObject("created_by_local_body_code",
                                                                                Integer.class),
                                                                rs.getObject("created_by_dist_code", Integer.class),
                                                                rs.getObject("next_level_role_id", Integer.class),
                                                                rs.getString("application_status"),
                                                                rs.getString("create_mode")));

                return rows.isEmpty() ? null : rows.get(0);
        }

        /**
         * Atomically transitions the family row only when its current
         * next_level_role_id
         * is in allowedRoles, preventing concurrent double-processing.
         */
        public int updateFamilyStatus(
                        UUID familyId,
                        Integer distCode,
                        Integer localBodyCode,
                        List<Integer> allowedRoles,
                        FamilyTransitionFields fields) {

                MapSqlParameterSource params = baseTransitionParams(fields, distCode, familyId)
                                .addValue("allowedRoles", allowedRoles);

                StringBuilder sql = beginTransitionUpdate("dbt_apy.families", fields, params)
                                .append("""
                                                 WHERE lgd_district_code = :distCode
                                                   AND created_by_dist_code = :distCode
                                                   AND id = :familyId
                                                   AND next_level_role_id IN (:allowedRoles)
                                                   AND is_deleted = false
                                                """);

                appendLocalBodyFilter(sql, params, localBodyCode);

                int updated = dataSourceResolver.getNamedJdbcTemplate(distCode, OperationType.WRITE)
                                .update(sql.toString(), params);
                log.info("updateFamilyStatus: family_id={}, dist_code={}, target_status={}, target_role_id={}, updated_rows={}",
                                familyId, distCode, fields.applicationStatus(), fields.targetRoleId(), updated);
                return updated;
        }

        /**
         * Updates eligible family members on the WRITE datasource and returns the exact
         * rows modified in a single round-trip (eliminating read-replica lag).
         */
        public List<AffectedMember> updateFamilyMembersStatusReturning(
                        UUID familyId,
                        Integer distCode,
                        Integer localBodyCode,
                        FamilyTransitionFields fields) {

                MapSqlParameterSource params = baseTransitionParams(fields, distCode, familyId)
                                .addValue("excludedRoleId", APPROVED_MEMBER_ROLE_ID);

                StringBuilder sql = beginTransitionUpdate("dbt_apy.family_members", fields, params)
                                .append("""
                                                 WHERE lgd_district_code = :distCode
                                                   AND created_by_dist_code = :distCode
                                                   AND family_id = :familyId
                                                   AND next_level_role_id <> :excludedRoleId
                                                   AND is_deleted = false
                                                """);

                appendLocalBodyFilter(sql, params, localBodyCode);
                sql.append(" RETURNING id, family_serial, lgd_district_code");

                List<AffectedMember> members = dataSourceResolver.getNamedJdbcTemplate(distCode, OperationType.WRITE)
                                .query(
                                                sql.toString(),
                                                params,
                                                (rs, rowNum) -> new AffectedMember(
                                                                rs.getObject("id", UUID.class),
                                                                rs.getObject("family_serial"),
                                                                rs.getObject("lgd_district_code", Integer.class)));
                log.info("updateFamilyMembersStatusReturning: family_id={}, dist_code={}, target_status={}, target_role_id={}, affected_members={}",
                                familyId, distCode, fields.applicationStatus(), fields.targetRoleId(), members.size());
                return members;
        }

        private MapSqlParameterSource familyKeyParams(UUID familyId, Integer distCode) {
                return new MapSqlParameterSource()
                                .addValue("distCode", distCode)
                                .addValue("familyId", familyId);
        }

        private MapSqlParameterSource baseTransitionParams(
                        FamilyTransitionFields fields,
                        Integer distCode,
                        UUID familyId) {
                return familyKeyParams(familyId, distCode)
                                .addValue("applicationStatus", fields.applicationStatus())
                                .addValue("targetRoleId", fields.targetRoleId());
        }

        private StringBuilder beginTransitionUpdate(
                        String tableName,
                        FamilyTransitionFields fields,
                        MapSqlParameterSource params) {
                StringBuilder sql = new StringBuilder("UPDATE ")
                                .append(tableName)
                                .append("""
                                                 SET application_status = :applicationStatus,
                                                     next_level_role_id = :targetRoleId
                                                """);

                if (fields.verificationRemarks() != null) {
                        sql.append(", verification_remarks = :verificationRemarks");
                        params.addValue("verificationRemarks", fields.verificationRemarks());
                }
                if (fields.setVerificationDatetime()) {
                        sql.append(", verification_datetime = NOW()");
                }
                if (fields.detailStatus() != null) {
                        sql.append(", detail_status = :detailStatus");
                        params.addValue("detailStatus", fields.detailStatus());
                }
                return sql;
        }

        private void appendLocalBodyFilter(
                        StringBuilder sql,
                        MapSqlParameterSource params,
                        Integer localBodyCode) {
                if (localBodyCode != null) {
                        sql.append(" AND created_by_local_body_code = :localBodyCode");
                        params.addValue("localBodyCode", localBodyCode);
                }
        }
}
