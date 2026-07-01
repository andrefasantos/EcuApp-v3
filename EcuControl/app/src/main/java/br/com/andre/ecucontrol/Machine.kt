package br.com.andre.ecucontrol

import java.util.UUID

/** Uma ECU/Maquina configurada pelo usuario. */
data class Machine(
    val id: String,
    var fabricante: String,
    var imei: String,
    var modelo: String,
    var empresa: String,
    var sn: String,
    var blockPayload: String,
    var unblockPayload: String
) {
    companion object {
        // Padrao: abrir o rele bloqueia; fechar desbloqueia.
        // Em torres de iluminacao a logica pode ser invertida — por isso os
        // payloads sao editaveis por maquina (ou use o botao Inverter).
        const val DEFAULT_BLOCK = "{\"type\":\"general\",\"command\":\"open_relay\"}"
        const val DEFAULT_UNBLOCK = "{\"type\":\"general\",\"command\":\"close_relay\"}"

        fun newId(): String = UUID.randomUUID().toString()
    }
}
