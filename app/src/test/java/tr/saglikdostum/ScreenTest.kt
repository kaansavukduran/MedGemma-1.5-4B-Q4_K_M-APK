package tr.saglikdostum

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.*
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.RobolectricTestRunner
import android.graphics.Bitmap
import android.graphics.Canvas
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[35],qualifiers="tr-rTR-w360dp-h800dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreenTest {
    @get:Rule val rule=createAndroidComposeRule<MainActivity>()
    // AndroidViewModelFactory may cache its Application across Robolectric activities.
    // Reopen settings on the same application and clean that store after each test.
    @After fun clearOptions() {
        val s=androidx.lifecycle.ViewModelProvider(rule.activity)[Session::class.java]
        for(m in listOf(Model.QWEN,Model.VISION,Model.HUIHUI,Model.FAST)) m.path(s.getApplication()).delete()
        s.getApplication<android.app.Application>().getSharedPreferences("options",0).edit().clear().commit()
    }
    private fun shot(name:String) {
        rule.runOnIdle {
            val view=rule.activity.window.decorView
            val image=Bitmap.createBitmap(view.width,view.height,Bitmap.Config.ARGB_8888)
            view.draw(Canvas(image))
            File(File(requireNotNull(System.getProperty("screen.dir"))).apply { mkdirs() }, "$name.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG,100,it) }
        }
    }
    @Test fun setupFlow() {
        rule.onNodeWithText("Kabul et ve başla").assertIsDisplayed()
        rule.onNodeWithText("Model dosyasını seç").assertDoesNotExist()
        rule.onNodeWithText("DFKI ses dosyasını seç").assertDoesNotExist()
        shot("setup")
        rule.onNodeWithText("Kullanım koşulları").performScrollTo().performClick()
        rule.onNodeWithText("Geri dön").performClick()
        rule.onNodeWithText("Kabul et ve başla").assertIsDisplayed()
    }
    private fun prepared():Session {
        val s=androidx.lifecycle.ViewModelProvider(rule.activity)[Session::class.java]
        rule.runOnIdle {
            s.accepted=true
            s.hasModel=true
        }
        rule.onNodeWithText("Konuş").assertIsDisplayed()
        return s
    }
    @Test fun assistantOptions() {
        val s=prepared()
        rule.onNodeWithContentDescription("Ayarlar").performClick()
        rule.onNodeWithText("Yanıt, hız ve hafıza").performScrollTo().performClick()
        rule.onNodeWithText("Uzun · 2048 token").performScrollTo().performClick().assertIsSelected()
        rule.onNodeWithText("16K · Uzun sohbetler").performScrollTo().performClick().assertIsSelected()
        rule.onNodeWithContentDescription("İşlemci").performScrollTo().assertIsDisplayed()
        shot("assistant")
        rule.onNodeWithText("Xiaomi 11T ayarlarına dön").performScrollTo().performClick()
        rule.onNodeWithText("Kaydet ve konuş").performScrollTo().performClick()
        rule.runOnIdle { Assert.assertEquals(8192,s.window);Assert.assertEquals(ReplySize.NORMAL,s.length) }
    }
    @Test fun searchablePdfKeepsBothCitiesAndTheirOrder() {
        for(name in listOf("gezi.pdf","plan.pdf")) {
            val text=checkNotNull(PdfText.read(rule.activity,File("src/test/resources/$name"),2))
            Assert.assertTrue(text,text.contains("Sayfa 1") && text.contains("Sayfa 2"))
            val normalized=text.uppercase().replace("İ","I").replace(" ","")
            Assert.assertTrue(text,normalized.contains("ANKARA") && normalized.indexOf("ANKARA")<normalized.indexOf("IZMIR"))
        }
    }
    @Test fun officeFilesExtractText() {
        val file=File.createTempFile("office",".zip")
        try {
            java.util.zip.ZipOutputStream(file.outputStream()).use { zip ->
                fun entry(name:String,xml:String) {
                    zip.putNextEntry(java.util.zip.ZipEntry(name))
                    zip.write(xml.toByteArray());zip.closeEntry()
                }
                entry("word/document.xml","<p><t>Örnek</t></p>")
                entry("xl/sharedStrings.xml","<sst><si><t>Çay</t></si></sst>")
                entry("xl/worksheets/sheet1.xml","<row><c t='s'><v>0</v></c><c><v>15</v></c></row>")
            }
            Assert.assertEquals("Örnek",Office.read(file,Office.word))
            Assert.assertTrue(Office.read(file,Office.sheet).contains("Çay\t15"))
        } finally { file.delete() }
    }
    @Test fun statusAndIndependentOptions() {
        val s=prepared()
        rule.runOnIdle {
            s.speed=80
            s.pause=4000
            s.window=16384;s.length=ReplySize.LONG;s.creativity=0.6f
            s.cores=2
            s.save()
            Assert.assertEquals(80,s.speed)
        }
        rule.runOnIdle {
            val saved=Session(s.getApplication())
            Assert.assertEquals(80,saved.speed)
            Assert.assertEquals(4000,saved.pause)
            Assert.assertEquals(16384,saved.window);Assert.assertEquals(ReplySize.LONG,saved.length)
            Assert.assertEquals(2,saved.cores);Assert.assertEquals(0.6f,saved.creativity)
            s.mode=Mode.WAIT
        }
        rule.onNodeWithText("Dinliyorum").assertIsDisplayed()
        rule.runOnIdle { s.mode=Mode.THINK }
        rule.onNodeWithText("Yanıt hazırlıyorum").assertIsDisplayed()
        rule.runOnIdle { s.mode=Mode.QUIET }
        rule.onNodeWithText("Sesi aç").assertIsDisplayed()
    }
    @Test fun soundControls() {
        val s=prepared()
        rule.runOnIdle {
            org.robolectric.Shadows.shadowOf(rule.activity.application).grantPermissions(android.Manifest.permission.RECORD_AUDIO)
        }
        rule.activityRule.scenario.moveToState(androidx.lifecycle.Lifecycle.State.STARTED)
        rule.activityRule.scenario.moveToState(androidx.lifecycle.Lifecycle.State.RESUMED)
        rule.onNodeWithText("Konuş").assertIsDisplayed()
        shot("talk")
        rule.runOnIdle {
            s.mode=Mode.PLAY
            s.question="Uyku neden önemlidir?"
            s.answer="Uyku, vücudunuzun dinlenmesine yardımcı olur. Hafızayı ve dikkati destekler."
        }
        rule.onNodeWithText(s.question).assertIsDisplayed()
        rule.onNodeWithText(s.answer).assertIsDisplayed()
        shot("speaking")
        rule.onNodeWithText("Durdur").assertIsDisplayed()
        rule.onNodeWithText("Tekrar dinle").assertDoesNotExist()
        rule.runOnIdle { s.mode=Mode.READY;s.replay=true }
        rule.onNodeWithText("Tekrar dinle").assertIsDisplayed()
        shot("replay")
        rule.onNodeWithText("Konuş").performTouchInput { longClick() }
        rule.onNodeWithText("Sesi dene").performScrollTo().assertIsDisplayed()
    }

    private fun startDictation(s:Session,words:String) {
        rule.runOnIdle {
            s.keep=false
            if(s.autoRead) s.toggleRead()
            s.microphone=Microphone { _,_,request,valid,caption,_,_,speech ->
                speech()
                caption(words)
                for(n in 1..2500) {
                    if(request.finished || !valid()) break
                    Thread.sleep(4)
                }
                caption("gecikmiş altyazı")
                FloatArray(0)
            }
            s.begin()
        }
        rule.waitUntil(5000) {
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            s.mode==Mode.RECORD && s.preview==words
        }
    }

    @Test fun finishSendsOnlyVisibleWordsAndCancelDiscards() {
        val s=prepared()
        startDictation(s,"Yardım")
        val cancel=rule.onNodeWithText("İptal").assertIsDisplayed()
        val finish=rule.onNodeWithText("Dur").assertIsDisplayed()
        val left=cancel.fetchSemanticsNode().boundsInRoot
        val right=finish.fetchSemanticsNode().boundsInRoot
        Assert.assertTrue(left.right<right.left && left.top==right.top && left.height==right.height)
        finish.performClick()
        drain(s)
        rule.onNodeWithText("Dur").assertDoesNotExist()
        rule.onNodeWithText(Answers.help).assertIsDisplayed()
        rule.runOnIdle {
            Assert.assertEquals("Yardım",s.question)
            Assert.assertTrue(s.prior.isEmpty())
        }
        startDictation(s,"Bu soruyu gönderme")
        rule.onNodeWithText("İptal").performClick()
        rule.runOnIdle {
            Assert.assertEquals(Mode.READY,s.mode)
            Assert.assertTrue(s.preview.isEmpty())
            Assert.assertEquals("Yardım",s.question)
            Assert.assertEquals(Answers.help,s.answer)
            Assert.assertTrue(s.prior.isEmpty())
        }
    }

    @Test fun emptyRecordingNeverSubmitsAndManualModePersists() {
        val s=prepared()
        rule.onNodeWithContentDescription("Ayarlar").performClick()
        rule.onNodeWithText("Ses ve diğer ayarlar").performScrollTo().performClick()
        rule.onNodeWithContentDescription("Sustuğumda otomatik gönder").performScrollTo()
            .assertIsOn().performClick().assertIsOff()
        rule.onNodeWithContentDescription("Sessizlik süresi").assertDoesNotExist()
        rule.onNodeWithText("Kaydet ve konuş").performScrollTo().performClick()
        rule.runOnIdle { Assert.assertFalse(Session(s.getApplication()).sendOnSilence) }
        startDictation(s,"")
        rule.onNodeWithText("Dur").performClick()
        drain(s)
        rule.runOnIdle {
            Assert.assertEquals(Answers.retry,s.notice)
            Assert.assertEquals("",s.answer)
            Assert.assertTrue(s.prior.isEmpty())
        }
    }

    @Test fun previewAndEditing() {
        val s=prepared()
        rule.runOnIdle { s.preview="uyku neden önemlidir";s.mode=Mode.RECORD }
        rule.onNodeWithText("uyku neden önemlidir").assertIsDisplayed()
        for(level in listOf(.02f,.16f,.37f,.58f,.15f,.8f,.24f,.07f,.16f,.34f,.46f,.26f,.71f,.52f,.3f,.19f,.26f,.07f,.05f,.42f,.53f,.28f,.1f)) {
            rule.runOnIdle { s.level=level }
        }
        shot("listening")
        rule.onNodeWithText("İptal").assertIsDisplayed()
        rule.runOnIdle { s.mode=Mode.DECODE }
        rule.onNodeWithText("Yazıya çeviriyorum").assertIsDisplayed()
        rule.runOnIdle { s.question="Uyku neden?";s.mode=Mode.THINK }
        rule.onNodeWithText("Düzelt").performClick()
        rule.onNode(hasSetTextAction()).assertTextContains("Uyku neden?")
        rule.onNode(hasSetTextAction()).performTextReplacement("Uyku neden önemlidir?")
        rule.onNodeWithText("Gönder").assertIsEnabled()
        shot("typing")
        rule.onNodeWithContentDescription("Yazıyı temizle").performClick()
        rule.onNodeWithText("Konuş").assertIsDisplayed()
    }

    @Test fun typedWithoutMicOrPlayback() {
        val s=androidx.lifecycle.ViewModelProvider(rule.activity)[Session::class.java]
        rule.runOnIdle { s.accepted=true;s.hasModel=true }
        rule.onNodeWithContentDescription("Sesli oku").performClick()
        rule.onNode(hasSetTextAction()).performTextInput("Yardım")
        rule.onNodeWithText("Gönder").performClick()
        for(i in 1..200) {
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            if(rule.runOnIdle { !s.active && s.answer.isNotEmpty() }) break
            Thread.sleep(15)
        }
        rule.runOnIdle { Assert.assertEquals("mode=${s.mode} active=${s.active} notice=${s.notice}",Answers.help,s.answer) }
        rule.onNodeWithText("Yardım").assertIsDisplayed()
        rule.onNodeWithText(Answers.help).assertIsDisplayed()
        rule.onNodeWithText("Tekrar dinle").performScrollTo().assertIsDisplayed()
        rule.runOnIdle {
            Assert.assertFalse(Session(s.getApplication()).autoRead)
            s.leave()
        }
        rule.onNodeWithText(Answers.help).assertDoesNotExist()
    }

    @Test fun blankAndOversizedDraftRemainEditable() {
        val s=prepared()
        val field=rule.onNode(hasSetTextAction())
        field.performTextInput("   ")
        rule.onNodeWithText("Gönder").assertIsNotEnabled()
        field.performTextReplacement("a".repeat(6001))
        rule.onNodeWithText("En fazla 6000 karakter yazabilirsiniz.").assertIsDisplayed()
        rule.onNodeWithText("Gönder").assertIsNotEnabled()
        field.performTextReplacement("İyi uyumak neden önemli?")
        rule.onNodeWithText("Gönder").assertIsEnabled()
        rule.runOnIdle { Assert.assertFalse(s.active);Assert.assertEquals("İyi uyumak neden önemli?",s.draft) }
    }

    @Test fun streamingStopsWithoutAudioOrReplay() {
        val s=prepared()
        rule.runOnIdle {
            s.question="Uyku neden önemlidir?"
            s.mode=Mode.THINK
            s.stream="Uyku, vücudun ve zihnin dinlenmesi için"
        }
        rule.onNodeWithText("Yazıyorum…").assertIsDisplayed()
        rule.onNodeWithText(s.stream).assertIsDisplayed()
        rule.onNodeWithText("Tekrar dinle").assertDoesNotExist()
        rule.onNodeWithText("Sesli okuyorum").assertDoesNotExist()
        shot("stream")
        rule.onNodeWithText("İptal").performClick()
        rule.runOnIdle { Assert.assertEquals("",s.stream) }
    }
    @Test fun historyAndVoice() {
        val s=prepared()
        rule.runOnIdle {
            s.archive=true
            s.saved=listOf(Chat("example",listOf(Turn(1767756600000,"Uyku neden önemli?","İlk yanıt."),
                Turn(1767756620000,"Peki ya dinlenmek?","Son yanıt."))))
        }
        rule.onNodeWithText("Uyku neden önemli?").assertIsDisplayed()
        shot("history")
        rule.onNodeWithText("Uyku neden önemli?").performClick()
        rule.onNodeWithText("Son yanıt.").assertIsDisplayed()
        rule.onNodeWithText("Önceki mesajları göster (1)").performClick()
        rule.onNodeWithText("İlk yanıt.").assertIsDisplayed()
        rule.onNodeWithContentDescription("Ayarlar").performClick()
        rule.onNodeWithText("Serdar · Olgun erkek sesi").performScrollTo().performClick()
        rule.onNodeWithText("Konuşma ekranını aç").performScrollTo().performClick()
        rule.runOnIdle { Assert.assertEquals(Speaker.SERDAR,Session(s.getApplication()).speaker) }
    }

    private fun previousModels(s:Session) {
        for(m in listOf(Model.QWEN,Model.VISION,Model.HUIHUI,Model.FAST)) {
            java.io.RandomAccessFile(m.path(s.getApplication()),"rw").use { it.setLength(m.bytes) }
        }
    }

    @Test fun freshInstallUsesGemma3WithoutThinkingSwitch() {
        val s=prepared()
        rule.onNodeWithContentDescription("Düşünme").assertDoesNotExist()
        rule.onNodeWithContentDescription("Sesli oku").assertIsOn()
        rule.onNodeWithText("Gemma 3 4B").performClick()
        rule.onNodeWithText(ChatModel.GEMMA.label).assertIsSelected()
        rule.onNodeWithText(ChatModel.FAST.label).assertDoesNotExist()
        rule.runOnIdle { Assert.assertEquals(listOf(ChatModel.GEMMA),s.availableModels) }
    }

    @Test fun independentThinkingPreference() {
        val s=prepared()
        rule.runOnIdle { previousModels(s);s.chooseModel(ChatModel.FAST) }
        val control=rule.onNodeWithContentDescription("Düşünme")
        val audio=rule.onNodeWithContentDescription("Sesli oku")
        control.assertIsDisplayed().assertIsOff()
        audio.assertIsOn()
        rule.runOnIdle { s.draft="Sorumu düşünüyorum" }
        control.performClick().assertIsOn()
        audio.assertIsOn()
        rule.runOnIdle {
            Assert.assertTrue(Session(s.getApplication()).thinking)
            Assert.assertEquals("Sorumu düşünüyorum",s.draft)
            s.draft=""
        }
        shot("thinking")
        rule.runOnIdle { s.mode=Mode.THINK }
        rule.onNodeWithText("Düşünüyorum…").assertIsDisplayed()
        rule.onNodeWithText("İptal").performClick()
        control.assertIsOn().performClick().assertIsOff()
        rule.runOnIdle { Assert.assertFalse(Session(s.getApplication()).thinking) }
    }

    private class RecordingOutput:SpeechOutput {
        val parts=java.util.concurrent.CopyOnWriteArrayList<String>()
        var played=0
        override val fallbackUsed=false
        override fun synth(app:android.content.Context,text:String,ratio:Float,voice:Speaker):ShortArray {
            parts.add(text)
            return shortArrayOf(1,2,3)
        }
        override fun stop() {}
        override fun play(samples:ShortArray,current:()->Boolean) {
            if(current()) played++
        }
    }
    private fun audioSession(output:RecordingOutput):Session {
        val s=Session(rule.activity.application,output)
        s.accepted=true;s.hasModel=true;s.keep=false
        s.draft="Yardım"
        return s
    }
    private val audio get()=rule.activity.application.getSystemService(android.media.AudioManager::class.java)

    @Test fun autoReadRetriesWhenFocusIsTemporarilyBusy() {
        val fake=RecordingOutput()
        val shadow=org.robolectric.Shadows.shadowOf(audio)
        shadow.setStreamVolume(6)
        shadow.setNextFocusRequestResponse(android.media.AudioManager.AUDIOFOCUS_REQUEST_FAILED)
        val s=rule.runOnIdle { audioSession(fake).also { it.send() } }
        for(i in 1..100) {
            if(shadow.lastAudioFocusRequest!=null) break
            Thread.sleep(10)
        }
        Assert.assertNotNull(shadow.lastAudioFocusRequest)
        Assert.assertTrue(fake.parts.isNotEmpty())
        shadow.setNextFocusRequestResponse(android.media.AudioManager.AUDIOFOCUS_REQUEST_GRANTED)
        drain(s)
        rule.runOnIdle {
            Assert.assertEquals(Answers.help,s.answer)
            Assert.assertEquals(s.answer,fake.parts.joinToString(" "))
            Assert.assertEquals(fake.parts.size,fake.played)
            Assert.assertNotNull(shadow.lastAbandonedAudioFocusRequest)
            Assert.assertTrue(s.replay)
        }
    }
    @Test fun autoReadRespectsDisabledAndMutedMedia() {
        val fake=RecordingOutput()
        val shadow=org.robolectric.Shadows.shadowOf(audio)
        shadow.setStreamVolume(5)
        val s=rule.runOnIdle { audioSession(fake).also { it.toggleRead();it.send() } }
        drain(s)
        rule.runOnIdle {
            Assert.assertEquals(Answers.help,s.answer)
            Assert.assertFalse(s.autoRead)
            Assert.assertEquals(0,fake.played)
            shadow.setStreamVolume(0)
            s.toggleRead()
            s.draft="Yardım"
            s.send()
        }
        drain(s)
        rule.runOnIdle {
            Assert.assertEquals(Mode.QUIET,s.mode)
            Assert.assertTrue(fake.parts.isEmpty())
            Assert.assertEquals(0,audio.getStreamVolume(android.media.AudioManager.STREAM_MUSIC))
            s.louder()
        }
        drain(s)
        Assert.assertTrue(fake.played>0)
    }
    @Test fun cancelDuringFocusRetryNeverSpeaks() {
        val fake=RecordingOutput()
        val shadow=org.robolectric.Shadows.shadowOf(audio)
        shadow.setStreamVolume(6)
        shadow.setNextFocusRequestResponse(android.media.AudioManager.AUDIOFOCUS_REQUEST_FAILED)
        val s=rule.runOnIdle { audioSession(fake).also { it.send() } }
        for(i in 1..100) {
            if(fake.parts.isNotEmpty()) break
            Thread.sleep(10)
        }
        rule.runOnIdle { s.stop() }
        shadow.setNextFocusRequestResponse(android.media.AudioManager.AUDIOFOCUS_REQUEST_GRANTED)
        Thread.sleep(250)
        Assert.assertEquals(0,fake.played)
    }
    @Test fun modelChoicePersistsSeparately() {
        val s=prepared()
        rule.runOnIdle { previousModels(s) }
        rule.onNodeWithContentDescription("Ayarlar").performClick()
        rule.onNodeWithText(ChatModel.GEMMA.label).performScrollTo().assertIsSelected()
        shot("models")
        for(choice in listOf(ChatModel.STANDARD,ChatModel.FAST,ChatModel.HUIHUI)) {
            rule.onNodeWithText(choice.label).performScrollTo().performClick().assertIsSelected()
            rule.runOnIdle { Assert.assertEquals(choice,Session(s.getApplication()).chatModel) }
        }
        rule.onNodeWithText(ChatModel.FAST.label).assertIsNotSelected()
        rule.onNodeWithText("Konuşma ekranını aç").performScrollTo().performClick()
        rule.runOnIdle {
            val restored=Session(s.getApplication())
            Assert.assertEquals(ChatModel.HUIHUI,restored.chatModel)
            Assert.assertTrue(restored.autoRead)
        }
    }

    private fun registerProvider() {
        // Each test has a new application cache root. Rebind the real manifest provider.
        val context=rule.activity
        val authority=context.packageName+".camera"
        val info=context.packageManager.resolveContentProvider(authority,android.content.pm.PackageManager.GET_META_DATA)!!
        org.robolectric.Robolectric.buildContentProvider(androidx.core.content.FileProvider::class.java).create(info)
        val map=org.robolectric.Shadows.shadowOf(android.webkit.MimeTypeMap.getSingleton())
        map.addExtensionMimeTypeMapping("jpg","image/jpeg")
        map.addExtensionMimeTypeMapping("txt","text/plain")
        map.addExtensionMimeTypeMapping("pdf","application/pdf")
    }

    private fun drain(s:Session) {
        for(i in 1..200) {
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            if(rule.runOnIdle { !s.active }) return
            Thread.sleep(20)
        }
        Assert.fail("Session busy")
    }

    @Test fun attachmentMenuAndPhoto() {
        val s=prepared()
        rule.onNodeWithContentDescription("Ekle").performClick()
        for(name in listOf("Fotoğraf çek","Galeriden seç","Dosya seç")) rule.onNodeWithText(name).assertIsDisplayed()
        rule.onNodeWithText("Vazgeç").performClick()
        rule.runOnIdle { s.draft="Yanlış mı?";s.picking=true }
        rule.activityRule.scenario.moveToState(androidx.lifecycle.Lifecycle.State.CREATED)
        rule.activityRule.scenario.moveToState(androidx.lifecycle.Lifecycle.State.RESUMED)
        rule.runOnIdle { s.attach(null);Assert.assertEquals("Yanlış mı?",s.draft);s.draft="" }
        val context=rule.activity
        val photo=Attachments.capture(context)
        photo.parentFile!!.mkdirs()
        val bitmap=Bitmap.createBitmap(1536,1024,Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(android.graphics.Color.RED)
        photo.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG,95,it) }
        registerProvider()
        val uri=androidx.core.content.FileProvider.getUriForFile(context,context.packageName+".camera",photo)
        rule.runOnIdle { s.attach(uri,camera=true) }
        drain(s)
        rule.runOnIdle {
            Assert.assertFalse(photo.exists())
            val rgb=requireNotNull(s.attachment?.image(context,s.chatModel.projector)) { s.notice }
            Assert.assertEquals(Model.GEMMA_VISION.path(context).path,rgb.projector)
            Assert.assertEquals(768,rgb.width)
            Assert.assertEquals(512,rgb.height)
            Assert.assertTrue((rgb.rgb[0].toInt() and 255)>245)
        }
        rule.onNodeWithContentDescription("Sesle sor").assertIsDisplayed()
        rule.onNodeWithText("Gönder").assertIsEnabled()
        rule.onNodeWithText("Kaldır").performClick()
        rule.onNodeWithText("Konuş").assertIsDisplayed()
    }

    @Test fun shortTextAttachmentAndHelp() {
        val s=prepared()
        val context=rule.activity
        val note=File(Attachments.capture(context).parentFile!!,"not.txt")
        note.parentFile!!.mkdirs()
        note.writeText("Bugün saat üçte aile hekiminde randevum var.")
        registerProvider()
        val uri=androidx.core.content.FileProvider.getUriForFile(context,context.packageName+".camera",note)
        rule.runOnIdle { s.attach(uri) }
        drain(s)
        rule.runOnIdle { Assert.assertEquals(s.notice,note.readText(),s.attachment?.text) }
        shot("attachment")
        rule.onNodeWithText("Metin dosyası").assertIsDisplayed()
        rule.onNodeWithContentDescription("Sesli oku").performClick()
        rule.onNode(hasSetTextAction()).performTextInput("Yardım")
        rule.onNodeWithText("Gönder").performClick()
        drain(s)
        rule.runOnIdle {
            Assert.assertEquals(Answers.help,s.answer)
            Assert.assertEquals("[Metin dosyası]\nYardım",s.question)
            Assert.assertNull(s.attachment)
        }
        rule.onNodeWithText(Answers.help).assertIsDisplayed()
        note.writeText("a".repeat(131073))
        rule.runOnIdle { s.draft="Koru";s.attach(uri) }
        drain(s)
        rule.runOnIdle {
            Assert.assertTrue(s.notice.contains("128 KB"))
            Assert.assertEquals("Koru",s.draft)
            Assert.assertNull(s.attachment)
        }
        note.delete()
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[35],qualifiers="tr-rTR-w360dp-h800dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PagePreviewTest {
    @get:Rule val rule=androidx.compose.ui.test.junit4.createComposeRule()

    @Test fun pdfPageControls() {
        // The JVM has no native Android PDF renderer. Test navigation with two sample pages.
        val page=androidx.compose.runtime.mutableIntStateOf(0)
        val uri=android.net.Uri.parse("content://example/pages.pdf")
        val bitmap=Bitmap.createBitmap(400,600,Bitmap.Config.ARGB_8888)
        val all=androidx.compose.runtime.mutableStateOf(true)
        var removed=false
        rule.setContent {
            androidx.compose.foundation.layout.Column {
                AttachmentPreview(Attachment(bitmap,pdf=uri,page=page.intValue,count=2,allPages=all.value),
                    { removed=true },{ page.intValue=it },{all.value=it})
            }
        }
        rule.onNodeWithText("PDF · 2 sayfa").assertIsDisplayed()
        rule.onNodeWithContentDescription("Tüm sayfaları oku").performClick()
        rule.onNodeWithText("PDF · 1 / 2").assertIsDisplayed()
        rule.onNodeWithText("Önceki").assertIsNotEnabled()
        rule.onNodeWithText("Sonraki").performClick()
        rule.onNodeWithText("PDF · 2 / 2").assertIsDisplayed()
        rule.onNodeWithText("Sonraki").assertIsNotEnabled()
        rule.onNodeWithText("Önceki").performClick()
        rule.onNodeWithText("PDF · 1 / 2").assertIsDisplayed()
        rule.onNodeWithText("Kaldır").performClick()
        rule.runOnIdle { Assert.assertTrue(removed) }
    }
}
