package com.prontaentrega.services.metricas;

import com.prontaentrega.models.mercado.EstadoAnuncioVenta;
import com.prontaentrega.persistence.repository.AnuncioVentaRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

@Component
public class MercadoMetrics {

    private final Counter comprasNormales;
    private final Counter comprasSuper;

    public MercadoMetrics(MeterRegistry registry, AnuncioVentaRepository anuncioVentaRepository) {
        this.comprasNormales = Counter.builder("mercado.compras")
                .description("Compras de tokens realizadas")
                .tag("tipo", "normal")
                .register(registry);

        this.comprasSuper = Counter.builder("mercado.compras")
                .description("Compras de tokens realizadas")
                .tag("tipo", "super")
                .register(registry);

        Gauge.builder("mercado.anuncios.pendientes",
                        () -> anuncioVentaRepository.countByEstado(EstadoAnuncioVenta.PENDIENTE))
                .description("Anuncios de venta pendientes")
                .register(registry);
    }

    public void compraRealizada() {
        comprasNormales.increment();
    }

    public void compraSuperRealizada() {
        comprasSuper.increment();
    }
}
