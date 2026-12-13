package tr.saglikdostum

import org.junit.Assert.*
import org.junit.Test
import java.io.File

class PolicyTest {
    @Test fun thinkingInstructionNeverReachesStreamOrPlayback() {
        val echo="İlk soruma sadece kısa Türkçe cevabı yaz. Cevap: İlk soruma sadece kısa Türkçe cevabı yaz."
        for(n in 1..echo.length) assertEquals("",Answers.partial(echo.take(n),3))
        assertEquals(Answers.uncertain,Answers.clean(echo,3))
        val calls=mutableListOf<Boolean>()
        val answer=Answers.withThinkingRetry(true) { think ->
            calls.add(think)
            if(think) echo else "Ankara."
        }
        assertEquals(listOf(true,false),calls)
        assertEquals("Ankara.",Answers.clean(answer,3))
        calls.clear()
        Answers.withThinkingRetry(true) { calls.add(it); "Ankara." }
        assertEquals(listOf(true),calls)
        calls.clear()
        Answers.withThinkingRetry(false) { calls.add(it); echo }
        assertEquals(listOf(false),calls)
    }
    @Test fun defaultAndUnavailableModelsUseGemma3() {
        assertEquals(ChatModel.GEMMA,ChatModel.restore(null,ChatModel.entries))
        assertEquals(ChatModel.GEMMA,ChatModel.restore("FAST",listOf(ChatModel.GEMMA)))
        assertEquals(ChatModel.GEMMA,ChatModel.restore("unknown",ChatModel.entries))
        assertEquals(ChatModel.HUIHUI,ChatModel.restore("HUIHUI",ChatModel.entries))
        assertEquals(Model.GEMMA,ChatModel.GEMMA.resolve(true))
        assertEquals(Model.GEMMA,ChatModel.GEMMA.resolve(false))
        assertEquals(Model.GEMMA_VISION,ChatModel.GEMMA.projector)
        assertFalse(ChatModel.GEMMA.supportsThinking)
        assertTrue(Model.required.containsAll(listOf(Model.GEMMA,Model.GEMMA_VISION)))
        assertFalse(Model.required.contains(Model.QWEN))
    }
    @Test fun beta10UpgradeReplacesOnlyAppManagedModelFiles() {
        assertEquals(ChatModel.GEMMA,ChatModel.restore("MED",ChatModel.entries))
        val dir=java.nio.file.Files.createTempDirectory("upgrade").toFile()
        try {
            for((name,size) in mapOf("medgemma.gguf" to 2489894976L,"medvision.gguf" to 851252224L)) {
                java.io.RandomAccessFile(File(dir,name),"rw").use { it.setLength(size) }
            }
            val keep=listOf("gemma3.gguf","gemma3vision.gguf","fast.gguf","huihui.gguf","qwen35.gguf","mmproj.gguf","chat")
            keep.forEach { File(dir,it).writeText(it) }
            Model.removeReplacedFiles(dir)
            assertEquals(keep.toSet(),dir.list()!!.toSet())
            keep.forEach { assertEquals(it,File(dir,it).readText()) }
        } finally { dir.deleteRecursively() }
    }
    @Test fun visualTurnsDoNotChangeTheChosenTextModel() {
        for((choice,weights) in mapOf(ChatModel.FAST to Model.FAST,ChatModel.STANDARD to Model.QWEN,ChatModel.HUIHUI to Model.HUIHUI)) {
            assertEquals(weights,choice.resolve(false))
            assertEquals(Model.QWEN,choice.resolve(true))
            assertEquals(weights,choice.resolve(false))
        }
    }
    @Test fun urgentPrecedesMedicine() {
        for(s in listOf("Nefes alamıyorum!", "İlaç içtim, göğsüm ağrıyor", "Babamın bilinci kapalı.", "Acil yardım lazım"))
            assertEquals(s,Answers.urgent,Answers.intercept(s))
    }
    @Test fun emergencyOverridesMisheardCaptions() {
        for(s in listOf("112", "Yüz on iki", "Ambulans çağır", "İlaçtan fazla içtim.", "Nefes alamıyorum. Altyazı M.K."))
            assertEquals(s,Answers.urgent,Answers.intercept(s))
    }
    @Test fun neverTruncateTheQuestion() {
        assertNotNull(Answers.intercept("a".repeat(651)))
    }
    @Test fun noAdviceWhenNegationLost() {
        for(s in listOf("İlacımı aldım.", "İlacımı almadım", "İlaçlarımı almadım!", "Kaç mg almalıyım?", "İki hap almalı mıyım?"))
            assertEquals(s,Answers.medicine,Answers.intercept(s))
    }
    @Test fun silenceAndSpuriousCaptions() {
        for(s in listOf("", "...", "Altyazı M.K.", "İzlediğiniz için teşekkürler"))
            assertEquals(Answers.retry,Answers.intercept(s))
    }
    @Test fun ordinaryQuestionReachesModel() {
        assertNull(Answers.intercept("Uyku neden önemlidir?"))
    }
    @Test fun uncertainOrUnsafeOutput() {
        for(s in listOf("", "Yarım kalan bir", "Bunu kullanın.", "Şu ilacı alın.", "911'i arayın."))
            assertEquals(Answers.uncertain,Answers.clean(s,2))
    }
    @Test fun limitedSentencesAndNumbers() {
        assertEquals("İyi günler. Su için!",Answers.clean("**İyi günler.** Su için! Başka bir şey.",2))
        assertEquals(Answers.urgent,Answers.clean("112'yi arayın.",2))
        assertEquals("Oran 2 virgül 5.",Answers.clean("Oran 2,5.",3))
    }
    @Test fun stopAtSentenceBoundary() {
        assertFalse(Answers.complete("1. Ortalama 2.5 saat.",2))
        assertTrue(Answers.complete("Günaydın! Nasılsınız?",2))
        assertFalse(Answers.complete("Merhaba. Bir",2))
        assertEquals("Merhaba.",Answers.clean("Merhaba. Merhaba.",2))
    }
    @Test fun slowSpeechFallsBackWithoutBacklogOrLateAudio() {
        val worker=TimedSpeech(100)
        val ready=java.util.concurrent.CountDownLatch(1)
        val release=java.util.concurrent.CountDownLatch(1)
        val late=shortArrayOf(7,9)
        assertNull(worker.render { release.await(3,java.util.concurrent.TimeUnit.SECONDS);late })
        assertNull(worker.render { error("Do not queue behind a stalled model") })
        worker.afterRendering { ready.countDown() }
        release.countDown()
        assertTrue(ready.await(3,java.util.concurrent.TimeUnit.SECONDS))
        assertArrayEquals(shortArrayOf(0,0),late)
        assertArrayEquals(shortArrayOf(9),worker.render { shortArrayOf(9) })
    }
    @Test fun limitedContext() {
        val request=Answers.prompt("Soruma devam edeyim.", listOf("UNUT" to "x", "ikinci" to "y", "üçüncü" to "z"),3)
        assertFalse(request.contains("UNUT"))
        assertTrue(request.contains("üçüncü"))
    }
    @Test fun brokenFileRejected() {
        val tmp=File.createTempFile("sdtest",".part")
        try {
            assertThrows(IllegalArgumentException::class.java) {
                Model.QWEN.copyVerified("bad data".byteInputStream(),tmp) {}
            }
        } finally { tmp.delete() }
    }
    @Test fun voiceFileIntegrity() {
        val src=File("src/main/assets/ggml-base.bin")
        val tmp=File.createTempFile("whisper",".part")
        try {
            val progress=mutableListOf<Int>()
            src.inputStream().use { Model.SPEECH.copyVerified(it,tmp,progress::add) }
            assertEquals(100,progress.last())
            assertEquals(Model.SPEECH.bytes,tmp.length())
        } finally { tmp.delete() }
    }
}
