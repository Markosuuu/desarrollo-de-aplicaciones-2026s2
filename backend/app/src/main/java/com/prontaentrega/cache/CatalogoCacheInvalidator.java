package com.prontaentrega.cache;

import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class CatalogoCacheInvalidator {

    private final CacheManager cacheManager;

    public CatalogoCacheInvalidator(CacheManager cacheManager) {
        this.cacheManager = cacheManager;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void alModificarseElCatalogo(CatalogoJugadoresModificadoEvent evento) {
        Cache cache = cacheManager.getCache(CacheConfig.CATALOGO_JUGADORES);
        if (cache != null) {
            cache.clear();
        }
    }
}