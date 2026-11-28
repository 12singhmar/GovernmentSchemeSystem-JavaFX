package com.gsms.dao;

import com.gsms.exception.DataAccessException;

import java.util.List;
import java.util.Optional;

/**
 * Generic CRUD contract implemented by the main entity DAOs.
 * @param <T> the model type this DAO stores
 */
public interface BaseDAO<T> {

    Optional<T> findById(int id) throws DataAccessException;

    List<T> findAll() throws DataAccessException;

    /** @return the new row's generated id */
    int insert(T item) throws DataAccessException;

    boolean update(T item) throws DataAccessException;

    boolean delete(int id) throws DataAccessException;
}
