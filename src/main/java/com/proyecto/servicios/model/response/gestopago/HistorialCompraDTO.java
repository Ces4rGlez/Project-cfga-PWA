package com.proyecto.servicios.model.response.gestopago;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class HistorialCompraDTO {
    private Long idTransaccion;
    private LocalDateTime fechaRegistro;
    private Integer idProducto;
    private Integer idServicio;
    private BigDecimal monto;
    private String referencia;
    private String telefono;
    private String numAutorizacion;
    private String upc;
    private Integer tipoFront;
    private String estatus;
    private String idTxGestoPago;
    private String codigoRespuesta;
    private String mensajeRespuesta;
}
