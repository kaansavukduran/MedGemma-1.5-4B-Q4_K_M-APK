package tr.saglikdostum

import java.nio.file.Files
import java.util.UUID
import javax.crypto.KeyGenerator
import org.junit.Assert.*
import org.junit.Test

class ChatTest {
    @Test fun partialWordsAndRole() {
        assertEquals("",Answers.partial("Sağlık Dost",2))
        assertEquals("Merhaba,",Answers.partial("Sağlık Dostum: Merhaba, na",2))
        assertEquals("Merhaba, nasıl",Answers.partial("Merhaba, nasıl yar",2))
        assertEquals("",Answers.partial("Bu ilacı kullanın.",2))
        assertEquals("Merhaba.",Answers.clean("**Sağlık Dostum:** Merhaba.",2))
        assertEquals("İyi geceler.",Answers.partial("İyi geceler. Yeni bir",1))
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
