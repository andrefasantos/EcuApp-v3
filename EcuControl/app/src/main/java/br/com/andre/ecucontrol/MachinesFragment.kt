package br.com.andre.ecucontrol

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import br.com.andre.ecucontrol.databinding.DialogMachineBinding
import br.com.andre.ecucontrol.databinding.FragmentMachinesBinding

class MachinesFragment : Fragment() {

    private var _b: FragmentMachinesBinding? = null
    private val b get() = _b!!

    private val adapter = MachineAdapter(
        onRelay = ::onRelay,
        onEdit = ::showForm,
        onDelete = ::confirmDelete
    )

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _b = FragmentMachinesBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        b.list.layoutManager = LinearLayoutManager(requireContext())
        b.list.adapter = adapter

        b.fabAdd.setOnClickListener { showForm(null) }

        MachineStore.machines.observe(viewLifecycleOwner) { list ->
            adapter.submit(list)
            b.tvEmpty.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
        }
        MqttController.lastComm.observe(viewLifecycleOwner) { map ->
            adapter.lastComm = map
        }
    }

    private fun prefs() = Prefs(requireContext())

    private fun onRelay(m: Machine) {
        if (!MqttController.isConnected) {
            toast("conecte ao broker primeiro (menu > Configuracao)")
            return
        }
        if (m.imei.isBlank()) {
            toast("esta maquina esta sem IMEI")
            return
        }
        val topic = prefs().cmdTopic.replace("{imei}", m.imei)
        val qos = prefs().qos.toIntOrNull() ?: 1
        val titulo = m.modelo.ifBlank { "ECU" } + "  —  " + m.imei
        val opcoes = arrayOf("Bloquear", "Desbloquear")

        AlertDialog.Builder(requireContext())
            .setTitle(titulo)
            .setItems(opcoes) { _, which ->
                val payload = if (which == 0) m.blockPayload else m.unblockPayload
                MqttController.publish(topic, payload, qos)
                toast(if (which == 0) "bloqueio enviado" else "desbloqueio enviado")
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun confirmDelete(m: Machine) {
        AlertDialog.Builder(requireContext())
            .setTitle("Excluir maquina")
            .setMessage("Remover \"${m.modelo.ifBlank { m.imei }}\"?")
            .setPositiveButton("Excluir") { _, _ -> MachineStore.delete(m.id) }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun showForm(existing: Machine?) {
        val db = DialogMachineBinding.inflate(layoutInflater)
        db.etFab.setText(existing?.fabricante ?: "")
        db.etImei.setText(existing?.imei ?: "")
        db.etModelo.setText(existing?.modelo ?: "")
        db.etEmpresa.setText(existing?.empresa ?: "")
        db.etSn.setText(existing?.sn ?: "")
        db.etBlock.setText(existing?.blockPayload ?: Machine.DEFAULT_BLOCK)
        db.etUnblock.setText(existing?.unblockPayload ?: Machine.DEFAULT_UNBLOCK)

        db.btnInvert.setOnClickListener {
            val tmp = db.etBlock.text?.toString() ?: ""
            db.etBlock.setText(db.etUnblock.text?.toString() ?: "")
            db.etUnblock.setText(tmp)
        }

        val dialog = AlertDialog.Builder(requireContext())
            .setTitle(if (existing == null) "Nova maquina" else "Editar maquina")
            .setView(db.root)
            .setPositiveButton("Salvar", null)
            .setNegativeButton("Cancelar", null)
            .create()

        dialog.show()
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val imei = db.etImei.text.toString().trim()
            if (imei.isEmpty()) {
                toast("informe o IMEI da ECU")
                return@setOnClickListener
            }
            val m = Machine(
                id = existing?.id ?: Machine.newId(),
                fabricante = db.etFab.text.toString().trim(),
                imei = imei,
                modelo = db.etModelo.text.toString().trim(),
                empresa = db.etEmpresa.text.toString().trim(),
                sn = db.etSn.text.toString().trim(),
                blockPayload = db.etBlock.text.toString().ifBlank { Machine.DEFAULT_BLOCK },
                unblockPayload = db.etUnblock.text.toString().ifBlank { Machine.DEFAULT_UNBLOCK }
            )
            MachineStore.upsert(m)
            dialog.dismiss()
        }
    }

    private fun toast(msg: String) = Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show()

    override fun onDestroyView() {
        super.onDestroyView()
        _b = null
    }
}
