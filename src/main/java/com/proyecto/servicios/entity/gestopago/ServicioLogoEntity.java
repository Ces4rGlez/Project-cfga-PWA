package com.proyecto.servicios.entity.gestopago;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;

import java.sql.Types;
import java.time.LocalDateTime;

@Entity
@Table(name = "servicios_logos")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ServicioLogoEntity {

    @Id
    @Column(name = "id_servicio")
    private Integer idServicio;

    @Column(name = "nombre_servicio")
    private String nombreServicio;

    @Column(name = "imagen_bytes")
    @JdbcTypeCode(Types.VARBINARY)
    private byte[] imagenBytes;

    @Column(name = "content_type")
    private String contentType;

    @Column(name = "url_origen", length = 500)
    private String urlOrigen;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        if (this.contentType == null) {
            this.contentType = "image/png";
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
