package br.com.andre.ecucontrol

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import br.com.andre.ecucontrol.databinding.FragmentConfigBinding

class ConfigFragment : Fragment() {

    private var _b: FragmentConfigBinding? = null
    private val b get() = _b!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _b = FragmentConfigBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        loadIntoUi()

        b.btnSave.setOnClickListener {
            saveFromUi()
            toast("configuracao salva")
        }
        b.btnConnect.setOnClickListener { toggleConnect() }

        MqttController.status.observe(viewLifecycleOwner) { s ->
            b.tvStatus.text = "status: $s"
        }
        MqttController.connected.observe(viewLifecycleOwner) { c ->
            b.btnConnect.text = if (c) "Desconectar" else "Conectar"
        }
    }

    private fun prefs() = Prefs(requireContext())

    private fun loadIntoUi() {
        val p = prefs()
        b.etHost.setText(p.host)
        b.etPort.setText(p.port)
        b.swTls.isChecked = p.tls
        b.etUser.setText(p.user)
        b.etPass.setText(p.pass)
        b.etClientId.setText(p.clientId)
        b.etSubTopic.setText(p.subTopic)
        b.etCmdTopic.setText(p.cmdTopic)
        b.etBlockPayload.setText(p.blockPayload)
        b.etUnblockPayload.setText(p.unblockPayload)
        b.etQos.setText(p.qos)
    }

    private fun saveFromUi() {
        val p = prefs()
        p.host = b.etHost.text.toString().trim()
        p.port = b.etPort.text.toString().trim()
        p.tls = b.swTls.isChecked
        p.user = b.etUser.text.toString().trim()
        p.pass = b.etPass.text.toString()
        p.clientId = b.etClientId.text.toString().trim()
        p.subTopic = b.etSubTopic.text.toString().trim()
        p.cmdTopic = b.etCmdTopic.text.toString().trim()
        p.blockPayload = b.etBlockPayload.text.toString()
        p.unblockPayload = b.etUnblockPayload.text.toString()
        p.qos = b.etQos.text.toString().trim()
    }

    private fun toggleConnect() {
        val ctx = requireContext()
        if (MqttController.isConnected) {
            prefs().autoConnect = false
            MqttController.disconnect()
            MqttService.stop(ctx)
        } else {
            saveFromUi()
            prefs().autoConnect = true
            MqttService.start(ctx) // servico chama MqttController.connect()
        }
    }

    private fun toast(m: String) = Toast.makeText(requireContext(), m, Toast.LENGTH_SHORT).show()

    override fun onDestroyView() {
        super.onDestroyView()
        _b = null
    }
}
