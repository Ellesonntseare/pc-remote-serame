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
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.Toast

class KeyboardSettingsActivity : Activity() {

    private lateinit var prefs: Prefs
    private lateinit var col: LinearLayout

    private fun dp(n: Int) = (n * resources.displayMetrics.density).toInt()

    private var screen="test"
    private var initial="test"
    private var sample="I’m on my wa"
    private var sampleImage:File?=null
    private val options by lazy { getSharedPreferences("serame_sync",MODE_PRIVATE) }
    private val imm get()=getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
    private val syncOn get()=options.getBoolean("send",true) || options.getBoolean("receive",true)

    companion object {
        private var active=java.lang.ref.WeakReference<KeyboardSettingsActivity>(null)
        internal fun attachToTest(image:File):Boolean {
            val target=active.get() ?: return false
            if(target.screen!="test" || !target.hasWindowFocus())return false
            target.sampleImage=image
            target.showAttachment()
            return true
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs=Prefs(this)
        DeviceCompanion.initialize(this)
        connection=TextView(this)
        backupStatus=TextView(this)
        initial=intent.getStringExtra("screen")?.takeIf {it in listOf("settings","hub","edit")} ?: "test"
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        draw(savedInstanceState?.getString("page") ?: initial)
        if(intent.getBooleanExtra("microphone",false))requestPermissions(arrayOf(android.Manifest.permission.RECORD_AUDIO),910)
    }

    override fun onSaveInstanceState(outState:Bundle) {
        outState.putString("page",screen)
        super.onSaveInstanceState(outState)
    }

    private fun bg(color:Int,radius:Int=18)=GradientDrawable().apply {
        setColor(color)
        cornerRadius=dp(radius).toFloat()
    }
    private fun label(title:String,size:Int=15,color:Int=C.TEXT)=TextView(this).apply {
        typeface=everydayFont
        text=title; textSize=size.toFloat();setTextColor(color);gravity=Gravity.CENTER_VERTICAL
    }
    private fun icon(id:String,title:String,action:()->Unit)=Glyph(this,id).apply {
        layoutParams=LinearLayout.LayoutParams(dp(42),dp(42))
        setTextColor(C.TEXT_DIM)
        contentDescription=title
        setOnClickListener {action()}
    }
    private fun row(height:Int=50,top:Int=0)=LinearLayout(this).apply {
        gravity=Gravity.CENTER_VERTICAL
        col.addView(this,LinearLayout.LayoutParams(-1,dp(height)).apply {topMargin=dp(top)})
    }
    private fun action(row:LinearLayout,title:String,id:String="",primary:Boolean=false,click:()->Unit) {
        val color=if(primary)C.ACCENT_TEXT else C.FUNCTION
        val button=LinearLayout(this).apply {
            gravity=Gravity.CENTER
            background=bg(if(primary)C.ACCENT else C.SPECIAL,24)
            if(id.isNotEmpty())addView(Glyph(context,id,20).apply {setTextColor(color)},dp(28),dp(28))
            addView(label(title,15,color))
            setOnClickListener {click()}
        }
        row.addView(button,LinearLayout.LayoutParams(0,dp(44),1f).apply {if(row.childCount>0)marginStart=dp(8)})
    }
    private fun card(id:String,title:String,description:String,button:String="",click:()->Unit):TextView {
        val box=row(71)
        box.background=bg(C.BG)
        box.setPadding(dp(12),0,dp(10),0)
        box.addView(Glyph(this,id,24).apply {setTextColor(C.ACCENT)},dp(26),dp(34))
        val stack=LinearLayout(this).apply {orientation=LinearLayout.VERTICAL;setPadding(dp(10),0,0,0)}
        stack.addView(label(title,16),-1,dp(24))
        val detail=label(description,13,C.TEXT_DIM)
        stack.addView(detail,-1,dp(22))
        box.addView(stack,LinearLayout.LayoutParams(0,-2,1f))
        if(button.isEmpty())box.addView(Glyph(this,"chevron-right",18),dp(24),dp(30))
        else box.addView(label(button,14,C.ACCENT))
        box.setOnClickListener {click()}
        return detail
    }

    override fun onBackPressed() {
        when {
            screen==initial -> finish()
            screen=="hub" || screen=="edit" -> draw("settings")
            else -> draw(initial)
        }
    }

    private fun draw(which:String, panel:String="test") {
        if(::col.isInitialized && which!="test")imm.hideSoftInputFromWindow(col.windowToken,0)
        screen=which
        C.theme(prefs.light)
        window.statusBarColor=C.PAPER
        window.navigationBarColor=C.PAPER
        window.setBackgroundDrawable(bg(C.PAPER,0))
        androidx.core.view.WindowCompat.getInsetsController(window,window.decorView).apply {
            isAppearanceLightStatusBars=prefs.light
            isAppearanceLightNavigationBars=prefs.light
        }
        col=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL
            isFocusableInTouchMode=true
            setPadding(dp(18),0,dp(18),dp(18))
        }
        val host=ScrollView(this).apply {
            setBackgroundColor(C.PAPER)
            isFillViewport=true
            addView(col)
            ViewCompat.setOnApplyWindowInsetsListener(this){v,insets->
                val bars=insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime())
                v.setPadding(bars.left,bars.top,bars.right,bars.bottom)
                insets
            }
        }
        setContentView(host)
        col.requestFocus()
        if(screen=="test"){test(panel);return}
        val header=row(64)
        header.addView(icon("arrow-left","Back"){onBackPressed()})
        header.addView(label(when(which) {
            "hub" -> "Elleson Hub"
            "edit" -> "Text shortcuts"
            else -> "Keyboard settings"
        },19))
        when(which) {
            "hub" -> hub()
            "edit" -> editShortcuts()
            else -> preferences()
        }
    }

    private lateinit var attachment:LinearLayout
    private fun showAttachment() {
        attachment.removeAllViews()
        val image=sampleImage
        attachment.visibility=if(image!=null)View.VISIBLE else View.GONE
        if(image==null)return
        val thumbnail=android.widget.ImageView(this).apply {
            scaleType=android.widget.ImageView.ScaleType.CENTER_CROP
            clipToOutline=true
            background=bg(C.SHEET,10)
        }
        attachment.addView(thumbnail,dp(94),dp(50))
        attachment.addView(label("   Screenshot",14),LinearLayout.LayoutParams(0,-1,1f))
        attachment.addView(icon("x","Remove screenshot"){sampleImage=null;showAttachment()})
        Thread {
            val opts=android.graphics.BitmapFactory.Options().apply {inJustDecodeBounds=true}
            android.graphics.BitmapFactory.decodeFile(image.path,opts)
            opts.inJustDecodeBounds=false
            while(maxOf(opts.outWidth,opts.outHeight)/opts.inSampleSize.coerceAtLeast(1)>640)
                opts.inSampleSize=opts.inSampleSize.coerceAtLeast(1)*2
            val bitmap=android.graphics.BitmapFactory.decodeFile(image.path,opts)
            runOnUiThread {if(!isDestroyed)thumbnail.setImageBitmap(bitmap)}
        }.start()
    }

    private fun test(panel:String) {
        val header=row(66)
        header.addView(Glyph(this,"keyboard",20).apply {background=bg(C.SPECIAL,12)},dp(35),dp(35))
        header.addView(label("  Typing test",17),LinearLayout.LayoutParams(0,-1,1f))
        if(DeviceCompanion.connected && options.getBoolean("send",true)){
            header.addView(icon("copy","Copy to PC"){
                val clip=getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager
                val picture=sampleImage
                if(picture!=null && options.getBoolean("images",true)) {
                    val uri=androidx.core.content.FileProvider.getUriForFile(this,"$packageName.clipfiles",picture)
                    clip.setPrimaryClip(android.content.ClipData.newUri(contentResolver,"Screenshot",uri))
                } else if(sample.isNotBlank())clip.setPrimaryClip(android.content.ClipData.newPlainText("Typing test",sample))
                DeviceCompanion.captureClipboard()
            })
        }
        header.addView(icon(if(prefs.light)"moon" else "sun","Theme"){prefs.light=!prefs.light;draw("test")})
        header.addView(icon("settings","Keyboard settings"){draw("settings")})
        val line=row(65)
        line.gravity=Gravity.TOP
        val editor=EditText(this).apply {
            typeface=everydayFont
            if(android.os.Build.VERSION.SDK_INT>=29)textCursorDrawable=bg(C.ACCENT,1).apply {setSize(dp(2),dp(25))}
            hint="Try typing here"
            importantForAutofill=View.IMPORTANT_FOR_AUTOFILL_NO
            inputType=InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            privateImeOptions="serame."+panel
            background=null
            setPadding(dp(3),dp(5),0,0)
            gravity=Gravity.TOP
            setTextColor(C.TEXT)
            setHintTextColor(C.TEXT_DIM)
            textSize=22f
            maxLines=2
            setText(sample)
            setSelection(length())
            addTextChangedListener(object:TextWatcher {
                override fun beforeTextChanged(s:CharSequence?,a:Int,b:Int,d:Int){}
                override fun onTextChanged(s:CharSequence?,a:Int,b:Int,d:Int){}
                override fun afterTextChanged(s:Editable?){sample=s.toString()}
            })
        }
        line.addView(editor,LinearLayout.LayoutParams(0,-1,1f))
        line.addView(icon("circle-x","Clear"){editor.text.clear();editor.requestFocus();imm.showSoftInput(editor,0)})
        attachment=row(56)
        showAttachment()
        if(DeviceCompanion.defaultKeyboard()) {
            editor.requestFocus()
            editor.postDelayed({if(editor.isAttachedToWindow && editor.isFocused)imm.showSoftInput(editor,0)},180)
        } else {
            button("Enable keyboard"){startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))}
            button("Choose keyboard"){imm.showInputMethodPicker()}
        }
    }

    private fun preferences() {
        card("monitor-smartphone","Elleson Hub",
            (if(DeviceCompanion.connected)"Linked" else "Connect PC")+" · Clipboard and backups"){draw("hub")}
        val links=row(44,10)
        action(links,"Clipboard","clipboard"){draw("test","clips")}
        action(links,"Shortcuts","zap"){draw("test","quick")}
        text("Typing and layout",14f,C.ACCENT,16)
        choice("Phone vibration",listOf("System tap","Off"),if(prefs.vibration==0)1 else 0) {
            prefs.vibration=if(it==0)1 else 0
        }
        toggle("Letter pop-ups",prefs.preview){prefs.preview=it}
        toggle("Number row",prefs.showNumberRow){prefs.showNumberRow=it}
        toggle("Key backgrounds",prefs.borders){prefs.borders=it}
        val height=row()
        val title=label("Row height · ${prefs.keyHeight+6}")
        height.addView(title,LinearLayout.LayoutParams(0,-1,1f))
        val slider=SeekBar(this).apply {
            max=12
            progress=(prefs.keyHeight-42).coerceIn(0,12)
            thumbTintList=android.content.res.ColorStateList.valueOf(C.ACCENT)
            progressTintList=thumbTintList
            contentDescription="Row height"
            setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
                override fun onProgressChanged(sb:SeekBar?,p:Int,fromUser:Boolean) {
                    if(fromUser){prefs.keyHeight=p+42;title.text="Row height · ${p+48}"}
                }
                override fun onStartTrackingTouch(sb:SeekBar?){}
                override fun onStopTrackingTouch(sb:SeekBar?){}
            })
        }
        height.addView(slider,dp(168),-1)
        text("More options",14f,C.ACCENT,28)
        toggle("Dark theme",!prefs.light){prefs.light=!it;draw("settings")}
        toggle("Word suggestions",prefs.suggestions){
            prefs.suggestions=it
            if (!it) SerameKeyboardService.instance?.clearRecentEntries()
        }
        toggle("Recent words and numbers",prefs.showRecent){
            prefs.showRecent=it
            if (!it) SerameKeyboardService.instance?.clearRecentEntries()
        }
        toggle("Learn my frequently typed words",prefs.learnWords){
            prefs.learnWords=it
            if (!it) SerameKeyboardService.instance?.clearRecentEntries()
        }
        toggle("Key sounds",prefs.sound){prefs.sound=it}
        toggle("Auto-capitalize",prefs.autoCap){prefs.autoCap=it}
        button("Edit text shortcuts"){draw("edit")}
        button("Enable voice dictation"){requestPermissions(arrayOf(android.Manifest.permission.RECORD_AUDIO),910)}
        button("Clear recent words and numbers"){SerameKeyboardService.instance?.clearRecentEntries()}
        button("Clear learned words"){prefs.learnedWords="";SerameKeyboardService.instance?.clearRecentEntries()}
        button("Clear local clipboard and queue"){
            AlertDialog.Builder(this).setTitle("Clear all saved clips and queued items?")
                .setMessage("PC backups will stay on your PC.")
                .setNegativeButton("Cancel",null).setPositiveButton("Clear"){_,_->
                    prefs.queue=emptyList()
                    prefs.clips=emptyList()
                    val edit=prefs.sp.edit()
                    prefs.sp.all.keys.filter {it.startsWith("source.")}.forEach {edit.remove(it)}
                    edit.apply()
                    clearClipFiles(this)
                }.show()
        }
    }

    private fun editShortcuts() {
        text("One per line, like omw=on my way",14f,C.TEXT_DIM,4)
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

    }

    private fun openHub() {
        startActivity(Intent(this,za.co.pcremote.controller.MainActivity::class.java))
    }

    private fun hub() {
        val linked=DeviceCompanion.connected && !options.getBoolean("unlinked",false)
        if(!linked){
            val hero=row(72,12)
            hero.gravity=Gravity.CENTER
            hero.addView(Glyph(this,"monitor-smartphone",36).apply {
                background=bg(C.SPECIAL,24);setTextColor(C.ACCENT)
            },dp(68),dp(68))
            text("Connect this phone",23f,C.TEXT,14).gravity=Gravity.CENTER
            text("Use your Elleson Hub account to link Serame to this PC.",15f,C.TEXT_DIM,8).gravity=Gravity.CENTER
            connection=text(DeviceCompanion.state,14f,C.ACCENT,24)
            text("Copy text and screenshots both ways",15f,C.TEXT,22)
            text("Back up your entire saved clipboard, settings and shortcuts",15f,C.TEXT,20)
            text("Typing, shortcuts, the paste queue and screenshot scanning work offline. Your PC must be online for sync and backups.",14f,C.TEXT_DIM,18)
            button("Connect to PC"){
                if(!DeviceCompanion.connected)openHub() else {
                    AlertDialog.Builder(this).setTitle("Approve in Elleson Hub")
                        .setMessage("Allow Serame to share clipboard entries with the connected PC and use encrypted backups?")
                        .setNegativeButton("Cancel",null).setPositiveButton("Approve"){_,_->
                            options.edit().putBoolean("unlinked",false).putBoolean("send",true).putBoolean("receive",true).apply()
                            draw("hub")
                        }.show()
                }
            }
            return
        }
        connection=card("monitor","Elleson Hub",DeviceCompanion.state,"Unlink"){
            AlertDialog.Builder(this).setTitle("Unlink this keyboard?")
                .setMessage("Stop sharing and daily backups. Your existing PC backups and Hub login will stay in place.")
                .setNegativeButton("Cancel",null).setPositiveButton("Unlink"){_,_->
                    options.edit().putBoolean("send",false).putBoolean("receive",false).putBoolean("unlinked",true).apply()
                    DailyBackup.disable(this)
                    draw("hub")
                }.show()
        }
        val direction=when {
            !syncOn -> options.getInt("direction",0)
            !options.getBoolean("receive",true) -> 1
            !options.getBoolean("send",true) -> 2
            else -> 0
        }
        fun setSync(on:Boolean,dir:Int) {
            options.edit().putBoolean("send",on && dir!=2).putBoolean("receive",on && dir!=1)
                .putInt("direction",dir).apply()
        }
        toggle("Shared clipboard",syncOn){setSync(it,direction);draw("hub")}
        choice("Direction",listOf("Both ways","To PC","From PC"),direction,syncOn){setSync(true,it);draw("hub")}
        toggle("Sync screenshots",options.getBoolean("images",true),syncOn){options.edit().putBoolean("images",it).apply()}
        text("PC backup",14f,C.ACCENT,12)
        val summary=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL
            background=bg(C.SHEET,16)
            setPadding(dp(14),dp(12),dp(14),dp(12))
        }
        backupStatus=label(options.getString("last","No backup yet").orEmpty())
        summary.addView(backupStatus)
        summary.addView(label("Settings, shortcuts and all saved clips, including screenshots.",13,C.TEXT_DIM))
        col.addView(summary,LinearLayout.LayoutParams(-1,-2).apply {topMargin=dp(10)})
        toggle("Daily when connected",DailyBackup.enabled(this)){
            if(it){draw("hub");backup(false,true)}else {DailyBackup.disable(this);draw("hub")}
        }
        val actions=row(48,18)
        action(actions,"Back up now",primary=true){backup(false)}
        action(actions,"Restore"){backup(true)}
        button("Open Elleson Hub"){openHub()}
    }

    private lateinit var connection: TextView
    private lateinit var backupStatus: TextView
    private var busy=false
    private var stopObserving: (() -> Unit)?=null

    override fun onStart() {
        super.onStart()
        DeviceCompanion.initialize(this)
        active=java.lang.ref.WeakReference(this)
        var online=DeviceCompanion.connected
        stopObserving=DeviceCompanion.observe {
            if(screen=="hub") {
                connection.text=DeviceCompanion.state
                if(online!=DeviceCompanion.connected)draw("hub")
            }
            online=DeviceCompanion.connected
        }
        if(screen=="hub")draw("hub")
    }

    override fun onStop() {
        if(active.get()===this)active.clear()
        stopObserving?.invoke()
        super.onStop()
    }

    private fun backup(restore:Boolean,daily:Boolean=false) {
        if(busy)return
        if(!DeviceCompanion.connected) {
            backupStatus.text="Open Elleson Hub and sign in to your PC first."
            return
        }
        val scope=DeviceCompanion.keyboardScope() ?: return
        val password=EditText(this).apply {
            inputType=InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            importantForAutofill=View.IMPORTANT_FOR_AUTOFILL_NO
            hint="Backup password"
        }
        val dialog=AlertDialog.Builder(this)
            .setTitle(if(restore)"Restore latest backup?" else "Create encrypted backup")
            .setMessage(if(restore)"This replaces your keyboard preferences, saved clips, queue and shortcuts. Enter the password used for the backup."
                else if(daily)"Back up now and daily while connected. Android Keystore protects your saved password on this phone. Use 12 or more characters and keep a separate copy for restore."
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
                        check(DeviceCompanion.keyboardScope()==scope)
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
                                val name=transfer.upload(file)
                                if(daily)DailyBackup.enable(applicationContext,scope,secret)
                                "Saved to PC transfers · "+name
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
                            if(result!=null && (daily||restore))draw("hub")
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
        bg.cornerRadius = dp(24).toFloat()
        bg.setColor(C.ACCENT)
        t.background = bg
        t.layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(44)
        ).apply { topMargin = dp(12) }
        t.setOnClickListener { onClick() }
        col.addView(t)
    }

    private fun choice(title:String,values:List<String>,value:Int,enabled:Boolean=true,change:(Int)->Unit) {
        val line=row()
        line.addView(label(title),LinearLayout.LayoutParams(0,-1,1f))
        val chip=LinearLayout(this).apply {
            background=bg(C.SHEET,20)
            gravity=Gravity.CENTER
            setPadding(dp(12),0,dp(4),0)
        }
        val current=label(values[value],14)
        chip.addView(current)
        chip.addView(Glyph(this,"chevron-down",16),dp(23),dp(25))
        line.addView(chip,-2,dp(34))
        if(!enabled){line.alpha=.45f;return}
        line.setOnClickListener {
            val menu=android.widget.PopupMenu(this,chip)
            values.forEachIndexed {i,v->menu.menu.add(0,i,i,v)}
            menu.setOnMenuItemClickListener {current.text=values[it.itemId];change(it.itemId);true}
            menu.show()
        }
    }

    private fun toggle(title:String,value:Boolean,enabled:Boolean=true,change:(Boolean)->Unit) {
        val line=row()
        line.addView(label(title),LinearLayout.LayoutParams(0,-1,1f))
        val track=FrameLayout(this)
        val thumb=View(this)
        track.addView(thumb,FrameLayout.LayoutParams(dp(18),dp(18),Gravity.START or Gravity.CENTER_VERTICAL))
        track.setPadding(dp(4),0,dp(4),0)
        line.addView(track,dp(43),dp(26))
        var checked=value
        fun reflect(){
            track.background=bg(if(checked)C.ACCENT else C.TEXT_DIM,16)
            thumb.background=bg(if(checked)C.ACCENT_TEXT else C.PAPER,12)
            thumb.translationX=if(checked)dp(17).toFloat() else 0f
            line.contentDescription=title+if(checked)" on" else " off"
        }
        reflect()
        if(!enabled){line.alpha=.45f;return}
        line.setOnClickListener {checked=!checked;reflect();change(checked)}
    }
}

