package com.proyecto.servicios.service;

import com.proyecto.servicios.model.response.gestopago.HistorialCompraDTO;

import java.util.List;

public interface HistorialCompraService {
    List<HistorialCompraDTO> obtenerHistorial(String correo);
}

