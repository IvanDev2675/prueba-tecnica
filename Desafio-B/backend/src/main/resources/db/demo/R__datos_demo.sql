-- Datos de demostración EVIDENTEMENTE FICTICIOS (dominio reservado .test).
-- Contraseña de todas las cuentas: Demo2026* (hash BCrypt). Se desactiva en producción
-- quitando classpath:db/demo de spring.flyway.locations.

INSERT INTO usuario (correo, nombre, rol, hash_contrasena) VALUES
    ('ana.demo@demo.mosquera.test', 'Ana Demo (ficticia)', 'CIUDADANO',
     '$2b$10$f4eJnGye5Ip18W4ph7qf5OUPCowsLh9YiDzlGmx6asU0ES4v4dolG'),
    ('bruno.demo@demo.mosquera.test', 'Bruno Demo (ficticio)', 'CIUDADANO',
     '$2b$10$f4eJnGye5Ip18W4ph7qf5OUPCowsLh9YiDzlGmx6asU0ES4v4dolG'),
    ('laura.funcionaria@demo.mosquera.test', 'Laura Funcionaria (ficticia)', 'FUNCIONARIO',
     '$2b$10$f4eJnGye5Ip18W4ph7qf5OUPCowsLh9YiDzlGmx6asU0ES4v4dolG')
ON CONFLICT (correo) DO NOTHING;

INSERT INTO predio (numero_predial, direccion) VALUES
    ('MOSQ-DEMO-0001', 'Calle Ficticia 1 # 2-3, Mosquera (demo)'),
    ('MOSQ-DEMO-0002', 'Carrera Imaginaria 10 # 20-30, Mosquera (demo)'),
    ('MOSQ-DEMO-0003', 'Avenida de Prueba 5 # 6-7, Mosquera (demo)')
ON CONFLICT (numero_predial) DO NOTHING;

INSERT INTO predio_propietario (predio_id, usuario_id)
SELECT p.id, u.id
FROM (VALUES
        ('MOSQ-DEMO-0001', 'ana.demo@demo.mosquera.test'),
        ('MOSQ-DEMO-0002', 'ana.demo@demo.mosquera.test'),
        ('MOSQ-DEMO-0003', 'bruno.demo@demo.mosquera.test')
     ) AS d (numero_predial, correo)
JOIN predio p ON p.numero_predial = d.numero_predial
JOIN usuario u ON u.correo = d.correo
ON CONFLICT DO NOTHING;
