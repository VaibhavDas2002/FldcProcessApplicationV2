package com.nic.fldcprocessapplicationv2.repository.businesslogic;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;
import org.springframework.stereotype.Repository;

import com.nic.fldcprocessapplicationv2.config.DataSourceResolver;
import com.nic.fldcprocessapplicationv2.config.DataSourceResolver.OperationType;

@Repository
public class AcceptRejectInfoLogRepository {

    private final DataSourceResolver dataSourceResolver;

    public AcceptRejectInfoLogRepository(DataSourceResolver dataSourceResolver) {
        this.dataSourceResolver = dataSourceResolver;
    }

    public record AcceptRejectLogEntry(
            Object tmpApplicationId,
            Integer lgdDistrictCode,
            Integer createdByDistCode,
            Integer createdByLocalBodyCode,
            String opType,
            Long userId,
            String remarks,
            String ipAddress,
            Object appSerial,
            Object familySerial,
            UUID familyId,
            UUID memberId,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {
    }

    public boolean insertLogRows(Integer distCode, List<AcceptRejectLogEntry> logRows) {
        if (logRows == null || logRows.isEmpty()) {
            return false;
        }

        String sql = """
                INSERT INTO dbt_apy.accept_reject_info (
                    tmp_application_id,
                    lgd_district_code,
                    created_by_dist_code,
                    created_by_local_body_code,
                    op_type,
                    user_id,
                    remarks,
                    ip_address,
                    app_serial,
                    family_serial,
                    family_id,
                    member_id,
                    created_at,
                    updated_at
                ) VALUES (
                    :tmp_application_id,
                    :lgd_district_code,
                    :created_by_dist_code,
                    :created_by_local_body_code,
                    :op_type,
                    :user_id,
                    :remarks,
                    :ip_address,
                    :app_serial,
                    :family_serial,
                    :family_id,
                    :member_id,
                    :created_at,
                    :updated_at
                )
                """;

        SqlParameterSource[] batchParams = logRows.stream()
                .map(row -> new MapSqlParameterSource()
                        .addValue("tmp_application_id", row.tmpApplicationId())
                        .addValue("lgd_district_code", row.lgdDistrictCode())
                        .addValue("created_by_dist_code", row.createdByDistCode())
                        .addValue("created_by_local_body_code", row.createdByLocalBodyCode())
                        .addValue("op_type", row.opType())
                        .addValue("user_id", row.userId())
                        .addValue("remarks", row.remarks())
                        .addValue("ip_address", row.ipAddress())
                        .addValue("app_serial", row.appSerial())
                        .addValue("family_serial", row.familySerial())
                        .addValue("family_id", row.familyId())
                        .addValue("member_id", row.memberId())
                        .addValue("created_at", row.createdAt() != null ? Timestamp.valueOf(row.createdAt()) : null)
                        .addValue("updated_at", row.updatedAt() != null ? Timestamp.valueOf(row.updatedAt()) : null))
                .toArray(SqlParameterSource[]::new);

        int[] results = dataSourceResolver.getNamedJdbcTemplate(distCode, OperationType.WRITE)
                .batchUpdate(sql, batchParams);
        if (results.length != logRows.size()) {
            return false;
        }
        for (int count : results) {
            if (count == 0) {
                return false;
            }
        }
        return true;
    }
}
