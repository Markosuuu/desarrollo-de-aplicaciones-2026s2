package com.prontaentrega.models.jugadores;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import com.prontaentrega.models.exception.CantidadDeTokensException;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.NonNull;
import lombok.Setter;

/**
 * Clase que representa la bolsa de un jugador
 * Esto sería datos de cotización, tokens restantes, información comercial vease.
 * <br><br>
 * Contiene las estadísticas deportivas de un jugador así poder recalcularse y/o acceder a un jugador también.
 * <br><br>
 * La nombré BolsaDeJugador porque era un concepto relacionado con el mercado,
 * si existen mejores nombres, se aceptan sugerencias :)
 *
 * @author ProntaEntrega
 * @version 1.0
 * @since 2024-06-15
 */
@Getter
@Setter
public class BolsaDeJugador {
    private UUID id;
    private EstadisticasDeportivas estadisticasDeportivas;
    private BigDecimal cotizacionActual;
    private LocalDateTime fechaActualizacion;
    private String fuente;
    private Integer tokensRestantes;

    public BolsaDeJugador(
            @NonNull EstadisticasDeportivas estadisticasDeportivas,
            @NonNull BigDecimal cotizacionActual,
            @NonNull LocalDateTime fechaActualizacion,
            @NonNull String fuente,
            @NonNull Integer tokensRestantes) {
        this.estadisticasDeportivas = estadisticasDeportivas;
        this.cotizacionActual = cotizacionActual;
        this.fechaActualizacion = fechaActualizacion;
        this.fuente = fuente;
        this.tokensRestantes = tokensRestantes;
    }

    public static BolsaDeJugador desdeEstadisticas(
            @NonNull EstadisticasDeportivas estadisticas,
            @NonNull LocalDateTime fecha) {
        return new BolsaDeJugador(estadisticas, BigDecimal.ONE, fecha, "WhoScored", 100);
    }

    public void actualizarEstadisticas(
            @NonNull EstadisticasDeportivas estadisticas,
            @NonNull LocalDateTime fecha,
            @NonNull String fuente) {
        this.estadisticasDeportivas = estadisticas;
        this.fuente = fuente;
        this.fechaActualizacion = fecha;
    }

    public void restarTokens(Integer cantidad) {
        if (this.tokensRestantes < cantidad) {
            throw new CantidadDeTokensException("La cantidad de tokens debe ser igual o menor a la cantidad actual");
        }

        this.tokensRestantes -=  cantidad;
    }

    public BigDecimal calcularPrecioFinal(Integer cantidad) {
        return this.cotizacionActual.multiply(BigDecimal.valueOf(cantidad));
    }

    // sonar molesto
    public void setCotizacionActual(BigDecimal nuevaCotizacion) {
        this.cotizacionActual = nuevaCotizacion;
    }
}
