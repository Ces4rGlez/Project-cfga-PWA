package com.proyecto.servicios.service;

public interface ServicioLogoService {

    byte[] obtenerLogoPorServicio(Integer idServicio);

    void sincronizarLogos();
}
