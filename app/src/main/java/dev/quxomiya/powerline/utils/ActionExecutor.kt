package dev.quxomiya.powerline.utils

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.net.toUri
import dev.quxomiya.powerline.data.UserDataRepository
import dev.quxomiya.powerline.search.SearchAction
import dev.quxomiya.powerline.search.SearchItem
import dev.quxomiya.powerline.search.ShareTarget
import dev.quxomiya.powerline.search.toIntent

object ActionExecutor {

    fun execute(
        context: Context,
        item: SearchItem,
        userDataRepository: UserDataRepository
    ) {
        val success = when (val action = item.action) {
            is SearchAction.LaunchApp -> launchApp(context, action)
            is SearchAction.OpenUrl -> openUrl(context, action.url)
            is SearchAction.CopyText -> copyText(context, action.text)
            is SearchAction.ShareText -> shareText(context, action.text, action.target)
            is SearchAction.StartIntent -> startIntent(context, action)
            is SearchAction.OpenSettings -> openSettings(context, action)
        }
        // Only app launches are history (recent row and frecency); see HistoryItem
        val action = item.action
        if (success && action is SearchAction.LaunchApp) {
            userDataRepository.recordAppLaunch(action.packageName, action.className)
        }
    }

    private fun launchApp(context: Context, action: SearchAction.LaunchApp): Boolean {
        // The exact launcher activity: a package can have several launcher icons
        val intent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .setComponent(ComponentName(action.packageName, action.className))
            .addFlags(Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED or Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Toast.makeText(context, "Cannot launch app", Toast.LENGTH_SHORT).show()
            false
        }
    }

    // A bookmark's intent, read from its URI. Started as an activity, never with URI grants.
    // Throws when the URI cannot be read.
    fun intentOf(action: SearchAction.StartIntent): Intent {
        val intent = Intent.parseUri(action.uri, Intent.URI_INTENT_SCHEME)
        intent.selector = null
        intent.flags = intent.flags and URI_GRANTS.inv()
        return intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    private const val URI_GRANTS = Intent.FLAG_GRANT_READ_URI_PERMISSION or
        Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
        Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION or
        Intent.FLAG_GRANT_PREFIX_URI_PERMISSION

    // Also the Test button in the bookmark dialog
    fun startIntent(context: Context, action: SearchAction.StartIntent): Boolean = try {
        context.startActivity(intentOf(action))
        true
    } catch (e: Exception) {
        // Unreadable URI, no activity for it, or one that is not exported / needs a permission
        Toast.makeText(context, "Cannot open this intent", Toast.LENGTH_SHORT).show()
        false
    }

    private fun openUrl(context: Context, url: String): Boolean {
        val intent = Intent(Intent.ACTION_VIEW, url.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Toast.makeText(context, "No app opens this link", Toast.LENGTH_SHORT).show()
            false
        }
    }

    private fun openSettings(context: Context, action: SearchAction.OpenSettings): Boolean = try {
        context.startActivity(action.toIntent())
        true
    } catch (e: Exception) {
        Toast.makeText(context, "Cannot open this page", Toast.LENGTH_SHORT).show()
        false
    }

    private fun copyText(context: Context, text: String): Boolean {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Calculation Result", text))
        Toast.makeText(context, "Copied: $text", Toast.LENGTH_SHORT).show()
        return true
    }

    // Straight to `target` when given; the share sheet when not, or when the target is gone
    fun shareText(context: Context, text: String, target: ShareTarget? = null): Boolean {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            putExtra(Intent.EXTRA_TEXT, text)
            type = "text/plain"
        }
        if (target != null) {
            try {
                context.startActivity(
                    Intent(sendIntent)
                        .setComponent(ComponentName(target.packageName, target.className))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
                return true
            } catch (e: Exception) {
                Toast.makeText(context, "Cannot share to ${target.name}", Toast.LENGTH_SHORT).show()
            }
        }
        context.startActivity(Intent.createChooser(sendIntent, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        return true
    }
}
