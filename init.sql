USE electrolab;

CREATE TABLE categorias (
    id INT PRIMARY KEY AUTO_INCREMENT,
    nombre VARCHAR(80) NOT NULL UNIQUE,
    descripcion VARCHAR(255) NULL,
    ubicacion_estanteria VARCHAR(60) NOT NULL,
    fecha_creacion TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE componentes (
    id INT PRIMARY KEY AUTO_INCREMENT,
    sku VARCHAR(40) NOT NULL UNIQUE,
    nombre VARCHAR(120) NOT NULL,
    descripcion TEXT NULL,
    stock_actual INT NOT NULL DEFAULT 0,
    stock_minimo INT NOT NULL DEFAULT 5,
    precio_unitario DECIMAL(10,2) NOT NULL,
    especificaciones VARCHAR(255) NULL,
    categoria_id INT NOT NULL,
    fecha_creacion TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_actualizacion TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT chk_componentes_stock_actual CHECK (stock_actual >= 0),
    CONSTRAINT chk_componentes_stock_minimo CHECK (stock_minimo >= 0),
    CONSTRAINT chk_componentes_precio CHECK (precio_unitario >= 0),
    CONSTRAINT fk_componentes_categoria FOREIGN KEY (categoria_id)
        REFERENCES categorias(id) ON DELETE RESTRICT ON UPDATE CASCADE,
    INDEX idx_componentes_categoria (categoria_id),
    INDEX idx_componentes_nombre (nombre)
) ENGINE=InnoDB;

CREATE TABLE proyectos (
    id INT PRIMARY KEY AUTO_INCREMENT,
    codigo VARCHAR(30) NOT NULL UNIQUE,
    nombre VARCHAR(120) NOT NULL,
    descripcion TEXT NULL,
    responsable VARCHAR(100) NOT NULL,
    estado ENUM('PLANIFICACION','EN_PROGRESO','COMPLETADO','PAUSADO') NOT NULL DEFAULT 'PLANIFICACION',
    fecha_inicio DATE NOT NULL,
    fecha_fin_estimada DATE NULL,
    fecha_creacion TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_proyectos_estado (estado)
) ENGINE=InnoDB;

CREATE TABLE proyecto_componentes (
    proyecto_id INT NOT NULL,
    componente_id INT NOT NULL,
    cantidad_asignada INT NOT NULL,
    notas VARCHAR(255) NULL,
    fecha_asignacion TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_proyecto_componentes PRIMARY KEY (proyecto_id, componente_id),
    CONSTRAINT chk_proyecto_componentes_cantidad CHECK (cantidad_asignada > 0),
    CONSTRAINT fk_pc_proyecto FOREIGN KEY (proyecto_id)
        REFERENCES proyectos(id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_pc_componente FOREIGN KEY (componente_id)
        REFERENCES componentes(id) ON DELETE RESTRICT ON UPDATE CASCADE,
    INDEX idx_pc_componente (componente_id)
) ENGINE=InnoDB;

INSERT INTO categorias (nombre, descripcion, ubicacion_estanteria) VALUES
('Microcontroladores', 'Placas, módulos y microcontroladores programables', 'A-01'),
('Sensores', 'Sensores de distancia, ambiente y movimiento', 'B-02'),
('Motores y Drivers', 'Actuadores, motores y controladores de potencia', 'C-01'),
('Alimentación', 'Fuentes, convertidores y regulación de tensión', 'D-03'),
('Componentes Pasivos', 'Resistencias, condensadores y componentes discretos', 'E-02');

INSERT INTO componentes
(sku, nombre, descripcion, stock_actual, stock_minimo, precio_unitario, especificaciones, categoria_id) VALUES
('MCU-ESP32-WROOM', 'ESP32-WROOM-32', 'Módulo Wi-Fi y Bluetooth de doble núcleo para IoT.', 24, 8, 6.90, '3.3V, Wi-Fi 2.4GHz, Bluetooth 4.2', 1),
('MCU-ARD-MEGA', 'Arduino Mega 2560', 'Placa de desarrollo con ATmega2560 y múltiples E/S.', 8, 4, 18.50, '5V, ATmega2560, 54 E/S digitales', 1),
('MCU-PI-PICO', 'Raspberry Pi Pico W', 'Placa RP2040 con conectividad inalámbrica.', 12, 5, 7.20, '3.3V, RP2040, Wi-Fi 2.4GHz', 1),
('SNS-HCSR04', 'Sensor ultrasónico HC-SR04', 'Medición de distancia por ultrasonidos.', 3, 5, 2.40, '5V, 2–400cm, trigger/echo', 2),
('SNS-VL53L5X', 'LiDAR ToF VL53L5X', 'Sensor multizona de distancia por tiempo de vuelo.', 6, 3, 12.90, '3.3V, I2C, 8x8 zonas, hasta 4m', 2),
('SNS-BME280', 'Sensor ambiental BME280', 'Presión, humedad y temperatura por bus I2C.', 9, 4, 5.80, '3.3V, I2C/SPI, humedad y presión', 2),
('MOT-L298N', 'Driver de motores L298N', 'Puente H doble para motores DC y paso a paso.', 4, 4, 4.75, '5–35V, 2A por canal, doble puente H', 3),
('MOT-SG90', 'Micro servo SG90', 'Microservo de rotación de 180 grados.', 15, 6, 3.10, '4.8–6V, 1.8kg·cm, 180°', 3),
('PWR-REG5V', 'Regulador buck 5V 3A', 'Convertidor reductor DC-DC ajustado a 5V.', 2, 5, 3.60, 'Entrada 7–24V, salida 5V 3A', 4),
('PWR-TP4056', 'Módulo cargador TP4056', 'Cargador lineal para baterías Li-ion con protección.', 10, 5, 1.25, '4.2V, 1A, USB-C, protección', 4),
('PAS-RES-KIT', 'Kit resistencias 1/4W', 'Surtido de resistencias de película de carbón.', 20, 5, 8.90, '±5%, 1/4W, valores E12', 5),
('PAS-CAP-100U', 'Condensador electrolítico 1000µF', 'Condensador radial para filtrado de alimentación.', 5, 5, 0.65, '25V, 1000µF, radial', 5);

INSERT INTO proyectos (codigo, nombre, descripcion, responsable, estado, fecha_inicio, fecha_fin_estimada) VALUES
('PRJ-2026-01', 'Robot explorador autónomo', 'Plataforma móvil para navegación y mapeo de interiores.', 'Lucía Fernández', 'EN_PROGRESO', '2026-09-01', '2026-12-20'),
('PRJ-2026-02', 'Estación ambiental IoT', 'Nodo inalámbrico para monitorización de calidad ambiental.', 'Mateo Ruiz', 'PLANIFICACION', '2026-11-01', '2027-02-28'),
('PRJ-2026-03', 'Brazo robótico didáctico', 'Brazo articulado de sobremesa para talleres educativos.', 'Sofía Martín', 'COMPLETADO', '2026-05-10', '2026-08-30'),
('PRJ-2026-04', 'Seguidor solar experimental', 'Prototipo de seguimiento solar con ejes duales.', 'Diego Navarro', 'PAUSADO', '2026-07-15', '2027-01-30');

INSERT INTO proyecto_componentes (proyecto_id, componente_id, cantidad_asignada, notas)
SELECT p.id, c.id, 1, 'Control principal del robot'
FROM proyectos p JOIN componentes c ON c.sku = 'MCU-ESP32-WROOM' WHERE p.codigo = 'PRJ-2026-01';
INSERT INTO proyecto_componentes (proyecto_id, componente_id, cantidad_asignada, notas)
SELECT p.id, c.id, 2, 'Sensores frontales de distancia'
FROM proyectos p JOIN componentes c ON c.sku = 'SNS-HCSR04' WHERE p.codigo = 'PRJ-2026-01';
INSERT INTO proyecto_componentes (proyecto_id, componente_id, cantidad_asignada, notas)
SELECT p.id, c.id, 1, 'Medición multizona para mapeo'
FROM proyectos p JOIN componentes c ON c.sku = 'SNS-VL53L5X' WHERE p.codigo = 'PRJ-2026-01';
INSERT INTO proyecto_componentes (proyecto_id, componente_id, cantidad_asignada, notas)
SELECT p.id, c.id, 2, 'Tracción diferencial'
FROM proyectos p JOIN componentes c ON c.sku = 'MOT-L298N' WHERE p.codigo = 'PRJ-2026-01';
INSERT INTO proyecto_componentes (proyecto_id, componente_id, cantidad_asignada, notas)
SELECT p.id, c.id, 3, 'Nodos de sensores ambientales'
FROM proyectos p JOIN componentes c ON c.sku = 'MCU-ESP32-WROOM' WHERE p.codigo = 'PRJ-2026-02';
INSERT INTO proyecto_componentes (proyecto_id, componente_id, cantidad_asignada, notas)
SELECT p.id, c.id, 3, 'Sensores de ambiente'
FROM proyectos p JOIN componentes c ON c.sku = 'SNS-BME280' WHERE p.codigo = 'PRJ-2026-02';
INSERT INTO proyecto_componentes (proyecto_id, componente_id, cantidad_asignada, notas)
SELECT p.id, c.id, 4, 'Articulaciones del brazo'
FROM proyectos p JOIN componentes c ON c.sku = 'MOT-SG90' WHERE p.codigo = 'PRJ-2026-03';
INSERT INTO proyecto_componentes (proyecto_id, componente_id, cantidad_asignada, notas)
SELECT p.id, c.id, 1, 'Placa de control del prototipo'
FROM proyectos p JOIN componentes c ON c.sku = 'MCU-ARD-MEGA' WHERE p.codigo = 'PRJ-2026-03';
INSERT INTO proyecto_componentes (proyecto_id, componente_id, cantidad_asignada, notas)
SELECT p.id, c.id, 2, 'Actuación de orientación'
FROM proyectos p JOIN componentes c ON c.sku = 'MOT-SG90' WHERE p.codigo = 'PRJ-2026-04';