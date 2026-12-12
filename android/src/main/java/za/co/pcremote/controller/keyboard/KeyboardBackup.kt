package za.co.pcremote.controller.keyboard

import android.content.Context
import org.json.JSONObject
import java.io.*
import java.nio.ByteBuffer
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/** A new random salt derives a unique key for each archive. Records are authenticated in order. */
internal class KeyboardBackup(context: Context) {
    private val prefs = Prefs(context)
    private val dir = File(context.filesDir,"clips")
    private val settings = listOf("shortcuts","clips","queue","learnedWords")
    private val flags = listOf("light","borders","preview","autoCap","sound","suggestions","learnWords","showNumberRow")
    private val limits = mapOf("vibration" to 0..3,"oneHanded" to 0..2,"keyHeight" to 38..64)
    private fun cipher(password: CharArray, salt: ByteArray): (Int,ByteArray)->ByteArray {
        val spec = PBEKeySpec(password,salt,600000,256)
        val key = try {
            SecretKeySpec(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded,"AES")
        } finally { spec.clearPassword() }
        var record = 0L
        return { mode, bytes ->
            val iv = ByteBuffer.allocate(12).putInt(1).putLong(record++).array()
            Cipher.getInstance("AES/GCM/NoPadding").apply {
                init(mode,key,GCMParameterSpec(128,iv))
            }.doFinal(bytes)
        }
    }
    private fun images(meta: JSONObject): List<String> {
        val result = linkedSetOf<String>()
        for(key in listOf("clips","queue")) {
            val clips = org.json.JSONArray(meta.getString(key))
            require(clips.length()<=50)
            for(i in 0 until clips.length()) {
                val item = clips.getString(i)
                if(item.startsWith(IMG_PREFIX)) {
                    require(isImageClip(item))
                    result.add(imageNameOf(item))
                }
            }
        }
        return result.toList()
    }

    fun write(file: File, password: CharArray) {
        val meta=JSONObject()
        val values=prefs.sp.all
        for(key in settings+flags+limits.keys) if(values.containsKey(key)) meta.put(key,values[key])
        meta.put("shortcuts",prefs.shortcuts)
        meta.put("queue",org.json.JSONArray(prefs.queue).toString())
        meta.put("clips",org.json.JSONArray(prefs.clips).toString())
        val header=meta.toString().toByteArray()
        require(header.size<=16*1024*1024)
        DataOutputStream(file.outputStream().buffered()).use { output ->
            output.writeUTF("Serame-1")
            val salt=ByteArray(32).also { SecureRandom().nextBytes(it) }
            output.write(salt)
            val seal=cipher(password,salt)
            fun put(bytes:ByteArray) {
                val encrypted=seal(Cipher.ENCRYPT_MODE,bytes)
                output.writeInt(encrypted.size)
                output.write(encrypted)
            }
            put(header)
            val buffer=ByteArray(256*1024)
            for(name in images(meta)) {
                val image=File(dir,name)
                check(image.length() in 1..20971520L) { "A saved image is missing. Backup stopped." }
                image.inputStream().use { source ->
                    while(true) {
                        val n=source.read(buffer)
                        if(n<0)break
                        put(buffer.copyOf(n))
                    }
                }
                put(ByteArray(0))
            }
            put("complete".toByteArray())
        }
    }

    fun restore(file: File, password: CharArray) {
        val staged=mutableListOf<Pair<File,File>>()
        try {
            DataInputStream(file.inputStream().buffered()).use { input ->
                require(input.readUTF()=="Serame-1")
                val salt=ByteArray(32).also { input.readFully(it) }
                val open=cipher(password,salt)
                fun read(max: Int): ByteArray {
                    val length=input.readInt()
                    require(length in 16..(max+16))
                    return open(Cipher.DECRYPT_MODE,ByteArray(length).also { input.readFully(it) })
                }
                val meta=JSONObject(String(read(16*1024*1024),Charsets.UTF_8))
                dir.mkdirs()
                for(name in images(meta)) {
                    val target=File(dir,name)
                    val temp=File.createTempFile("restore-", ".part", dir)
                    staged.add(temp to target)
                    var size=0
                    temp.outputStream().use { output ->
                        while(true) {
                            val bytes=read(256*1024)
                            if(bytes.isEmpty())break
                            size+=bytes.size
                            require(size<=20*1024*1024)
                            output.write(bytes)
                        }
                    }
                    require(size>0)
                }
                require(String(read(8),Charsets.UTF_8)=="complete" && input.read()==-1)
                val edit=prefs.sp.edit()
                for(key in settings) if(meta.has(key))edit.putString(key,meta.getString(key)) else edit.remove(key)
                for(key in flags) if(meta.has(key))edit.putBoolean(key,meta.getBoolean(key)) else edit.remove(key)
                for((key,range) in limits) if(meta.has(key))edit.putInt(key,meta.getInt(key).coerceIn(range)) else edit.remove(key)
                for((source,target) in staged) if(!target.exists()) check(source.renameTo(target))
                check(edit.commit())
            }
        } finally { for(pair in staged) pair.first.delete() }
    }
}
