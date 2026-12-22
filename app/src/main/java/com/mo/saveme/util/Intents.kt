package com.mo.saveme.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

object Intents {

    /** Opens the dialer with the number ready. Does not need CALL_PHONE. */
    fun dial(context: Context, number: String) {
        val clean = number.trim()
        if (clean.isEmpty()) return
        try {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(context, "مفيش تطبيق تليفون", Toast.LENGTH_SHORT).show()
        }
    }

    /** Places the call directly. Needs CALL_PHONE; falls back to the dialer. */
    fun call(context: Context, number: String) {
        val clean = number.trim()
        if (clean.isEmpty()) return
        try {
            val intent = Intent(Intent.ACTION_CALL, Uri.parse("tel:$clean"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (e: SecurityException) {
            dial(context, clean)
        } catch (e: ActivityNotFoundException) {
            dial(context, clean)
        }
    }

    fun directions(context: Context, lat: Double, lon: Double, label: String) {
        val query = Uri.encode("$lat,$lon($label)")
        try {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse("geo:$lat,$lon?q=$query"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (e: ActivityNotFoundException) {
            try {
                context.startActivity(
                    Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse("https://www.google.com/maps/search/?api=1&query=$lat,$lon")
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            } catch (ignored: ActivityNotFoundException) {
            }
        }
    }

    /** Share the current position as plain text through any app. */
    fun shareLocation(context: Context, lat: Double?, lon: Double?, note: String) {
        val text = if (lat != null && lon != null) {
            "$note\nhttps://maps.google.com/?q=$lat,$lon"
        } else {
            "$note\n(الموقع غير متاح)"
        }
        try {
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(send, "ابعت موقعك").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (ignored: Exception) {
        }
    }

    /** Send the position by SMS to a number the user chose. */
    fun smsLocation(context: Context, number: String, lat: Double?, lon: Double?) {
        val body = if (lat != null && lon != null) {
            "محتاج مساعدة. موقعي: https://maps.google.com/?q=$lat,$lon"
        } else {
            "محتاج مساعدة. (الموقع غير متاح)"
        }
        try {
            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$number")).apply {
                putExtra("sms_body", body)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (ignored: Exception) {
            shareLocation(context, lat, lon, "محتاج مساعدة")
        }
    }
}
