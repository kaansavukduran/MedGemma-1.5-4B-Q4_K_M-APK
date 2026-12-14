package tr.saglikdostum

import org.junit.Assert.*
import org.junit.Test
import java.io.File

class PolicyTest {
    @Test fun finishSnapshotIsFrozenAndWhisperIsTheFallback() {
        val live=Dictation()
        live.finish("Görünen soru")
        live.finish("Sonradan gelen metin")
        assertTrue(live.finished)
        assertEquals("Görünen soru",live.question { error("no second transcription") })
        val early=Dictation()
        early.finish("")
        assertEquals("Kısa kayıt",early.question { "Kısa kayıt" })
        val automatic=Dictation()
        assertFalse(automatic.finished)
        assertEquals("Tam cümle",automatic.question { "Tam cümle" })
    }

    @Test fun thinkingInstructionNeverReachesStreamOrPlayback() {
        val echo="İlk soruma sadece kısa Türkçe cevabı yaz. Cevap: İlk soruma sadece kısa Türkçe cevabı yaz."
        for(n in 1..echo.length) assertEquals("",Answers.partial(echo.take(n)))
        assertEquals("",Answers.clean(echo))
        val calls=mutableListOf<Boolean>()
        val answer=Answers.withThinkingRetry(true) { think ->
            calls.add(think)
            if(think) echo else "Ankara."
        }
        assertEquals(listOf(true,false),calls)
        assertEquals("Ankara.",Answers.clean(answer))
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
    @Test fun generalAssistantDoesNotFilterByTopic() {
        for(text in listOf("İlaç nedir?","112","a".repeat(1500),"Python öğret","İki hap","Altyazı"))
            assertNull(Answers.intercept(text))
        assertEquals(Answers.retry,Answers.intercept("Altyazı",true))
        assertEquals(Answers.help,Answers.intercept("Yardım"))
        val literal="1. 2,5 mmHg.\n2. https://example.org/\n3. **Kalın**. Bir. İki. Üç. Dört. Beş. Altı."
        assertEquals(literal,Answers.clean(literal))
        assertTrue(Answers.speech("uzun ".repeat(400)).all { it.length<=150 })
    }
    @Test fun documentsSplitWithoutLoss() {
        val text="Merhaba dünya. 🌍\n".repeat(5000)
        val chunks=Answers.chunks(text,4000,String::length)
        assertTrue(chunks.all { it.length<=4000 && !it.last().isHighSurrogate() })
        assertEquals(text,chunks.joinToString(""))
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
    @Test fun usesNewestWholeTurnsAndReservesQuestion() {
        val history=(1..40).map { "turn #$it!" to "reply" }
        fun prompt(limit:Int)=Answers.prompt("Son istek",history,ReplySize.LONG,"Kaan","Ekteki metin",0,limit,String::length)
        val large=prompt(8192)
        assertFalse(large.contains("#8!"))
        assertTrue(large.contains("#9!") && large.contains("#40!") && large.contains("Kaan"))
        assertTrue(large.endsWith("Son istek"))
        val small=prompt(500)
        assertTrue(small.length<=500 && small.contains("#40!") && !small.contains("#9!"))
        assertThrows(InputError::class.java) { prompt(10) }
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
