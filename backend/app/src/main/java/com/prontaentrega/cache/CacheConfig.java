package com.prontaentrega.cache;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Configuration
@EnableCaching(order = 200)
public class CacheConfig {

    public static final String CATALOGO_JUGADORES = "catalogoJugadores";
    public static final String RANKING_JUGADORES = "rankingJugadores";

    @Bean
    public CacheManager cacheManager() {
        CaffeineCacheManager manager = new CaffeineCacheManager(CATALOGO_JUGADORES, RANKING_JUGADORES);
        manager.setCaffeine(Caffeine.newBuilder()
                .maximumSize(2_000)
                .expireAfterWrite(Duration.ofHours(1))
                .recordStats());
        return manager;
    }
}
