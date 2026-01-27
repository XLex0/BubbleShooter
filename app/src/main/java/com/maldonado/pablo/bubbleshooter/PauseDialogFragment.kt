// =========================
// PauseDialogFragment.kt  (envía resultados)
// =========================
package com.maldonado.pablo.bubbleshooter

import android.app.Dialog
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.Button
import androidx.appcompat.app.AlertDialog
import androidx.core.os.bundleOf
import androidx.fragment.app.DialogFragment

class PauseDialogFragment : DialogFragment() {

    companion object {
        const val REQ_KEY = "pause_result"
        const val BUNDLE_ACTION = "action"
        const val ACTION_RESUME = "resume"
        const val ACTION_RESTART = "restart"
        const val ACTION_EXIT = "exit"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        isCancelable = false
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val view = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_pause, null)

        view.findViewById<Button>(R.id.btnResume).setOnClickListener {
            parentFragmentManager.setFragmentResult(
                REQ_KEY,
                bundleOf(BUNDLE_ACTION to ACTION_RESUME)
            )
            dismissAllowingStateLoss()
        }

        view.findViewById<Button>(R.id.btnRestart).setOnClickListener {
            parentFragmentManager.setFragmentResult(
                REQ_KEY,
                bundleOf(BUNDLE_ACTION to ACTION_RESTART)
            )
            dismissAllowingStateLoss()
        }

        view.findViewById<Button>(R.id.btnExit).setOnClickListener {
            parentFragmentManager.setFragmentResult(
                REQ_KEY,
                bundleOf(BUNDLE_ACTION to ACTION_EXIT)
            )
            dismissAllowingStateLoss()
        }

        return AlertDialog.Builder(requireContext())
            .setView(view)
            .create()
            .apply { window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT)) }
    }
}
