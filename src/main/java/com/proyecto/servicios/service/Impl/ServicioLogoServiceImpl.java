package com.proyecto.servicios.service.Impl;

import com.proyecto.servicios.entity.gestopago.ServicioLogoEntity;
import com.proyecto.servicios.repositorys.gestopago.ProductoRepository;
import com.proyecto.servicios.repositorys.gestopago.ServicioLogoRepository;
import com.proyecto.servicios.service.ServicioLogoService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

@Service
@Slf4j
@RequiredArgsConstructor
public class ServicioLogoServiceImpl implements ServicioLogoService {

    private final ServicioLogoRepository servicioLogoRepository;
    private final ProductoRepository productoRepository;
    private final Optional<RedisTemplate<String, byte[]>> redisTemplateOptional;

    private static final String REDIS_LOGO_PREFIX = "gestopago:logo:";
    private static final Duration REDIS_LOGO_TTL = Duration.ofDays(7);

    @Override
    @Transactional(readOnly = true)
    public byte[] obtenerLogoPorServicio(Integer idServicio) {
        if (idServicio == null) {
            return null;
        }

        String cacheKey = REDIS_LOGO_PREFIX + idServicio;

        if (redisTemplateOptional.isPresent()) {
            try {
                byte[] cachedLogo = redisTemplateOptional.get().opsForValue().get(cacheKey);
                if (cachedLogo != null && cachedLogo.length > 0) {
                    return cachedLogo;
                }
            } catch (Exception ignored) {
            }
        }

        byte[] directBytes = findValidLogoBytes(idServicio);
        if (directBytes != null) {
            cacheLogo(cacheKey, directBytes);
            return directBytes;
        }

        List<String> servicioNames = productoRepository.findServicioNamesByIdServicio(idServicio);
        for (String servicioName : servicioNames) {
            if (servicioName == null || servicioName.isBlank()) continue;
            List<Integer> relatedIds = productoRepository.findIdServiciosByServicioIgnoreCase(servicioName.trim());
            for (Integer relatedId : relatedIds) {
                if (relatedId == null || relatedId.equals(idServicio)) continue;
                byte[] fallbackBytes = findValidLogoBytes(relatedId);
                if (fallbackBytes != null) {
                    cacheLogo(cacheKey, fallbackBytes);
                    return fallbackBytes;
                }
            }
        }

        return null;
    }

    private byte[] findValidLogoBytes(Integer idServicio) {
        Optional<ServicioLogoEntity> existente = servicioLogoRepository.findById(idServicio);
        if (existente.isPresent()) {
            ServicioLogoEntity entidad = existente.get();
            if (!"NOT_FOUND".equalsIgnoreCase(entidad.getContentType())
                    && entidad.getImagenBytes() != null
                    && entidad.getImagenBytes().length > 0) {
                return entidad.getImagenBytes();
            }
        }
        return null;
    }

    private void cacheLogo(String cacheKey, byte[] bytes) {
        if (redisTemplateOptional.isPresent()) {
            try {
                redisTemplateOptional.get().opsForValue().set(cacheKey, bytes, REDIS_LOGO_TTL);
            } catch (Exception ignored) {
            }
        }
    }

    @Override
    public void sincronizarLogos() {
    }
}
