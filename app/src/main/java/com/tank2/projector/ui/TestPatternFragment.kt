package com.tank2.projector.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.Spinner
import androidx.fragment.app.Fragment
import com.tank2.projector.R
import com.tank2.projector.TestPatternActivity
import com.tank2.projector.protocol.PpcpCommands

class TestPatternFragment : Fragment() {

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        return inflater.inflate(R.layout.fragment_test_pattern, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val spinPattern = view.findViewById<Spinner>(R.id.spinPattern)
        val btnDraw = view.findViewById<Button>(R.id.btnDrawPattern)

        val patternNames = PpcpCommands.TestPattern.entries.map { it.first }
        spinPattern.adapter = ArrayAdapter(
            requireContext(), android.R.layout.simple_spinner_dropdown_item, patternNames
        )

        btnDraw.setOnClickListener {
            val idx = spinPattern.selectedItemPosition
            val patternId = PpcpCommands.TestPattern.entries[idx].second
            val intent = Intent(requireContext(), TestPatternActivity::class.java)
            intent.putExtra("pattern", patternId)
            startActivity(intent)
        }
    }
}
