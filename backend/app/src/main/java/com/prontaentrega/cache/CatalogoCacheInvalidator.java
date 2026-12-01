package com.prontaentrega.cache;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.List;

@Component
public class CatalogoCacheInvalidator {

    private static final Logger log = LoggerFactory.getLogger(CatalogoCacheInvalidator.class);

    private final CacheManager cacheManager;

    public CatalogoCacheInvalidator(CacheManager cacheManager) {
        this.cacheManager = cacheManager;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void alModificarseElCatalogo(CatalogoJugadoresModificadoEvent evento) {
        List.of(CacheConfig.CATALOGO_JUGADORES, CacheConfig.RANKING_JUGADORES).forEach(nombre -> {
            Cache cache = cacheManager.getCache(nombre);
            if (cache != null) {
                cache.clear();
            }
        });
        log.info("Cachés de jugadores invalidados (origen: {})", evento.origen());
    }
}