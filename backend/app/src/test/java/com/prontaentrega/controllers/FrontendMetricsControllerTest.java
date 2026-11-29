package com.prontaentrega.controllers;

import com.prontaentrega.persistence.repository.UsuarioRepository;
import com.prontaentrega.services.AuthService;
import com.prontaentrega.utils.AbstractIntegrationTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;


@SpringBootTest
@AutoConfigureMockMvc
@Tag("e2e")
public class FrontendMetricsControllerTest extends AbstractIntegrationTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioRepository usuarioRepository;
    @Autowired
    private AuthService authService;

    private String getToken() {
        return authService.register("actuator",
                        "actuator-test@mail.com",
                        "music2000").token();
    }

    @Test
    void PageViewsMercadoReturnsForbiddenStatusWhenNotAuthorized() throws Exception {
        mockMvc.perform(post("/api/metrics/page-views/mercado"))
                .andExpect(status().isForbidden());
    }

    @Test
    void PageViewsSubastaReturnsForbiddenStatusWhenNotAuthorized() throws Exception {
        mockMvc.perform(post("/api/metrics/page-views/subastas"))
                .andExpect(status().isForbidden());
    }

    @Test
    void intentosDeCompraSubastaReturnsForbiddenStatusWhenNotAuthorized() throws Exception {
        mockMvc.perform(post("/api/metrics/page-views/intentosDeCompra"))
                .andExpect(status().isForbidden());
    }

    @Test
    void PageViewsMercadoReturnsOkStatusWhenAuthorized() throws Exception {
        mockMvc.perform(post("/api/metrics/page-views/mercado")
                        .header("Authorization", "Bearer "+ getToken()))
                .andExpect(status().isNoContent());
    }

    @Test
    void PageViewsSubastaReturnsOkStatusWhenAuthorized() throws Exception {
        mockMvc.perform(post("/api/metrics/page-views/subastas")
                        .header("Authorization", "Bearer "+ getToken()))
                .andExpect(status().isNoContent());
    }

    @Test
    void intentosDeCompraSubastaReturnsOkStatusWhenAuthorized() throws Exception {
        mockMvc.perform(post("/api/metrics/page-views/intentosDeCompra")
                        .header("Authorization", "Bearer "+ getToken()))
                .andExpect(status().isNoContent());
    }

    @Test
    void PageViewsMercadoIncrementsInOneItsMetrics() throws Exception {
        String token = getToken();

        mockMvc.perform(post("/api/metrics/page-views/mercado")
                        .header("Authorization", "Bearer "+ token))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/actuator/metrics/frontend.page.views?tag=page:/mercado")
                        .param("tag", "page:/mercado")
                        .header("Authorization", "Bearer "+ token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.measurements[0].statistic").value("COUNT"))
                .andExpect(jsonPath("$.measurements[0].value").isNumber());
    }

    @Test
    void PageViewsSubastaIncrementsInOneItsMetrics() throws Exception {
        String token = getToken();

        mockMvc.perform(post("/api/metrics/page-views/subastas")
                        .header("Authorization", "Bearer "+ token))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/actuator/metrics/frontend.page.views")
                        .param("tag", "page:/subasta")
                        .header("Authorization", "Bearer "+ token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.measurements[0].statistic").value("COUNT"))
                .andExpect(jsonPath("$.measurements[0].value").isNumber());
    }

    @Test
    void intentosDeCompraSubastaIncrementsInOneItsMetrics() throws Exception {
        String token = getToken();

        mockMvc.perform(post("/api/metrics/page-views/intentosDeCompra")
                        .header("Authorization", "Bearer "+ token))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/actuator/metrics/frontend.page.views")
                        .param("tag", "page:/intentosDeCompra")
                        .header("Authorization", "Bearer "+ token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.measurements[0].statistic").value("COUNT"))
                .andExpect(jsonPath("$.measurements[0].value").isNumber());
    }

    @AfterEach
    void clean() {
        usuarioRepository.deleteAll();
    }
}
