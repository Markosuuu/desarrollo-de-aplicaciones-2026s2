package com.prontaentrega.models.cotizacion;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
@AllArgsConstructor
public class HistorialCotizacion {
    private UUID id;
    private final UUID bolsaId;
    private final BigDecimal precio;
    private final LocalDateTime fecha;

    public HistorialCotizacion(UUID boldaId, BigDecimal precio, LocalDateTime fecha) {
        this.bolsaId = boldaId;
        this.precio = precio;
        this.fecha = fecha;
    }
}