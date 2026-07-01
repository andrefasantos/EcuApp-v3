package br.com.andre.ecucontrol

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import br.com.andre.ecucontrol.databinding.FragmentCommandBinding

class CommandFragment : Fragment() {

    private var _b: FragmentCommandBinding? = null
    private val b get() = _b!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _b = FragmentCommandBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        b.etImei.setText(prefs().imei)

        b.btnBlock.setOnClickListener { confirmCommand(block = true) }
        b.btnUnblock.setOnClickListener { confirmCommand(block = false) }
        b.btnPublish.setOnClickListener { manualPublish() }

        MqttController.status.observe(viewLifecycleOwner) { s ->
            b.tvStatus.text = "status: $s"
        }
    }

    private fun prefs() = Prefs(requireContext())

    private fun resolveCmdTopic(imei: String): String =
        prefs().cmdTopic.replace("{imei}", imei)

    private fun confirmCommand(block: Boolean) {
        val p = prefs()
        val imei = b.etImei.text.toString().trim()
        p.imei = imei
        if (p.cmdTopic.contains("{imei}") && imei.isEmpty()) {
            toast("informe o IMEI da ECU")
            return
        }
        if (!MqttController.isConnected) {
            toast("conecte ao broker primeiro (aba Configuracao)")
            return
        }
        val topic = resolveCmdTopic(imei)
        val payload = if (block) p.blockPayload else p.unblockPayload
        val qos = p.qos.toIntOrNull() ?: 1
        val title = if (block) "Confirmar BLOQUEIO" else "Confirmar DESBLOQUEIO"

        AlertDialog.Builder(requireContext())
            .setTitle(title)
            .setMessage("Topico:\n$topic\n\nPayload:\n$payload")
            .setPositiveButton("Confirmar") { _, _ ->
                MqttController.publish(topic, payload, qos)
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun manualPublish() {
        val topic = b.etPubTopic.text.toString().trim()
        val payload = b.etPubPayload.text.toString()
        if (topic.isEmpty()) {
            toast("informe o topico")
            return
        }
        if (!MqttController.isConnected) {
            toast("conecte ao broker primeiro (aba Configuracao)")
            return
        }
        MqttController.publish(topic, payload, prefs().qos.toIntOrNull() ?: 1)
    }

    private fun toast(m: String) = Toast.makeText(requireContext(), m, Toast.LENGTH_SHORT).show()

    override fun onDestroyView() {
        super.onDestroyView()
        _b = null
    }
}
