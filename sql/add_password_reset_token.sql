-- ============================================================================
-- RECUPERACIÓN DE CONTRASEÑA POR CORREO
-- Crea la tabla de tokens que falta en instalaciones existentes.
-- Es idempotente: se puede ejecutar más de una vez.
-- ============================================================================

CREATE OR REPLACE FUNCTION set_updated_at()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = CURRENT_TIMESTAMP;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TABLE IF NOT EXISTS password_reset_token (
    id_token SERIAL PRIMARY KEY,
    id_usuario INTEGER NOT NULL,
    token VARCHAR(255) NOT NULL UNIQUE,
    fecha_expiracion TIMESTAMP NOT NULL,
    usado BOOLEAN NOT NULL DEFAULT FALSE,
    estado BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_password_reset_usuario
        FOREIGN KEY (id_usuario) REFERENCES usuario(id_usuario)
);

CREATE INDEX IF NOT EXISTS idx_password_reset_usuario
    ON password_reset_token(id_usuario);

DROP TRIGGER IF EXISTS trg_password_reset_token_updated_at
    ON password_reset_token;

CREATE TRIGGER trg_password_reset_token_updated_at
    BEFORE UPDATE ON password_reset_token
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- Verificación
SELECT column_name, is_nullable
FROM information_schema.columns
WHERE table_schema = 'public'
  AND table_name = 'password_reset_token'
ORDER BY ordinal_position;
