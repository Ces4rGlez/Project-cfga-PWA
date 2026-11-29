-- ==========================================
-- MIGRACIÓN V7: ADICIÓN DE ROL DE USUARIO Y CUENTA ADMINISTRADOR
-- Permite distinguir entre usuarios CLIENTE y ADMIN
-- ==========================================

ALTER TABLE usuarios ADD COLUMN IF NOT EXISTS rol VARCHAR(20) DEFAULT 'CLIENTE' NOT NULL;

INSERT INTO usuarios (correo_electronico, password, activo, rol, fecha_registro)
VALUES (
    'admin@gestopago.com',
    '$2a$10$iLSzDLXcTDNmrgYEF.afIuh6Q7fD0bfmtPuqeGbgyNjB22EJlteTu',
    true,
    'ADMIN',
    CURRENT_TIMESTAMP
)
ON CONFLICT (correo_electronico) 
DO UPDATE SET rol = 'ADMIN', activo = true;
