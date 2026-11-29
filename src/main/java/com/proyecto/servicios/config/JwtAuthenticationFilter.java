package com.proyecto.servicios.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.proyecto.servicios.entity.onboarding.Usuario;
import com.proyecto.servicios.model.response.ApiResponse;
import com.proyecto.servicios.repository.onboarding.UsuarioRepository;
import com.proyecto.servicios.service.onboarding.SessionService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Component
@RequiredArgsConstructor
@Slf4j
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final Set<String> PUBLIC_PATHS = Set.of(
            "/api/v1/auth/login",
            "/swagger-ui",
            "/v3/api-docs",
            "/actuator/health",
            "/actuator/info",
            "/gestopago",
            "/api/gestopago/products",
            "/api/gestopago/sync",
            "/api/gestopago/echo",
            "/api/gestopago/validate"
    );

    private final JwtUtil jwtUtil;
    private final UsuarioRepository usuarioRepository;
    private final SessionService sessionService;
    private final ObjectMapper objectMapper;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        String token = null;
        final String authHeader = request.getHeader("Authorization");

        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            token = authHeader.substring(7);
        } else if (request.getCookies() != null) {
            for (jakarta.servlet.http.Cookie c : request.getCookies()) {
                if ("gestopago_token".equals(c.getName())) {
                    token = c.getValue();
                    break;
                }
            }
        }

        if (token == null) {
            filterChain.doFilter(request, response);
            return;
        }

        try {
            final String correo = jwtUtil.extraerCorreo(token);

            if (correo != null && SecurityContextHolder.getContext().getAuthentication() == null) {
                Optional<Usuario> usuarioOpt = usuarioRepository.findByCorreoElectronico(correo);

                if (usuarioOpt.isPresent()) {
                    Usuario usuario = usuarioOpt.get();

                    if (jwtUtil.validarToken(token, correo)) {
                        String uri = request.getRequestURI();
                        boolean isPublic = PUBLIC_PATHS.stream().anyMatch(uri::startsWith);

                        if (!isPublic && !sessionService.esTokenActivo(correo, token)) {
                            writeRevocadoResponse(response, request.getRequestURI());
                            return;
                        }

                        boolean esAdmin = "ADMIN".equalsIgnoreCase(usuario.getRol())
                                || "admin@gestopago.com".equalsIgnoreCase(usuario.getCorreoElectronico());
                        var authorities = esAdmin
                                ? List.of(new SimpleGrantedAuthority("ROLE_ADMIN"), new SimpleGrantedAuthority("ROLE_ACTIVO"))
                                : Boolean.TRUE.equals(usuario.getActivo())
                                    ? List.of(new SimpleGrantedAuthority("ROLE_ACTIVO"))
                                    : List.of(new SimpleGrantedAuthority("ROLE_READONLY"));

                        UsernamePasswordAuthenticationToken authToken =
                                new UsernamePasswordAuthenticationToken(correo, null, authorities);
                        authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                        SecurityContextHolder.getContext().setAuthentication(authToken);
                    }
                }
            }
        } catch (Exception e) {
            log.warn("Error al procesar token JWT: {}", e.getMessage());
        }

        filterChain.doFilter(request, response);
    }

    private void writeRevocadoResponse(HttpServletResponse response, String path) throws IOException {
        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");

        ApiResponse<Object> body = ApiResponse.builder()
                .code(401)
                .codigo("SESION_REVOCADA")
                .message("Tu sesion fue cerrada porque iniciaste sesion desde otro dispositivo.")
                .path(path)
                .timestamp(LocalDateTime.now())
                .build();

        response.getWriter().write(objectMapper.writeValueAsString(body));
    }
}
