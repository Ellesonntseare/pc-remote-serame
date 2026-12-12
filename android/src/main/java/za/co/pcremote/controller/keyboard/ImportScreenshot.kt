package za.co.pcremote.controller.keyboard

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Toast

/** Only the image selected through the system picker is made available to Serame. */
class ImportScreenshot : Activity() {
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        if (state == null) {
            val picker = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                type = "image/*"
                addCategory(Intent.CATEGORY_OPENABLE)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            runCatching { startActivityForResult(picker, 1) }.onFailure { finish() }
        }
    }

    @Deprecated("System document picker callback")
    override fun onActivityResult(request: Int, result: Int, data: Intent?) {
        super.onActivityResult(request, result, data)
        val uri = data?.data
        if (request == 1 && result == RESULT_OK && uri?.scheme == "content") {
            val keyboard = SerameKeyboardService.instance
            if (keyboard == null) Toast.makeText(this,"Select Serame and try again",Toast.LENGTH_SHORT).show()
            else keyboard.saveImageClip(uri)
        }
        finish()
    }
}
