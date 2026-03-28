package co.edu.pascualbravo.banco.controller;

import co.edu.pascualbravo.banco.model.Prestamo;
import co.edu.pascualbravo.banco.repository.PrestamoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@DisplayName("Pruebas de Integración E2E - PrestamoController")
class PrestamoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PrestamoRepository prestamoRepository;

    @BeforeEach
    void limpiarBD() {
        prestamoRepository.deleteAll();
    }

    // =========================================================
    // POST /api/prestamos/solicitar
    // =========================================================

    @Test
    @DisplayName("Debe responder 200 OK con préstamo APROBADO para cliente PREMIUM")
    void debeRetornar200ConPrestamoAprobadoParaPremium() throws Exception {
        mockMvc.perform(post("/api/prestamos/solicitar")
                        .param("clienteId", "1")
                        .param("monto", "20000")
                        .param("tipoCliente", "PREMIUM"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.estado",       is("APROBADO")))
                .andExpect(jsonPath("$.tasaInteres",  is(3.5)))
                .andExpect(jsonPath("$.monto",        is(20000.0)))
                .andExpect(jsonPath("$.clienteId",    is(1)))
                .andExpect(jsonPath("$.id",           notNullValue()));
    }

    @Test
    @DisplayName("Debe responder 200 OK con préstamo APROBADO para cliente REGULAR")
    void debeRetornar200ConPrestamoAprobadoParaRegular() throws Exception {
        mockMvc.perform(post("/api/prestamos/solicitar")
                        .param("clienteId", "2")
                        .param("monto", "30000")
                        .param("tipoCliente", "REGULAR"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado",      is("APROBADO")))
                .andExpect(jsonPath("$.tasaInteres", is(5.0)));
    }

    @Test
    @DisplayName("Debe responder 200 OK con préstamo RECHAZADO cuando monto supera $50.000")
    void debeRetornar200ConPrestamoRechazadoCuandoMontoSuperaLimite() throws Exception {
        mockMvc.perform(post("/api/prestamos/solicitar")
                        .param("clienteId", "3")
                        .param("monto", "75000")
                        .param("tipoCliente", "PREMIUM"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado",      is("RECHAZADO")))
                .andExpect(jsonPath("$.tasaInteres", is(0.0)));
    }

    @Test
    @DisplayName("Debe responder 400 cuando clienteId no se envía")
    void debeRetornar400CuandoClienteIdEsNulo() throws Exception {
        mockMvc.perform(post("/api/prestamos/solicitar")
                        .param("monto", "10000")
                        .param("tipoCliente", "REGULAR"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Debe responder 400 cuando el monto es negativo")
    void debeRetornar400CuandoMontoEsNegativo() throws Exception {
        mockMvc.perform(post("/api/prestamos/solicitar")
                        .param("clienteId", "1")
                        .param("monto", "-1000")
                        .param("tipoCliente", "REGULAR"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string("El monto debe ser mayor a cero"));
    }

    // =========================================================
    // POST /api/prestamos/descuentos
    // =========================================================

    @Test
    @DisplayName("Debe calcular correctamente el descuento de cartera enviada en JSON")
    void debeCalcularDescuentoDeCartera() throws Exception {
        String carteraJson = """
                [
                  {"monto": 15000, "tasaInteres": 3.5, "estado": "APROBADO", "clienteId": 1},
                  {"monto":  8000, "tasaInteres": 5.0, "estado": "APROBADO", "clienteId": 2},
                  {"monto": 70000, "tasaInteres": 0.0, "estado": "RECHAZADO","clienteId": 3}
                ]
                """;
        // 15000 * 0.05 = 750 + 8000 * 0.02 = 160 → total = 910
        mockMvc.perform(post("/api/prestamos/descuentos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(carteraJson))
                .andExpect(status().isOk())
                .andExpect(content().string("910.0"));
    }

    @Test
    @DisplayName("Debe retornar 0.0 para cartera vacía")
    void debeRetornarCeroCuandoCarteraEstaVacia() throws Exception {
        mockMvc.perform(post("/api/prestamos/descuentos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("[]"))
                .andExpect(status().isOk())
                .andExpect(content().string("0.0"));
    }
}
