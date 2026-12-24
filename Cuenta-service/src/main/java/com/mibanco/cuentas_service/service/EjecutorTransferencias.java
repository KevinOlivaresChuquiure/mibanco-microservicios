package com.mibanco.cuentas_service.service;

import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mibanco.cuentas_service.domain.Cuenta;
import com.mibanco.cuentas_service.domain.TransferenciaProcesada;
import com.mibanco.cuentas_service.evento.TransferenciaResultado;
import com.mibanco.cuentas_service.evento.TransferenciaSolicitada;
import com.mibanco.cuentas_service.exception.SaldoInsuficienteException;
import com.mibanco.cuentas_service.repository.CuentaRepository;
import com.mibanco.cuentas_service.repository.TransferenciaProcesadaRepository;

@Service
public class EjecutorTransferencias {

    private final CuentaRepository cuentas;
    private final TransferenciaProcesadaRepository procesadas;

    public EjecutorTransferencias(CuentaRepository cuentas, TransferenciaProcesadaRepository procesadas) {
        this.cuentas = cuentas;
        this.procesadas = procesadas;
    }

    @Transactional
    public TransferenciaResultado ejecutar(TransferenciaSolicitada s) {
        // 1. ¿Ya la procesé? Devuelvo el MISMO resultado, sin mover dinero otra vez
        Optional<TransferenciaProcesada> previa = procesadas.findById(s.transferenciaId());
        if (previa.isPresent()) {
            return previa.get().aResultado();
        }

        // 2. Ejecutar
        TransferenciaResultado resultado = mover(s);

        // 3. Recordar que la procesé (en la MISMA transacción que el movimiento de dinero)
        procesadas.save(new TransferenciaProcesada(s.transferenciaId(),
                                                   resultado.exitosa(), resultado.motivo()));
        return resultado;
    }

    private TransferenciaResultado mover(TransferenciaSolicitada s) {
        Optional<Cuenta> origen = cuentas.findByNumeroAndPropietarioUsername(s.origen(), s.usuario());
        if (origen.isEmpty()) {
            return rechazo(s, "No se encontró la cuenta de origen " + s.origen());
        }
        Optional<Cuenta> destino = cuentas.findByNumero(s.destino());
        if (destino.isEmpty()) {
            return rechazo(s, "La cuenta de destino " + s.destino() + " no existe");
        }
        try {
            origen.get().retirar(s.monto());
        } catch (SaldoInsuficienteException e) {
            return rechazo(s, e.getMessage());
        }
        destino.get().depositar(s.monto());
        return new TransferenciaResultado(s.transferenciaId(), true, null);
    }

    private TransferenciaResultado rechazo(TransferenciaSolicitada s, String motivo) {
        return new TransferenciaResultado(s.transferenciaId(), false, motivo);
    }
}
