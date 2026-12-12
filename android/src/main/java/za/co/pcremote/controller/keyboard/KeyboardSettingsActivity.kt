package za.co.pcremote.controller.keyboard

import android.app.Activity
import android.app.AlertDialog
import android.view.WindowManager
import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import za.co.pcremote.controller.DeviceCompanion
import java.io.File
import android.content.Intent
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.util.TypedValue
import android.view.Gravity
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

class KeyboardSettingsActivity : Activity() {

    private lateinit var prefs: Prefs
    private lateinit var col: LinearLayout

    private fun dp(n: Int) = (n * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        DeviceCompanion.initialize(this)
        C.theme(prefs.light)
        window.statusBarColor=C.BG
        window.navigationBarColor=C.BG
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN or WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)

        col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            isFocusableInTouchMode=true
            setPadding(dp(20), dp(28), dp(20), dp(48))
        }

        text("SERAME   /   EVERYDAY", 13f, C.ACCENT, 0)
        text("Keyboard", 30f, C.TEXT, 4)
        text(if(DeviceCompanion.defaultKeyboard()) "Active on this phone" else "Choose Elleson Keyboard to start typing.", 15f, C.TEXT_DIM, 6)
        if (!DeviceCompanion.defaultKeyboard()) button("Enable keyboard") {
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        }
        if (!DeviceCompanion.defaultKeyboard()) button("Choose keyboard") {
            val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
            imm.showInputMethodPicker()
        }

        if(intent.getBooleanExtra("microphone",false))requestPermissions(arrayOf(android.Manifest.permission.RECORD_AUDIO),910)

        col.addView(EditText(this).apply {
            hint = "Try typing here"
            setPadding(dp(16),dp(12),dp(16),dp(12))
            minLines=2
            maxLines=4
            background=GradientDrawable().apply{setColor(C.KEY);cornerRadius=dp(14).toFloat()}
            importantForAutofill=View.IMPORTANT_FOR_AUTOFILL_NO
            inputType=InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            setTextColor(C.TEXT)
            setHintTextColor(C.TEXT_DIM)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(16) }
        })

        text("Everyday", 20f, C.TEXT, 22)
        toggle("Light theme",prefs.light){prefs.light=it;recreate()}
        toggle("System keyboard tap",prefs.vibration!=0){prefs.vibration=if(it) 1 else 0}
        toggle("Letter previews",prefs.preview){prefs.preview=it}
        text("Use ⚡ for shortcuts. Tap + beside clips to queue them, then ▸ to paste in order. Slide across the spacebar to move the cursor.",14f,C.TEXT_DIM,12)
        toggle("Show word suggestions", prefs.suggestions) { prefs.suggestions = it }
        toggle("Learn my frequently typed words", prefs.learnWords) { prefs.learnWords = it }
        button("Clear learned words") {
            prefs.learnedWords = ""
            Toast.makeText(this, "Learned words cleared", Toast.LENGTH_SHORT).show()
        }

        val heightLabel = text("Key height: ${prefs.keyHeight}", 15f, C.TEXT, 12)
        seek(26, prefs.keyHeight - 38) {
            prefs.keyHeight = it + 38
            heightLabel.text = "Key height: ${it + 38}"
        }

        toggle("Key sounds", prefs.sound) { prefs.sound = it }
        toggle("Auto-capitalize", prefs.autoCap) { prefs.autoCap = it }
        toggle("Show number row", prefs.showNumberRow) { prefs.showNumberRow = it }

        button("Enable voice dictation") { requestPermissions(arrayOf(android.Manifest.permission.RECORD_AUDIO),910) }
        text("Text shortcuts",20f,C.TEXT,26)
        text("One per line, like omw=on my way",14f,C.TEXT_DIM,5)
        col.addView(EditText(this).apply {
            setText(prefs.shortcuts)
            setTextColor(C.TEXT)
            setHintTextColor(C.TEXT_DIM)
            hint = "omw=on my way"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            minLines = 4
            gravity = Gravity.TOP
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, d: Int) {}
                override fun onTextChanged(s: CharSequence?, a: Int, b: Int, d: Int) {}
                override fun afterTextChanged(s: Editable?) {
                    prefs.shortcuts = s?.toString() ?: ""
                }
            })
        })

        text("Elleson Hub",20f,C.TEXT,24)
        connection=text(DeviceCompanion.state,14f,C.TEXT_DIM,6)
        text("Sign in through Hub to share clips away from home. Your PC must be online. Typing, shortcuts, the queue and screenshot scanning work offline.",14f,C.TEXT_DIM,8)
        button("Open Elleson Hub") {
            startActivity(Intent(this,za.co.pcremote.controller.MainActivity::class.java))
        }
        val options=getSharedPreferences("serame_sync",MODE_PRIVATE)
        for((key,title) in listOf("send" to "Send copied items to PC","receive" to "Receive copied items from PC","images" to "Include screenshots in sync")) {
            toggle(title,options.getBoolean(key,true)){options.edit().putBoolean(key,it).apply()}
        }
        text("Encrypted PC backup",20f,C.TEXT,24)
        text("Includes settings, shortcuts, learned words, queued items and all saved clipboard history, including images. Keep the backup password for restore.",14f,C.TEXT_DIM,8)
        button("Back up to PC"){backup(false)}
        button("Restore latest PC backup"){backup(true)}
        backupStatus=text(options.getString("last","No backup made on this phone.").orEmpty(),14f,C.TEXT_DIM,8)
        button("Clear local clipboard and queue") {
            AlertDialog.Builder(this).setTitle("Clear all saved clips and queued items?")
                .setMessage("PC backups will stay on your PC.")
                .setNegativeButton("Cancel",null).setPositiveButton("Clear"){_,_->
                    prefs.queue=emptyList()
                    prefs.clips=emptyList()
                    clearClipFiles(this)
                }.show()
        }
        col.requestFocus()
        setContentView(ScrollView(this).apply {
            setBackgroundColor(C.BG)
            addView(col)
            ViewCompat.setOnApplyWindowInsetsListener(this){v,insets->
                val bars=insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime())
                v.setPadding(bars.left,bars.top,bars.right,bars.bottom)
                insets
            }
        })
    }

    private lateinit var connection: TextView
    private lateinit var backupStatus: TextView
    private var busy=false
    private var stopObserving: (() -> Unit)?=null

    override fun onStart() {
        super.onStart()
        DeviceCompanion.initialize(this)
        connection.text=DeviceCompanion.state
        stopObserving=DeviceCompanion.observe { connection.text=DeviceCompanion.state }
    }

    override fun onStop() {
        stopObserving?.invoke()
        super.onStop()
    }

    private fun backup(restore:Boolean) {
        if(busy)return
        if(!DeviceCompanion.connected) {
            backupStatus.text="Open Elleson Hub and sign in to your PC first."
            return
        }
        val password=EditText(this).apply {
            inputType=InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            importantForAutofill=View.IMPORTANT_FOR_AUTOFILL_NO
            hint="Backup password"
        }
        val dialog=AlertDialog.Builder(this)
            .setTitle(if(restore)"Restore latest backup?" else "Create encrypted backup")
            .setMessage(if(restore)"This replaces your keyboard preferences, saved clips, queue and shortcuts. Enter the password used for the backup."
                else "Use at least 12 characters. The password is not stored or sent to your PC.")
            .setView(password).setNegativeButton("Cancel",null)
            .setPositiveButton(if(restore)"Restore" else "Back up"){_,_->
                val secret=password.text.toString().toCharArray()
                password.text.clear()
                if(secret.size<12) {
                    secret.fill(' ')
                    backupStatus.text="Use at least 12 characters."
                    return@setPositiveButton
                }
                busy=true
                backupStatus.text=if(restore)"Checking PC backup…" else "Encrypting and uploading…"
                Thread {
                    val outcome=runCatching {
                        val transfer=DeviceCompanion.keyboardTransfer()
                        val archive=KeyboardBackup(applicationContext)
                        val file=File.createTempFile("Serame-",".skb",cacheDir)
                        try {
                            if(restore) {
                                val name=transfer.latest()
                                transfer.download(name,file)
                                archive.restore(file,secret)
                                "Restored $name"
                            } else {
                                archive.write(file,secret)
                                "Saved to PC transfers · "+transfer.upload(file)
                            }
                        } finally { file.delete() }
                    }
                    secret.fill(' ')
                    runOnUiThread {
                        busy=false
                        val result=outcome.getOrNull()
                        if(result!=null)getSharedPreferences("serame_sync",MODE_PRIVATE).edit().putString("last",result).apply()
                        if(!isDestroyed && !isFinishing) {
                            backupStatus.text=result ?: if(restore)"Restore failed. Check your password, backup and Hub connection." else "Backup failed. Check your connection, saved images and free space."
                            if(result!=null && restore)recreate()
                        }
                    }
                }.start()
            }.create()
        dialog.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        dialog.show()
    }

    private fun text(label: String, size: Float, color: Int, topDp: Int): TextView {
        val t = TextView(this)
        t.text = label
        t.setTextColor(color)
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, size)
        t.layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(topDp) }
        col.addView(t)
        return t
    }

    private fun button(label: String, onClick: () -> Unit) {
        val t = TextView(this)
        t.text = label
        t.gravity = Gravity.CENTER
        t.setTextColor(C.ACCENT_TEXT)
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
        val bg = GradientDrawable()
        bg.cornerRadius = dp(12).toFloat()
        bg.setColor(C.ACCENT)
        t.background = bg
        t.layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(52)
        ).apply { topMargin = dp(12) }
        t.setOnClickListener { onClick() }
        col.addView(t)
    }

    private fun toggle(label: String, value: Boolean, onChange: (Boolean) -> Unit) {
        val s = Switch(this)
        s.text = label
        s.setTextColor(C.TEXT)
        s.isChecked = value
        s.setOnCheckedChangeListener { _, on -> onChange(on) }
        s.layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(16) }
        col.addView(s)
    }

    private fun seek(max: Int, value: Int, onChange: (Int) -> Unit) {
        val s = SeekBar(this)
        s.max = max
        s.progress = value
        s.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                onChange(p)
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })
        col.addView(s)
    }
}

