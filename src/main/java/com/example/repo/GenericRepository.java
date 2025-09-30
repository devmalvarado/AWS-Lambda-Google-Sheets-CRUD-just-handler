package com.example.repo;

import java.util.List;
import java.util.Optional;

/**
 * Interfaz genérica para operaciones CRUD que puede trabajar con cualquier tipo de entidad.
 * 
 * @param <T> El tipo de entidad que manejará este repositorio
 * @param <ID> El tipo del identificador de la entidad
 */
public interface GenericRepository<T, ID> {
    
    /**
     * Crea una nueva entidad en el repositorio.
     * 
     * @param entity La entidad a crear
     * @return La entidad creada con su ID asignado
     * @throws Exception Si ocurre un error durante la creación
     */
    T create(T entity) throws Exception;
    
    /**
     * Busca una entidad por su identificador.
     * 
     * @param id El identificador de la entidad
     * @return Un Optional que contiene la entidad si se encuentra, vacío si no
     * @throws Exception Si ocurre un error durante la búsqueda
     */
    Optional<T> findById(ID id) throws Exception;
    
    /**
     * Lista todas las entidades con un límite opcional.
     * 
     * @param limit El número máximo de entidades a retornar
     * @return Lista de entidades
     * @throws Exception Si ocurre un error durante la consulta
     */
    List<T> listAll(int limit) throws Exception;
    
    /**
     * Actualiza una entidad existente.
     * 
     * @param id El identificador de la entidad a actualizar
     * @param entity Los nuevos datos de la entidad
     * @return true si la actualización fue exitosa, false en caso contrario
     * @throws Exception Si ocurre un error durante la actualización
     */
    boolean update(ID id, T entity) throws Exception;
    
    /**
     * Elimina una entidad por su identificador.
     * 
     * @param id El identificador de la entidad a eliminar
     * @return true si la eliminación fue exitosa, false en caso contrario
     * @throws Exception Si ocurre un error durante la eliminación
     */
    boolean delete(ID id) throws Exception;
}
