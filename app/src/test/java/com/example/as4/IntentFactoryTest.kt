package com.example.as4

import android.content.Intent
import android.provider.Settings
import com.example.as4.intent.IntentFactory
import java.net.URLDecoder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IntentFactoryTest {

    @Test
    fun openWebPageSpec_usesViewActionWithHttpsUriAndBrowsableCategory() {
        val spec = IntentFactory.openWebPageSpec("  https://www.fjnu.edu.cn  ")

        assertEquals(Intent.ACTION_VIEW, spec.action)
        assertEquals("https://www.fjnu.edu.cn", spec.dataUri)
        assertEquals(listOf(Intent.CATEGORY_BROWSABLE), spec.categories)
        assertNull(spec.mimeType)
        assertNull(spec.chooserTitle)
    }

    @Test
    fun openWebPageSpec_allowsHttpScheme() {
        val spec = IntentFactory.openWebPageSpec("http://example.com")
        assertEquals("http://example.com", spec.dataUri)
    }

    @Test(expected = IllegalArgumentException::class)
    fun openWebPageSpec_rejectsNonHttpScheme() {
        IntentFactory.openWebPageSpec("javascript:alert(1)")
    }

    @Test
    fun openDialerSpec_usesActionDialNotActionCall() {
        val spec = IntentFactory.openDialerSpec(" 10086 ")

        assertEquals(Intent.ACTION_DIAL, spec.action)
        assertTrue(spec.action != Intent.ACTION_CALL)
        assertEquals("tel:10086", spec.dataUri)
        assertNull(spec.mimeType)
    }

    @Test
    fun openDialerSpec_encodesHashCharacter() {
        val spec = IntentFactory.openDialerSpec("*#06#")
        assertEquals("tel:*%2306%23", spec.dataUri)
    }

    @Test(expected = IllegalArgumentException::class)
    fun openDialerSpec_rejectsBlankNumber() {
        IntentFactory.openDialerSpec("   ")
    }

    @Test
    fun composeSmsSpec_usesSendToSmstoAndPrefillsBody() {
        val body = "你好，测试短信"
        val spec = IntentFactory.composeSmsSpec("10086", body)

        assertEquals(Intent.ACTION_SENDTO, spec.action)
        assertEquals("smsto:10086", spec.dataUri)
        assertEquals(body, spec.smsBody)
        assertNull(spec.mimeType)
    }

    @Test(expected = IllegalArgumentException::class)
    fun composeSmsSpec_rejectsBlankRecipient() {
        IntentFactory.composeSmsSpec("", "hello")
    }

    @Test
    fun openMapSearchSpec_encodesChineseAddressAndSpaces() {
        val address = "福建师范大学 旗山校区"
        val spec = IntentFactory.openMapSearchSpec(address)

        assertEquals(Intent.ACTION_VIEW, spec.action)
        val uri = spec.dataUri!!
        assertTrue(uri.startsWith("geo:0,0?q="))
        assertTrue(!uri.contains(" "))
        assertTrue(uri.contains("%20"))
        val encodedQuery = uri.removePrefix("geo:0,0?q=")
        assertEquals(address, URLDecoder.decode(encodedQuery, Charsets.UTF_8.name()))
    }

    @Test(expected = IllegalArgumentException::class)
    fun openMapSearchSpec_rejectsBlankAddress() {
        IntentFactory.openMapSearchSpec("  ")
    }

    @Test
    fun composeEmailSpec_usesSendToMailtoWithPrefilledFields() {
        val spec = IntentFactory.composeEmailSpec(
            recipients = listOf(" example@fjnu.edu.cn ", "", "   "),
            subject = "实验测试",
            body = "邮件正文内容"
        )

        assertEquals(Intent.ACTION_SENDTO, spec.action)
        assertEquals("mailto:", spec.dataUri)
        assertEquals(listOf("example@fjnu.edu.cn"), spec.emailRecipients)
        assertEquals("实验测试", spec.subject)
        assertEquals("邮件正文内容", spec.text)
        assertNull(spec.mimeType)
    }

    @Test(expected = IllegalArgumentException::class)
    fun composeEmailSpec_rejectsEmptyRecipients() {
        IntentFactory.composeEmailSpec(listOf("  "), "主题", "正文")
    }

    @Test
    fun shareTextSpec_usesActionSendWithPlainTextMimeAndChooser() {
        val spec = IntentFactory.shareTextSpec(
            text = "分享内容",
            subject = "分享标题",
            chooserTitle = "分享文本到"
        )

        assertEquals(Intent.ACTION_SEND, spec.action)
        assertNull(spec.dataUri)
        assertEquals("text/plain", spec.mimeType)
        assertEquals("分享标题", spec.subject)
        assertEquals("分享内容", spec.text)
        assertEquals("分享文本到", spec.chooserTitle)
    }

    @Test(expected = IllegalArgumentException::class)
    fun shareTextSpec_rejectsBlankText() {
        IntentFactory.shareTextSpec("   ", chooserTitle = "分享文本到")
    }

    @Test
    fun openSystemSettingsSpec_usesActionSettings() {
        val spec = IntentFactory.openSystemSettingsSpec()

        assertEquals(Settings.ACTION_SETTINGS, spec.action)
        assertNull(spec.dataUri)
        assertNull(spec.mimeType)
        assertNull(spec.chooserTitle)
    }
}
