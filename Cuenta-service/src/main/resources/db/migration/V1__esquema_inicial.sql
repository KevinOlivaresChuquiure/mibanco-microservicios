CREATE TABLE `usuarios` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `password` varchar(255) NOT NULL,
  `rol` enum('ADMIN','CLIENTE') NOT NULL,
  `username` varchar(255) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKm2dvbwfge291euvmk6vkkocao` (`username`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `cuentas` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `numero` varchar(255) NOT NULL,
  `saldo` decimal(19,2) NOT NULL,
  `titular` varchar(255) NOT NULL,
  `usuario_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK7sa6xm9anjkmpftqttuyhko56` (`numero`),
  KEY `FK5shkp5faemuqyxk8waqnckp5r` (`usuario_id`),
  CONSTRAINT `FK5shkp5faemuqyxk8waqnckp5r` FOREIGN KEY (`usuario_id`) REFERENCES `usuarios` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `movimientos` (
  `cuenta_id` bigint NOT NULL,
  `tipo` enum('DEPOSITO','RETIRO') NOT NULL,
  `monto` decimal(19,2) NOT NULL,
  `posicion` int NOT NULL,
  PRIMARY KEY (`cuenta_id`,`posicion`),
  CONSTRAINT `FK4moe88hxuohcysas5h70mdc09` FOREIGN KEY (`cuenta_id`) REFERENCES `cuentas` (`id`),
  CONSTRAINT `movimientos_chk_1` CHECK ((`posicion` >= 0))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;