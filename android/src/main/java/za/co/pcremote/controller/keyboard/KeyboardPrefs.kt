package za.co.pcremote.controller.keyboard

import android.content.Context
import org.json.JSONArray

object C {
    private var light = false
    fun theme(useLight: Boolean) { light = useLight }
    private fun tone(day: Long, night: Long) = (if (light) day else night).toInt()
    val PAPER get() = tone(0xFFFCFDFB,0xFF161A19)
    val FUNCTION get() = tone(0xFF163D31,0xFFD5F6E6)
    val SHEET get() = tone(0xFFEFF5F1,0xFF29332E)
    val RULE get() = tone(0xFFBFCEC6,0xFF43544B)
    val NUMBER get() = tone(0xFFF5F8F6,0xFF303835)
    val BG get() = tone(0xFFE2EBE6,0xFF202724)
    val BAR get() = tone(0xFFD9E7DF,0xFF29332E)
    val KEY get() = tone(0xFFFFFFFF,0xFF37403D)
    val KEY_DOWN get() = tone(0xFFA1E4C5,0xFF538F75)
    val SPECIAL get() = tone(0xFFC5DBD0,0xFF364E44)
    val ACCENT get() = tone(0xFF12694F,0xFF92E4BF)
    val ACCENT_DOWN get() = tone(0xFF185A43,0xFF6CCE9E)
    val TEXT get() = tone(0xFF17221E,0xFFF1F6F3)
    val TEXT_DIM get() = tone(0xFF50645B,0xFFB1C4BA)
    val ACCENT_TEXT get() = tone(0xFFFFFFFF,0xFF003826)
}

class Prefs(context: Context) {
    internal val sp = context.applicationContext
        .getSharedPreferences("serame_prefs", Context.MODE_PRIVATE)

    var keyHeight: Int
        get() = sp.getInt("keyHeight", 48)
        set(v) { sp.edit().putInt("keyHeight", v).apply() }

    var light: Boolean
        get() = sp.getBoolean("light", true)
        set(v) { sp.edit().putBoolean("light", v).apply() }
    var borders: Boolean
        get() = sp.getBoolean("borders", true)
        set(v) { sp.edit().putBoolean("borders",v).apply() }
    var preview: Boolean
        get() = sp.getBoolean("preview", false)
        set(v) { sp.edit().putBoolean("preview", v).apply() }
    var queue: List<String>
        get() = runCatching {
            val a = JSONArray(sp.getString("queue","[]"))
            List(a.length()) { a.getString(it) }.filter { !it.startsWith(IMG_PREFIX) || isImageClip(it) }
        }.getOrDefault(emptyList())
        set(v) { sp.edit().putString("queue", JSONArray(v).toString()).apply() }

    // Preserve the user's off/on preference; Android chooses the tap for this device.
    var vibration: Int
        get() = sp.getInt("vibration", 1)
        set(v) { sp.edit().putInt("vibration", v).apply() }

    var sound: Boolean
        get() = sp.getBoolean("sound", false)
        set(v) { sp.edit().putBoolean("sound", v).apply() }

    var autoCap: Boolean
        get() = sp.getBoolean("autoCap", true)
        set(v) { sp.edit().putBoolean("autoCap", v).apply() }

    var suggestions: Boolean
        get() = sp.getBoolean("suggestions", true)
        set(v) { sp.edit().putBoolean("suggestions", v).apply() }
    var showRecent: Boolean
        get() = sp.getBoolean("showRecent", true)
        set(v) { sp.edit().putBoolean("showRecent", v).apply() }
    var learnWords: Boolean
        get() = sp.getBoolean("learnWords", true)
        set(v) { sp.edit().putBoolean("learnWords", v).apply() }
    var learnedWords: String
        get() = sp.getString("learnedWords", "").orEmpty()
        set(v) { sp.edit().putString("learnedWords", v).apply() }

    var showNumberRow: Boolean
        get() = sp.getBoolean("showNumberRow", true)
        set(v) { sp.edit().putBoolean("showNumberRow", v).apply() }

    // 0 off, 1 left, 2 right
    var oneHanded: Int
        get() = sp.getInt("oneHanded", 0)
        set(v) { sp.edit().putInt("oneHanded", v).apply() }

    var shortcuts: String
        get() = sp.getString("shortcuts", "omw=on my way\nbrb=be right back\nidk=I don't know") ?: ""
        set(v) { sp.edit().putString("shortcuts", v).apply() }

    var clips: List<String>
        get() = try {
            val a = JSONArray(sp.getString("clips", "[]"))
            List(a.length()) { a.getString(it) }
        } catch (e: Exception) {
            emptyList()
        }
        set(v) { sp.edit().putString("clips", JSONArray(v).toString()).apply() }
}

// Image clips are stored in the clip list as IMG_PREFIX + file name.
const val IMG_PREFIX = "\u0001IMG:"

private val clipName = Regex("[a-f0-9]{32,64}[.](png|jpg|gif|webp)")
fun isImageClip(s: String) = s.startsWith(IMG_PREFIX) && clipName.matches(s.removePrefix(IMG_PREFIX))

fun imageNameOf(s: String) = s.removePrefix(IMG_PREFIX)

fun clearClipFiles(context: Context) {
    java.io.File(context.filesDir, "clips").listFiles()?.forEach { if(!za.co.pcremote.controller.DeviceCompanion.ownsClipboardFile(it.name))it.delete() }
}

