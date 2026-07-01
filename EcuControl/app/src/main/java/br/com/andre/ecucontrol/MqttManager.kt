package br.com.andre.ecucontrol

import org.eclipse.paho.client.mqttv3.IMqttActionListener
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken
import org.eclipse.paho.client.mqttv3.IMqttToken
import org.eclipse.paho.client.mqttv3.MqttAsyncClient
import org.eclipse.paho.client.mqttv3.MqttCallbackExtended
import org.eclipse.paho.client.mqttv3.MqttConnectOptions
import org.eclipse.paho.client.mqttv3.MqttMessage
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence

/**
 * Fina camada sobre o cliente Paho (MQTT 3.1.1) rodando sobre TCP/TLS.
 * Todos os callbacks chegam em threads do Paho — quem consome
 * (a Activity) é responsável por levar as atualizações para a UI thread.
 */
class MqttManager(private val listener: Listener) {

    interface Listener {
        fun onStatus(text: String, connected: Boolean)
        fun onMessage(topic: String, payload: String)
        fun onLog(text: String)
    }

    private var client: MqttAsyncClient? = null

    val isConnected: Boolean
        get() = try { client?.isConnected == true } catch (e: Exception) { false }

    fun connect(
        host: String,
        port: Int,
        tls: Boolean,
        clientId: String,
        user: String?,
        pass: String?,
        subscribeTopic: String?,
        subscribeQos: Int
    ) {
        try {
            disconnectQuiet()
            val scheme = if (tls) "ssl" else "tcp"
            val uri = "$scheme://$host:$port"
            val c = MqttAsyncClient(uri, clientId, MemoryPersistence())
            client = c

            c.setCallback(object : MqttCallbackExtended {
                override fun connectComplete(reconnect: Boolean, serverURI: String?) {
                    listener.onStatus("conectado", true)
                    listener.onLog(
                        if (reconnect) "reconectado a $serverURI" else "conectado a $serverURI"
                    )
                    if (!subscribeTopic.isNullOrBlank()) {
                        subscribe(subscribeTopic, subscribeQos)
                    }
                }

                override fun connectionLost(cause: Throwable?) {
                    listener.onStatus("desconectado", false)
                    listener.onLog("conexao perdida: ${cause?.message ?: "?"}")
                }

                override fun messageArrived(topic: String, message: MqttMessage) {
                    listener.onMessage(topic, String(message.payload))
                }

                override fun deliveryComplete(token: IMqttDeliveryToken?) {}
            })

            val opts = MqttConnectOptions().apply {
                isCleanSession = true
                isAutomaticReconnect = true
                connectionTimeout = 10
                keepAliveInterval = 30
                if (!user.isNullOrBlank()) userName = user
                if (!pass.isNullOrBlank()) password = pass.toCharArray()
            }

            listener.onStatus("conectando...", false)
            listener.onLog("conectando a $uri")

            c.connect(opts, null, object : IMqttActionListener {
                override fun onSuccess(asyncActionToken: IMqttToken?) {
                    // connectComplete trata o sucesso (inclui reconexoes)
                }

                override fun onFailure(asyncActionToken: IMqttToken?, exception: Throwable?) {
                    listener.onStatus("erro", false)
                    listener.onLog("falha ao conectar: ${exception?.message ?: "?"}")
                }
            })
        } catch (e: Exception) {
            listener.onStatus("erro", false)
            listener.onLog("excecao: ${e.message}")
        }
    }

    fun subscribe(topic: String, qos: Int = 1) {
        try {
            client?.subscribe(topic, qos)
            listener.onLog("inscrito em $topic (QoS $qos)")
        } catch (e: Exception) {
            listener.onLog("erro ao inscrever: ${e.message}")
        }
    }

    fun publish(topic: String, payload: String, qos: Int = 1, retained: Boolean = false) {
        try {
            val msg = MqttMessage(payload.toByteArray()).apply {
                this.qos = qos
                isRetained = retained
            }
            client?.publish(topic, msg)
        } catch (e: Exception) {
            listener.onLog("erro ao publicar: ${e.message}")
        }
    }

    fun disconnect() {
        try {
            client?.disconnect()
        } catch (e: Exception) {
            listener.onLog("erro ao desconectar: ${e.message}")
        }
        listener.onStatus("desconectado", false)
    }

    private fun disconnectQuiet() {
        try { client?.disconnectForcibly(500) } catch (_: Exception) {}
        try { client?.close() } catch (_: Exception) {}
        client = null
    }
}
