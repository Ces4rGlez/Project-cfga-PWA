package com.proyecto.servicios.repositorys.gestopago;

import com.proyecto.servicios.entity.gestopago.ProductoEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProductoRepository extends JpaRepository<ProductoEntity, Integer> {

    @Query("SELECT DISTINCT p.idServicio FROM ProductoEntity p WHERE p.idServicio IS NOT NULL")
    List<Integer> findDistinctIdServicio();

    @Query("SELECT DISTINCT p.servicio FROM ProductoEntity p WHERE p.idServicio = :idServicio AND p.servicio IS NOT NULL")
    List<String> findServicioNamesByIdServicio(@Param("idServicio") Integer idServicio);

    @Query("SELECT DISTINCT p.idServicio FROM ProductoEntity p WHERE LOWER(p.servicio) = LOWER(:servicio) AND p.idServicio IS NOT NULL")
    List<Integer> findIdServiciosByServicioIgnoreCase(@Param("servicio") String servicio);
}
