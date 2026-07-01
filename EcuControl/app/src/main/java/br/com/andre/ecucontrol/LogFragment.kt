package br.com.andre.ecucontrol

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import br.com.andre.ecucontrol.databinding.FragmentLogBinding

class LogFragment : Fragment() {

    private var _b: FragmentLogBinding? = null
    private val b get() = _b!!

    private val adapter = LogAdapter()
    private var all: List<LogEntry> = emptyList()
    private var query: String = ""

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _b = FragmentLogBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        b.list.layoutManager = LinearLayoutManager(requireContext())
        b.list.adapter = adapter

        b.etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b2: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b2: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) {
                query = s?.toString()?.trim().orEmpty()
                applyFilter()
            }
        })

        b.btnClearLog.setOnClickListener { MqttController.clearLog() }

        MqttController.messages.observe(viewLifecycleOwner) { list ->
            all = list
            applyFilter()
        }
    }

    private fun applyFilter() {
        val filtered = if (query.isEmpty()) {
            all
        } else {
            all.filter {
                it.topic.contains(query, ignoreCase = true) ||
                    it.payload.contains(query, ignoreCase = true)
            }
        }
        adapter.submit(filtered)
        b.tvCount.text = "${filtered.size} / ${all.size} mensagens"
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _b = null
    }
}
