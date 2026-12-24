package com.mibanco.cuentas_service.evento;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class AuditoriaListener {

    private static final Logger log = LoggerFactory.getLogger(AuditoriaListener.class);

    // Solo se ejecuta si la transacción que publicó el evento se confirmó
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void registrar(MovimientoRegistradoEvent evento) {
        log.info("AUDITORIA: {} realizó un {} de {} en la cuenta {}",
                evento.usuario(), evento.tipo(), evento.monto(), evento.numeroCuenta());
    }
}
