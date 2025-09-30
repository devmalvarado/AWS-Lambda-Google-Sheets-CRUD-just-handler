package com.example.commons.utils;

import java.util.List;

/**
 * Clase utilitaria que contiene métodos auxiliares estáticos para el manejo de datos.
 * Proporciona funcionalidades comunes para conversión y manipulación de datos.
 */
public class Utils {

    /**
     * Convierte un valor nulo a cadena vacía.
     * 
     * @param s La cadena a verificar
     * @return La cadena original si no es nula, cadena vacía si es nula
     */
    public static String nullToEmpty(String s) {
        return s == null ? "" : s;
    }

    /**
     * Obtiene un valor de una lista por índice, retornando cadena vacía si el índice está fuera de rango.
     * 
     * @param row La lista de objetos
     * @param idx El índice a obtener
     * @return El valor como cadena, o cadena vacía si el índice no existe
     */
    public static String getValue(List<Object> row, int idx) {
        return idx < row.size() ? String.valueOf(row.get(idx)) : "";
    }

    /**
     * Convierte una cadena a valor booleano.
     * Considera como verdadero: "true", "yes", "1", "si" (case insensitive).
     * 
     * @param value La cadena a convertir
     * @return true si la cadena representa un valor verdadero, false en caso contrario
     */
    public static boolean stringToBoolean(String value) {
        if (value == null) return false;
        return value.equalsIgnoreCase("true") || 
               value.equalsIgnoreCase("yes") || 
               value.equalsIgnoreCase("1") || 
               value.equalsIgnoreCase("si");
    }

    /**
     * Convierte una cadena a entero, manejando valores nulos y cadenas vacías.
     * 
     * @param value La cadena a convertir
     * @return El entero convertido, o null si no se puede convertir o es nulo/vacío
     */
    public static Integer stringToInteger(String value) {
        try {
            return (value == null || value.isBlank()) ? null : Integer.valueOf(value.trim());
        } catch (Exception e) {
            return null;
        }
    }
}
