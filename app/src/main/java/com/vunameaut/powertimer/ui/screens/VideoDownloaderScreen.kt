package com.vunameaut.powertimer.ui.screens

import android.annotation.SuppressLint
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.vunameaut.powertimer.downloader.DirectVideoExtractor
import com.vunameaut.powertimer.downloader.DownloadPreference
import com.vunameaut.powertimer.downloader.DownloadStatus
import com.vunameaut.powertimer.downloader.DownloadTaskState
import com.vunameaut.powertimer.downloader.ExtractedMediaItem
import com.vunameaut.powertimer.downloader.ExtractedVideo
import com.vunameaut.powertimer.downloader.MediaActionType
import com.vunameaut.powertimer.downloader.MediaType
import com.vunameaut.powertimer.downloader.StoryLoginRequiredException
import com.vunameaut.powertimer.downloader.VideoFormatOption
import com.vunameaut.powertimer.downloader.VideoPlatform
import com.vunameaut.powertimer.service.VideoDownloadService
import com.vunameaut.powertimer.ui.theme.AccentAmber
import com.vunameaut.powertimer.ui.theme.AccentCyan
import com.vunameaut.powertimer.ui.theme.AccentGreen
import com.vunameaut.powertimer.ui.theme.AccentPink
import com.vunameaut.powertimer.ui.theme.AccentPurple
import com.vunameaut.powertimer.ui.theme.AccentRed
import com.vunameaut.powertimer.ui.theme.DarkBackground
import com.vunameaut.powertimer.ui.theme.DarkSurface
import com.vunameaut.powertimer.ui.theme.DarkSurfaceVariant
import com.vunameaut.powertimer.ui.theme.OutlineSoft
import com.vunameaut.powertimer.ui.theme.TextPrimary
import com.vunameaut.powertimer.ui.theme.TextSecondary
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VideoDownloaderTool(
    onExit: () -> Unit
) {
    BackHandler(onBack = onExit)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        VideoDownloadService.ensureHistoryLoaded(context)
        DirectVideoExtractor.verifyActiveSessions(context)
    }

    val tasks by VideoDownloadService.tasks.collectAsState()
    val pendingShared by VideoDownloadService.pendingSharedDownload.collectAsState()
    val sessionVersion by DirectVideoExtractor.sessionStateVersion.collectAsState()
    var urlInput by rememberSaveable { mutableStateOf("") }
    var selectedPreference by remember {
        mutableStateOf(DirectVideoExtractor.getDownloadPreference(context))
    }
    var sharedUrlForChoice by remember { mutableStateOf<String?>(null) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var serverUrlInput by remember { mutableStateOf(DirectVideoExtractor.getServerUrl(context)) }
    var isUpdatingYtdlp by remember { mutableStateOf(false) }

    // Format / Quality Picker state
    var isInspectingFormats by remember { mutableStateOf(false) }
    var extractedForPicker by remember { mutableStateOf<ExtractedVideo?>(null) }

    LaunchedEffect(pendingShared?.requestId) {
        val req = pendingShared
        if (req != null) {
            urlInput = req.url
            sharedUrlForChoice = req.url
            VideoDownloadService.clearPendingSharedUrl(req.requestId)
        }
    }

    // Story Login WebView dialog state
    var loginDialogPlatform by remember { mutableStateOf<VideoPlatform?>(null) }
    var pendingRetryUrlAfterLogin by remember { mutableStateOf<String?>(null) }
    var loginStatusTick by remember { mutableIntStateOf(0) }

    val fbLoggedIn = remember(loginStatusTick, sessionVersion) {
        DirectVideoExtractor.hasPlatformLogin(context, VideoPlatform.FACEBOOK)
    }
    val igLoggedIn = remember(loginStatusTick, sessionVersion) {
        DirectVideoExtractor.hasPlatformLogin(context, VideoPlatform.INSTAGRAM)
    }
    val fbSessionExpired = remember(loginStatusTick, sessionVersion) {
        DirectVideoExtractor.isPlatformSessionExpired(context, VideoPlatform.FACEBOOK)
    }
    val igSessionExpired = remember(loginStatusTick, sessionVersion) {
        DirectVideoExtractor.isPlatformSessionExpired(context, VideoPlatform.INSTAGRAM)
    }

    val detectedPlatform = remember(urlInput) {
        val extracted = VideoPlatform.extractFirstUrl(urlInput)
        if (extracted != null) VideoPlatform.detect(extracted) else null
    }

    fun inspectAndPickFormat(rawText: String) {
        val validUrl = VideoPlatform.extractFirstUrl(rawText)
        if (validUrl.isNullOrBlank()) {
            Toast.makeText(
                context,
                "Vui lòng dán đường link hợp lệ (TikTok, Facebook, Instagram, YouTube, X...)",
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        if (isInspectingFormats) return
        isInspectingFormats = true
        scope.launch {
            val res = DirectVideoExtractor.extract(context, validUrl)
            isInspectingFormats = false
            res.fold(
                onSuccess = { extracted ->
                    extractedForPicker = extracted
                },
                onFailure = { err ->
                    if (err is StoryLoginRequiredException) {
                        pendingRetryUrlAfterLogin = validUrl
                        loginDialogPlatform = err.platform
                        Toast.makeText(
                            context,
                            "Story yêu cầu đăng nhập ${err.platform.displayName} 1 lần để tải!",
                            Toast.LENGTH_LONG
                        ).show()
                    } else {
                        Toast.makeText(
                            context,
                            err.message ?: "Không thể phân tích link này",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            )
        }
    }

    fun triggerDownload(rawText: String, forceAskFormat: Boolean = false) {
        val validUrl = VideoPlatform.extractFirstUrl(rawText)
        if (validUrl.isNullOrBlank()) {
            Toast.makeText(
                context,
                "Vui lòng dán đường link hợp lệ (TikTok, Facebook, Instagram, YouTube, X...)",
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        if (forceAskFormat || selectedPreference == DownloadPreference.ASK_FORMAT) {
            inspectAndPickFormat(validUrl)
            return
        }
        VideoDownloadService.startDownload(context, validUrl, selectedPreference)
        urlInput = ""
        val modeLabel = when (selectedPreference) {
            DownloadPreference.AUDIO_MP3 -> "nhạc MP3"
            DownloadPreference.VIDEO_SD -> "video SD"
            else -> "video/ảnh HD"
        }
        Toast.makeText(
            context,
            "Đang tải $modeLabel từ ${VideoPlatform.detect(validUrl).displayName}...",
            Toast.LENGTH_SHORT
        ).show()
    }

    fun pasteFromClipboard(): String? {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val text = clipboard?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()
        return text?.takeIf { it.isNotBlank() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF101322),
                        DarkBackground,
                        DarkBackground
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = onExit,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(DarkSurface)
                                .border(1.dp, OutlineSoft, CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Quay lại",
                                tint = TextPrimary
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Tải Video & Ảnh Đa Năng",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                            )
                            Text(
                                text = "Video HD/SD • Nhạc MP3 • Full Album Ảnh • Story",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = TextSecondary
                                )
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IconButton(
                            onClick = {
                                serverUrlInput = DirectVideoExtractor.getServerUrl(context)
                                showSettingsDialog = true
                            },
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(DarkSurface)
                                .border(1.dp, OutlineSoft, CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Cài đặt",
                                tint = AccentCyan
                            )
                        }
                    }
                }
            }

            // Engine Banner + Story Account Status
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = DarkSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = 1.dp,
                            brush = Brush.horizontalGradient(
                                listOf(AccentPink.copy(alpha = 0.5f), AccentCyan.copy(alpha = 0.5f))
                            ),
                            shape = RoundedCornerShape(20.dp)
                        )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(AccentGreen.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Smartphone,
                                    contentDescription = null,
                                    tint = AccentGreen,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Hỗ trợ Video nhiều chất lượng, MP3 & Full Album Ảnh",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        color = AccentGreen,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                Text(
                                    text = "Tự động tải trọn bộ ảnh Carousel (IG/TikTok/FB/X) • Tách nhạc MP3 siêu tốc",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = TextSecondary,
                                        fontSize = 11.5.sp
                                    )
                                )
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                VideoPlatform.TIKTOK,
                                VideoPlatform.DOUYIN,
                                VideoPlatform.FACEBOOK,
                                VideoPlatform.INSTAGRAM,
                                VideoPlatform.YOUTUBE,
                                VideoPlatform.TWITTER,
                                VideoPlatform.THREADS
                            ).forEach { pf ->
                                PlatformBadge(platform = pf)
                            }
                        }

                        // Story Account Quick Bar (FB & IG Stories)
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(DarkSurfaceVariant.copy(alpha = 0.65f))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(vertical = 2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Key,
                                    contentDescription = null,
                                    tint = AccentAmber,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Tải Story:",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            StoryLoginChip(
                                label = when {
                                    fbSessionExpired -> "⚠️ FB đã đăng xuất"
                                    fbLoggedIn -> "FB Story ✓"
                                    else -> "Đăng nhập FB"
                                },
                                isLoggedIn = fbLoggedIn,
                                isExpired = fbSessionExpired,
                                accentColor = VideoPlatform.FACEBOOK.badgeColor,
                                onClick = { loginDialogPlatform = VideoPlatform.FACEBOOK }
                            )
                            StoryLoginChip(
                                label = when {
                                    igSessionExpired -> "⚠️ IG đã đăng xuất"
                                    igLoggedIn -> "IG Story ✓"
                                    else -> "Đăng nhập IG"
                                },
                                isLoggedIn = igLoggedIn,
                                isExpired = igSessionExpired,
                                accentColor = VideoPlatform.INSTAGRAM.badgeColor,
                                onClick = { loginDialogPlatform = VideoPlatform.INSTAGRAM }
                            )
                        }

                        if (fbSessionExpired || igSessionExpired) {
                            val expiredNames = buildList {
                                if (fbSessionExpired) add("Facebook")
                                if (igSessionExpired) add("Instagram")
                            }.joinToString(" & ")
                            val targetPlatform = if (fbSessionExpired) VideoPlatform.FACEBOOK else VideoPlatform.INSTAGRAM
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = AccentRed.copy(alpha = 0.14f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, AccentRed.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                                    .clickable { loginDialogPlatform = targetPlatform }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ErrorOutline,
                                        contentDescription = null,
                                        tint = AccentRed,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Tài khoản $expiredNames đã bị đăng xuất!",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                color = AccentRed,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                        Text(
                                            text = "Phiên cũ không còn hiệu lực (có thể do bạn vừa đổi mật khẩu). Chạm vào đây để đăng nhập lại!",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = TextPrimary.copy(alpha = 0.85f),
                                                fontSize = 11.sp
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // URL Input, Mode Selector & Action Card
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = DarkSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, OutlineSoft, RoundedCornerShape(22.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Đường dẫn Video / Story / Bài Ảnh",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    color = TextPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                            if (detectedPlatform != null) {
                                PlatformBadge(platform = detectedPlatform)
                            }
                        }

                        OutlinedTextField(
                            value = urlInput,
                            onValueChange = { urlInput = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = {
                                Text(
                                    text = "Dán link Video, Story, Reels hoặc bài đăng nhiều ảnh...",
                                    color = TextSecondary.copy(alpha = 0.7f),
                                    fontSize = 13.5.sp
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Link,
                                    contentDescription = null,
                                    tint = detectedPlatform?.badgeColor ?: AccentCyan
                                )
                            },
                            trailingIcon = {
                                if (urlInput.isNotBlank()) {
                                    IconButton(onClick = { urlInput = "" }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Clear,
                                            contentDescription = "Xoá",
                                            tint = TextSecondary
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = AccentCyan,
                                unfocusedBorderColor = OutlineSoft,
                                focusedContainerColor = DarkSurfaceVariant.copy(alpha = 0.55f),
                                unfocusedContainerColor = DarkSurfaceVariant.copy(alpha = 0.35f),
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            )
                        )

                        // Format / Quality Preference Selector
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Chế độ tải nhanh trong app (Chia sẻ link từ app khác sẽ luôn hỏi bạn chọn định dạng trước):",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = TextSecondary,
                                    fontSize = 11.5.sp
                                )
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                DownloadPreference.entries.forEach { pref ->
                                    val isSelected = selectedPreference == pref
                                    val chipColor = when (pref) {
                                        DownloadPreference.AUTO_HD -> AccentGreen
                                        DownloadPreference.VIDEO_SD -> AccentCyan
                                        DownloadPreference.AUDIO_MP3 -> AccentAmber
                                        DownloadPreference.ASK_FORMAT -> AccentPurple
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                if (isSelected) chipColor.copy(alpha = 0.22f)
                                                else DarkSurfaceVariant.copy(alpha = 0.5f)
                                            )
                                            .border(
                                                width = if (isSelected) 1.5.dp else 1.dp,
                                                color = if (isSelected) chipColor else OutlineSoft,
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                            .clickable {
                                                selectedPreference = pref
                                                DirectVideoExtractor.setDownloadPreference(context, pref)
                                            }
                                            .padding(horizontal = 11.dp, vertical = 7.dp)
                                    ) {
                                        Text(
                                            text = pref.shortLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = if (isSelected) chipColor else TextSecondary,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                fontSize = 12.sp
                                            )
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val clip = pasteFromClipboard()
                                    if (clip != null) {
                                        urlInput = clip
                                        val valid = VideoPlatform.extractFirstUrl(clip)
                                        if (valid != null) {
                                            triggerDownload(valid)
                                        }
                                    } else {
                                        Toast.makeText(
                                            context,
                                            "Bộ nhớ tạm (Clipboard) đang trống",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, AccentCyan.copy(alpha = 0.6f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentCyan)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentPaste,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Dán & Tải",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.5.sp
                                )
                            }

                            Button(
                                onClick = { triggerDownload(urlInput) },
                                enabled = !isInspectingFormats,
                                modifier = Modifier
                                    .weight(1.25f)
                                    .height(48.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AccentPink,
                                    contentColor = Color.White
                                )
                            ) {
                                if (isInspectingFormats) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = Color.White
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Đang phân tích...",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Download,
                                        contentDescription = null,
                                        modifier = Modifier.size(19.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (selectedPreference == DownloadPreference.ASK_FORMAT) {
                                            "Chọn Chất Lượng"
                                        } else {
                                            "Tải Ngay"
                                        },
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                }
                            }
                        }

                        // Secondary Button: Always allow inspecting formats/qualities/photos on demand
                        OutlinedButton(
                            onClick = {
                                val target = urlInput.ifBlank { pasteFromClipboard().orEmpty() }
                                if (target.isNotBlank() && urlInput.isBlank()) {
                                    urlInput = target
                                }
                                inspectAndPickFormat(target)
                            },
                            enabled = !isInspectingFormats,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, AccentPurple.copy(alpha = 0.55f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentPurple)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Phân tích Link & Chọn Chất lượng (1080p / 720p / SD / MP3 / Ảnh)",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Section Title for Queue & History
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Tiến trình & Lịch sử tải (${tasks.size})",
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    if (tasks.any { it.status == DownloadStatus.COMPLETED || it.status == DownloadStatus.FAILED }) {
                        TextButton(
                            onClick = { VideoDownloadService.clearCompletedHistory(context) }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Dọn lịch sử",
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }

            if (tasks.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = DarkSurface.copy(alpha = 0.65f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, OutlineSoft.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 36.dp, horizontal = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudDone,
                                contentDescription = null,
                                tint = TextSecondary.copy(alpha = 0.6f),
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = "Chưa có mục tải nào trong danh sách",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Medium
                                )
                            )
                            Text(
                                text = "Dán link Video, Story hoặc bài đăng nhiều ảnh vào ô phía trên — hoặc chọn Chia sẻ → Tải Video (Tools Hub).",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = TextSecondary
                                ),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(items = tasks, key = { it.id }) { task ->
                    DownloadTaskCard(
                        task = task,
                        onCancel = { VideoDownloadService.cancelDownload(context, task.id) },
                        onRetry = {
                            VideoDownloadService.removeTaskFromHistory(context, task.id)
                            VideoDownloadService.startDownload(context, task.sourceUrl, selectedPreference)
                        },
                        onLoginAndRetry = {
                            pendingRetryUrlAfterLogin = task.sourceUrl
                            VideoDownloadService.removeTaskFromHistory(context, task.id)
                            loginDialogPlatform = if (task.platform == VideoPlatform.INSTAGRAM) {
                                VideoPlatform.INSTAGRAM
                            } else {
                                VideoPlatform.FACEBOOK
                            }
                        },
                        onPickFormat = {
                            urlInput = task.sourceUrl
                            inspectAndPickFormat(task.sourceUrl)
                        },
                        onRemove = { VideoDownloadService.removeTaskFromHistory(context, task.id) },
                        onOpenMedia = { openSavedMedia(context, task) },
                        onShareMedia = { shareSavedMedia(context, task) }
                    )
                }
            }
        }
    }

    // Shared Link Format Chooser Dialog (triggered whenever user shares a link into Tools Hub)
    val pendingChoiceUrl = sharedUrlForChoice
    if (pendingChoiceUrl != null) {
        SharedLinkFormatChooserDialog(
            url = pendingChoiceUrl,
            onDismiss = { sharedUrlForChoice = null },
            onSelectQuickPreference = { pref ->
                sharedUrlForChoice = null
                urlInput = ""
                VideoDownloadService.startDownload(context, pendingChoiceUrl, pref)
                val label = when (pref) {
                    DownloadPreference.AUDIO_MP3 -> "âm thanh MP3"
                    DownloadPreference.VIDEO_SD -> "video MP4 SD"
                    else -> "video MP4 HD / Full Ảnh"
                }
                Toast.makeText(
                    context,
                    "Đang tải $label từ ${VideoPlatform.detect(pendingChoiceUrl).displayName}...",
                    Toast.LENGTH_SHORT
                ).show()
            },
            onInspectDetailedFormats = {
                sharedUrlForChoice = null
                inspectAndPickFormat(pendingChoiceUrl)
            },
            onPasteOnly = {
                sharedUrlForChoice = null
                Toast.makeText(context, "Đã dán link — sẵn sàng chọn cách tải!", Toast.LENGTH_SHORT).show()
            }
        )
    }

    // Format / Quality & Multi-Photo Picker Dialog
    val currentExtracted = extractedForPicker
    if (currentExtracted != null) {
        FormatSelectionDialog(
            extracted = currentExtracted,
            onDismiss = { extractedForPicker = null },
            onSelectFormat = { fmt ->
                extractedForPicker = null
                urlInput = ""
                VideoDownloadService.startDownloadWithFormat(
                    context = context,
                    extracted = currentExtracted,
                    selectedFormat = fmt,
                    downloadAllPhotos = false
                )
                Toast.makeText(
                    context,
                    "Đang tải: ${fmt.label}",
                    Toast.LENGTH_SHORT
                ).show()
            },
            onDownloadAllPhotos = {
                extractedForPicker = null
                urlInput = ""
                VideoDownloadService.startDownloadWithFormat(
                    context = context,
                    extracted = currentExtracted,
                    selectedFormat = null,
                    downloadAllPhotos = true
                )
                Toast.makeText(
                    context,
                    "Đang tải trọn bộ ${currentExtracted.mediaItems.size} ảnh...",
                    Toast.LENGTH_SHORT
                ).show()
            },
            onDownloadSingleMediaItem = { idx, item ->
                extractedForPicker = null
                urlInput = ""
                val itemLabel = "Ảnh ${idx + 1}/${currentExtracted.mediaItems.size}"
                val singleFormat = VideoFormatOption(
                    id = "item_${idx + 1}",
                    label = itemLabel,
                    qualityBadge = "Ảnh #${idx + 1}",
                    downloadUrl = item.url,
                    mediaType = item.mediaType,
                    ext = item.ext,
                    headers = item.headers.ifEmpty { currentExtracted.headers }
                )
                VideoDownloadService.startDownloadWithFormat(
                    context = context,
                    extracted = currentExtracted,
                    selectedFormat = singleFormat,
                    downloadAllPhotos = false
                )
                Toast.makeText(
                    context,
                    "Đang tải $itemLabel...",
                    Toast.LENGTH_SHORT
                ).show()
            }
        )
    }

    // Story Login WebView Dialog
    val currentLoginPlatform = loginDialogPlatform
    if (currentLoginPlatform != null) {
        StoryWebViewLoginDialog(
            platform = currentLoginPlatform,
            onDismiss = {
                loginDialogPlatform = null
                pendingRetryUrlAfterLogin = null
            },
            onLoginSuccess = { cookie ->
                DirectVideoExtractor.setPlatformCookie(context, currentLoginPlatform, cookie)
                loginStatusTick++
                loginDialogPlatform = null
                Toast.makeText(
                    context,
                    "Đã kết nối tài khoản ${currentLoginPlatform.displayName} thành công!",
                    Toast.LENGTH_SHORT
                ).show()
                val retryUrl = pendingRetryUrlAfterLogin
                pendingRetryUrlAfterLogin = null
                if (!retryUrl.isNullOrBlank()) {
                    VideoDownloadService.startDownload(context, retryUrl, selectedPreference)
                }
            },
            onLogout = {
                DirectVideoExtractor.clearPlatformCookie(context, currentLoginPlatform)
                loginStatusTick++
                loginDialogPlatform = null
                Toast.makeText(
                    context,
                    "Đã xoá phiên đăng nhập ${currentLoginPlatform.displayName}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        )
    }

    if (showSettingsDialog) {
        AlertDialog(
            onDismissRequest = { showSettingsDialog = false },
            containerColor = DarkSurface,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = {
                Text(
                    text = "Cấu hình Trình Tải Video & Story",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Ứng dụng sử dụng bộ trích xuất trực tiếp siêu nhẹ kết hợp Server API Online:",
                        fontSize = 13.sp,
                        color = TextSecondary
                    )
                    OutlinedTextField(
                        value = serverUrlInput,
                        onValueChange = { serverUrlInput = it },
                        label = { Text("Địa chỉ Server API Online") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AccentCyan,
                            unfocusedBorderColor = OutlineSoft,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )
                    OutlinedButton(
                        onClick = {
                            if (!isUpdatingYtdlp) {
                                isUpdatingYtdlp = true
                                DirectVideoExtractor.setServerUrl(
                                    context,
                                    serverUrlInput.ifBlank { DirectVideoExtractor.DEFAULT_SERVER_URL }
                                )
                                scope.launch {
                                    val res = DirectVideoExtractor.checkServerHealth(context)
                                    isUpdatingYtdlp = false
                                    val msg = res.fold(
                                        onSuccess = { "Kết nối thành công: $it" },
                                        onFailure = { "Không kết nối được Server: ${it.message}" }
                                    )
                                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isUpdatingYtdlp) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = AccentCyan
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Đang kiểm tra kết nối Server API...")
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Kiểm tra kết nối Server API")
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Tài khoản tải Story (Facebook / Instagram yêu cầu đăng nhập để xem Story):",
                        fontSize = 12.5.sp,
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                showSettingsDialog = false
                                loginDialogPlatform = VideoPlatform.FACEBOOK
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = if (fbLoggedIn) "FB: Đã kết nối" else "Đăng nhập FB",
                                fontSize = 12.sp,
                                color = if (fbLoggedIn) AccentGreen else AccentCyan
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                showSettingsDialog = false
                                loginDialogPlatform = VideoPlatform.INSTAGRAM
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = if (igLoggedIn) "IG: Đã kết nối" else "Đăng nhập IG",
                                fontSize = 12.sp,
                                color = if (igLoggedIn) AccentGreen else AccentPink
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        DirectVideoExtractor.setServerUrl(
                            context,
                            serverUrlInput.ifBlank { DirectVideoExtractor.DEFAULT_SERVER_URL }
                        )
                        showSettingsDialog = false
                        Toast.makeText(context, "Đã lưu cấu hình!", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentCyan, contentColor = Color.Black)
                ) {
                    Text("Lưu", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        serverUrlInput = DirectVideoExtractor.DEFAULT_SERVER_URL
                    }
                ) {
                    Text("Mặc định", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun StoryLoginChip(
    label: String,
    isLoggedIn: Boolean,
    isExpired: Boolean = false,
    accentColor: Color,
    onClick: () -> Unit
) {
    val color = when {
        isExpired -> AccentRed
        isLoggedIn -> AccentGreen
        else -> accentColor
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.16f))
            .border(1.dp, color.copy(alpha = 0.55f), RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                color = color,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp
            )
        )
    }
}

@Composable
private fun SharedLinkFormatChooserDialog(
    url: String,
    onDismiss: () -> Unit,
    onSelectQuickPreference: (DownloadPreference) -> Unit,
    onInspectDetailedFormats: () -> Unit,
    onPasteOnly: () -> Unit
) {
    val platform = remember(url) { VideoPlatform.detect(url) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = DarkSurface,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .border(1.dp, OutlineSoft, RoundedCornerShape(24.dp))
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PlatformBadge(platform = platform)
                        Text(
                            text = "Chọn định dạng muốn tải",
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Clear,
                            contentDescription = "Đóng",
                            tint = TextSecondary
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = DarkSurfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = url,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = TextSecondary,
                            fontSize = 11.5.sp
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                SharedChoiceCard(
                    icon = Icons.Rounded.VideoFile,
                    title = "Video MP4 (HD / Không logo / Full Ảnh)",
                    subtitle = "Tải chất lượng cao nhất có sẵn hoặc trọn bộ ảnh",
                    accentColor = AccentGreen,
                    onClick = { onSelectQuickPreference(DownloadPreference.AUTO_HD) }
                )

                SharedChoiceCard(
                    icon = Icons.Rounded.HighQuality,
                    title = "Video MP4 (SD — Nhẹ máy)",
                    subtitle = "Dung lượng gọn, tiết kiệm dữ liệu",
                    accentColor = AccentCyan,
                    onClick = { onSelectQuickPreference(DownloadPreference.VIDEO_SD) }
                )

                SharedChoiceCard(
                    icon = Icons.Rounded.MusicNote,
                    title = "Âm thanh MP3 (Tách nhạc từ Video)",
                    subtitle = "Chỉ lấy tiếng / nhạc nền để nghe hoặc làm soundboard",
                    accentColor = AccentAmber,
                    onClick = { onSelectQuickPreference(DownloadPreference.AUDIO_MP3) }
                )

                SharedChoiceCard(
                    icon = Icons.Rounded.Tune,
                    title = "Phân tích & Chọn từng định dạng chi tiết",
                    subtitle = "Xem danh sách 1080p, 720p, MP3, tải lẻ từng ảnh...",
                    accentColor = AccentPurple,
                    onClick = onInspectDetailedFormats
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onPasteOnly) {
                        Text("Chỉ dán link (Chưa tải)", color = TextSecondary, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun SharedChoiceCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    accentColor: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = DarkSurfaceVariant.copy(alpha = 0.6f),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                )
            }
            Icon(
                imageVector = Icons.Rounded.Download,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun FormatSelectionDialog(
    extracted: ExtractedVideo,
    onDismiss: () -> Unit,
    onSelectFormat: (VideoFormatOption) -> Unit,
    onDownloadAllPhotos: () -> Unit,
    onDownloadSingleMediaItem: (Int, ExtractedMediaItem) -> Unit
) {
    val scrollState = rememberScrollState()
    val hasLivePhoto = remember(extracted) {
        extracted.mediaItems.any { !it.liveVideoUrl.isNullOrBlank() }
    }
    val livePhotoFormats = remember(extracted) {
        extracted.formats.filter {
            it.actionType == MediaActionType.LIVE_PHOTO_MOTION_JPG ||
                it.actionType == MediaActionType.LIVE_VIDEO_WITH_MUSIC ||
                it.actionType == MediaActionType.PHOTO_SLIDESHOW_WITH_MUSIC
        }
    }
    val videoFormats = remember(extracted) {
        extracted.formats.filter {
            it.mediaType == MediaType.VIDEO &&
                it.actionType == MediaActionType.DIRECT_STREAM
        }
    }
    val audioFormats = remember(extracted) {
        val rawAudio = extracted.formats.filter { it.mediaType == MediaType.AUDIO }
        if (rawAudio.isNotEmpty()) {
            rawAudio
        } else if (videoFormats.isNotEmpty()) {
            val firstVideo = videoFormats.first()
            listOf(
                VideoFormatOption(
                    id = "extract_mp3_from_video",
                    label = "🎵 Tách nhạc MP3 từ Video",
                    qualityBadge = "MP3",
                    downloadUrl = firstVideo.downloadUrl,
                    mediaType = MediaType.AUDIO,
                    ext = "m4a",
                    extractAudioFromVideo = true,
                    headers = firstVideo.headers.ifEmpty { extracted.headers }
                )
            )
        } else {
            emptyList()
        }
    }
    val imageFormats = remember(extracted) {
        extracted.formats.filter {
            it.mediaType == MediaType.IMAGE &&
                it.actionType == MediaActionType.DIRECT_STREAM
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = DarkSurface,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 640.dp)
                .border(1.dp, OutlineSoft, RoundedCornerShape(24.dp))
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(scrollState),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PlatformBadge(platform = extracted.platform)
                        Text(
                            text = "Tuỳ chọn Tải về",
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Clear,
                            contentDescription = "Đóng",
                            tint = TextSecondary
                        )
                    }
                }

                Text(
                    text = extracted.title,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                // Live Photo & Photo-to-Video with Music options (ưu tiên hiển thị trên cùng)
                if (livePhotoFormats.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = AccentPink.copy(alpha = 0.11f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, AccentPink.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = AccentPink,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = if (hasLivePhoto) {
                                        "✨ Tùy chọn Ảnh Live & Video có nhạc"
                                    } else {
                                        "🎬 Tạo Video có nhạc từ Ảnh Story"
                                    },
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        color = AccentPink,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                            livePhotoFormats.forEach { fmt ->
                                FormatOptionRow(
                                    fmt = fmt,
                                    accentColor = AccentPink,
                                    onClick = { onSelectFormat(fmt) }
                                )
                            }
                        }
                    }
                }

                // Multi-photo / Carousel section
                if (extracted.mediaItems.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = AccentGreen.copy(alpha = 0.12f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, AccentGreen.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Collections,
                                    contentDescription = null,
                                    tint = AccentGreen,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = if (hasLivePhoto) {
                                        "Hoặc tải ảnh tĩnh gốc (${extracted.mediaItems.size} ảnh)"
                                    } else {
                                        "Phát hiện bài đăng chứa ${extracted.mediaItems.size} ảnh/slide"
                                    },
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        color = AccentGreen,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }

                            Button(
                                onClick = onDownloadAllPhotos,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AccentGreen,
                                    contentColor = Color.Black
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Tải toàn bộ ${extracted.mediaItems.size} ảnh gốc (Full HD)",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp
                                )
                            }

                            if (extracted.mediaItems.size > 1) {
                                Text(
                                    text = "Hoặc bấm để tải lẻ từng ảnh:",
                                    style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary)
                                )
                                @OptIn(ExperimentalLayoutApi::class)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    extracted.mediaItems.forEachIndexed { idx, item ->
                                        OutlinedButton(
                                            onClick = { onDownloadSingleMediaItem(idx, item) },
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            border = BorderStroke(1.dp, AccentCyan.copy(alpha = 0.5f))
                                        ) {
                                            Text(
                                                text = "Ảnh ${idx + 1}",
                                                fontSize = 11.5.sp,
                                                color = AccentCyan
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Video Qualities section
                if (videoFormats.isNotEmpty()) {
                    Text(
                        text = "🎬 Chọn chất lượng Video (MP4):",
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = AccentCyan,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    videoFormats.forEach { fmt ->
                        FormatOptionRow(
                            fmt = fmt,
                            accentColor = AccentCyan,
                            onClick = { onSelectFormat(fmt) }
                        )
                    }
                }

                // Single Image Formats (when not a multi-photo carousel)
                if (extracted.mediaItems.isEmpty() && imageFormats.isNotEmpty()) {
                    Text(
                        text = "🖼️ Tải Ảnh gốc:",
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = AccentGreen,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    imageFormats.forEach { fmt ->
                        FormatOptionRow(
                            fmt = fmt,
                            accentColor = AccentGreen,
                            onClick = { onSelectFormat(fmt) }
                        )
                    }
                }

                // Audio / MP3 section
                if (audioFormats.isNotEmpty()) {
                    Text(
                        text = "🎵 Tải Âm thanh / Nhạc nền (MP3 / M4A):",
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = AccentAmber,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    audioFormats.forEach { fmt ->
                        FormatOptionRow(
                            fmt = fmt,
                            accentColor = AccentAmber,
                            onClick = { onSelectFormat(fmt) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FormatOptionRow(
    fmt: VideoFormatOption,
    accentColor: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = DarkSurfaceVariant.copy(alpha = 0.6f),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, accentColor.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = when (fmt.mediaType) {
                        MediaType.AUDIO -> Icons.Rounded.MusicNote
                        MediaType.IMAGE -> Icons.Rounded.Image
                        MediaType.VIDEO -> Icons.Rounded.VideoFile
                    },
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Text(
                        text = fmt.label,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    val subInfo = buildList {
                        add(fmt.ext.uppercase())
                        if (fmt.qualityBadge.isNotBlank()) add(fmt.qualityBadge)
                        if (fmt.sizeBytes > 0L) add(VideoDownloadService.formatBytes(fmt.sizeBytes))
                        if (fmt.extractAudioFromVideo) add("Tách âm thanh trực tiếp")
                    }.joinToString(" • ")
                    Text(
                        text = subInfo,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    )
                }
            }

            Icon(
                imageVector = Icons.Rounded.Download,
                contentDescription = "Tải",
                tint = accentColor,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun StoryWebViewLoginDialog(
    platform: VideoPlatform,
    onDismiss: () -> Unit,
    onLoginSuccess: (String) -> Unit,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val mobileLoginUrl = remember(platform) {
        if (platform == VideoPlatform.INSTAGRAM) {
            "https://www.instagram.com/accounts/login/"
        } else {
            "https://m.facebook.com/"
        }
    }
    val desktopLoginUrl = remember(platform) {
        if (platform == VideoPlatform.INSTAGRAM) {
            "https://www.instagram.com/accounts/login/?hl=vi"
        } else {
            "https://www.facebook.com/login"
        }
    }
    val hasExistingSession = remember(platform) {
        DirectVideoExtractor.hasPlatformLogin(context, platform)
    }
    var loginCompleted by remember { mutableStateOf(false) }
    var useManualCookieTab by remember { mutableStateOf(false) }
    var useDesktopSite by remember { mutableStateOf(false) }
    var manualCookieInput by remember {
        mutableStateOf(DirectVideoExtractor.getPlatformCookie(context, platform))
    }
    var loadProgress by remember { mutableIntStateOf(10) }
    var currentUrlDisplay by remember { mutableStateOf(mobileLoginUrl) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var isCompactZoom by remember { mutableStateOf(false) }

    fun applyScrollAndZoomFix(view: WebView?, compact: Boolean) {
        view?.settings?.textZoom = if (compact) 75 else 90
        val scaleVal = if (compact) "0.78" else "0.90"
        val js = """
            (function() {
                try {
                    var style = document.getElementById('__pt_scroll_fix');
                    if (!style) {
                        style = document.createElement('style');
                        style.id = '__pt_scroll_fix';
                        (document.head || document.documentElement).appendChild(style);
                    }
                    style.innerHTML =
                        'html, body { overflow-y: auto !important; overflow-x: hidden !important; height: auto !important; min-height: 120vh !important; padding-bottom: 260px !important; -webkit-overflow-scrolling: touch !important; } ' +
                        'div[role="dialog"], div[data-sigil*="dialog"] { max-height: none !important; overflow-y: visible !important; } ' +
                        'iframe[src*="recaptcha"], iframe[src*="captcha"], iframe[title*="reCAPTCHA"], div[class*="captcha"] { transform: scale($scaleVal) !important; transform-origin: top center !important; margin-bottom: 80px !important; } ' +
                        ${if (compact) "'body { zoom: 0.80 !important; }'" else "''"};
                } catch(e) {}
            })();
        """.trimIndent()
        view?.evaluateJavascript(js, null)
    }

    fun checkAndSaveWebViewCookies(showToastIfMissing: Boolean) {
        if (loginCompleted) return
        val cookieManager = CookieManager.getInstance()
        cookieManager.flush()
        val checkDomains = if (platform == VideoPlatform.INSTAGRAM) {
            listOf("https://www.instagram.com", "https://instagram.com")
        } else {
            listOf("https://www.facebook.com", "https://m.facebook.com", "https://mbasic.facebook.com")
        }
        val combinedCookie = checkDomains
            .mapNotNull { d -> cookieManager.getCookie(d) }
            .maxByOrNull { it.length }
            .orEmpty()

        val isAuthed = if (platform == VideoPlatform.INSTAGRAM) {
            combinedCookie.contains("sessionid=") &&
                !combinedCookie.contains("sessionid=\"\"") &&
                !combinedCookie.contains("sessionid=;")
        } else {
            combinedCookie.contains("c_user=") && combinedCookie.contains("xs=")
        }
        if (isAuthed) {
            loginCompleted = true
            onLoginSuccess(combinedCookie)
        } else if (showToastIfMissing) {
            Toast.makeText(
                context,
                "Chưa phát hiện phiên đăng nhập (${if (platform == VideoPlatform.INSTAGRAM) "sessionid" else "c_user & xs"}). Hãy đăng nhập hoàn tất trên trang bên dưới!",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = true
        )
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = DarkSurface,
            modifier = Modifier
                .fillMaxWidth(0.99f)
                .fillMaxHeight(0.98f)
                .border(1.dp, OutlineSoft, RoundedCornerShape(16.dp))
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Ultra-compact Header (Done button moved to top so nothing blocks the bottom of WebView!)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Đăng nhập ${platform.displayName}",
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (useManualCookieTab) "Dán Cookie thủ công" else currentUrlDisplay,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = TextSecondary,
                                fontSize = 10.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (hasExistingSession) {
                            TextButton(
                                onClick = onLogout,
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                modifier = Modifier.height(30.dp)
                            ) {
                                Text("Đăng xuất", color = AccentRed, fontSize = 11.sp)
                            }
                        }
                        if (!useManualCookieTab) {
                            Button(
                                onClick = { checkAndSaveWebViewCookies(showToastIfMissing = true) },
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AccentGreen,
                                    contentColor = Color.Black
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                modifier = Modifier.height(30.dp)
                            ) {
                                Text("✓ Đã xong", fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Clear,
                                contentDescription = "Đóng",
                                tint = TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Mode Switcher Bar (WebView Mobile / WebView Desktop / Zoom Out / Manual Cookie)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val tab1Selected = !useManualCookieTab && !useDesktopSite
                    val tab2Selected = !useManualCookieTab && useDesktopSite
                    val tab3Selected = useManualCookieTab

                    OutlinedButton(
                        onClick = {
                            useManualCookieTab = false
                            useDesktopSite = false
                            webViewRef?.apply {
                                val rawUa = WebSettings.getDefaultUserAgent(context)
                                settings.userAgentString = rawUa.replace("; wv", "").replace("Version/4.0 ", "")
                                loadUrl(mobileLoginUrl)
                            }
                        },
                        modifier = Modifier.weight(1f).height(30.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 1.dp),
                        border = BorderStroke(
                            1.dp,
                            if (tab1Selected) AccentCyan else OutlineSoft
                        )
                    ) {
                        Text(
                            text = "📱 Mobile",
                            fontSize = 10.5.sp,
                            color = if (tab1Selected) AccentCyan else TextSecondary,
                            fontWeight = if (tab1Selected) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            useManualCookieTab = false
                            useDesktopSite = true
                            webViewRef?.apply {
                                settings.userAgentString =
                                    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
                                loadUrl(desktopLoginUrl)
                            }
                        },
                        modifier = Modifier.weight(1f).height(30.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 1.dp),
                        border = BorderStroke(
                            1.dp,
                            if (tab2Selected) AccentCyan else OutlineSoft
                        )
                    ) {
                        Text(
                            text = "💻 Bản Web",
                            fontSize = 10.5.sp,
                            color = if (tab2Selected) AccentCyan else TextSecondary,
                            fontWeight = if (tab2Selected) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1
                        )
                    }

                    if (!useManualCookieTab) {
                        OutlinedButton(
                            onClick = {
                                isCompactZoom = !isCompactZoom
                                applyScrollAndZoomFix(webViewRef, isCompactZoom)
                            },
                            modifier = Modifier.height(30.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 1.dp),
                            border = BorderStroke(
                                1.dp,
                                if (isCompactZoom) AccentGreen else OutlineSoft
                            )
                        ) {
                            Text(
                                text = if (isCompactZoom) "🔍 100%" else "🔍 Thu nhỏ",
                                fontSize = 10.5.sp,
                                color = if (isCompactZoom) AccentGreen else TextSecondary,
                                fontWeight = if (isCompactZoom) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 1
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = { useManualCookieTab = true },
                        modifier = Modifier.weight(1f).height(30.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 1.dp),
                        border = BorderStroke(
                            1.dp,
                            if (tab3Selected) AccentAmber else OutlineSoft
                        )
                    ) {
                        Text(
                            text = "📋 Cookie",
                            fontSize = 10.5.sp,
                            color = if (tab3Selected) AccentAmber else TextSecondary,
                            fontWeight = if (tab3Selected) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1
                        )
                    }

                    if (!useManualCookieTab) {
                        IconButton(
                            onClick = { webViewRef?.reload() },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Tải lại",
                                tint = AccentCyan,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                if (useManualCookieTab) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = if (platform == VideoPlatform.INSTAGRAM) {
                                "Dán chuỗi Cookie Instagram (có chứa sessionid=...) vào ô bên dưới:"
                            } else {
                                "Dán chuỗi Cookie Facebook (có chứa c_user=...; xs=...) vào ô bên dưới:"
                            },
                            style = MaterialTheme.typography.bodySmall.copy(color = TextPrimary)
                        )
                        OutlinedTextField(
                            value = manualCookieInput,
                            onValueChange = { manualCookieInput = it },
                            placeholder = {
                                Text(
                                    text = if (platform == VideoPlatform.INSTAGRAM) {
                                        "ds_user_id=...; sessionid=..."
                                    } else {
                                        "datr=...; c_user=...; xs=..."
                                    },
                                    fontSize = 12.sp,
                                    color = TextSecondary
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = AccentAmber,
                                unfocusedBorderColor = OutlineSoft,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            )
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val clip = (context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager)
                                        ?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()
                                    if (!clip.isNullOrBlank()) {
                                        manualCookieInput = clip
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentPaste,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Dán từ bộ nhớ tạm")
                            }
                            Button(
                                onClick = {
                                    val trimmed = manualCookieInput.trim()
                                    if (trimmed.isBlank()) {
                                        Toast.makeText(context, "Vui lòng nhập Cookie!", Toast.LENGTH_SHORT).show()
                                        return@Button
                                    }
                                    loginCompleted = true
                                    onLoginSuccess(trimmed)
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AccentGreen,
                                    contentColor = Color.Black
                                )
                            ) {
                                Text("Lưu Cookie", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else {
                    if (loadProgress in 1..99) {
                        LinearProgressIndicator(
                            progress = { loadProgress / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp),
                            color = AccentCyan,
                            trackColor = DarkSurfaceVariant
                        )
                    }

                    AndroidView(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp)),
                        factory = { ctx ->
                            WebView(ctx).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                isFocusable = true
                                isFocusableInTouchMode = true
                                isVerticalScrollBarEnabled = true
                                isHorizontalScrollBarEnabled = true
                                settings.apply {
                                    javaScriptEnabled = true
                                    domStorageEnabled = true
                                    databaseEnabled = true
                                    loadsImagesAutomatically = true
                                    useWideViewPort = true
                                    loadWithOverviewMode = true
                                    setSupportZoom(true)
                                    builtInZoomControls = true
                                    displayZoomControls = false
                                    textZoom = 92
                                    javaScriptCanOpenWindowsAutomatically = true
                                    mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                                    val defaultUa = WebSettings.getDefaultUserAgent(ctx)
                                    userAgentString = defaultUa
                                        .replace("; wv", "")
                                        .replace("Version/4.0 ", "")
                                }
                                val cookieManager = CookieManager.getInstance()
                                cookieManager.setAcceptCookie(true)
                                cookieManager.setAcceptThirdPartyCookies(this, true)

                                webChromeClient = object : WebChromeClient() {
                                    override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                        super.onProgressChanged(view, newProgress)
                                        loadProgress = newProgress
                                        if (newProgress >= 85) {
                                            applyScrollAndZoomFix(view, isCompactZoom)
                                        }
                                    }
                                }

                                webViewClient = object : WebViewClient() {
                                    override fun onPageStarted(
                                        view: WebView?,
                                        url: String?,
                                        favicon: android.graphics.Bitmap?
                                    ) {
                                        super.onPageStarted(view, url, favicon)
                                        if (!url.isNullOrBlank()) {
                                            currentUrlDisplay = url
                                        }
                                    }

                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        super.onPageFinished(view, url)
                                        if (!url.isNullOrBlank()) {
                                            currentUrlDisplay = url
                                        }
                                        applyScrollAndZoomFix(view, isCompactZoom)
                                        checkAndSaveWebViewCookies(showToastIfMissing = false)
                                    }

                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: WebResourceRequest?
                                    ): Boolean {
                                        val reqUrl = request?.url?.toString().orEmpty()
                                        if (reqUrl.startsWith("http://") || reqUrl.startsWith("https://")) {
                                            // Avoid Facebook /login.php with no args returning HTTP 400
                                            if (reqUrl == "https://m.facebook.com/login.php" ||
                                                reqUrl == "https://www.facebook.com/login.php"
                                            ) {
                                                view?.loadUrl("https://m.facebook.com/")
                                                return true
                                            }
                                            return false
                                        }
                                        // Block fb:// or intent:// native app redirects so user stays inside WebView
                                        return true
                                    }
                                }
                                webViewRef = this
                                loadUrl(mobileLoginUrl)
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun PlatformBadge(platform: VideoPlatform) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(platform.badgeColor.copy(alpha = 0.16f))
            .border(1.dp, platform.badgeColor.copy(alpha = 0.45f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = platform.displayName,
            style = MaterialTheme.typography.labelSmall.copy(
                color = platform.badgeColor,
                fontWeight = FontWeight.Bold
            )
        )
    }
}

@Composable
private fun DownloadTaskCard(
    task: DownloadTaskState,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onLoginAndRetry: () -> Unit,
    onPickFormat: () -> Unit,
    onRemove: () -> Unit,
    onOpenMedia: () -> Unit,
    onShareMedia: () -> Unit
) {
    val animatedProgress by animateFloatAsState(
        targetValue = task.progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing),
        label = "dl_progress"
    )

    val statusColor by animateColorAsState(
        targetValue = when (task.status) {
            DownloadStatus.EXTRACTING -> AccentAmber
            DownloadStatus.DOWNLOADING -> AccentCyan
            DownloadStatus.COMPLETED -> AccentGreen
            DownloadStatus.FAILED, DownloadStatus.CANCELLED -> AccentRed
        },
        label = "status_color"
    )

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = DarkSurface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, statusColor.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    PlatformBadge(platform = task.platform)
                    if (task.qualityLabel.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(AccentPurple.copy(alpha = 0.16f))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = task.qualityLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = AccentPurple,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 10.5.sp
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Text(
                        text = task.engineUsed,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = TextSecondary
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                when (task.status) {
                    DownloadStatus.COMPLETED -> {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = AccentGreen,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    DownloadStatus.FAILED, DownloadStatus.CANCELLED -> {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = AccentRed,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    else -> {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = statusColor
                        )
                    }
                }
            }

            Text(
                text = task.title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (task.status == DownloadStatus.EXTRACTING || task.status == DownloadStatus.DOWNLOADING) {
                if (task.status == DownloadStatus.EXTRACTING || (task.totalBytes <= 0L && task.totalItems <= 1)) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(50)),
                        color = statusColor,
                        trackColor = DarkSurfaceVariant
                    )
                } else {
                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(50)),
                        color = statusColor,
                        trackColor = DarkSurfaceVariant
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val progressLabel = if (task.status == DownloadStatus.EXTRACTING) {
                        "Đang bóc tách luồng gốc..."
                    } else if (task.totalItems > 1) {
                        "Đang tải ảnh ${task.completedItems + 1}/${task.totalItems} • ${
                            VideoDownloadService.formatBytes(task.downloadedBytes)
                        }"
                    } else if (task.totalBytes > 0L) {
                        val pct = (task.progress * 100).toInt().coerceIn(0, 100)
                        "$pct% • ${VideoDownloadService.formatBytes(task.downloadedBytes)} / ${
                            VideoDownloadService.formatBytes(task.totalBytes)
                        }"
                    } else {
                        "Đã tải ${VideoDownloadService.formatBytes(task.downloadedBytes)}"
                    }

                    Text(
                        text = progressLabel,
                        style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary)
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (task.speedBytesPerSec > 0L) {
                            Text(
                                text = "${VideoDownloadService.formatBytes(task.speedBytesPerSec)}/s",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = AccentCyan,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        TextButton(
                            onClick = onCancel,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text("Huỷ", color = AccentRed, fontSize = 12.sp)
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = task.status == DownloadStatus.COMPLETED,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                val folderLabel = when (task.mediaType) {
                    MediaType.IMAGE -> if (task.totalItems > 1) {
                        "Đã lưu ${task.totalItems} ảnh vào Thư viện (Pictures/ToolsHub)"
                    } else {
                        "Đã lưu ảnh vào Thư viện (Pictures/ToolsHub)"
                    }
                    MediaType.AUDIO -> "Đã lưu nhạc vào Music/ToolsHub"
                    MediaType.VIDEO -> "Đã lưu vào Thư viện (Movies/ToolsHub)"
                }
                val openBtnLabel = when (task.mediaType) {
                    MediaType.IMAGE -> if (task.totalItems > 1) "Mở Ảnh (${task.totalItems})" else "Mở Ảnh"
                    MediaType.AUDIO -> "Phát Nhạc"
                    MediaType.VIDEO -> "Mở Video"
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "$folderLabel • ${VideoDownloadService.formatBytes(task.downloadedBytes)}",
                        style = MaterialTheme.typography.labelSmall.copy(color = AccentGreen)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onOpenMedia,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AccentGreen.copy(alpha = 0.2f),
                                contentColor = AccentGreen
                            ),
                            contentPadding = PaddingValues(vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = when (task.mediaType) {
                                    MediaType.IMAGE -> Icons.Rounded.Image
                                    MediaType.AUDIO -> Icons.Rounded.MusicNote
                                    MediaType.VIDEO -> Icons.Rounded.PlayArrow
                                },
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(openBtnLabel, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                        }

                        OutlinedButton(
                            onClick = onShareMedia,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = AccentCyan
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Chia sẻ", color = AccentCyan, fontSize = 12.5.sp)
                        }

                        IconButton(onClick = onPickFormat) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "Đổi chất lượng / MP3",
                                tint = AccentPurple
                            )
                        }

                        IconButton(onClick = onRemove) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Xoá",
                                tint = TextSecondary
                            )
                        }
                    }
                }
            }

            if (task.status == DownloadStatus.FAILED || task.status == DownloadStatus.CANCELLED) {
                Text(
                    text = task.errorMessage ?: "Đã xảy ra lỗi khi tải",
                    style = MaterialTheme.typography.bodySmall.copy(color = AccentRed)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onRemove) {
                        Text("Xoá", color = TextSecondary)
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    if (task.requiresLogin ||
                        task.errorMessage?.contains("login.php", ignoreCase = true) == true ||
                        task.errorMessage?.contains("Story", ignoreCase = true) == true
                    ) {
                        Button(
                            onClick = onLoginAndRetry,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AccentCyan,
                                contentColor = Color.Black
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Key,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Đăng nhập ${task.platform.displayName} & Tải lại",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Button(
                        onClick = onRetry,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AccentAmber,
                            contentColor = Color.Black
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Thử lại", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

private fun openSavedMedia(context: Context, task: DownloadTaskState) {
    val uriStr = task.savedUri ?: task.savedUris.firstOrNull()
    if (uriStr.isNullOrBlank()) {
        Toast.makeText(context, "Không tìm thấy đường dẫn file đã tải", Toast.LENGTH_SHORT).show()
        return
    }
    val mimeType = when (task.mediaType) {
        MediaType.IMAGE -> "image/*"
        MediaType.AUDIO -> "audio/*"
        MediaType.VIDEO -> "video/mp4"
    }
    try {
        val uri = Uri.parse(uriStr)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (e: Throwable) {
        Toast.makeText(context, "Không thể mở file: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}

private fun shareSavedMedia(context: Context, task: DownloadTaskState) {
    val uris = if (task.savedUris.isNotEmpty()) {
        task.savedUris.mapNotNull { runCatching { Uri.parse(it) }.getOrNull() }
    } else {
        listOfNotNull(task.savedUri?.let { runCatching { Uri.parse(it) }.getOrNull() })
    }
    if (uris.isEmpty()) {
        Toast.makeText(context, "Không tìm thấy file để chia sẻ", Toast.LENGTH_SHORT).show()
        return
    }
    val mimeType = when (task.mediaType) {
        MediaType.IMAGE -> "image/*"
        MediaType.AUDIO -> "audio/*"
        MediaType.VIDEO -> "video/mp4"
    }
    try {
        val shareIntent = if (uris.size > 1) {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = mimeType
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uris.first())
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        context.startActivity(Intent.createChooser(shareIntent, "Chia sẻ"))
    } catch (e: Throwable) {
        Toast.makeText(context, "Không thể chia sẻ: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}
