package com.nic.fldcprocessapplicationv2.config;

import javax.sql.DataSource;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.jdbc.autoconfigure.DataSourceProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

@Configuration
public class DataSourceConfig {

    @Bean
    @ConfigurationProperties("spring.datasource.zone1read")
    public DataSourceProperties zone1ReadDataSourceProperties() {
        return new DataSourceProperties();
    }

    @Bean
    public DataSource zone1ReadDataSource() {
        return zone1ReadDataSourceProperties().initializeDataSourceBuilder().build();
    }

    @Bean
    @ConfigurationProperties("spring.datasource.zone1write")
    public DataSourceProperties zone1WriteDataSourceProperties() {
        return new DataSourceProperties();
    }

    @Bean
    public DataSource zone1WriteDataSource() {
        return zone1WriteDataSourceProperties().initializeDataSourceBuilder().build();
    }

    @Bean
    @ConfigurationProperties("spring.datasource.zone2read")
    public DataSourceProperties zone2ReadDataSourceProperties() {
        return new DataSourceProperties();
    }

    @Bean
    public DataSource zone2ReadDataSource() {
        return zone2ReadDataSourceProperties().initializeDataSourceBuilder().build();
    }

    @Bean
    @ConfigurationProperties("spring.datasource.zone2write")
    public DataSourceProperties zone2WriteDataSourceProperties() {
        return new DataSourceProperties();
    }

    @Bean
    public DataSource zone2WriteDataSource() {
        return zone2WriteDataSourceProperties().initializeDataSourceBuilder().build();
    }

    @Bean
    @ConfigurationProperties("spring.datasource.consread")
    public DataSourceProperties consReadDataSourceProperties() {
        return new DataSourceProperties();
    }

    @Bean
    public DataSource consReadDataSource() {
        return consReadDataSourceProperties().initializeDataSourceBuilder().build();
    }

    @Bean
    @Primary
    @ConfigurationProperties("spring.datasource.conswrite")
    public DataSourceProperties consWriteDataSourceProperties() {
        return new DataSourceProperties();
    }

    @Bean
    @Primary
    public DataSource consWriteDataSource() {
        return consWriteDataSourceProperties().initializeDataSourceBuilder().build();
    }

}
