package com.example.as4

import android.content.ActivityNotFoundException
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.net.toUri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.as4.photo.ImageMetadata
import com.example.as4.photo.ImageUriLoader
import com.example.as4.ui.components.LabTopBar
import com.example.as4.ui.components.TealActionButton
import com.example.as4.ui.components.configureLabEdgeToEdge
import com.example.as4.ui.theme.IntentLabTheme
import com.example.as4.ui.theme.PreviewBackground
import com.example.as4.ui.theme.PreviewBorder
import com.example.as4.ui.theme.SurfaceWhite
import com.example.as4.ui.theme.TealPrimary
import com.example.as4.ui.theme.TextMuted
import com.example.as4.ui.theme.TextSecondary
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

/**
 * 实验一：Photo Picker 图片选择与预览。
 *
 * 使用 Activity Result API 中的 [ActivityResultContracts.PickVisualMedia] 契约，
 * 通过隐式 Intent 调起系统照片选择器（无需申请存储/媒体读取权限），
 * 仅对用户显式选中的单张图片授予临时只读 URI 访问权限。
 */
class PhotoPickerActivity : ComponentActivity() {

    private var selectedImageUri by mutableStateOf<Uri?>(null)
    private var previewBitmap by mutableStateOf<ImageBitmap?>(null)
    private var imageMetadata by mutableStateOf<ImageMetadata?>(null)
    private var isLoading by mutableStateOf(false)

    private val decodeExecutor = Executors.newSingleThreadExecutor()
    private val loadGeneration = AtomicInteger(0)

    /**
     * 在 Activity 初始化阶段注册 Photo Picker 返回结果回调。
     */
    private val pickMediaLauncher =
        registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) {
                loadImageFromUri(uri, clearExistingOnFailure = false)
            } else {
                Toast.makeText(
                    this,
                    getString(R.string.toast_pick_cancelled),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureLabEdgeToEdge()

        savedInstanceState?.getString(KEY_SELECTED_IMAGE_URI)
            ?.takeIf { it.isNotBlank() }
            ?.let { it.toUri() }
            ?.let { restoredUri ->
                selectedImageUri = restoredUri
                loadImageFromUri(restoredUri, clearExistingOnFailure = true)
            }

        setContent {
            IntentLabTheme {
                PhotoPickerScreen(
                    selectedUri = selectedImageUri,
                    previewBitmap = previewBitmap,
                    metadata = imageMetadata,
                    isLoading = isLoading,
                    onPickImageClick = ::launchPhotoPicker,
                    onNavigateBack = ::finish
                )
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        selectedImageUri?.let { outState.putString(KEY_SELECTED_IMAGE_URI, it.toString()) }
    }

    override fun onDestroy() {
        loadGeneration.incrementAndGet()
        decodeExecutor.shutdownNow()
        super.onDestroy()
    }

    private fun launchPhotoPicker() {
        val request = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        try {
            pickMediaLauncher.launch(request)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(
                this,
                getString(R.string.toast_picker_unavailable),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun loadImageFromUri(uri: Uri, clearExistingOnFailure: Boolean) {
        val generation = loadGeneration.incrementAndGet()
        isLoading = true

        decodeExecutor.execute {
            val bitmap = ImageUriLoader.decodeBitmap(contentResolver, uri)
            val metadata = if (bitmap != null) {
                ImageUriLoader.queryMetadata(contentResolver, uri)
            } else {
                null
            }
            val imageBitmap = bitmap?.asImageBitmap()

            runOnUiThread {
                if (isFinishing || isDestroyed || loadGeneration.get() != generation) {
                    return@runOnUiThread
                }
                isLoading = false
                if (imageBitmap != null) {
                    selectedImageUri = uri
                    previewBitmap = imageBitmap
                    imageMetadata = metadata
                } else {
                    if (clearExistingOnFailure) {
                        selectedImageUri = null
                        previewBitmap = null
                        imageMetadata = null
                    }
                    Toast.makeText(
                        this,
                        getString(R.string.toast_image_load_failed),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    companion object {
        private const val KEY_SELECTED_IMAGE_URI = "selected_image_uri"
    }
}

@Composable
fun PhotoPickerScreen(
    selectedUri: Uri?,
    previewBitmap: ImageBitmap?,
    metadata: ImageMetadata?,
    isLoading: Boolean,
    onPickImageClick: () -> Unit,
    onNavigateBack: () -> Unit
) {
    val hasSelectedImage = previewBitmap != null
    val previewShape = RoundedCornerShape(16.dp)

    Scaffold(
        containerColor = SurfaceWhite,
        topBar = {
            LabTopBar(
                title = stringResource(id = R.string.title_photo_picker),
                onNavigateBack = onNavigateBack
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top
        ) {
            // 图片预览区域：未选择时显示「暂无图片」，选择后显示图片并支持更新
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = previewShape,
                color = PreviewBackground,
                border = BorderStroke(1.dp, PreviewBorder)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(previewShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (previewBitmap != null) {
                        Image(
                            bitmap = previewBitmap,
                            contentDescription = stringResource(id = R.string.cd_selected_image),
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit
                        )
                    } else if (!isLoading) {
                        Text(
                            text = stringResource(id = R.string.photo_placeholder),
                            color = TextSecondary,
                            fontSize = 20.sp,
                            textAlign = TextAlign.Center
                        )
                    }

                    if (isLoading) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    if (previewBitmap != null) {
                                        Color.Black.copy(alpha = 0.25f)
                                    } else {
                                        Color.Transparent
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = TealPrimary)
                                if (previewBitmap == null) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = stringResource(id = R.string.photo_loading),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // 按钮文案随状态在「选择图片」与「重新选择」之间切换（严格对应参考效果图）
            TealActionButton(
                text = stringResource(
                    id = if (hasSelectedImage) {
                        R.string.btn_repick_image
                    } else {
                        R.string.btn_pick_image
                    }
                ),
                onClick = onPickImageClick,
                enabled = !isLoading
            )

            // 选中图片后展示精简的 URI 与文件元信息，体现 URI 媒体访问机制
            if (hasSelectedImage && selectedUri != null) {
                Spacer(modifier = Modifier.height(14.dp))
                val summary = metadata?.toSummaryLine().orEmpty()
                if (summary.isNotEmpty()) {
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                }
                Text(
                    text = stringResource(id = R.string.photo_uri_label, selectedUri.toString()),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            } else {
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}
