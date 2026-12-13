package tr.saglikdostum

import java.nio.file.Files
import java.util.UUID
import javax.crypto.KeyGenerator
import org.junit.Assert.*
import org.junit.Test

class ChatTest {
    @Test fun partialWordsAndRole() {
        assertEquals("",Answers.partial("Sağlık Dost"))
        assertEquals("Merhaba,",Answers.partial("Sağlık Dostum: Merhaba, na"))
        assertEquals("Merhaba, nasıl",Answers.partial("Merhaba, nasıl yar"))
        assertEquals("Bu ilacı kullanın.",Answers.partial("Bu ilacı kullanın."))
        assertEquals("Merhaba.",Answers.clean("Sağlık Dostum: Merhaba."))
        assertEquals("İyi geceler. Yeni",Answers.partial("İyi geceler. Yeni bir"))
    }
    @Test fun noteIsEncryptedAndRemovable() {
        val folder=Files.createTempDirectory("memory").toFile()
        val key=KeyGenerator.getInstance("AES").generateKey()
        val file=java.io.File(folder,"note")
        fun open()=Memory(file) { key }
        try {
            assertEquals("",open().load())
            open().save("Kaan diye hitap et")
            assertFalse(file.readText().contains("Kaan"))
            assertEquals("Kaan diye hitap et",open().load())
            open().save("")
            assertFalse(file.exists())
        } finally { folder.deleteRecursively() }
    }
    @Test fun storageSurvivesRestartAndRejectsTampering() {
        val folder=Files.createTempDirectory("chats").toFile()
        val key=KeyGenerator.getInstance("AES").generateKey()
        fun open()=Chats(folder) { key }
        val id=UUID.randomUUID().toString()
        val second=UUID.randomUUID().toString()
        val a=Turn(1,"Uyuyamıyorum","İyi geceler.")
        val b=Turn(2,"İkinci soru","Yanıt.")
        try {
            open().append(id,a)
            open().append(second,b)
            open().append(id,b.copy(time=3))
            val rows=open().all { fail() }
            assertEquals(2,rows.size)
            assertEquals(listOf(a,b.copy(time=3)),rows.first().turns)
            open().delete(second)
            val file=folder.walk().first { it.extension=="msg" }
            assertFalse(file.readText().contains("soru"))
            val bytes=file.readBytes()
            bytes[13]=(bytes[13].toInt() xor 1).toByte()
            file.writeBytes(bytes)
            var failed=false
            assertEquals(1,open().all { failed=true }.single().turns.size)
            assertTrue(failed)
            open().clear()
            assertTrue(open().all { fail() }.isEmpty())
        } finally { folder.deleteRecursively() }
    }
}
