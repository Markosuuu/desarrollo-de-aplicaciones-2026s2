package com.prontaentrega.controllers;

import com.prontaentrega.metrics.metricstypes.PageView;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/metrics")
public class FrontendMetricsController {

    @PostMapping("/page-views/mercado")
    @PageView("/mercado")
    public ResponseEntity<Void> registrarVisitaMercado() {
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/page-views/subastas")
    @PageView("/subasta")
    public ResponseEntity<Void> registrarVisitaSubasta() {
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/page-views/intentosDeCompra")
    @PageView("/intentosDeCompra")
    public ResponseEntity<Void> registrarIntentoDeCompra() {
        return ResponseEntity.noContent().build();
    }
}
