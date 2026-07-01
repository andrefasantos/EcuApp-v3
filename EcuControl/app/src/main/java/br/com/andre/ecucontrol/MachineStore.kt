package br.com.andre.ecucontrol

import android.content.Context
import android.content.SharedPreferences
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import org.json.JSONArray
import org.json.JSONObject

/** Guarda a lista de maquinas em SharedPreferences (serializada como JSON). */
object MachineStore {

    private lateinit var sp: SharedPreferences

    private val _machines = MutableLiveData<List<Machine>>(emptyList())
    val machines: LiveData<List<Machine>> = _machines

    fun init(ctx: Context) {
        if (!::sp.isInitialized) {
            sp = ctx.applicationContext.getSharedPreferences("machines", Context.MODE_PRIVATE)
            _machines.value = load()
        }
    }

    private fun load(): List<Machine> {
        val raw = sp.getString("list", "[]") ?: "[]"
        val out = ArrayList<Machine>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out.add(
                    Machine(
                        id = o.optString("id", Machine.newId()),
                        fabricante = o.optString("fabricante", ""),
                        imei = o.optString("imei", ""),
                        modelo = o.optString("modelo", ""),
                        empresa = o.optString("empresa", ""),
                        sn = o.optString("sn", ""),
                        blockPayload = o.optString("blockPayload", Machine.DEFAULT_BLOCK),
                        unblockPayload = o.optString("unblockPayload", Machine.DEFAULT_UNBLOCK)
                    )
                )
            }
        } catch (_: Exception) {
        }
        return out
    }

    private fun persist(list: List<Machine>) {
        val arr = JSONArray()
        list.forEach { m ->
            val o = JSONObject()
            o.put("id", m.id)
            o.put("fabricante", m.fabricante)
            o.put("imei", m.imei)
            o.put("modelo", m.modelo)
            o.put("empresa", m.empresa)
            o.put("sn", m.sn)
            o.put("blockPayload", m.blockPayload)
            o.put("unblockPayload", m.unblockPayload)
            arr.put(o)
        }
        sp.edit().putString("list", arr.toString()).apply()
        _machines.value = list
    }

    fun upsert(m: Machine) {
        val list = ArrayList(_machines.value ?: emptyList())
        val idx = list.indexOfFirst { it.id == m.id }
        if (idx >= 0) list[idx] = m else list.add(m)
        persist(list)
    }

    fun delete(id: String) {
        val list = (_machines.value ?: emptyList()).filter { it.id != id }
        persist(list)
    }
}
