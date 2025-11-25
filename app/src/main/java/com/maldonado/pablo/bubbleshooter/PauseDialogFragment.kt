package com.maldonado.pablo.bubbleshooter

import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.Button
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment

class PauseDialogFragment(
    private val onResume: () -> Unit,
    private val onRestart: () -> Unit,
    private val onExit: () -> Unit
) : DialogFragment() {

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val view = LayoutInflater.from(requireContext())
            .inflate(R.layout.dialog_pause, null)

        view.findViewById<Button>(R.id.btnResume).setOnClickListener {
            dismiss(); onResume()
        }
        view.findViewById<Button>(R.id.btnRestart).setOnClickListener {
            dismiss(); onRestart()
        }
        view.findViewById<Button>(R.id.btnExit).setOnClickListener {
            dismiss(); onExit()
        }

        return AlertDialog.Builder(requireContext())
            .setView(view)
            .create()
    }
}