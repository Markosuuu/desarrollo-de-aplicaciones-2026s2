package com.prontaentrega.cache;

import com.prontaentrega.models.jugadores.BolsaDeJugador;
import com.prontaentrega.models.jugadores.Liga;
import com.prontaentrega.persistence.repository.JugadorRepository;
import com.prontaentrega.services.PlayerService;

import com.prontaentrega.utils.AbstractIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.cache.CacheManager;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Objects;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringBootTest
@Tag("integracion")
class PlayerCacheTest extends AbstractIntegrationTest {

    private static final int PER_PAGE = 20;

    @Autowired
    private PlayerService playerService;

    @Autowired
    private CacheManager cacheManager;

    @Autowired
    private ApplicationEventPublisher eventPublisher;

    @MockBean
    private JugadorRepository jugadorRepository;

    @BeforeEach
    void limpiarCaches() {
        cacheManager.getCacheNames()
                .forEach(nombre -> Objects.requireNonNull(cacheManager.getCache(nombre)).clear());
    }

    private void invalidarCaches() {
        eventPublisher.publishEvent(new CatalogoJugadoresModificadoEvent("test"));
    }

    private static Page<BolsaDeJugador> pagina() {
        return new PageImpl<>(List.of());
    }

    // ---------- search: casos con acierto de caché ----------

    @Test
    void search_deberiaConsultarElRepositorioUnaSolaVezParaLosMismosParametros() {
        Page<BolsaDeJugador> pagina = pagina();
        when(jugadorRepository.search(any(), any(), any(), any(Pageable.class))).thenReturn(pagina);

        Page<BolsaDeJugador> primera = playerService.search(null, null, null, 1, PER_PAGE);
        Page<BolsaDeJugador> segunda = playerService.search(null, null, null, 1, PER_PAGE);

        assertThat(segunda).isSameAs(primera);
        verify(jugadorRepository, times(1)).search(any(), any(), any(), any(Pageable.class));
    }

    @Test
    void search_deberiaConsultarElRepositorioParaCadaPaginaDistinta() {
        Page<BolsaDeJugador> pagina1 = pagina();
        Page<BolsaDeJugador> pagina2 = pagina();
        when(jugadorRepository.search(any(), any(), any(), eq(PageRequest.of(0, PER_PAGE)))).thenReturn(pagina1);
        when(jugadorRepository.search(any(), any(), any(), eq(PageRequest.of(1, PER_PAGE)))).thenReturn(pagina2);

        assertThat(playerService.search(null, null, null, 1, PER_PAGE)).isSameAs(pagina1);
        assertThat(playerService.search(null, null, null, 2, PER_PAGE)).isSameAs(pagina2);

        // Segunda vuelta: ambas páginas salen del caché.
        assertThat(playerService.search(null, null, null, 1, PER_PAGE)).isSameAs(pagina1);
        assertThat(playerService.search(null, null, null, 2, PER_PAGE)).isSameAs(pagina2);

        verify(jugadorRepository, times(2)).search(any(), any(), any(), any(Pageable.class));
    }

    @Test
    void search_deberiaCachearPorSeparadoCadaCombinacionDeFiltros() {
        when(jugadorRepository.search(any(), any(), any(), any(Pageable.class)))
                .thenAnswer(invocacion -> pagina());
        Liga[] ligas = Liga.values();

        playerService.search(ligas[0], null, null, 1, PER_PAGE);
        playerService.search(ligas[1], null, null, 1, PER_PAGE);
        playerService.search(ligas[0], "Real Madrid", null, 1, PER_PAGE);
        playerService.search(ligas[0], null, "messi", 1, PER_PAGE);

        verify(jugadorRepository, times(4)).search(any(), any(), any(), any(Pageable.class));
    }

    @Test
    void search_deberiaNormalizarElNombreAlArmarLaClave() {
        when(jugadorRepository.search(any(), any(), any(), any(Pageable.class))).thenReturn(pagina());

        playerService.search(null, null, "Messi", 1, PER_PAGE);
        playerService.search(null, null, "  messi ", 1, PER_PAGE);

        verify(jugadorRepository, times(1)).search(any(), any(), any(), any(Pageable.class));
    }

    @Test
    void search_deberiaVolverAConsultarElRepositorioSiLaConsultaAnteriorFallo() {
        Page<BolsaDeJugador> pagina = pagina();
        when(jugadorRepository.search(any(), any(), any(), any(Pageable.class)))
                .thenThrow(new IllegalStateException("fallo de base de datos"))
                .thenReturn(pagina);

        assertThrows(IllegalStateException.class,
                () -> playerService.search(null, null, null, 1, PER_PAGE));

        assertThat(playerService.search(null, null, null, 1, PER_PAGE)).isSameAs(pagina);
        verify(jugadorRepository, times(2)).search(any(), any(), any(), any(Pageable.class));
    }

    // ---------- search: invalidación ----------

    @Test
    void search_deberiaDevolverDatosNuevosLuegoDeInvalidarElCache() {
        Page<BolsaDeJugador> datosViejos = pagina();
        Page<BolsaDeJugador> datosNuevos = pagina();
        when(jugadorRepository.search(any(), any(), any(), any(Pageable.class)))
                .thenReturn(datosViejos, datosNuevos);

        assertThat(playerService.search(null, null, null, 1, PER_PAGE)).isSameAs(datosViejos);

        invalidarCaches();

        assertThat(playerService.search(null, null, null, 1, PER_PAGE)).isSameAs(datosNuevos);
        verify(jugadorRepository, times(2)).search(any(), any(), any(), any(Pageable.class));
    }

    @Test
    void search_deberiaInvalidarTodasLasPaginasCacheadas() {
        when(jugadorRepository.search(any(), any(), any(), any(Pageable.class)))
                .thenAnswer(invocacion -> pagina());

        playerService.search(null, null, null, 1, PER_PAGE);
        playerService.search(null, null, null, 2, PER_PAGE);

        invalidarCaches();

        playerService.search(null, null, null, 1, PER_PAGE);
        playerService.search(null, null, null, 2, PER_PAGE);

        verify(jugadorRepository, times(4)).search(any(), any(), any(), any(Pageable.class));
    }

    // ---------- getRanking: casos con acierto de caché ----------

    @Test
    void getRanking_deberiaConsultarElRepositorioUnaSolaVezParaLaMismaPagina() {
        Page<BolsaDeJugador> pagina = pagina();
        when(jugadorRepository.getRanking(any(Pageable.class))).thenReturn(pagina);

        Page<BolsaDeJugador> primera = playerService.getRanking(1, PER_PAGE);
        Page<BolsaDeJugador> segunda = playerService.getRanking(1, PER_PAGE);

        assertThat(segunda).isSameAs(primera);
        verify(jugadorRepository, times(1)).getRanking(any(Pageable.class));
    }

    @Test
    void getRanking_deberiaConsultarElRepositorioParaCadaPaginaDistinta() {
        Page<BolsaDeJugador> pagina1 = pagina();
        Page<BolsaDeJugador> pagina2 = pagina();
        when(jugadorRepository.getRanking(eq(PageRequest.of(0, PER_PAGE)))).thenReturn(pagina1);
        when(jugadorRepository.getRanking(eq(PageRequest.of(1, PER_PAGE)))).thenReturn(pagina2);

        assertThat(playerService.getRanking(1, PER_PAGE)).isSameAs(pagina1);
        assertThat(playerService.getRanking(2, PER_PAGE)).isSameAs(pagina2);

        assertThat(playerService.getRanking(1, PER_PAGE)).isSameAs(pagina1);
        assertThat(playerService.getRanking(2, PER_PAGE)).isSameAs(pagina2);

        verify(jugadorRepository, times(2)).getRanking(any(Pageable.class));
    }

    // ---------- getRanking: invalidación ----------

    @Test
    void getRanking_deberiaDevolverDatosNuevosLuegoDeInvalidarElCache() {
        Page<BolsaDeJugador> datosViejos = pagina();
        Page<BolsaDeJugador> datosNuevos = pagina();
        when(jugadorRepository.getRanking(any(Pageable.class))).thenReturn(datosViejos, datosNuevos);

        assertThat(playerService.getRanking(1, PER_PAGE)).isSameAs(datosViejos);

        invalidarCaches();

        assertThat(playerService.getRanking(1, PER_PAGE)).isSameAs(datosNuevos);
        verify(jugadorRepository, times(2)).getRanking(any(Pageable.class));
    }

    // ---------- Interacción entre ambos caches ----------

    @Test
    void getRanking_deberiaTenerUnCacheIndependienteDeSearch() {
        Page<BolsaDeJugador> paginaCatalogo = pagina();
        Page<BolsaDeJugador> paginaRanking = pagina();
        when(jugadorRepository.search(any(), any(), any(), any(Pageable.class))).thenReturn(paginaCatalogo);
        when(jugadorRepository.getRanking(any(Pageable.class))).thenReturn(paginaRanking);

        assertThat(playerService.search(null, null, null, 1, PER_PAGE)).isSameAs(paginaCatalogo);
        assertThat(playerService.getRanking(1, PER_PAGE)).isSameAs(paginaRanking);

        assertThat(playerService.search(null, null, null, 1, PER_PAGE)).isSameAs(paginaCatalogo);
        assertThat(playerService.getRanking(1, PER_PAGE)).isSameAs(paginaRanking);

        verify(jugadorRepository, times(1)).search(any(), any(), any(), any(Pageable.class));
        verify(jugadorRepository, times(1)).getRanking(any(Pageable.class));
    }

    @Test
    void eventoDeCatalogoModificado_deberiaVaciarElCatalogoYElRanking() {
        when(jugadorRepository.search(any(), any(), any(), any(Pageable.class)))
                .thenAnswer(invocacion -> pagina());
        when(jugadorRepository.getRanking(any(Pageable.class)))
                .thenAnswer(invocacion -> pagina());

        playerService.search(null, null, null, 1, PER_PAGE);
        playerService.getRanking(1, PER_PAGE);

        invalidarCaches();

        playerService.search(null, null, null, 1, PER_PAGE);
        playerService.getRanking(1, PER_PAGE);

        verify(jugadorRepository, times(2)).search(any(), any(), any(), any(Pageable.class));
        verify(jugadorRepository, times(2)).getRanking(any(Pageable.class));
    }
}