CREATE TABLE transferencias (
  id bigint NOT NULL AUTO_INCREMENT,
  origen varchar(20) NOT NULL,
  destino varchar(20) NOT NULL,
  monto decimal(19,2) NOT NULL,
  usuario varchar(50) NOT NULL,
  estado enum('PENDIENTE','COMPLETADA','FALLIDA') NOT NULL,
  motivo_fallo varchar(255) DEFAULT NULL,
  fecha datetime(6) NOT NULL,
  PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
