package com.electrolab.dao.jdbc;

import com.electrolab.exception.DataAccessException;
import java.sql.SQLException;

abstract class JdbcDao {
    protected DataAccessException failure(SQLException exception) {
        return new DataAccessException("Error al acceder a la base de datos", exception);
    }
}