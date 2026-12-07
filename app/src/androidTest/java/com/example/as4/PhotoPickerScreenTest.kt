package com.example.as4

import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.core.net.toUri
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.as4.photo.ImageMetadata
import com.example.as4.ui.theme.IntentLabTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PhotoPickerScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun photoPickerScreen_updatesPreviewAndButtonTextAcrossReSelections() {
        var uri by mutableStateOf<Uri?>(null)
        var bitmap by mutableStateOf<ImageBitmap?>(null)
        var metadata by mutableStateOf<ImageMetadata?>(null)
        var pickClicks = 0

        composeRule.setContent {
            IntentLabTheme {
                PhotoPickerScreen(
                    selectedUri = uri,
                    previewBitmap = bitmap,
                    metadata = metadata,
                    isLoading = false,
                    onPickImageClick = { pickClicks++ },
                    onNavigateBack = {}
                )
            }
        }

        composeRule.onNodeWithText("暂无图片").assertIsDisplayed()
        composeRule.onNodeWithText("选择图片").assertIsDisplayed().performClick()
        assertEquals(1, pickClicks)

        composeRule.runOnIdle {
            uri = "content://media/picker/0/com.android.providers.media.photopicker/media/101".toUri()
            bitmap = ImageBitmap(120, 80)
            metadata = ImageMetadata("photo_1.jpg", "image/jpeg", 4096L)
        }

        composeRule.onNodeWithContentDescription("已选中的预览图片").assertIsDisplayed()
        composeRule.onNodeWithText("重新选择").assertIsDisplayed()
        composeRule.onNodeWithText("photo_1.jpg · image/jpeg · 4.0 KB").assertIsDisplayed()
        composeRule.onNodeWithText("暂无图片").assertDoesNotExist()

        composeRule.onNodeWithText("重新选择").performClick()
        assertEquals(2, pickClicks)

        composeRule.runOnIdle {
            uri = "content://media/picker/0/com.android.providers.media.photopicker/media/202".toUri()
            bitmap = ImageBitmap(200, 200)
            metadata = ImageMetadata("photo_2.png", "image/png", 8192L)
        }

        composeRule.onNodeWithText("photo_2.png · image/png · 8.0 KB").assertIsDisplayed()
        composeRule.onNodeWithText("URI：content://media/picker/0/com.android.providers.media.photopicker/media/202")
            .assertIsDisplayed()
    }
}
