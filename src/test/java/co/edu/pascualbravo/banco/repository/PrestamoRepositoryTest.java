package co.edu.pascualbravo.banco.repository;

import co.edu.pascualbravo.banco.model.Prestamo;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@DisplayName("Pruebas de Persistencia - PrestamoRepository (H2)")
class PrestamoRepositoryTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private PrestamoRepository prestamoRepository;

    // =========================================================
    // findByEstado — Consultas personalizadas
    // =========================================================

    @Test
    @DisplayName("Debe retornar todos los préstamos aprobados")
    void debeEncontrarPrestamosAprobados() {
        entityManager.persist(prestamo(1L, 10000, 3.5, "APROBADO"));
        entityManager.persist(prestamo(2L, 20000, 5.0, "APROBADO"));
        entityManager.persist(prestamo(3L, 60000, 0.0, "RECHAZADO"));
        entityManager.flush();

        List<Prestamo> aprobados = prestamoRepository.findByEstado("APROBADO");

        assertEquals(2, aprobados.size());
        assertTrue(aprobados.stream().allMatch(p -> "APROBADO".equals(p.getEstado())));
    }

    @Test
    @DisplayName("Debe retornar únicamente los préstamos rechazados")
    void debeEncontrarPrestamosRechazados() {
        entityManager.persist(prestamo(1L, 10000, 3.5, "APROBADO"));
        entityManager.persist(prestamo(2L, 80000, 0.0, "RECHAZADO"));
        entityManager.persist(prestamo(3L, 90000, 0.0, "RECHAZADO"));
        entityManager.flush();

        List<Prestamo> rechazados = prestamoRepository.findByEstado("RECHAZADO");

        assertEquals(2, rechazados.size());
        assertTrue(rechazados.stream().allMatch(p -> "RECHAZADO".equals(p.getEstado())));
    }

    @Test
    @DisplayName("Debe retornar lista vacía cuando no hay coincidencias")
    void debeRetornarListaVaciaCuandoNoHayCoincidencias() {
        entityManager.persist(prestamo(1L, 10000, 3.5, "APROBADO"));
        entityManager.flush();

        List<Prestamo> pendientes = prestamoRepository.findByEstado("PENDIENTE");

        assertTrue(pendientes.isEmpty());
    }

    // =========================================================
    // save / findById — operaciones CRUD básicas
    // =========================================================

    @Test
    @DisplayName("Debe guardar un préstamo y asignarle ID autogenerado")
    void debeGuardarPrestamoYAsignarId() {
        Prestamo saved = prestamoRepository.save(prestamo(1L, 15000, 5.0, "APROBADO"));

        assertNotNull(saved.getId());
        assertEquals(1L,    saved.getClienteId());
        assertEquals(15000, saved.getMonto(), 0.001);
        assertEquals(5.0,   saved.getTasaInteres(), 0.001);
        assertEquals("APROBADO", saved.getEstado());
    }

    @Test
    @DisplayName("Debe recuperar correctamente un préstamo por su ID")
    void debeRecuperarPrestamoPorId() {
        Prestamo persistido = entityManager.persistAndFlush(prestamo(2L, 25000, 6.0, "APROBADO"));

        Prestamo encontrado = prestamoRepository.findById(persistido.getId()).orElse(null);

        assertNotNull(encontrado);
        assertEquals(persistido.getId(), encontrado.getId());
        assertEquals(25000, encontrado.getMonto(), 0.001);
    }

    @Test
    @DisplayName("Debe contar correctamente el total de préstamos persistidos")
    void debeContarTotalDePrestamos() {
        entityManager.persist(prestamo(1L, 5000,  3.5, "APROBADO"));
        entityManager.persist(prestamo(2L, 10000, 5.0, "APROBADO"));
        entityManager.persist(prestamo(3L, 70000, 0.0, "RECHAZADO"));
        entityManager.flush();

        long total = prestamoRepository.count();

        assertEquals(3, total);
    }

    // =========================================================
    // Helper
    // =========================================================

    private Prestamo prestamo(Long clienteId, double monto, double tasa, String estado) {
        Prestamo p = new Prestamo();
        p.setClienteId(clienteId);
        p.setMonto(monto);
        p.setTasaInteres(tasa);
        p.setEstado(estado);
        return p;
    }
}
