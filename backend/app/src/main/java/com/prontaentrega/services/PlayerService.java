package com.prontaentrega.services;

import com.prontaentrega.auditoria.Auditable;
import com.prontaentrega.cache.CacheConfig;
import com.prontaentrega.cache.CatalogoJugadoresModificadoEvent;
import com.prontaentrega.metrics.metricsTypes.CountedOperation;
import com.prontaentrega.metrics.metricsTypes.TimedOperation;
import com.prontaentrega.models.jugadores.BolsaDeJugador;
import com.prontaentrega.models.jugadores.Liga;
import com.prontaentrega.persistence.PersistenceManager;
import com.prontaentrega.persistence.repository.JugadorRepository;
import com.prontaentrega.services.dto.RefreshCatalogResponse;
import com.prontaentrega.services.dto.external.PlayerStat;
import com.prontaentrega.services.dto.external.PlayerScrapperResponse;
import com.prontaentrega.services.exceptions.jugadores.ProveedorNoDisponibleException;
import com.prontaentrega.services.exceptions.jugadores.JugadorNoEncontradoException;
import com.prontaentrega.services.scraping.PlayerScrapper;
import com.prontaentrega.services.scraping.whoscoredscrapper.ScrappedPlayerMapper;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;
import java.util.UUID;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Servicio de catalogo de jugadores.
 * Orquesta lectura local, obtencion de WhoScored y persistencia segura sin
 * mantener las reglas de dominio en sus componentes correspondientes.
 */
@Service
public class PlayerService {
    private final PersistenceManager playerPersistenceManager;
    private final JugadorRepository jugadorRepository;
    private final PlayerScrapper playerScrapper;
    private final ScrappedPlayerMapper scrappedPlayerMapper;

    private final ApplicationEventPublisher eventPublisher;

    public PlayerService(JugadorRepository jugadorRepository,
                         PlayerScrapper playerScrapper,
                         ScrappedPlayerMapper scrappedPlayerMapper, PersistenceManager playerPersistenceManager, ApplicationEventPublisher eventPublisher) {
        this.jugadorRepository = jugadorRepository;
        this.playerScrapper = playerScrapper;
        this.scrappedPlayerMapper = scrappedPlayerMapper;
        this.playerPersistenceManager = playerPersistenceManager;
        this.eventPublisher = eventPublisher;
    }

    /**
     * Busca jugadores en el catalogo local.
     *
     * @param liga Liga a la que pertenece el jugador
     * @param equipo Equipo al que pertenece el jugador
     * @param nombre Nombre del jugador
     * @param page Número de página
     * @param perPage Cantidad de resultados por página
     * @return Page<BolsaDeJugador> Página de jugadores encontrados con sus estadísticas y cotización
     */
    @Transactional(readOnly = true)
    @Auditable("search")
    @Cacheable(
            cacheNames = CacheConfig.CATALOGO_JUGADORES,
            key = "{#liga, #equipo, #nombre?.trim()?.toLowerCase(), #page, #perPage}"
    )
    public Page<BolsaDeJugador> search(Liga liga, String equipo, String nombre, int page, int perPage) {
        int safePage = Math.max(page, 1);
        int safePerPage = Math.clamp(perPage, 1, 50);

        Pageable pageable = PageRequest.of(safePage - 1, safePerPage);
        return jugadorRepository.search(liga, normalize(equipo), normalize(nombre), pageable);
    }

    @CacheEvict(cacheNames = CacheConfig.CATALOGO_JUGADORES, allEntries = true)
    public void invalidarCatalogo() {
    }

    /**
     * Actualiza el catalogo desde WhoScored preservando los datos locales
     * ante fallos del proveedor.
     */
    @Transactional
    @Auditable("refreshFromWhoScored")
    @TimedOperation("jugadores.scrapping")
    public RefreshCatalogResponse refreshFromWhoScored() {
        LocalDateTime updatedAt = LocalDateTime.now(ZoneId.systemDefault());
        final int pageSize = 200;

        // 1. Descargar la primera página para obtener la paginación.
        PlayerScrapperResponse firstPage =
                playerScrapper.fetchPlayerStatsPage(1, pageSize);

        int totalPages = firstPage.paging() != null
                && firstPage.paging().totalPages() != null
                ? firstPage.paging().totalPages()
                : 0;

        if (totalPages <= 0) {
            throw new ProveedorNoDisponibleException(
                    "PAGINACION_INVALIDA",
                    "No se pudo completar la actualizacion. El proveedor no informo correctamente la cantidad de paginas."
            );
        }

        int created = 0;
        int updated = 0;
        int skipped = 0;

        for (int page = 1; page <= totalPages; page++) {
            PlayerScrapperResponse response = page == 1
                    ? firstPage
                    : playerScrapper.fetchPlayerStatsPage(page, pageSize);

            int[] pageResults = processPage(response, updatedAt);

            created += pageResults[0];
            updated += pageResults[1];
            skipped += pageResults[2];

            playerPersistenceManager.flushAndClear();
        }

        if (created + updated == 0) {
            throw new ProveedorNoDisponibleException(
                    "SIN_DATOS_UTILES",
                    "No se pudo completar la actualizacion. El proveedor no produjo registros utiles."
            );
        }

        eventPublisher.publishEvent(new CatalogoJugadoresModificadoEvent());

        return RefreshCatalogResponse.success(
                created,
                updated,
                skipped,
                playerScrapper.source()
        );
    }

    @Transactional
    @Auditable("searchById")
    @CountedOperation("jugadores.busquedasPorId")
    public BolsaDeJugador searchById(UUID id) {
        return jugadorRepository.findById(id)
                .orElseThrow(() -> new JugadorNoEncontradoException("Jugador no encontrado: " + id));
    }

    @Transactional
    @Auditable("getRanking")
    public Page<BolsaDeJugador> getRanking(int page, int perPage) {
        int safePage = Math.max(page, 1);
        int safePerPage = Math.clamp(perPage, 1, 50);

        Pageable pageable = PageRequest.of(safePage-1, safePerPage);

        return jugadorRepository.getRanking(pageable);
    }

    /**
     * Procesa los jugadores de una página y contabiliza los resultados.
     *
     * @return arreglo con la cantidad de jugadores creados, actualizados y omitidos.
     */
    private int[] processPage(
            PlayerScrapperResponse response,
            LocalDateTime updatedAt
    ) {
        int created = 0;
        int updated = 0;
        int skipped = 0;

        for (PlayerStat stat : response.stats()) {

            if (stat.playerId() == null
                    || stat.name() == null
                    || stat.name().isBlank()
                    || stat.teamName() == null
                    || stat.teamName().isBlank()
                    || stat.tournamentName() == null
                    || stat.tournamentName().isBlank()) {
                skipped++;
                continue;
            }

            Optional<BolsaDeJugador> existing =
                    jugadorRepository.findByWhoscoredId(stat.playerId());

            if (existing.isPresent()) {
                BolsaDeJugador bolsa = existing.get();

                scrappedPlayerMapper.updateBolsaDeJugador(
                        bolsa,
                        stat,
                        updatedAt
                );

                jugadorRepository.save(bolsa);
                updated++;
            } else {
                jugadorRepository.save(
                        scrappedPlayerMapper.toBolsaDeJugador(
                                stat,
                                updatedAt
                        )
                );
                created++;
            }
        }

        return new int[]{created, updated, skipped};
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    @Transactional
    @Auditable("getRankingByNombre")
    public Page<BolsaDeJugador> getRankingByNombre(int page, int perPage, String nombre) {
        int safePage = Math.max(page, 1);
        int safePerPage = Math.clamp(perPage, 1, 50);

        Pageable pageable = PageRequest.of(safePage-1, safePerPage);

        return jugadorRepository.getRankingByNombre(pageable, nombre);
    }
}
