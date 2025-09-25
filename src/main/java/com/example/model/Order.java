package com.example.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class Order {
    public String id;
    public Instant createdAt;

    @JsonProperty("nombres")
    public String firstName;
    @JsonProperty("apellidos")
    public String lastName;
    @JsonProperty("telefono")
    public String phone;

    public boolean verduras;
    public boolean frutas;
    public Integer cantidadVerduras;
    public Integer cantidadFrutas;

    public boolean promoLimpieza;
    public boolean promoGalletas;

    public String metodoPago;
    public String horario;

    public static List<String> headers() {
        return Arrays.asList(
            "ID","CREATED_AT","NOMBRES","APELLIDOS","TELEFONO",
            "VERDURAS","FRUTAS","CANT_VERDURAS","CANT_FRUTAS",
            "PROMO_LIMPIEZA","PROMO_GALLETAS","METODO_PAGO","HORARIO"
        );
    }
}
