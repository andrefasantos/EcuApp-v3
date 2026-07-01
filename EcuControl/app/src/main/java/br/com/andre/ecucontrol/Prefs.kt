package br.com.andre.ecucontrol

import android.content.Context

/**
 * Persistencia simples da configuracao. Os campos de topico de comando e
 * payloads sao ajustaveis para acomodar o formato real da plataforma Thingable
 * sem recompilar o app.
 */
class Prefs(ctx: Context) {

    private val sp = ctx.applicationContext.getSharedPreferences("ecu_control", Context.MODE_PRIVATE)

    private fun get(k: String, def: String) = sp.getString(k, def) ?: def
    private fun set(k: String, v: String) = sp.edit().putString(k, v).apply()

    var host: String
        get() = get("host", "mqtt.empresa.com")
        set(v) = set("host", v)

    var port: String
        get() = get("port", "1883")
        set(v) = set("port", v)

    var tls: Boolean
        get() = sp.getBoolean("tls", false)
        set(v) { sp.edit().putBoolean("tls", v).apply() }

    var user: String
        get() = get("user", "")
        set(v) = set("user", v)

    var pass: String
        get() = get("pass", "")
        set(v) = set("pass", v)

    var clientId: String
        get() {
            var id = get("clientId", "")
            if (id.isBlank()) {
                id = "android-ecu-" + (1000..9999).random()
                set("clientId", id)
            }
            return id
        }
        set(v) = set("clientId", v)

    var subTopic: String
        get() = get("subTopic", "Thingable/aurabrasil/ECU/+/evt")
        set(v) = set("subTopic", v)

    var cmdTopic: String
        get() = get("cmdTopic", "Thingable/aurabrasil/ECU/{imei}/cmd")
        set(v) = set("cmdTopic", v)

    // Placeholders: substitua pelo formato real de comando da Thingable.
    var blockPayload: String
        get() = get("blockPayload", "{\"cmd\":\"block\"}")
        set(v) = set("blockPayload", v)

    var unblockPayload: String
        get() = get("unblockPayload", "{\"cmd\":\"unblock\"}")
        set(v) = set("unblockPayload", v)

    var qos: String
        get() = get("qos", "1")
        set(v) = set("qos", v)

    var imei: String
        get() = get("imei", "")
        set(v) = set("imei", v)

    /** true enquanto o usuario quer permanecer conectado (usado pelo servico). */
    var autoConnect: Boolean
        get() = sp.getBoolean("autoConnect", false)
        set(v) { sp.edit().putBoolean("autoConnect", v).apply() }
}
