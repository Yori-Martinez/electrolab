package com.electrolab.exception;

public class DataAccessException extends RuntimeException {
    private final String sqlState;

    public DataAccessException(String message, java.sql.SQLException cause) {
        super(message, cause);
        this.sqlState = cause.getSQLState();
    }

    public String sqlState() {
        return sqlState;
    }
}