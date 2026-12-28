-- Distingue el anticipo que se aplicó después de lo que el pago cubrió al registrarse (RF-018 y RN-153).
ALTER TABLE acreditacion ADD COLUMN es_anticipo INTEGER NOT NULL DEFAULT 0;
