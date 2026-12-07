package com.example.as4.intent

import android.content.Intent
import android.provider.Settings
import androidx.core.net.toUri
import java.net.URLEncoder

/**
 * 隐式 Intent 规格描述（纯 Kotlin 数据结构，便于直接进行 JVM 单元测试验证
 * Action、Data、Category、MIME Type 及 Extras 参数）。
 */
data class ImplicitIntentSpec(
    val action: String,
    val dataUri: String? = null,
    val categories: List<String> = emptyList(),
    val mimeType: String? = null,
    val emailRecipients: List<String> = emptyList(),
    val subject: String? = null,
    val text: String? = null,
    val smsBody: String? = null,
    val chooserTitle: String? = null
) {
    /**
     * 转换为 Android 原生隐式 [Intent]。
     * 同时存在 Data 与 MIME Type 时使用 [Intent.setDataAndType]，避免相互清空。
     * 使用显式 `spec` 引用避免 `Intent.getCategories()` 等 getter 遮蔽同名属性。
     */
    fun toIntent(): Intent {
        val spec = this
        return Intent(spec.action).apply {
            val parsedUri = spec.dataUri?.toUri()
            when {
                parsedUri != null && spec.mimeType != null -> setDataAndType(parsedUri, spec.mimeType)
                parsedUri != null -> data = parsedUri
                spec.mimeType != null -> type = spec.mimeType
            }
            spec.categories.forEach(::addCategory)
            if (spec.emailRecipients.isNotEmpty()) {
                putExtra(Intent.EXTRA_EMAIL, spec.emailRecipients.toTypedArray())
            }
            if (spec.subject != null) {
                putExtra(Intent.EXTRA_SUBJECT, spec.subject)
            }
            if (spec.text != null) {
                putExtra(Intent.EXTRA_TEXT, spec.text)
            }
            if (spec.smsBody != null) {
                putExtra(IntentFactory.EXTRA_SMS_BODY, spec.smsBody)
            }
        }
    }
}

/**
 * 统一构造实验二「Intent 工具箱」所需的 7 种标准隐式 Intent。
 */
object IntentFactory {

    const val EXTRA_SMS_BODY = "sms_body"
    const val MIME_TEXT_PLAIN = "text/plain"

    /**
     * 1. 打开网页：ACTION_VIEW + https/http URI + CATEGORY_BROWSABLE
     */
    fun openWebPageSpec(url: String): ImplicitIntentSpec {
        val normalizedUrl = url.trim()
        require(normalizedUrl.startsWith("https://") || normalizedUrl.startsWith("http://")) {
            "Web URL must start with http:// or https://"
        }
        return ImplicitIntentSpec(
            action = Intent.ACTION_VIEW,
            dataUri = normalizedUrl,
            categories = listOf(Intent.CATEGORY_BROWSABLE)
        )
    }

    /**
     * 2. 打开拨号界面：ACTION_DIAL + tel: URI（仅预填号码，不直接拨打，无需 CALL_PHONE 权限）
     */
    fun openDialerSpec(phoneNumber: String): ImplicitIntentSpec {
        val encoded = encodePhoneNumber(phoneNumber)
        require(encoded.isNotEmpty()) { "Phone number must not be blank" }
        return ImplicitIntentSpec(
            action = Intent.ACTION_DIAL,
            dataUri = "tel:$encoded"
        )
    }

    /**
     * 3. 编辑短信：ACTION_SENDTO + smsto: URI + sms_body（仅预填内容，不直接发送，无需 SEND_SMS 权限）
     */
    fun composeSmsSpec(recipient: String, body: String): ImplicitIntentSpec {
        val encoded = encodePhoneNumber(recipient)
        require(encoded.isNotEmpty()) { "SMS recipient must not be blank" }
        return ImplicitIntentSpec(
            action = Intent.ACTION_SENDTO,
            dataUri = "smsto:$encoded",
            smsBody = body
        )
    }

    /**
     * 4. 打开地图：ACTION_VIEW + geo:0,0?q=<地址>（按地址搜索位置）
     */
    fun openMapSearchSpec(address: String): ImplicitIntentSpec {
        val trimmed = address.trim()
        require(trimmed.isNotEmpty()) { "Map search address must not be blank" }
        return ImplicitIntentSpec(
            action = Intent.ACTION_VIEW,
            dataUri = "geo:0,0?q=${encodeQueryComponent(trimmed)}"
        )
    }

    /**
     * 5. 编辑邮件：ACTION_SENDTO + mailto:（仅匹配邮件应用）+ 收件人/主题/正文 Extras
     */
    fun composeEmailSpec(
        recipients: List<String>,
        subject: String,
        body: String
    ): ImplicitIntentSpec {
        val cleanedRecipients = recipients.map { it.trim() }.filter { it.isNotEmpty() }
        require(cleanedRecipients.isNotEmpty()) { "At least one email recipient is required" }
        return ImplicitIntentSpec(
            action = Intent.ACTION_SENDTO,
            dataUri = "mailto:",
            emailRecipients = cleanedRecipients,
            subject = subject,
            text = body
        )
    }

    /**
     * 6. 分享文本：ACTION_SEND + text/plain MIME Type + 系统分享选择器标题
     */
    fun shareTextSpec(
        text: String,
        subject: String? = null,
        chooserTitle: String
    ): ImplicitIntentSpec {
        require(text.isNotBlank()) { "Share text must not be blank" }
        return ImplicitIntentSpec(
            action = Intent.ACTION_SEND,
            mimeType = MIME_TEXT_PLAIN,
            subject = subject,
            text = text,
            chooserTitle = chooserTitle
        )
    }

    /**
     * 7. 打开系统设置：Settings.ACTION_SETTINGS
     */
    fun openSystemSettingsSpec(): ImplicitIntentSpec =
        ImplicitIntentSpec(action = Settings.ACTION_SETTINGS)

    private fun encodePhoneNumber(raw: String): String =
        raw.trim().replace("#", "%23")

    private fun encodeQueryComponent(value: String): String =
        URLEncoder.encode(value, Charsets.UTF_8.name()).replace("+", "%20")
}
