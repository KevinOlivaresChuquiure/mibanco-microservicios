package com.mibanco.transferencias_service;

import org.springframework.boot.SpringApplication;

public class TestTransferenciasServiceApplication {

	public static void main(String[] args) {
		SpringApplication.from(TransferenciasServiceApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
