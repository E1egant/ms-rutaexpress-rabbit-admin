package com.rutaexpress.rabbitadmin.web;

import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.rutaexpress.rabbitadmin.service.RabbitAdminService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/** Perfil secure: rol Admin obligatorio y validación de parámetros. El servicio se simula. */
@SpringBootTest(properties = {"AZURE_TENANT_ID=test-tenant", "AZURE_API_AUDIENCE=test-aud"})
@AutoConfigureMockMvc
@ActiveProfiles("secure")
class RabbitAdminApiTest {

    @Autowired
    MockMvc mvc;
    @MockBean
    RabbitAdminService service;

    private static RequestPostProcessor admin() {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_Admin"));
    }

    @Test
    void sinTokenRetorna401() throws Exception {
        mvc.perform(get("/api/rabbit/queues/q.demo")).andExpect(status().isUnauthorized());
    }

    @Test
    void conOtroRolRetorna403() throws Exception {
        mvc.perform(delete("/api/rabbit/queues/q.demo")
                .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_Operador"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void crearColaValidaRetorna201() throws Exception {
        mvc.perform(post("/api/rabbit/queues").with(admin()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"q.demo\",\"deadLetter\":true}"))
                .andExpect(status().isCreated());
    }

    @Test
    void colaConNombreVacioRetorna400ConDetalle() throws Exception {
        mvc.perform(post("/api/rabbit/queues").with(admin()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.name").exists());
    }

    @Test
    void colaConCaracteresInvalidosRetorna400() throws Exception {
        mvc.perform(post("/api/rabbit/queues").with(admin()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"cola con espacios/\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void exchangeConTipoDesconocidoRetorna400() throws Exception {
        mvc.perform(post("/api/rabbit/exchanges").with(admin()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"ex.demo\",\"type\":\"headers\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.type").exists());
    }

    @Test
    void bindingSinRoutingKeyEsValidoParaFanout() throws Exception {
        mvc.perform(post("/api/rabbit/bindings").with(admin()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"exchange\":\"ex.demo\",\"queue\":\"q.demo\"}"))
                .andExpect(status().isCreated());
    }

    @Test
    void listarColasRetorna200() throws Exception {
        mvc.perform(get("/api/rabbit/queues").with(admin())).andExpect(status().isOk());
    }

    @Test
    void eliminarBindingPorParametrosRetorna204() throws Exception {
        mvc.perform(delete("/api/rabbit/bindings").param("exchange", "ex.demo").param("queue", "q.demo")
                .param("routingKey", "k").with(admin())).andExpect(status().isNoContent());
    }

    @Test
    void eliminarBindingSinColaRetorna400() throws Exception {
        mvc.perform(delete("/api/rabbit/bindings").param("exchange", "ex.demo").with(admin()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void eliminarColaRetorna204() throws Exception {
        mvc.perform(delete("/api/rabbit/queues/q.demo").with(admin())).andExpect(status().isNoContent());
        verify(service).deleteQueue("q.demo");
    }
}
