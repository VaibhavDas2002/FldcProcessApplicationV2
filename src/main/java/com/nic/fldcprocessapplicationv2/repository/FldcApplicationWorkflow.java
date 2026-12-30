package com.nic.fldcprocessapplicationv2.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import com.nic.fldcprocessapplicationv2.config.DataSourceResolver;
import com.nic.fldcprocessapplicationv2.config.DataSourceResolver.OperationType;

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
            Integer nextLevelRoleId,
            String applicationStatus) {
    }

    public record AffectedMember(
            UUID id,
            Object familySerial,
            Integer lgdDistrictCode) {
    }

    public FamilySnapshot snapshotFamilyData(UUID familyId, Integer distCode) {
        String sql = """
                SELECT id,
                       tmp_application_id,
                       app_serial,
                       lgd_district_code,
                       next_level_role_id,
                       application_status
                FROM dbt_apy.families
                WHERE lgd_district_code = :distCode
                  AND id = :familyId
                  AND is_deleted = false
                LIMIT 1
                """;

        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("distCode", distCode)
                .addValue("familyId", familyId);

        NamedParameterJdbcTemplate jdbcTemplate = dataSourceResolver.getNamedJdbcTemplate(
                distCode, OperationType.READ);

        List<FamilySnapshot> rows = jdbcTemplate.query(
                sql,
                params,
                (rs, rowNum) -> new FamilySnapshot(
                        rs.getObject("id", UUID.class),
                        rs.getObject("tmp_application_id"),
                        rs.getObject("app_serial"),
                        rs.getObject("lgd_district_code", Integer.class),
                        rs.getObject("next_level_role_id", Integer.class),
                        rs.getString("application_status")));

        return rows.isEmpty() ? null : rows.get(0);
    }

    /**
     * Atomically transitions the family row only when its current next_level_role_id
     * is in allowedRoles, preventing concurrent double-processing.
     */
    public int updateFamilyStatus(
            UUID familyId,
            Integer distCode,
            Integer localBodyCode,
            List<Integer> allowedRoles,
            String applicationStatus,
            Integer targetRoleId) {

        StringBuilder sql = new StringBuilder("""
                UPDATE dbt_apy.families
                SET application_status = :applicationStatus,
                    next_level_role_id = :targetRoleId
                WHERE lgd_district_code = :distCode
                  AND created_by_dist_code = :distCode
                  AND id = :familyId
                  AND next_level_role_id IN (:allowedRoles)
                  AND is_deleted = false
                """);

        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("applicationStatus", applicationStatus)
                .addValue("targetRoleId", targetRoleId)
                .addValue("distCode", distCode)
                .addValue("familyId", familyId)
                .addValue("allowedRoles", allowedRoles);

        if (localBodyCode != null) {
            sql.append(" AND created_by_local_body_code = :localBodyCode");
            params.addValue("localBodyCode", localBodyCode);
        }

        return dataSourceResolver.getNamedJdbcTemplate(distCode, OperationType.WRITE)
                .update(sql.toString(), params);
    }

    /**
     * Updates eligible family members on the WRITE datasource and returns the exact
     * rows modified in a single round-trip (eliminating read-replica lag).
     */
    public List<AffectedMember> updateFamilyMembersStatusReturning(
            UUID familyId,
            Integer distCode,
            Integer localBodyCode,
            String applicationStatus,
            Integer targetRoleId) {

        StringBuilder sql = new StringBuilder("""
                UPDATE dbt_apy.family_members
                SET application_status = :applicationStatus,
                    next_level_role_id = :targetRoleId
                WHERE lgd_district_code = :distCode
                  AND created_by_dist_code = :distCode
                  AND family_id = :familyId
                  AND next_level_role_id <> :excludedRoleId
                  AND is_deleted = false
                """);

        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("applicationStatus", applicationStatus)
                .addValue("targetRoleId", targetRoleId)
                .addValue("distCode", distCode)
                .addValue("familyId", familyId)
                .addValue("excludedRoleId", APPROVED_MEMBER_ROLE_ID);

        if (localBodyCode != null) {
            sql.append(" AND created_by_local_body_code = :localBodyCode");
            params.addValue("localBodyCode", localBodyCode);
        }

        sql.append(" RETURNING id, family_serial, lgd_district_code");

        return dataSourceResolver.getNamedJdbcTemplate(distCode, OperationType.WRITE)
                .query(
                        sql.toString(),
                        params,
                        (rs, rowNum) -> new AffectedMember(
                                rs.getObject("id", UUID.class),
                                rs.getObject("family_serial"),
                                rs.getObject("lgd_district_code", Integer.class)));
    }
}
