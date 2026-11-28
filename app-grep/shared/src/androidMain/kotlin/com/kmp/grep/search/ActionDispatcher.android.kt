package com.kmp.grep.search

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.kmp.platform.AndroidContext

actual fun dispatchAction(action: SearchAction) {
    val ctx = AndroidContext.appContext ?: return
    val context = ctx.applicationContext
    when (action) {
        is SearchAction.Call -> {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${action.phoneNumber}"))
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
            context.startActivity(intent)
        }
        is SearchAction.Text -> {
            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${action.phoneNumber}"))
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
            context.startActivity(intent)
        }
        is SearchAction.Email -> {
            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${action.email}"))
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
            context.startActivity(intent)
        }
        is SearchAction.OpenApp -> {
            val intent = context.packageManager.getLaunchIntentForPackage(action.packageName)
            if (intent != null) {
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
                context.startActivity(intent)
            }
        }
        is SearchAction.OpenContact -> {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("content://com.android.contacts/contacts/${action.contactId}"))
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
            context.startActivity(intent)
        }
        is SearchAction.WebSearch -> {
            val encoded = Uri.encode(action.query)
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=$encoded"))
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
            context.startActivity(intent)
        }
        is SearchAction.CopyToClipboard -> {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val clip = ClipData.newPlainText("result", action.text)
            clipboard.setPrimaryClip(clip)
            Toast.makeText(context, "Copied: ${action.text}", Toast.LENGTH_SHORT).show()
        }
    }
}
