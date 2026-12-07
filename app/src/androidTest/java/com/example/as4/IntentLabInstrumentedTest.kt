package com.example.as4

import android.content.Intent
import android.provider.Settings
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.as4.intent.IntentFactory
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class IntentLabInstrumentedTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun packageNameMatchesAs4() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        assertEquals("com.example.as4", appContext.packageName)
    }

    @Test
    fun implicitIntentSpecs_convertToValidAndroidIntents() {
        val web = IntentFactory.openWebPageSpec("https://www.fjnu.edu.cn").toIntent()
        assertEquals(Intent.ACTION_VIEW, web.action)
        assertEquals("https://www.fjnu.edu.cn", web.dataString)
        assertTrue(web.hasCategory(Intent.CATEGORY_BROWSABLE))

        val dial = IntentFactory.openDialerSpec("10086").toIntent()
        assertEquals(Intent.ACTION_DIAL, dial.action)
        assertEquals("tel:10086", dial.dataString)

        val sms = IntentFactory.composeSmsSpec("10086", "测试短信").toIntent()
        assertEquals(Intent.ACTION_SENDTO, sms.action)
        assertEquals("smsto:10086", sms.dataString)
        assertEquals("测试短信", sms.getStringExtra(IntentFactory.EXTRA_SMS_BODY))

        val map = IntentFactory.openMapSearchSpec("福建师范大学旗山校区").toIntent()
        assertEquals(Intent.ACTION_VIEW, map.action)
        assertEquals("geo", map.data?.scheme)

        val email = IntentFactory.composeEmailSpec(
            recipients = listOf("example@fjnu.edu.cn"),
            subject = "主题",
            body = "正文"
        ).toIntent()
        assertEquals(Intent.ACTION_SENDTO, email.action)
        assertEquals("mailto:", email.dataString)
        assertArrayEquals(arrayOf("example@fjnu.edu.cn"), email.getStringArrayExtra(Intent.EXTRA_EMAIL))
        assertEquals("主题", email.getStringExtra(Intent.EXTRA_SUBJECT))
        assertEquals("正文", email.getStringExtra(Intent.EXTRA_TEXT))

        val share = IntentFactory.shareTextSpec("分享正文", "分享主题", "分享文本到").toIntent()
        assertEquals(Intent.ACTION_SEND, share.action)
        assertEquals("text/plain", share.type)
        assertEquals("分享主题", share.getStringExtra(Intent.EXTRA_SUBJECT))
        assertEquals("分享正文", share.getStringExtra(Intent.EXTRA_TEXT))

        val settings = IntentFactory.openSystemSettingsSpec().toIntent()
        assertEquals(Settings.ACTION_SETTINGS, settings.action)
    }

    @Test
    fun photoPickerContract_targetsImagesOnly() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        val contract = ActivityResultContracts.PickVisualMedia()
        val intent = contract.createIntent(
            appContext,
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
        assertEquals("image/*", intent.type)
    }

    @Test
    fun mainScreen_navigatesToPhotoPickerAndShowsInitialState() {
        composeRule.onNodeWithText("进入图片选择").performClick()
        composeRule.onNodeWithText("图片选择").assertIsDisplayed()
        composeRule.onNodeWithText("暂无图片").assertIsDisplayed()
        composeRule.onNodeWithText("选择图片").assertIsDisplayed()
    }

    @Test
    fun mainScreen_navigatesToIntentToolboxAndShowsAllSevenButtons() {
        composeRule.onNodeWithText("进入 Intent 工具箱").performClick()
        composeRule.onNodeWithText("Intent 工具箱").assertIsDisplayed()
        val expectedButtons = listOf(
            "打开网页",
            "打开拨号界面",
            "编辑短信",
            "打开地图",
            "编辑邮件",
            "分享文本",
            "打开系统设置"
        )
        expectedButtons.forEach { label ->
            composeRule.onNodeWithText(label).assertIsDisplayed()
        }
    }
}
