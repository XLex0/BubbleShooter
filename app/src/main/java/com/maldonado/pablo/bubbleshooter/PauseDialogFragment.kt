package com.maldonado.pablo.bubbleshooter

import android.app.Dialog
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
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
        // Eliminamos el título y bordes por defecto del sistema
        setStyle(STYLE_NO_TITLE, 0)
        // Bloqueamos que se cierre al tocar fuera (obliga a elegir una opción)
        isCancelable = false
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        // Inflamos el layout personalizado que creamos para la estética del juego
        val view = inflater.inflate(R.layout.dialog_pause, container, false)

        // Configuración de botones con la lógica de envío de resultados
        view.findViewById<Button>(R.id.btnResume).setOnClickListener {
            sendResultAndDismiss(ACTION_RESUME)
        }

        view.findViewById<Button>(R.id.btnRestart).setOnClickListener {
            sendResultAndDismiss(ACTION_RESTART)
        }

        view.findViewById<Button>(R.id.btnExit).setOnClickListener {
            sendResultAndDismiss(ACTION_EXIT)
        }

        return view
    }

    private fun sendResultAndDismiss(action: String) {
        // Enviamos la acción de vuelta a GameActivity
        parentFragmentManager.setFragmentResult(
            REQ_KEY,
            bundleOf(BUNDLE_ACTION to action)
        )
        // Cerramos el fragmento
        dismissAllowingStateLoss()
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.apply {
            // Esto asegura que el diálogo use el ancho definido en el XML
            setLayout(
                (resources.displayMetrics.density * 280).toInt(), // Forzamos los 280dp
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setDimAmount(0.7f)
        }
    }
}