package com.nic.fldcprocessapplicationv2.config;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
public class DataSourceResolver {

        // Operation Type
        public enum OperationType {
                READ,
                WRITE
        }

        private final DataSource zone1Read;
        private final DataSource zone1Write;
        private final DataSource zone2Read;
        private final DataSource zone2Write;
        private final DataSource consRead;
        private final DataSource consWrite;

        // Thread-safe caches to avoid allocating templates per request
        private final Map<DataSource, NamedParameterJdbcTemplate> jdbcTemplateCache = new ConcurrentHashMap<>();
        private final Map<DataSource, TransactionTemplate> transactionTemplateCache = new ConcurrentHashMap<>();

        // District Mapping
        private static final Set<Integer> ZONE1_DISTRICTS = Set.of(
                        703, 309, 664, 321, 308, 307, 305,
                        316, 303, 306, 318, 313);

        private static final Set<Integer> ZONE2_DISTRICTS = Set.of(
                        702, 310, 314, 704, 315, 311, 317,
                        320, 312, 319, 304);

        public DataSourceResolver(
                        @Qualifier("zone1ReadDataSource") DataSource zone1Read,
                        @Qualifier("zone1WriteDataSource") DataSource zone1Write,
                        @Qualifier("zone2ReadDataSource") DataSource zone2Read,
                        @Qualifier("zone2WriteDataSource") DataSource zone2Write,
                        @Qualifier("consReadDataSource") DataSource consRead,
                        @Qualifier("consWriteDataSource") DataSource consWrite) {
                this.zone1Read = zone1Read;
                this.zone1Write = zone1Write;
                this.zone2Read = zone2Read;
                this.zone2Write = zone2Write;
                this.consRead = consRead;
                this.consWrite = consWrite;
        }

        // District-wise DataSource
        public DataSource getDataSource(
                        Integer distCode,
                        OperationType operationType) {

                if (distCode == null || operationType == null) {
                        log.warn("Missing DataSourceResolver input: dist_code={}, operation_type={}",
                                        distCode, operationType);
                        throw new IllegalArgumentException(
                                        "District code and operation type are required");
                }

                boolean isZone1 = ZONE1_DISTRICTS.contains(distCode);
                boolean isZone2 = ZONE2_DISTRICTS.contains(distCode);

                if (isZone1 && isZone2) {
                        log.error("District mapped to multiple zones: dist_code={}", distCode);
                        throw new IllegalArgumentException(
                                        "District mapped to multiple zones: " + distCode);
                }

                if (!isZone1 && !isZone2) {
                        log.warn("Invalid district code requested: dist_code={}", distCode);
                        throw new IllegalArgumentException(
                                        "Invalid district code: " + distCode);
                }

                if (isZone1) {
                        return operationType == OperationType.READ
                                        ? zone1Read
                                        : zone1Write;
                }

                return operationType == OperationType.READ
                                ? zone2Read
                                : zone2Write;
        }

        public NamedParameterJdbcTemplate getNamedJdbcTemplate(
                        Integer distCode,
                        OperationType operationType) {
                DataSource dataSource = getDataSource(distCode, operationType);
                return jdbcTemplateCache.computeIfAbsent(dataSource, ds -> {
                        log.debug("Caching NamedParameterJdbcTemplate for dist_code={}, operation_type={}",
                                        distCode, operationType);
                        return new NamedParameterJdbcTemplate(ds);
                });
        }

        public TransactionTemplate getWriteTransactionTemplate(Integer distCode) {
                DataSource writeDataSource = getDataSource(distCode, OperationType.WRITE);
                return transactionTemplateCache.computeIfAbsent(writeDataSource, ds -> {
                        log.debug("Caching write TransactionTemplate for dist_code={}", distCode);
                        return new TransactionTemplate(new DataSourceTransactionManager(ds));
                });
        }

        // Consolidated DataSource
        public DataSource getConsolidatedDataSource(
                        OperationType operationType) {
                return operationType == OperationType.READ
                                ? consRead
                                : consWrite;
        }
}
