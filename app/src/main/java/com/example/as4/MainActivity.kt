package com.example.as4

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.as4.ui.components.LabTopBar
import com.example.as4.ui.components.TealActionButton
import com.example.as4.ui.components.configureLabEdgeToEdge
import com.example.as4.ui.theme.CardBackground
import com.example.as4.ui.theme.CardBorder
import com.example.as4.ui.theme.IntentLabTheme
import com.example.as4.ui.theme.OnTealContainer
import com.example.as4.ui.theme.SurfaceWhite
import com.example.as4.ui.theme.TealContainer
import com.example.as4.ui.theme.TextPrimary
import com.example.as4.ui.theme.TextSecondary

/**
 * 实验四主入口页面：通过显式 Intent 分别启动实验一与实验二 Activity。
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureLabEdgeToEdge()

        setContent {
            IntentLabTheme {
                MainLauncherScreen(
                    onOpenPhotoPicker = {
                        // 显式 Intent：直接指定目标组件 PhotoPickerActivity
                        startActivity(Intent(this, PhotoPickerActivity::class.java))
                    },
                    onOpenIntentToolbox = {
                        // 显式 Intent：直接指定目标组件 IntentToolboxActivity
                        startActivity(Intent(this, IntentToolboxActivity::class.java))
                    }
                )
            }
        }
    }
}

@Composable
private fun MainLauncherScreen(
    onOpenPhotoPicker: () -> Unit,
    onOpenIntentToolbox: () -> Unit
) {
    Scaffold(
        containerColor = SurfaceWhite,
        topBar = {
            LabTopBar(title = stringResource(id = R.string.app_name))
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Text(
                text = stringResource(id = R.string.main_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )

            ExperimentEntryCard(
                badge = stringResource(id = R.string.exp1_badge),
                title = stringResource(id = R.string.exp1_title),
                description = stringResource(id = R.string.exp1_desc),
                buttonText = stringResource(id = R.string.exp1_action),
                onClick = onOpenPhotoPicker
            )

            ExperimentEntryCard(
                badge = stringResource(id = R.string.exp2_badge),
                title = stringResource(id = R.string.exp2_title),
                description = stringResource(id = R.string.exp2_desc),
                buttonText = stringResource(id = R.string.exp2_action),
                onClick = onOpenIntentToolbox
            )
        }
    }
}

@Composable
private fun ExperimentEntryCard(
    badge: String,
    title: String,
    description: String,
    buttonText: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = CardBackground,
        border = BorderStroke(1.dp, CardBorder)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = TealContainer
            ) {
                Text(
                    text = badge,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = OnTealContainer
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(16.dp))
            TealActionButton(
                text = buttonText,
                onClick = onClick
            )
        }
    }
}
