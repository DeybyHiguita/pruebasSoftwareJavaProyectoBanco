package co.edu.pascualbravo.banco.service;

import co.edu.pascualbravo.banco.exception.PrestamoException;
import co.edu.pascualbravo.banco.model.Prestamo;
import co.edu.pascualbravo.banco.repository.PrestamoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("Pruebas Unitarias - PrestamoService")
class PrestamoServiceTest {

    @Mock
    private PrestamoRepository prestamoRepository;

    @InjectMocks
    private PrestamoService prestamoService;

    @BeforeEach
    void setUp() {
        when(prestamoRepository.save(any(Prestamo.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    @DisplayName("Debe lanzar excepción cuando clienteId es nulo")
    void debeLanzarExcepcionCuandoClienteIdEsNulo() {
        PrestamoException ex = assertThrows(PrestamoException.class,
                () -> prestamoService.procesarSolicitud(null, 10000, "REGULAR"));
        assertEquals("El cliente no puede ser nulo", ex.getMessage());
        verify(prestamoRepository, never()).save(any());
    }

    @Test
    @DisplayName("Debe lanzar excepción cuando el monto es cero")
    void debeLanzarExcepcionCuandoMontoEsCero() {
        PrestamoException ex = assertThrows(PrestamoException.class,
                () -> prestamoService.procesarSolicitud(1L, 0, "REGULAR"));
        assertEquals("El monto debe ser mayor a cero", ex.getMessage());
        verify(prestamoRepository, never()).save(any());
    }

    @Test
    @DisplayName("Debe lanzar excepción cuando el monto es negativo")
    void debeLanzarExcepcionCuandoMontoEsNegativo() {
        PrestamoException ex = assertThrows(PrestamoException.class,
                () -> prestamoService.procesarSolicitud(1L, -500, "REGULAR"));
        assertEquals("El monto debe ser mayor a cero", ex.getMessage());
        verify(prestamoRepository, never()).save(any());
    }

    @Test
    @DisplayName("Debe rechazar automáticamente créditos superiores a $50.000")
    void debeRechazarCreditoSuperiorA50000() {
        Prestamo resultado = prestamoService.procesarSolicitud(1L, 50001, "PREMIUM");

        assertEquals("RECHAZADO", resultado.getEstado());
        assertEquals(0.0, resultado.getTasaInteres());
        verify(prestamoRepository).save(any(Prestamo.class));
    }

    @Test
    @DisplayName("Debe aprobar exactamente $50.000 (límite inclusive)")
    void debeAprobarConMontoExacto50000() {
        Prestamo resultado = prestamoService.procesarSolicitud(1L, 50000, "REGULAR");

        assertEquals("APROBADO", resultado.getEstado());
    }

    // =========================================================
    // procesarSolicitud — Tasas de interés por tipo de cliente
    // =========================================================

    @Test
    @DisplayName("Cliente PREMIUM debe recibir tasa preferencial del 3.5%")
    void debeAplicarTasaPremiumDe3punto5() {
        Prestamo resultado = prestamoService.procesarSolicitud(1L, 20000, "PREMIUM");

        assertEquals("APROBADO", resultado.getEstado());
        assertEquals(3.5, resultado.getTasaInteres());
        assertEquals(1L, resultado.getClienteId());
        assertEquals(20000, resultado.getMonto());
    }

    @Test
    @DisplayName("Cliente REGULAR debe recibir tasa del 5.0%")
    void debeAplicarTasaRegularDe5punto0() {
        Prestamo resultado = prestamoService.procesarSolicitud(2L, 15000, "REGULAR");

        assertEquals("APROBADO", resultado.getEstado());
        assertEquals(5.0, resultado.getTasaInteres());
    }

    @Test
    @DisplayName("Otros tipos de cliente deben recibir tasa estándar del 6.0%")
    void debeAplicarTasaEstandarDe6punto0ParaTipoDesconocido() {
        Prestamo resultado = prestamoService.procesarSolicitud(3L, 10000, "CORPORATIVO");

        assertEquals("APROBADO", resultado.getEstado());
        assertEquals(6.0, resultado.getTasaInteres());
    }

    @Test
    @DisplayName("Tipo null debe recibir tasa estándar del 6.0%")
    void debeAplicarTasaEstandarCuandoTipoEsNull() {
        Prestamo resultado = prestamoService.procesarSolicitud(1L, 10000, null);

        assertEquals("APROBADO", resultado.getEstado());
        assertEquals(6.0, resultado.getTasaInteres());
    }

    // =========================================================
    // calcularDescuentoCartera — Reglas de descuento
    // =========================================================

    @Test
    @DisplayName("Préstamo aprobado > $10.000 debe tener descuento del 5%")
    void debeCalcularDescuento5PorCientoParaMontoSuperiorA10000() {
        List<Prestamo> cartera = List.of(prestamoConEstado(15000, "APROBADO"));

        double descuento = prestamoService.calcularDescuentoCartera(cartera);

        assertEquals(750.0, descuento, 0.001);
    }

    @Test
    @DisplayName("Préstamo aprobado entre $5.001 y $10.000 debe tener descuento del 2%")
    void debeCalcularDescuento2PorCientoParaMontosEntre5000Y10000() {
        List<Prestamo> cartera = List.of(prestamoConEstado(8000, "APROBADO"));

        double descuento = prestamoService.calcularDescuentoCartera(cartera);

        assertEquals(160.0, descuento, 0.001);
    }

    @Test
    @DisplayName("Préstamo rechazado no debe generar descuento")
    void noDebeAplicarDescuentoParaPrestamoRechazado() {
        List<Prestamo> cartera = List.of(prestamoConEstado(15000, "RECHAZADO"));

        double descuento = prestamoService.calcularDescuentoCartera(cartera);

        assertEquals(0.0, descuento, 0.001);
    }

    @Test
    @DisplayName("Préstamo aprobado con monto <= $5.000 no genera descuento")
    void noDebeAplicarDescuentoParaMontoMenorOIgualA5000() {
        List<Prestamo> cartera = List.of(prestamoConEstado(3000, "APROBADO"));

        double descuento = prestamoService.calcularDescuentoCartera(cartera);

        assertEquals(0.0, descuento, 0.001);
    }

    @Test
    @DisplayName("Elementos nulos en cartera deben ignorarse sin excepción")
    void debeIgnorarElementosNulosEnCartera() {
        List<Prestamo> cartera = Arrays.asList(prestamoConEstado(12000, "APROBADO"), null);

        double descuento = prestamoService.calcularDescuentoCartera(cartera);

        assertEquals(600.0, descuento, 0.001);
    }

    @Test
    @DisplayName("Debe acumular descuentos correctamente de varios préstamos")
    void debeAcumularDescuentosDeVariosPrestamos() {
        List<Prestamo> cartera = List.of(
                prestamoConEstado(20000, "APROBADO"),  // 20000 * 0.05 = 1000
                prestamoConEstado(6000,  "APROBADO"),  //  6000 * 0.02 = 120
                prestamoConEstado(15000, "RECHAZADO")  //  0
        );

        double descuento = prestamoService.calcularDescuentoCartera(cartera);

        assertEquals(1120.0, descuento, 0.001);
    }

    @Test
    @DisplayName("Cartera vacía debe retornar descuento cero")
    void debeRetornarCeroCuandoCarteraEstaVacia() {
        double descuento = prestamoService.calcularDescuentoCartera(List.of());

        assertEquals(0.0, descuento, 0.001);
    }

    private Prestamo prestamoConEstado(double monto, String estado) {
        Prestamo p = new Prestamo();
        p.setMonto(monto);
        p.setEstado(estado);
        return p;
    }
}
