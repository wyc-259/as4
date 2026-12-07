package com.example.as4

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.as4.intent.ImplicitIntentSpec
import com.example.as4.intent.IntentFactory
import com.example.as4.ui.components.LabTopBar
import com.example.as4.ui.components.TealActionButton
import com.example.as4.ui.components.configureLabEdgeToEdge
import com.example.as4.ui.theme.IntentLabTheme
import com.example.as4.ui.theme.SurfaceWhite

/**
 * 实验二：使用隐式 Intent 调用系统应用（Intent 工具箱）。
 *
 * 涵盖打开网页、打开拨号界面、编辑短信、打开地图、编辑邮件、分享文本和打开系统设置
 * 共 7 项功能；配合 AndroidManifest.xml 中的 `<queries>` 声明进行 `resolveActivity()` 检测，
 * 并通过 `try-catch` 妥善处理目标应用缺失（[ActivityNotFoundException]）等异常。
 */
class IntentToolboxActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureLabEdgeToEdge()

        val items = buildToolboxItems()

        setContent {
            IntentLabTheme {
                IntentToolboxScreen(
                    items = items,
                    onItemClick = ::launchImplicitIntent,
                    onNavigateBack = ::finish
                )
            }
        }
    }

    private fun buildToolboxItems(): List<ToolboxActionItem> = listOf(
        ToolboxActionItem(
            label = getString(R.string.btn_open_web),
            spec = IntentFactory.openWebPageSpec(
                url = getString(R.string.default_web_url)
            )
        ),
        ToolboxActionItem(
            label = getString(R.string.btn_open_dialer),
            spec = IntentFactory.openDialerSpec(
                phoneNumber = getString(R.string.default_phone_number)
            )
        ),
        ToolboxActionItem(
            label = getString(R.string.btn_compose_sms),
            spec = IntentFactory.composeSmsSpec(
                recipient = getString(R.string.default_sms_recipient),
                body = getString(R.string.default_sms_body)
            )
        ),
        ToolboxActionItem(
            label = getString(R.string.btn_open_map),
            spec = IntentFactory.openMapSearchSpec(
                address = getString(R.string.default_map_address)
            )
        ),
        ToolboxActionItem(
            label = getString(R.string.btn_compose_email),
            spec = IntentFactory.composeEmailSpec(
                recipients = listOf(getString(R.string.default_email_recipient)),
                subject = getString(R.string.default_email_subject),
                body = getString(R.string.default_email_body)
            )
        ),
        ToolboxActionItem(
            label = getString(R.string.btn_share_text),
            spec = IntentFactory.shareTextSpec(
                text = getString(R.string.default_share_text),
                subject = getString(R.string.default_share_subject),
                chooserTitle = getString(R.string.share_chooser_title)
            )
        ),
        ToolboxActionItem(
            label = getString(R.string.btn_open_settings),
            spec = IntentFactory.openSystemSettingsSpec()
        )
    )

    /**
     * 安全启动隐式 Intent：
     * 1. 先对原始 Intent 调用 resolveActivity() 检查是否存在可处理组件（避免直接检查 createChooser）；
     * 2. 再用 try-catch 兜底捕获 ActivityNotFoundException / SecurityException，防止崩溃。
     */
    private fun launchImplicitIntent(item: ToolboxActionItem) {
        val targetIntent = item.spec.toIntent()
        if (targetIntent.resolveActivity(packageManager) == null) {
            showToast(getString(R.string.error_no_app_found, item.label))
            return
        }

        val launchIntent = item.spec.chooserTitle?.let { title ->
            Intent.createChooser(targetIntent, title)
        } ?: targetIntent

        try {
            startActivity(launchIntent)
        } catch (_: ActivityNotFoundException) {
            showToast(getString(R.string.error_no_app_found, item.label))
        } catch (_: SecurityException) {
            showToast(getString(R.string.error_no_permission, item.label))
        }
    }

    private fun showToast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}

data class ToolboxActionItem(
    val label: String,
    val spec: ImplicitIntentSpec
)

@Composable
fun IntentToolboxScreen(
    items: List<ToolboxActionItem>,
    onItemClick: (ToolboxActionItem) -> Unit,
    onNavigateBack: () -> Unit
) {
    Scaffold(
        containerColor = SurfaceWhite,
        topBar = {
            LabTopBar(
                title = stringResource(id = R.string.title_intent_toolbox),
                onNavigateBack = onNavigateBack
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items.forEach { item ->
                TealActionButton(
                    text = item.label,
                    onClick = { onItemClick(item) }
                )
            }
        }
    }
}
