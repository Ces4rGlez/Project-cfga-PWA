package com.proyecto.servicios.service.Impl;

import com.proyecto.servicios.exception.onboarding.RecursoNoEncontradoException;
import com.proyecto.servicios.model.response.gestopago.HistorialCompraDTO;
import com.proyecto.servicios.repository.onboarding.CuentaRepository;
import com.proyecto.servicios.repositorys.gestopago.TransaccionSendTxRepository;
import com.proyecto.servicios.service.HistorialCompraService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class HistorialCompraServiceImpl implements HistorialCompraService {

    private final CuentaRepository cuentaRepository;
    private final TransaccionSendTxRepository transaccionRepository;

    @Override
    @Transactional(readOnly = true)
    public List<HistorialCompraDTO> obtenerHistorial(String correo) {
        String numeroCuenta = cuentaRepository.findByCorreoUsuario(correo)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No se encontró una cuenta asociada al usuario"))
                .getNumeroCuenta();

        return transaccionRepository
                .findByNumeroCuentaOrderByFechaRegistroDesc(numeroCuenta)
                .stream()
                .map(tx -> HistorialCompraDTO.builder()
                        .idTransaccion(tx.getIdTransaccion())
                        .fechaRegistro(tx.getFechaRegistro())
                        .idProducto(tx.getIdProducto())
                        .idServicio(tx.getIdServicio())
                        .monto(tx.getMonto())
                        .referencia(tx.getReferencia())
                        .telefono(tx.getTelefono())
                        .numAutorizacion(tx.getNumAutorizacion())
                        .upc(tx.getUpc())
                        .tipoFront(tx.getTipoFront())
                        .estatus(tx.getEstatus())
                        .idTxGestoPago(tx.getIdTxGestoPago())
                        .codigoRespuesta(tx.getCodigoRespuesta())
                        .mensajeRespuesta(tx.getMensajeRespuesta())
                        .build())
                .collect(Collectors.toList());
    }
}

