package tr.saglikdostum

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.*
import java.security.KeyStore
import java.util.UUID
import javax.crypto.*
import javax.crypto.spec.GCMParameterSpec

data class Turn(val time:Long, val question:String, val answer:String)
data class Chat(val id:String, val turns:List<Turn>)

private fun deviceKey():SecretKey {
    val alias="saglikdostum.chats.v1"
    val store=KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
    (store.getKey(alias,null) as? SecretKey)?.let { return it }
    val params=KeyGenParameterSpec.Builder(alias,KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
        .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
        .setKeySize(256).build()
    return KeyGenerator.getInstance("AES","AndroidKeyStore").apply { init(params) }.generateKey()
}

/** One atomic, authenticated file per completed turn. No microphone recordings or drafts. */
internal class Chats(private val dir:File, key:()->SecretKey=::deviceKey) {
    private val secret by lazy(key)
    private fun cipher()=Cipher.getInstance("AES/GCM/NoPadding")
    fun append(id:String,turn:Turn) {
        val folder=File(dir,UUID.fromString(id).toString())
        check(folder.isDirectory || folder.mkdirs())
        val name=UUID.randomUUID().toString()+".msg"
        val cipher=cipher().apply {
            init(Cipher.ENCRYPT_MODE,secret)
            updateAAD((id+name).toByteArray())
        }
        val serialized=ByteArrayOutputStream()
        DataOutputStream(serialized).use {
            it.writeLong(turn.time)
            it.writeUTF(turn.question)
            it.writeUTF(turn.answer)
        }
        val tmp=File(folder,"pending")
        try {
            tmp.outputStream().use {
                check(cipher.iv.size==12)
                it.write(cipher.iv)
                it.write(cipher.doFinal(serialized.toByteArray()))
                it.fd.sync()
            }
            check(tmp.renameTo(File(folder,name)))
        } finally { tmp.delete() }
    }

    private fun read(file:File):Turn {
        val bytes=file.readBytes()
        val cipher=cipher().apply {
            init(Cipher.DECRYPT_MODE,secret,GCMParameterSpec(128,bytes,0,12))
            updateAAD((file.parentFile!!.name+file.name).toByteArray())
        }
        val plain=cipher.doFinal(bytes,12,bytes.size-12)
        return try {
            DataInputStream(plain.inputStream()).use { Turn(it.readLong(),it.readUTF(),it.readUTF()) }
        } finally { plain.fill(0) }
    }
    fun all(onError:()->Unit):List<Chat> {
        if(!dir.exists()) return emptyList()
        return checkNotNull(dir.listFiles()).filter { it.isDirectory }.mapNotNull { folder ->
            val turns=checkNotNull(folder.listFiles()).filter { it.extension=="msg" }.mapNotNull {
                try { read(it) } catch(_:Exception) { onError(); null }
            }.sortedBy { it.time }
            if(turns.isEmpty()) null else Chat(folder.name,turns)
        }.sortedByDescending { it.turns.last().time }
    }
    fun delete(id:String) {
        check(File(dir,UUID.fromString(id).toString()).deleteRecursively())
    }
    fun clear() { check(!dir.exists() || dir.deleteRecursively()) }
}
