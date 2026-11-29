package com.proyecto.servicios.service;

import com.proyecto.servicios.entity.gestopago.TransaccionSendTxEntity;
import com.proyecto.servicios.entity.onboarding.Cuenta;
import com.proyecto.servicios.exception.onboarding.RecursoNoEncontradoException;
import com.proyecto.servicios.model.response.gestopago.HistorialCompraDTO;
import com.proyecto.servicios.repository.onboarding.CuentaRepository;
import com.proyecto.servicios.repositorys.gestopago.TransaccionSendTxRepository;
import com.proyecto.servicios.service.Impl.HistorialCompraServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class HistorialCompraServiceImplTest {

    @Mock
    private CuentaRepository cuentaRepository;

    @Mock
    private TransaccionSendTxRepository transaccionRepository;

    @InjectMocks
    private HistorialCompraServiceImpl historialService;

    @Test
    void testObtenerHistorial_Exitoso() {
        Cuenta cuenta = Cuenta.builder().numeroCuenta("1234567890").build();
        when(cuentaRepository.findByCorreoUsuario("test@example.com")).thenReturn(Optional.of(cuenta));

        TransaccionSendTxEntity tx1 = TransaccionSendTxEntity.builder()
                .idTransaccion(101L)
                .numeroCuenta("1234567890")
                .idProducto(1)
                .idServicio(2)
                .monto(new BigDecimal("50.00"))
                .referencia("REF-123")
                .telefono("5512345678")
                .numAutorizacion("AUTH-001")
                .upc("UPC-123")
                .tipoFront(1)
                .estatus("EXITOSA")
                .idTxGestoPago("TX-GP-001")
                .fechaRegistro(LocalDateTime.now())
                .build();

        when(transaccionRepository.findByNumeroCuentaAndEstatusOrderByFechaRegistroDesc("1234567890", "EXITOSA"))
                .thenReturn(List.of(tx1));

        List<HistorialCompraDTO> resultado = historialService.obtenerHistorial("test@example.com");

        assertNotNull(resultado);
        assertEquals(1, resultado.size());
        assertEquals(101L, resultado.get(0).getIdTransaccion());
        assertEquals("EXITOSA", resultado.get(0).getEstatus());
        assertEquals(new BigDecimal("50.00"), resultado.get(0).getMonto());
    }

    @Test
    void testObtenerHistorial_UsuarioSinCuenta() {
        when(cuentaRepository.findByCorreoUsuario("desconocido@example.com")).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () ->
                historialService.obtenerHistorial("desconocido@example.com"));
    }
}

