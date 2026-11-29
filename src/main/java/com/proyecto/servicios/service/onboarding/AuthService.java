package com.proyecto.servicios.service.onboarding;

import com.proyecto.servicios.model.request.onboarding.CambioPasswordDTO;
import com.proyecto.servicios.model.request.onboarding.LoginRequestDTO;
import com.proyecto.servicios.model.response.gestopago.OtpResponseDTO;
import com.proyecto.servicios.model.response.onboarding.LoginResponseDTO;
import com.proyecto.servicios.model.response.onboarding.UsuarioResponseDTO;

public interface AuthService {

    LoginResponseDTO login(LoginRequestDTO dto);

    OtpResponseDTO reenviarOtpLogin(String correoElectronico);

    void logout(String correo);

    UsuarioResponseDTO obtenerUsuarioPorId(Long id);

    void cambiarPassword(CambioPasswordDTO dto);

    void cambiarPassword(Long idUsuario, CambioPasswordDTO dto);
}
