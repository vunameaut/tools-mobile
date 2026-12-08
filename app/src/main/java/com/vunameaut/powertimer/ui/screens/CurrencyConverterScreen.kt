package com.vunameaut.powertimer.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.vunameaut.powertimer.currency.CurrencyInfo
import com.vunameaut.powertimer.currency.CurrencyManager
import com.vunameaut.powertimer.currency.CurrencyRatesSnapshot
import com.vunameaut.powertimer.ui.theme.AccentAmber
import com.vunameaut.powertimer.ui.theme.AccentCyan
import com.vunameaut.powertimer.ui.theme.AccentGreen
import com.vunameaut.powertimer.ui.theme.AccentRed
import com.vunameaut.powertimer.ui.theme.DarkBackground
import com.vunameaut.powertimer.ui.theme.DarkSurface
import com.vunameaut.powertimer.ui.theme.DarkSurfaceVariant
import com.vunameaut.powertimer.ui.theme.OutlineSoft
import com.vunameaut.powertimer.ui.theme.TextPrimary
import com.vunameaut.powertimer.ui.theme.TextSecondary
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class PickerTarget { FROM, TO }

@Composable
fun CurrencyConverterTool(onExit: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    BackHandler(onBack = onExit)

    val savedPair = remember { CurrencyManager.getSavedPair(context) }
    var fromCode by rememberSaveable { mutableStateOf(savedPair.first) }
    var toCode by rememberSaveable { mutableStateOf(savedPair.second) }
    var amountText by rememberSaveable {
        mutableStateOf(if (savedPair.first == "VND") "100000" else "100")
    }

    var snapshot by remember { mutableStateOf(CurrencyManager.getCachedSnapshot(context)) }
    var isRefreshing by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var activePicker by remember { mutableStateOf<PickerTarget?>(null) }

    fun refreshRates(force: Boolean) {
        if (isRefreshing) return
        scope.launch {
            isRefreshing = true
            errorMessage = null
            CurrencyManager.fetchLatestRates(context, forceRefresh = force)
                .onSuccess { latest ->
                    snapshot = latest
                }
                .onFailure { err ->
                    errorMessage = err.message ?: "Không thể tải tỷ giá mới nhất."
                }
            isRefreshing = false
        }
    }

    LaunchedEffect(Unit) {
        refreshRates(force = true)
    }

    val fromInfo = CurrencyManager.findCurrency(fromCode)
    val toInfo = CurrencyManager.findCurrency(toCode)
    val parsedAmount = amountText.replace(",", ".").toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0

    val convertedValue = snapshot?.let {
        CurrencyManager.convert(parsedAmount, fromCode, toCode, it)
    }
    val unitRate = snapshot?.let {
        CurrencyManager.convert(1.0, fromCode, toCode, it)
    }
    val inverseRate = snapshot?.let {
        CurrencyManager.convert(1.0, toCode, fromCode, it)
    }

    val subtitleText = remember(snapshot, isRefreshing, errorMessage) {
        val snap = snapshot
        when {
            isRefreshing && snap == null -> "Đang tải tỷ giá trực tuyến..."
            snap != null -> {
                val fmt = SimpleDateFormat("HH:mm dd/MM", Locale.getDefault())
                val timeStr = fmt.format(Date(snap.updatedAtMillis))
                if (snap.isFromCache) {
                    "Đang dùng tỷ giá lưu tạm ($timeStr)"
                } else {
                    "Realtime • $timeStr • ${snap.sourceLabel}"
                }
            }
            errorMessage != null -> "Chưa có dữ liệu tỷ giá"
            else -> "Tỷ giá trực tuyến"
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(DarkBackground, Color(0xFF0E1420), DarkBackground)
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onExit,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(DarkSurfaceVariant)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Quay lại",
                        tint = TextPrimary
                    )
                }

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Quy Đổi Tiền Tệ Realtime",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitleText,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (snapshot?.isFromCache == true) AccentAmber else AccentGreen,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = { refreshRates(force = true) },
                    enabled = !isRefreshing,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(DarkSurfaceVariant)
                ) {
                    if (isRefreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = AccentGreen
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Cập nhật tỷ giá",
                            tint = AccentGreen
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (errorMessage != null) {
                    Surface(
                        color = AccentRed.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, AccentRed.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = errorMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = AccentRed,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { refreshRates(force = true) }) {
                                Text("Thử lại", color = TextPrimary, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                // Main converter card
                Surface(
                    color = DarkSurface,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, OutlineSoft),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Source currency selector
                        CurrencySelectorRow(
                            label = "Từ tiền tệ",
                            info = fromInfo,
                            accent = AccentCyan,
                            onClick = { activePicker = PickerTarget.FROM }
                        )

                        OutlinedTextField(
                            value = amountText,
                            onValueChange = { raw ->
                                val filtered = raw.filter { it.isDigit() || it == '.' || it == ',' }
                                val normalizedDots = filtered.replace(',', '.')
                                if (normalizedDots.count { it == '.' } <= 1 && normalizedDots.length <= 16) {
                                    amountText = normalizedDots
                                }
                            },
                            singleLine = true,
                            label = { Text("Số tiền muốn quy đổi (${fromInfo.code})") },
                            prefix = {
                                Text(
                                    text = "${fromInfo.symbol} ",
                                    color = AccentCyan,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            trailingIcon = {
                                if (amountText.isNotEmpty()) {
                                    IconButton(onClick = { amountText = "" }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Clear,
                                            contentDescription = "Xóa",
                                            tint = TextSecondary
                                        )
                                    }
                                }
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = AccentCyan,
                                unfocusedBorderColor = OutlineSoft,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                cursorColor = AccentCyan,
                                focusedLabelColor = AccentCyan,
                                unfocusedLabelColor = TextSecondary
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Quick amount chips
                        val presets = remember(fromCode) {
                            if (fromCode == "VND") {
                                listOf(
                                    "50K" to "50000",
                                    "100K" to "100000",
                                    "500K" to "500000",
                                    "1Tr" to "1000000",
                                    "5Tr" to "5000000",
                                    "10Tr" to "10000000"
                                )
                            } else {
                                listOf(
                                    "1" to "1",
                                    "10" to "10",
                                    "50" to "50",
                                    "100" to "100",
                                    "500" to "500",
                                    "1,000" to "1000"
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            presets.forEach { (label, rawVal) ->
                                val selected = amountText == rawVal
                                Surface(
                                    onClick = { amountText = rawVal },
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (selected) AccentCyan.copy(alpha = 0.20f) else DarkSurfaceVariant,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) AccentCyan else OutlineSoft
                                    )
                                ) {
                                    Text(
                                        text = label,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) AccentCyan else TextPrimary
                                    )
                                }
                            }
                        }

                        // Swap + unit rate row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                onClick = {
                                    val prevFrom = fromCode
                                    fromCode = toCode
                                    toCode = prevFrom
                                    CurrencyManager.savePair(context, fromCode, toCode)
                                },
                                shape = CircleShape,
                                color = AccentGreen.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, AccentGreen.copy(alpha = 0.45f)),
                                modifier = Modifier.size(42.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.SwapVert,
                                        contentDescription = "Đảo chiều tiền tệ",
                                        tint = AccentGreen
                                    )
                                }
                            }

                            Surface(
                                color = DarkSurfaceVariant,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, OutlineSoft),
                                modifier = Modifier.weight(1f)
                            ) {
                                val rateLine = if (unitRate != null) {
                                    "1 $fromCode = ${CurrencyManager.formatAmount(unitRate, toCode)} $toCode"
                                } else {
                                    "Đang cập nhật tỷ giá..."
                                }
                                Text(
                                    text = rateLine,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AccentGreen,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Target currency selector
                        CurrencySelectorRow(
                            label = "Sang tiền tệ",
                            info = toInfo,
                            accent = AccentGreen,
                            onClick = { activePicker = PickerTarget.TO }
                        )

                        // Converted result box
                        val formattedResult = convertedValue?.let {
                            CurrencyManager.formatAmount(it, toCode)
                        } ?: "--"

                        Surface(
                            color = DarkSurfaceVariant.copy(alpha = 0.75f),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, AccentGreen.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Kết quả quy đổi",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "$formattedResult $toCode",
                                        fontSize = 26.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = TextPrimary,
                                        maxLines = 2
                                    )
                                    if (inverseRate != null) {
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = "1 $toCode = ${CurrencyManager.formatAmount(inverseRate, fromCode)} $fromCode",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary
                                        )
                                    }
                                }

                                IconButton(
                                    enabled = convertedValue != null,
                                    onClick = {
                                        val copyVal = "$formattedResult $toCode"
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("currency_result", copyVal))
                                        Toast.makeText(context, "Đã sao chép: $copyVal", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(AccentGreen.copy(alpha = 0.16f))
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = "Sao chép kết quả",
                                        tint = AccentGreen
                                    )
                                }
                            }
                        }
                    }
                }

                // Multi-currency quick compare section
                Surface(
                    color = DarkSurface,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, OutlineSoft),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CurrencyExchange,
                                contentDescription = null,
                                tint = AccentAmber,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Quy đổi nhanh cùng lúc",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                        }

                        val compareTargets = CurrencyManager.QUICK_COMPARE_CODES.filter { it != fromCode }
                        compareTargets.forEachIndexed { idx, targetCode ->
                            val targetInfo = CurrencyManager.findCurrency(targetCode)
                            val multiVal = snapshot?.let {
                                CurrencyManager.convert(parsedAmount, fromCode, targetCode, it)
                            }
                            val oneUnit = snapshot?.let {
                                CurrencyManager.convert(1.0, fromCode, targetCode, it)
                            }
                            val isSelectedTarget = targetCode == toCode

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isSelectedTarget) AccentGreen.copy(alpha = 0.10f)
                                        else Color.Transparent
                                    )
                                    .clickable {
                                        toCode = targetCode
                                        CurrencyManager.savePair(context, fromCode, toCode)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = targetInfo.flag, fontSize = 22.sp)
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${targetInfo.code} • ${targetInfo.nameVi}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isSelectedTarget) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelectedTarget) AccentGreen else TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (oneUnit != null) {
                                        Text(
                                            text = "1 $fromCode = ${CurrencyManager.formatAmount(oneUnit, targetCode)} $targetCode",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary
                                        )
                                    }
                                }
                                Text(
                                    text = multiVal?.let {
                                        "${CurrencyManager.formatAmount(it, targetCode)} ${targetInfo.symbol}"
                                    } ?: "--",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelectedTarget) AccentGreen else TextPrimary
                                )
                            }

                            if (idx < compareTargets.lastIndex) {
                                HorizontalDivider(color = OutlineSoft.copy(alpha = 0.5f))
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
            }
        }
    }

    val currentPicker = activePicker
    if (currentPicker != null) {
        val currentSelectedCode = if (currentPicker == PickerTarget.FROM) fromCode else toCode
        CurrencyPickerDialog(
            title = if (currentPicker == PickerTarget.FROM) "Chọn tiền tệ nguồn" else "Chọn tiền tệ đích",
            selectedCode = currentSelectedCode,
            onDismiss = { activePicker = null },
            onSelect = { picked ->
                if (currentPicker == PickerTarget.FROM) {
                    if (picked.code == toCode) {
                        toCode = fromCode
                    }
                    fromCode = picked.code
                } else {
                    if (picked.code == fromCode) {
                        fromCode = toCode
                    }
                    toCode = picked.code
                }
                CurrencyManager.savePair(context, fromCode, toCode)
                activePicker = null
            }
        )
    }
}

@Composable
private fun CurrencySelectorRow(
    label: String,
    info: CurrencyInfo,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = DarkSurfaceVariant,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, OutlineSoft),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = info.flag, fontSize = 24.sp)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
                Text(
                    text = "${info.code} — ${info.nameVi}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(accent.copy(alpha = 0.14f))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Đổi",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CurrencyPickerDialog(
    title: String,
    selectedCode: String,
    onDismiss: () -> Unit,
    onSelect: (CurrencyInfo) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val filtered = remember(searchQuery) {
        val q = searchQuery.trim().lowercase(Locale.ROOT)
        if (q.isBlank()) {
            CurrencyManager.SUPPORTED_CURRENCIES
        } else {
            CurrencyManager.SUPPORTED_CURRENCIES.filter {
                it.code.lowercase(Locale.ROOT).contains(q) ||
                    it.nameVi.lowercase(Locale.ROOT).contains(q)
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = DarkSurface,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, OutlineSoft),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .heightIn(max = 560.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    TextButton(onClick = onDismiss) {
                        Text("Đóng", color = TextSecondary)
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    placeholder = { Text("Tìm mã (USD, CNY, JPY) hoặc tên...", color = TextSecondary) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = AccentCyan
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Rounded.Clear,
                                    contentDescription = "Xóa",
                                    tint = TextSecondary
                                )
                            }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AccentCyan,
                        unfocusedBorderColor = OutlineSoft,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filtered, key = { it.code }) { item ->
                        val isSelected = item.code == selectedCode
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isSelected) AccentGreen.copy(alpha = 0.14f)
                                    else DarkSurfaceVariant.copy(alpha = 0.6f)
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (isSelected) AccentGreen.copy(alpha = 0.5f) else Color.Transparent,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { onSelect(item) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = item.flag, fontSize = 22.sp)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${item.code} (${item.symbol})",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) AccentGreen else TextPrimary
                                )
                                Text(
                                    text = item.nameVi,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = AccentGreen
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
