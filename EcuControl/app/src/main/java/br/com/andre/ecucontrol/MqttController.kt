package br.com.andre.ecucontrol

import android.content.Context
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Uma entrada do historico de mensagens. */
data class LogEntry(
    val time: String,
    val kind: String,   // RX (recebida), TX (enviada), SYS (sistema)
    val topic: String,
    val payload: String
)

/**
 * Fonte unica de verdade da conexao. Vive no processo (singleton), acessivel
 * tanto pelo servico em segundo plano quanto pela UI. Expoe estado, historico
 * e a ultima comunicacao por IMEI via LiveData.
 */
object MqttController : MqttManager.Listener {

    private lateinit var appCtx: Context
    private val manager = MqttManager(this)
    private val fmt = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    private val _connected = MutableLiveData(false)
    val connected: LiveData<Boolean> = _connected

    private val _status = MutableLiveData("desconectado")
    val status: LiveData<String> = _status

    private val entries = ArrayList<LogEntry>() // mais recentes primeiro
    private val _messages = MutableLiveData<List<LogEntry>>(emptyList())
    val messages: LiveData<List<LogEntry>> = _messages

    private val lastMap = HashMap<String, Long>() // imei -> epoch millis
    private val _lastComm = MutableLiveData<Map<String, Long>>(emptyMap())
    val lastComm: LiveData<Map<String, Long>> = _lastComm

    private const val MAX = 1000

    val isConnected: Boolean get() = manager.isConnected

    fun init(ctx: Context) {
        if (!::appCtx.isInitialized) appCtx = ctx.applicationContext
    }

    fun connect() {
        if (!::appCtx.isInitialized) return
        if (manager.isConnected) return
        val p = Prefs(appCtx)
        manager.connect(
            host = p.host,
            port = p.port.toIntOrNull() ?: 1883,
            tls = p.tls,
            clientId = p.clientId,
            user = p.user,
            pass = p.pass,
            subscribeTopic = p.subTopic,
            subscribeQos = p.qos.toIntOrNull() ?: 1
        )
    }

    fun disconnect() = manager.disconnect()

    fun publish(topic: String, payload: String, qos: Int) {
        manager.publish(topic, payload, qos, false)
        add(LogEntry(now(), "TX", topic, payload))
    }

    fun clearLog() {
        synchronized(entries) { entries.clear() }
        _messages.postValue(emptyList())
    }

    private fun add(e: LogEntry) {
        synchronized(entries) {
            entries.add(0, e)
            while (entries.size > MAX) entries.removeAt(entries.size - 1)
            _messages.postValue(ArrayList(entries))
        }
    }

    private fun now() = fmt.format(Date())

    private fun imeiFromTopic(topic: String): String? {
        val parts = topic.split("/")
        val i = parts.indexOf("ECU")
        return if (i >= 0 && i + 1 < parts.size) parts[i + 1] else null
    }

    // ---- Callbacks do MqttManager (threads do Paho) ----

    override fun onStatus(text: String, connected: Boolean) {
        _status.postValue(text)
        _connected.postValue(connected)
    }

    override fun onMessage(topic: String, payload: String) {
        add(LogEntry(now(), "RX", topic, payload))
        imeiFromTopic(topic)?.let { imei ->
            synchronized(lastMap) {
                lastMap[imei] = System.currentTimeMillis()
                _lastComm.postValue(HashMap(lastMap))
            }
        }
    }

    override fun onLog(text: String) {
        add(LogEntry(now(), "SYS", "", text))
    }
}
