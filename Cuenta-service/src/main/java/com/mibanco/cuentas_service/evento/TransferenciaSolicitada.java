package com.mibanco.cuentas_service.evento;

import java.math.BigDecimal;

public record TransferenciaSolicitada(Long transferenciaId, String origen, String destino,
                                      BigDecimal monto, String usuario) { }
