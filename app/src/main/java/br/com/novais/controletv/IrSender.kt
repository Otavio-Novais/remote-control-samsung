package br.com.novais.controletv

import android.content.Context
import android.hardware.ConsumerIrManager
import android.util.Log
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

/** Envia os sinais fora da thread de interface, um de cada vez. */
class IrSender(context: Context) {
    private val ir = context.getSystemService(Context.CONSUMER_IR_SERVICE) as? ConsumerIrManager
    private val worker = Executors.newSingleThreadExecutor()
    private val pending = AtomicInteger()

    val available: Boolean get() = ir?.hasIrEmitter() == true

    /** Um toque manda o quadro duas vezes, como fazem os controles comuns. */
    fun tap(command: Int) = send(command, times = 2)

    /** Repetição ao segurar: descarta se ainda houver envio na fila. */
    fun repeat(command: Int) {
        if (pending.get() == 0) send(command, times = 1)
    }

    private fun send(command: Int, times: Int) {
        if (!available) return
        val frame = Samsung32.frame(command)
        var pattern = IntArray(0)
        repeat(times) { pattern += frame }
        pending.incrementAndGet()
        worker.execute {
            try {
                ir?.transmit(Samsung32.CARRIER_HZ, pattern)
            } catch (e: RuntimeException) {
                Log.w("IrSender", "Falha ao transmitir", e)
            } finally {
                pending.decrementAndGet()
            }
        }
    }

    fun close() = worker.shutdown()
}
