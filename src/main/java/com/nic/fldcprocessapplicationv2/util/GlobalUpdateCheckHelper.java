package com.nic.fldcprocessapplicationv2.util;

import java.util.Collections;
import java.util.List;
import java.util.UUID;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.stereotype.Component;

import com.nic.fldcprocessapplicationv2.config.DataSourceResolver;
import com.nic.fldcprocessapplicationv2.config.DataSourceResolver.OperationType;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
public class GlobalUpdateCheckHelper {

    private final DataSourceResolver dataSourceResolver;

    public GlobalUpdateCheckHelper(DataSourceResolver dataSourceResolver) {
        this.dataSourceResolver = dataSourceResolver;
    }

    private boolean queryExists(Integer distCode, OperationType operationType, String sql, MapSqlParameterSource params) {
        OperationType effectiveOperationType = operationType != null ? operationType : OperationType.READ;
        Boolean exists = dataSourceResolver.getNamedJdbcTemplate(distCode, effectiveOperationType)
                .queryForObject(sql, params, Boolean.class);
        return Boolean.TRUE.equals(exists);
    }

    public boolean checkingExistingStateFamily(
            OperationType operationType,
            UUID familyId,
            UUID memberId,
            Integer roleId,
            Integer distCode,
            Integer localBodyCode) {
        List<Integer> roleIds = roleId != null ? Collections.singletonList(roleId) : null;
        return checkingExistingStateFamily(operationType, familyId, memberId, roleIds, distCode, localBodyCode);
    }

    public boolean checkingExistingStateFamily(
            OperationType operationType,
            UUID familyId,
            UUID memberId,
            List<Integer> roleIds,
            Integer distCode,
            Integer localBodyCode) {

        StringBuilder sql = new StringBuilder("""
                SELECT EXISTS (
                    SELECT 1
                    FROM dbt_apy.families
                    WHERE lgd_district_code = :distCode
                      AND id = :familyId
                      AND is_deleted = false
                """);

        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("distCode", distCode)
                .addValue("familyId", familyId);

        if (localBodyCode != null) {
            sql.append(" AND created_by_local_body_code = :localBodyCode");
            params.addValue("localBodyCode", localBodyCode);
        }

        if (roleIds != null && !roleIds.isEmpty()) {
            sql.append(" AND next_level_role_id IN (:roleIds)");
            params.addValue("roleIds", roleIds);
        }

        sql.append(" )");

        boolean exists = queryExists(distCode, operationType, sql.toString(), params);
        log.debug("checkingExistingStateFamily: dist_code={}, family_id={}, local_body_code={}, role_ids={}, exists={}",
                distCode, familyId, localBodyCode, roleIds, exists);
        return exists;
    }

    public boolean checkingExistingStateMembers(
            OperationType operationType,
            UUID familyId,
            UUID memberId,
            Integer roleId,
            Integer distCode,
            Integer localBodyCode) {
        List<Integer> roleIds = roleId != null ? Collections.singletonList(roleId) : null;
        return checkingExistingStateMembers(operationType, familyId, memberId, roleIds, distCode, localBodyCode);
    }

    public boolean checkingExistingStateMembers(
            OperationType operationType,
            UUID familyId,
            UUID memberId,
            List<Integer> roleIds,
            Integer distCode,
            Integer localBodyCode) {

        StringBuilder sql = new StringBuilder("""
                SELECT EXISTS (
                    SELECT 1
                    FROM dbt_apy.family_members
                    WHERE lgd_district_code = :distCode
                      AND id = :memberId
                      AND is_deleted = false
                """);

        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("distCode", distCode)
                .addValue("memberId", memberId);

        if (localBodyCode != null) {
            sql.append(" AND created_by_local_body_code = :localBodyCode");
            params.addValue("localBodyCode", localBodyCode);
        }

        if (familyId != null) {
            sql.append(" AND family_id = :familyId");
            params.addValue("familyId", familyId);
        }

        if (roleIds != null && !roleIds.isEmpty()) {
            sql.append(" AND next_level_role_id IN (:roleIds)");
            params.addValue("roleIds", roleIds);
        }

        sql.append(" )");

        boolean exists = queryExists(distCode, operationType, sql.toString(), params);
        log.debug("checkingExistingStateMembers: dist_code={}, family_id={}, member_id={}, local_body_code={}, role_ids={}, exists={}",
                distCode, familyId, memberId, localBodyCode, roleIds, exists);
        return exists;
    }
}
