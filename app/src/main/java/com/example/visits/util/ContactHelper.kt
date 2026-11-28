package com.example.visits.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

object ContactHelper {
    fun formatPhoneForWhatsApp(rawPhone: String, defaultCountryCode: String = "+57"): String {
        val cleaned = rawPhone.filter { it.isDigit() || it == '+' }
        if (cleaned.isEmpty()) return ""
        val normalizedPrefix = if (defaultCountryCode.startsWith("+")) {
            defaultCountryCode
        } else {
            "+${defaultCountryCode.filter { it.isDigit() }}"
        }
        return if (cleaned.startsWith("+")) cleaned else "$normalizedPrefix$cleaned"
    }

    fun openWhatsApp(
        context: Context,
        rawPhone: String,
        message: String,
        defaultCountryCode: String = "+57"
    ) {
        val phone = formatPhoneForWhatsApp(rawPhone, defaultCountryCode)
        if (phone.isBlank()) {
            Toast.makeText(context, "Número de teléfono no válido", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            val uri = Uri.parse(
                "https://api.whatsapp.com/send?phone=${phone.removePrefix("+")}&text=${Uri.encode(message)}"
            )
            context.startActivity(Intent(Intent.ACTION_VIEW, uri))
        } catch (_: Exception) {
            Toast.makeText(context, "No se pudo abrir WhatsApp en este dispositivo", Toast.LENGTH_SHORT).show()
        }
    }

    fun makePhoneCall(context: Context, rawPhone: String) {
        val cleaned = rawPhone.filter { it.isDigit() || it == '+' }
        if (cleaned.isBlank()) {
            Toast.makeText(context, "Número de teléfono vacío", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleaned")))
        } catch (_: Exception) {
            Toast.makeText(context, "No se pudo abrir el marcador telefónico", Toast.LENGTH_SHORT).show()
        }
    }

    fun sendEmail(context: Context, email: String, subject: String = "Saludo de la iglesia") {
        if (email.isBlank()) return
        try {
            val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("mailto:${Uri.encode(email)}?subject=${Uri.encode(subject)}")
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "No se encontró aplicación de correo", Toast.LENGTH_SHORT).show()
        }
    }

    fun openMaps(context: Context, address: String) {
        if (address.isBlank()) return
        try {
            val uri = Uri.parse("geo:0,0?q=${Uri.encode(address)}")
            context.startActivity(Intent(Intent.ACTION_VIEW, uri))
        } catch (_: Exception) {
            Toast.makeText(context, "No se pudo abrir la aplicación de mapas", Toast.LENGTH_SHORT).show()
        }
    }
}
