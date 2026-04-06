package com.fraudanalyzer.dao;

import java.util.List;

/**
 * Generic DAO (Data Access Object) interface.
 *
 * JAVA CONCEPT: Interface
 * ─────────────────────────────────────────────────────────────────────
 * Interfaces define a contract. Any class that implements this interface
 * MUST provide concrete implementations for all methods below.
 * This enforces the DAO pattern: business logic never touches SQL directly.
 *
 * @param <T>  Entity type  (Transaction, FraudAlert, etc.)
 * @param <ID> Primary key type (String in our case)
 */
public interface GenericDAO<T, ID> {

    /** Insert a new record into the database. */
    boolean insert(T entity);

    /** Retrieve a single record by its primary key. */
    T findById(ID id);

    /** Retrieve all records from the table. */
    List<T> findAll();

    /** Update an existing record. */
    boolean update(T entity);

    /** Delete a record by primary key. */
    boolean delete(ID id);
}
