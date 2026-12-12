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
            org.robolectric.Shadows.shadowOf(rule.activity.application).grantPermissions(android.Manifest.permission.RECORD_AUDIO)
            s.accepted=true
            s.hasModel=true
        }
        rule.activityRule.scenario.moveToState(androidx.lifecycle.Lifecycle.State.STARTED)
        rule.activityRule.scenario.moveToState(androidx.lifecycle.Lifecycle.State.RESUMED)
        rule.onNodeWithText("Konuş").assertIsDisplayed()
        return s
    }
    @Test fun statusAndIndependentOptions() {
        val s=prepared()
        rule.runOnIdle {
            s.speed=80
            s.pause=4000
            s.limit=2
            s.low=true
            s.save()
        }
        rule.runOnIdle {
            val saved=Session(rule.activity.application)
            Assert.assertEquals(80,saved.speed)
            Assert.assertEquals(4000,saved.pause)
            Assert.assertEquals(2,saved.limit)
            Assert.assertTrue(saved.low)
            s.mode=Mode.WAIT
        }
        rule.onNodeWithText("Dinliyorum · İptal").assertIsDisplayed()
        rule.runOnIdle { s.mode=Mode.THINK }
        rule.onNodeWithText("Hazırlıyorum · İptal").assertIsDisplayed()
        rule.runOnIdle { s.mode=Mode.QUIET }
        rule.onNodeWithText("Sesi aç").assertIsDisplayed()
    }
    @Test fun soundControls() {
        val s=prepared()
        rule.runOnIdle { s.setup=false }
        rule.onNodeWithText("Konuş").assertIsDisplayed()
        shot("talk")
        rule.runOnIdle { s.mode=Mode.PLAY }
        rule.onNodeWithText("Durdur").assertIsDisplayed()
        rule.onNodeWithText("Tekrar dinle").assertDoesNotExist()
        rule.runOnIdle { s.mode=Mode.READY;s.replay=true }
        rule.onNodeWithText("Tekrar dinle").assertIsDisplayed()
        shot("replay")
        rule.onNodeWithText("Konuş").performTouchInput { longClick() }
        rule.onNodeWithText("Erkek sesini dene").assertIsDisplayed()
    }
}
