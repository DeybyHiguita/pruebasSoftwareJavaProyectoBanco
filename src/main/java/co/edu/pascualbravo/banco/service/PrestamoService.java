package co.edu.pascualbravo.banco.service;

import co.edu.pascualbravo.banco.exception.PrestamoException;
import co.edu.pascualbravo.banco.model.Prestamo;
import co.edu.pascualbravo.banco.repository.PrestamoRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PrestamoService {

    private final PrestamoRepository prestamoRepository;

    public PrestamoService(PrestamoRepository prestamoRepository) {
        this.prestamoRepository = prestamoRepository;
    }

    public Prestamo procesarSolicitud(Long clienteId, double monto, String tipoCliente) {
        // Guard Clauses: eliminan el anidamiento excesivo y reducen la complejidad cognitiva
        if (clienteId == null) {
            throw new PrestamoException("El cliente no puede ser nulo");
        }
        if (monto <= 0) {
            throw new PrestamoException("El monto debe ser mayor a cero");
        }

        Prestamo prestamo = new Prestamo();
        prestamo.setClienteId(clienteId);
        prestamo.setMonto(monto);

        if (monto > 50000) {
            prestamo.setEstado("RECHAZADO");
            prestamo.setTasaInteres(0.0);
        } else {
            prestamo.setEstado("APROBADO");
            prestamo.setTasaInteres(resolverTasa(tipoCliente));
        }

        return prestamoRepository.save(prestamo);
    }

    private double resolverTasa(String tipoCliente) {
        if (tipoCliente == null) return 6.0;
        return switch (tipoCliente) {
            case "PREMIUM" -> 3.5;
            case "REGULAR" -> 5.0;
            default        -> 6.0;
        };
    }

    public double calcularDescuentoCartera(List<Prestamo> prestamos) {
        // Refactorizado con Java Streams: elimina bucles for anticuados e innecesarios
        return prestamos.stream()
                .filter(p -> p != null && "APROBADO".equals(p.getEstado()))
                .mapToDouble(p -> {
                    if (p.getMonto() > 10000) return p.getMonto() * 0.05;
                    if (p.getMonto() > 5000)  return p.getMonto() * 0.02;
                    return 0.0;
                })
                .sum();
    }
}