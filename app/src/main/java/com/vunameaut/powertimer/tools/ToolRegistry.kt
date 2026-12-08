package com.vunameaut.powertimer.tools

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PhoneCallback
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.vunameaut.powertimer.ui.screens.BillSplitterTool
import com.vunameaut.powertimer.ui.screens.CountdownDaysTool
import com.vunameaut.powertimer.ui.screens.CurrencyConverterTool
import com.vunameaut.powertimer.ui.screens.FakeCallTool
import com.vunameaut.powertimer.ui.screens.LedBannerTool
import com.vunameaut.powertimer.ui.screens.LunarCalendarTool
import com.vunameaut.powertimer.ui.screens.MemeSoundboardTool
import com.vunameaut.powertimer.ui.screens.PowerTimerTool
import com.vunameaut.powertimer.ui.screens.QrBarcodeStudioTool
import com.vunameaut.powertimer.ui.screens.QuickOcrClipboardTool
import com.vunameaut.powertimer.ui.screens.RandomDecisionTool
import com.vunameaut.powertimer.ui.screens.SoundboxTool
import com.vunameaut.powertimer.ui.screens.VideoDownloaderTool
import com.vunameaut.powertimer.ui.screens.WeatherForecastTool
import com.vunameaut.powertimer.ui.theme.AccentAmber
import com.vunameaut.powertimer.ui.theme.AccentCyan
import com.vunameaut.powertimer.ui.theme.AccentGreen
import com.vunameaut.powertimer.ui.theme.AccentPink
import com.vunameaut.powertimer.ui.theme.AccentPurple
import com.vunameaut.powertimer.ui.theme.AccentRed

/** Mô tả một công cụ nằm trong Tools Hub. */
data class ToolEntry(
    val id: String,
    val title: String,
    val description: String,
    val icon: ImageVector,
    val accent: Color,
    val content: @Composable (onBack: () -> Unit) -> Unit
)

/**
 * ĐĂNG KÝ CÔNG CỤ MỚI Ở ĐÂY.
 *
 * Mỗi tool chỉ cần 1 composable nhận `onBack` và 1 dòng [ToolEntry] bên dưới;
 * màn hình chính, điều hướng và nút Back sẽ tự có.
 */
val ToolRegistry: List<ToolEntry> = listOf(
    ToolEntry(
        id = "video_downloader",
        title = "Tải Video Đa Nền Tảng",
        description = "Tải video không logo, chọn MP3/HD & tải trọn bộ ảnh từ TikTok, Douyin, FB, IG, YouTube",
        icon = Icons.Rounded.CloudDownload,
        accent = AccentPink,
        content = { onBack -> VideoDownloaderTool(onExit = onBack) }
    ),
    ToolEntry(
        id = "currency_converter",
        title = "Quy Đổi Tiền Tệ Realtime",
        description = "Quy đổi tỷ giá trực tuyến 22+ ngoại tệ (USD, VND, CNY, JPY, KRW, EUR...) & so sánh nhanh nhiều đồng tiền",
        icon = Icons.Rounded.CurrencyExchange,
        accent = AccentGreen,
        content = { onBack -> CurrencyConverterTool(onExit = onBack) }
    ),
    ToolEntry(
        id = "power_timer",
        title = "PowerTimer",
        description = "Hẹn giờ tắt màn hình chuẩn Ngân hàng + Tương tác Giọt nước kiểu Spotify",
        icon = Icons.Rounded.Bedtime,
        accent = AccentCyan,
        content = { onBack -> PowerTimerTool(onExit = onBack) }
    ),
    ToolEntry(
        id = "qr_studio",
        title = "QR & VietQR Studio",
        description = "Quét mã QR/Barcode • Tạo VietQR chuyển khoản ngân hàng • Ghim QR cá nhân",
        icon = Icons.Rounded.QrCodeScanner,
        accent = AccentGreen,
        content = { onBack -> QrBarcodeStudioTool(onExit = onBack) }
    ),
    ToolEntry(
        id = "quick_ocr",
        title = "Quick OCR & Clipboard",
        description = "Quét chữ từ ảnh, tự lọc STK/SĐT/Mã vận đơn & Quản lý lịch sử bộ nhớ tạm",
        icon = Icons.Rounded.DocumentScanner,
        accent = AccentAmber,
        content = { onBack -> QuickOcrClipboardTool(onExit = onBack) }
    ),
    ToolEntry(
        id = "bill_splitter",
        title = "Chia Tiền Nhóm + VietQR",
        description = "Quét bill ăn uống bằng OCR, chia đều hoặc theo món & xuất ảnh tổng hợp kèm VietQR",
        icon = Icons.Rounded.ReceiptLong,
        accent = AccentPurple,
        content = { onBack -> BillSplitterTool(onExit = onBack) }
    ),
    ToolEntry(
        id = "money_soundbox",
        title = "Loa Báo Nhận Tiền",
        description = "Mini Soundbox đọc to số tiền vừa nhận từ thông báo Ngân hàng & MoMo",
        icon = Icons.AutoMirrored.Rounded.VolumeUp,
        accent = AccentGreen,
        content = { onBack -> SoundboxTool(onExit = onBack) }
    ),
    ToolEntry(
        id = "random_decision",
        title = "Vòng Quay & Quyết Định",
        description = "Vòng quay ngẫu nhiên (Hôm nay ăn gì?) • Tung đồng xu 3D • Đổ xúc xắc 1-6 viên",
        icon = Icons.Rounded.Casino,
        accent = AccentAmber,
        content = { onBack -> RandomDecisionTool(onExit = onBack) }
    ),
    ToolEntry(
        id = "fake_call",
        title = "Cuộc Gọi Giả (Fake Call)",
        description = "Hẹn giờ Sếp / Mẹ gọi đến kèm nhạc chuông & giọng nói thật để thoát thân khéo léo",
        icon = Icons.Rounded.PhoneCallback,
        accent = AccentGreen,
        content = { onBack -> FakeCallTool(onExit = onBack) }
    ),
    ToolEntry(
        id = "led_banner",
        title = "Bảng Chữ LED Toàn Màn Hình",
        description = "Chữ chạy LED Matrix siêu sáng xoay ngang 100% độ sáng đi concert, quán bar, bến xe",
        icon = Icons.Rounded.Lightbulb,
        accent = AccentCyan,
        content = { onBack -> LedBannerTool(onExit = onBack) }
    ),
    ToolEntry(
        id = "meme_soundboard",
        title = "Túi Âm Thanh Vui Nhộn",
        description = "Vỗ tay, dế kêu, còi hơi... • Tải âm thanh của riêng bạn lên & xóa bớt nút tùy ý",
        icon = Icons.Rounded.MusicNote,
        accent = AccentPink,
        content = { onBack -> MemeSoundboardTool(onExit = onBack) }
    ),
    ToolEntry(
        id = "countdown_days",
        title = "Đếm Ngày & Kỷ Niệm",
        description = "Đếm ngược tới Tết, Lương về, Sinh nhật • Đếm số ngày yêu nhau theo từng giây",
        icon = Icons.Rounded.CalendarMonth,
        accent = AccentRed,
        content = { onBack -> CountdownDaysTool(onExit = onBack) }
    ),
    ToolEntry(
        id = "lunar_calendar",
        title = "Lịch Âm - Dương Vạn Niên",
        description = "Xem Lịch Âm Dương, Can Chi, Giờ Hoàng Đạo & Ghim tiện ích Lịch Tháng ra Màn hình chính",
        icon = Icons.Rounded.EventNote,
        accent = AccentCyan,
        content = { onBack -> LunarCalendarTool(onExit = onBack) }
    ),
    ToolEntry(
        id = "weather_forecast",
        title = "Thời Tiết & Lịch Widget",
        description = "Xem thời tiết hiện tại theo vị trí (nền đổi theo thời tiết) & Ghim Widget tích hợp Lịch + Thời Tiết",
        icon = Icons.Rounded.WbSunny,
        accent = AccentAmber,
        content = { onBack -> WeatherForecastTool(onExit = onBack) }
    )
)
