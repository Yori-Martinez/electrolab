package com.electrolab.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import javax.sql.DataSource;

public final class DatabaseConfig {
    private DatabaseConfig() {
    }

    public static HikariDataSource createDataSource() {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(environment("DB_URL", "jdbc:mysql://localhost:3306/electrolab?serverTimezone=UTC"));
        config.setUsername(environment("DB_USER", "electrolab"));
        config.setPassword(environment("DB_PASSWORD", "electrolab_change_me"));
        config.setMaximumPoolSize(Integer.parseInt(environment("DB_POOL_SIZE", "10")));
        config.setMinimumIdle(2);
        config.setPoolName("electrolab-pool");
        config.setConnectionTimeout(10_000);
        config.setInitializationFailTimeout(10_000);
        config.setDriverClassName("com.mysql.cj.jdbc.Driver"); // no tenia como detectar el driver mysql automaticamente. Hola Borja
        return new HikariDataSource(config);
    }

    public static DataSource fromEnvironment() {
        return createDataSource();
    }

    private static String environment(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }
}