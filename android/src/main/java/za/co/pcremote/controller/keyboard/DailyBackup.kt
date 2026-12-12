package za.co.pcremote.controller.keyboard

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.io.File
import java.security.KeyStore
import java.util.concurrent.atomic.AtomicBoolean
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import za.co.pcremote.controller.DeviceCompanion

/** Opt-in only. Uses the current authenticated Hub connection, including its account binding. */
internal object DailyBackup {
    private const val alias="SerameDailyBackup"
    private val busy=AtomicBoolean()
    private fun prefs(context:Context)=context.getSharedPreferences("serame_sync",Context.MODE_PRIVATE)
    private fun store()=KeyStore.getInstance("AndroidKeyStore").apply {load(null)}
    private fun key():SecretKey {
        (store().getKey(alias,null) as? SecretKey)?.let {return it}
        val generator=KeyGenerator.getInstance("AES","AndroidKeyStore")
        generator.init(KeyGenParameterSpec.Builder(alias,KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256).build())
        return generator.generateKey()
    }
    fun enabled(context:Context)=prefs(context).getString("dailyScope","")==DeviceCompanion.keyboardScope()
    fun disable(context:Context) {
        prefs(context).edit().remove("dailyScope").remove("dailyKey").remove("lastDaily").apply()
        Thread {runCatching {store().deleteEntry(alias)}}.start()
    }
    fun enable(context:Context,scope:String,password:CharArray) {
        check(DeviceCompanion.keyboardScope()==scope)
        val cipher=Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE,key())
        cipher.updateAAD(scope.toByteArray())
        val encoded=Charsets.UTF_8.encode(java.nio.CharBuffer.wrap(password))
        val input=ByteArray(encoded.remaining()).also {encoded.get(it)}
        val encrypted=try {cipher.iv+cipher.doFinal(input)} finally {input.fill(0)}
        check(DeviceCompanion.keyboardScope()==scope)
        prefs(context).edit().putString("dailyScope",scope)
            .putString("dailyKey",Base64.encodeToString(encrypted,Base64.NO_WRAP))
            .putLong("lastDaily",System.currentTimeMillis()).apply()
    }
    fun checkDue(context:Context) {
        val options=prefs(context)
        val scope=options.getString("dailyScope",null) ?: return
        if(!DeviceCompanion.connected || scope!=DeviceCompanion.keyboardScope())return
        if(System.currentTimeMillis()-options.getLong("lastDaily",0)<86400000L || !busy.compareAndSet(false,true))return
        Thread {
            try {
                val transfer=DeviceCompanion.keyboardTransfer()
                check(DeviceCompanion.keyboardScope()==scope)
                val bytes=Base64.decode(options.getString("dailyKey",""),Base64.NO_WRAP)
                val cipher=Cipher.getInstance("AES/GCM/NoPadding")
                cipher.init(Cipher.DECRYPT_MODE,key(),GCMParameterSpec(128,bytes,0,12))
                cipher.updateAAD(scope.toByteArray())
                val raw=cipher.doFinal(bytes,12,bytes.size-12)
                val decoded=Charsets.UTF_8.decode(java.nio.ByteBuffer.wrap(raw))
                raw.fill(0)
                val password=CharArray(decoded.remaining()).also {decoded.get(it)}
                try {
                    val file=File.createTempFile("Serame-",".skb",context.cacheDir)
                    try {
                        KeyboardBackup(context).write(file,password)
                        check(enabled(context) && DeviceCompanion.keyboardScope()==scope)
                        val name=transfer.upload(file)
                        options.edit().putLong("lastDaily",System.currentTimeMillis())
                            .putString("last","Saved to PC transfers · "+name).apply()
                    } finally {file.delete()}
                } finally {password.fill(' ')}
            } catch(_:Exception) {
                options.edit().putString("last","Daily backup paused. Check the PC connection or set up daily backup again.").apply()
            } finally {busy.set(false)}
        }.start()
    }
}
