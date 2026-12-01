package com.vunameaut.powertimer

import com.vunameaut.powertimer.downloader.DirectVideoExtractor
import com.vunameaut.powertimer.downloader.MediaType
import com.vunameaut.powertimer.downloader.VideoPlatform
import com.vunameaut.powertimer.service.BankTxDirection
import com.vunameaut.powertimer.service.MoneySoundboxService
import com.vunameaut.powertimer.service.VideoDownloadService
import com.vunameaut.powertimer.ui.screens.CustomMemeSound
import com.vunameaut.powertimer.ui.screens.MemeSoundboardStorage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SoundboardAndShareTest {

    @Test
    fun cleanDisplayNameFromFileName_normalizesExtensionsAndSeparators() {
        assertEquals(
            "Tieng cuoi ba dao",
            MemeSoundboardStorage.cleanDisplayNameFromFileName("Tieng_cuoi-ba_dao.mp3")
        )
        assertEquals(
            "Âm thanh của tôi",
            MemeSoundboardStorage.cleanDisplayNameFromFileName("   .wav")
        )
        assertEquals(
            "Meme Sound Effect 2026",
            MemeSoundboardStorage.cleanDisplayNameFromFileName("Meme   Sound_Effect-2026.m4a")
        )
    }

    @Test
    fun customSoundJsonRoundTrip_preservesVietnameseMetadata() {
        val original = listOf(
            CustomMemeSound(
                id = "custom_01",
                emoji = "😂",
                title = "Cười Té Ghế",
                subtitle = "MP3 • Tự tải lên",
                filePath = "/data/user/0/app/files/custom_meme_sounds/custom_01.mp3",
                accentIndex = 3
            ),
            CustomMemeSound(
                id = "custom_02",
                emoji = "🚨",
                title = "Còi Xe Cấp Cứu",
                subtitle = "WAV • Tự tải lên",
                filePath = "/data/user/0/app/files/custom_meme_sounds/custom_02.wav",
                accentIndex = 5
            )
        )

        val serialized = MemeSoundboardStorage.serializeCustomSounds(original)
        val parsed = MemeSoundboardStorage.parseCustomSounds(serialized)

        assertEquals(original, parsed)
        assertTrue(MemeSoundboardStorage.parseCustomSounds("").isEmpty())
        assertTrue(MemeSoundboardStorage.parseCustomSounds("not json").isEmpty())
    }

    @Test
    fun pendingSharedUrl_queuesForFormatSelectionAndClearsById() {
        VideoDownloadService.clearPendingSharedUrl()
        assertNull(VideoDownloadService.pendingSharedDownload.value)

        VideoDownloadService.submitPendingSharedUrl("Xem video này trên TikTok https://vt.tiktok.com/ZS12345/ nhé!")
        val first = VideoDownloadService.pendingSharedDownload.value
        assertNotNull(first)
        assertEquals("https://vt.tiktok.com/ZS12345/", first?.url)

        // Mismatching ID does not clear newer request
        VideoDownloadService.clearPendingSharedUrl(first!!.requestId + 999L)
        assertNotNull(VideoDownloadService.pendingSharedDownload.value)

        // Matching ID clears cleanly
        VideoDownloadService.clearPendingSharedUrl(first.requestId)
        assertNull(VideoDownloadService.pendingSharedDownload.value)
    }

    @Test
    fun extractFirstUrl_handlesSharedTextFromSocialApps() {
        val ytUrl = VideoPlatform.extractFirstUrl("Nghe thử bài này https://youtu.be/dQw4w9WgXcQ!")
        assertEquals("https://youtu.be/dQw4w9WgXcQ", ytUrl)
        assertEquals(VideoPlatform.YOUTUBE, VideoPlatform.detect(ytUrl!!))

        val fbUrl = VideoPlatform.extractFirstUrl("https://www.facebook.com/reel/1234567890?s=yWDuG2")
        assertEquals(VideoPlatform.FACEBOOK, VideoPlatform.detect(fbUrl!!))
    }

    @Test
    fun tiktokStoryUrlNormalization_extractsIdAndRewritesToVideoCandidates() {
        val storyUrl = "https://www.tiktok.com/@minhanh99/story/7412345678901234567?is_from_webapp=1"
        assertEquals("7412345678901234567", DirectVideoExtractor.extractTikTokItemId(storyUrl))

        val candidates = DirectVideoExtractor.buildTikTokStoryCandidateUrls(
            rawUrl = "https://vt.tiktok.com/ZSY99999/",
            resolvedUrl = storyUrl
        )
        assertTrue(candidates.contains("https://www.tiktok.com/@minhanh99/video/7412345678901234567"))
        assertTrue(candidates.contains("https://www.tiktok.com/video/7412345678901234567"))
        assertTrue(candidates.contains("https://m.tiktok.com/v/7412345678901234567.html"))
    }

    @Test
    fun tiktokWebJsonParser_extractsNestedPlayAddrUrlListVideoStory() {
        val fakeHtml = """
            <html><script id="__UNIVERSAL_DATA_FOR_REHYDRATION__">
            {"__DEFAULT_SCOPE__":{"webapp.video-detail":{"itemInfo":{"itemStruct":{"desc":"Story cuoi tuan","video":{"bitrateInfo":[{"PlayAddr":{"UrlList":["https:\/\/v16-webapp.tiktokcdn.com\/video\/tos\/story123.mp4"]}}]},"music":{"playUrl":"https:\/\/sf16.tiktokcdn.com\/music.mp3"}}}}}}
            </script></html>
        """.trimIndent()

        val extracted = DirectVideoExtractor.parseTikTokWebJson(
            sourceUrl = "https://www.tiktok.com/@user/story/7412345678901234567",
            htmlOrJson = fakeHtml,
            dlHeaders = mapOf("Referer" to "https://www.tiktok.com/")
        )
        assertNotNull(extracted)
        assertEquals(MediaType.VIDEO, extracted!!.mediaType)
        assertEquals("https://v16-webapp.tiktokcdn.com/video/tos/story123.mp4", extracted.downloadUrl)
        assertTrue(extracted.formats.any { it.mediaType == MediaType.AUDIO && it.downloadUrl == "https://sf16.tiktokcdn.com/music.mp3" })
    }

    @Test
    fun tiktokWebJsonParser_extractsPhotoStoryImagePost() {
        val fakeHtml = """
            <html><script id="__UNIVERSAL_DATA_FOR_REHYDRATION__">
            {"desc":"Story anh dep","music":{"playUrl":"https:\/\/sf16.tiktokcdn.com\/bgm.mp3"},"imagePost":{"images":[{"imageURL":{"urlList":["https:\/\/p16.tiktokcdn.com\/img1.jpeg"]}},{"imageURL":{"urlList":["https:\/\/p16.tiktokcdn.com\/img2.jpeg"]}}]}}
            </script></html>
        """.trimIndent()

        val extracted = DirectVideoExtractor.parseTikTokWebJson(
            sourceUrl = "https://www.tiktok.com/@user/story/7412345678901234568",
            htmlOrJson = fakeHtml,
            dlHeaders = emptyMap()
        )
        assertNotNull(extracted)
        assertEquals(MediaType.IMAGE, extracted!!.mediaType)
        assertEquals(2, extracted.mediaItems.size)
        assertEquals("https://p16.tiktokcdn.com/img1.jpeg", extracted.mediaItems[0].url)
    }

    @Test
    fun tiktokWebJsonParser_prioritizesImagePostOverDummyPlayAddrAndPrefersJpeg() {
        val fakePhotoPostHtml = """
            <html><script id="__UNIVERSAL_DATA_FOR_REHYDRATION__">
            {"desc":"Album anh da lat","video":{"playAddr":"https:\/\/v16.tiktokcdn.com\/dummy_audio.mp4"},"music":{"playUrl":"https:\/\/sf16.tiktokcdn.com\/bgm.mp3"},"imagePost":{"images":[{"imageURL":{"urlList":["https:\/\/p16.tiktokcdn.com\/slide1.heic","https:\/\/p16.tiktokcdn.com\/slide1.jpeg"]}},{"imageURL":{"urlList":["https:\/\/p16.tiktokcdn.com\/slide2.heic","https:\/\/p16.tiktokcdn.com\/slide2.jpeg"]}}],"cover":{"imageURL":{"urlList":["https:\/\/p16.tiktokcdn.com\/cover_dup.jpeg"]}}}}
            </script></html>
        """.trimIndent()

        val extracted = DirectVideoExtractor.parseTikTokWebJson(
            sourceUrl = "https://www.tiktok.com/@user/photo/7412345678901234569",
            htmlOrJson = fakePhotoPostHtml,
            dlHeaders = emptyMap()
        )
        assertNotNull(extracted)
        assertEquals(MediaType.IMAGE, extracted!!.mediaType)
        assertEquals(2, extracted.mediaItems.size)
        assertEquals("https://p16.tiktokcdn.com/slide1.jpeg", extracted.mediaItems[0].url)
        assertEquals("https://p16.tiktokcdn.com/slide2.jpeg", extracted.mediaItems[1].url)
    }

    @Test
    fun soundboxFilters_rejectTelegramFailedAndDeclinedWhileKeepingRealBankTransactions() {
        // 1. Telegram daily bulletin must be blocked by both package filter and content filter
        assertFalse(
            MoneySoundboxService.shouldProcessNotification(
                pkg = "org.telegram.messenger",
                title = "🤖Tra Cứu Hằng Ngày - PowerWatch",
                body = "📌 Bản tin hôm nay - 30/11/2026 (GMT+7) ⛽ Giá xăng giảm 1.382đ",
                allowAllApps = true
            )
        )
        assertNull(
            MoneySoundboxService.parseBankTransaction(
                "🤖Tra Cứu Hằng Ngày - PowerWatch",
                "📌 Bản tin hôm nay - 30/11/2026 (GMT+7) ⛽ Giá xăng giảm 1.382đ"
            )
        )

        // 2. Failed / declined payments must NEVER be announced
        assertNull(
            MoneySoundboxService.parseBankTransaction(
                "Bitget Wallet",
                "【Bitget Wallet】 Giao dịch bị từ chối: Số dư thẻ không đủ -7.008 đ"
            )
        )
        assertNull(
            MoneySoundboxService.parseBankTransaction(
                "Microsoft",
                "Quan trọng: Bạn chưa thanh toán thành công cho gói đăng ký Microsoft 365 -4.788 đ"
            )
        )
        assertNull(
            MoneySoundboxService.parseBankTransaction(
                "Vietcombank",
                "Chuyển khoản 500,000 VND không thành công do số dư không đủ"
            )
        )

        // 3. Real bank notifications must still parse accurately
        assertTrue(
            MoneySoundboxService.shouldProcessNotification(
                pkg = "vn.com.techcombank.bb.app",
                title = "Techcombank",
                body = "- VND 200,000: Tài khoản: 6826102003\nSố dư: VND 1,066,521",
                allowAllApps = true
            )
        )
        val tcb = MoneySoundboxService.parseBankTransaction(
            "Techcombank",
            "- VND 200,000: Tài khoản: 6826102003\nSố dư: VND 1,066,521"
        )
        assertNotNull(tcb)
        assertEquals(BankTxDirection.OUTGOING, tcb!!.direction)
        assertEquals(200_000L, tcb.amount)

        val mb = MoneySoundboxService.parseBankTransaction("MB Bank", "TK 9999xxxx +150,000 VND")
        assertNotNull(mb)
        assertEquals(BankTxDirection.INCOMING, mb!!.direction)
        assertEquals(150_000L, mb.amount)
    }

    @Test
    fun netscapeCookieConverter_formatsFacebookCookieHeaderForYtDlp() {
        val raw = "c_user=1000123456789; xs=42%3AabcDEF%3A2%3A1700000000; datr=xyz123"
        val netscape = DirectVideoExtractor.convertCookieHeaderToNetscape(raw, VideoPlatform.FACEBOOK)
        assertTrue(netscape.startsWith("# Netscape HTTP Cookie File"))
        assertTrue(netscape.contains(".facebook.com\tTRUE\t/\tTRUE\t2147483647\tc_user\t1000123456789"))
        assertTrue(netscape.contains(".facebook.com\tTRUE\t/\tTRUE\t2147483647\txs\t42%3AabcDEF%3A2%3A1700000000"))

        // Already Netscape formatted should pass through untouched
        assertEquals(netscape.trim(), DirectVideoExtractor.convertCookieHeaderToNetscape(netscape, VideoPlatform.FACEBOOK))
    }

    @Test
    fun facebookSessionValidation_rejectsGuestCookiesAndShareUrlCanonicalizesToStories() {
        // Guest cookies (datr/fr without c_user+xs) must NOT be treated as authenticated login
        assertFalse(DirectVideoExtractor.isAuthenticatedSessionCookie(VideoPlatform.FACEBOOK, "datr=xyz; fr=abc; sb=123"))
        assertTrue(DirectVideoExtractor.isAuthenticatedSessionCookie(VideoPlatform.FACEBOOK, "datr=xyz; c_user=10001; xs=secret"))

        // Unwrapping login.php?next=.../stories/... produces canonical story URL
        val resolved = DirectVideoExtractor.resolveFacebookShareCanonicalUrl("https://www.facebook.com/share/1EMHh3E2EX/")
        assertTrue("Expected resolved URL to point to facebook.com/stories/..., got: $resolved", resolved.contains("/stories/"))
    }

    @Test
    fun sessionExpiryDetection_recognizesLoginRedirectAndFormatsMessage() {
        assertTrue(DirectVideoExtractor.isLoginOrCheckpointUrl("https://www.facebook.com/login.php?next=abc"))
        assertTrue(DirectVideoExtractor.isLoginOrCheckpointUrl("https://www.facebook.com/checkpoint/123"))
        assertTrue(DirectVideoExtractor.isLoginOrCheckpointUrl("https://www.instagram.com/accounts/login/?next=/stories/"))
        assertFalse(DirectVideoExtractor.isLoginOrCheckpointUrl("https://www.facebook.com/stories/12345/abc/"))

        val ex = com.vunameaut.powertimer.downloader.StoryLoginRequiredException(
            platform = VideoPlatform.FACEBOOK,
            storyUrl = "https://www.facebook.com/stories/123/",
            sessionExpired = true
        )
        assertTrue(ex.sessionExpired)
        assertTrue(ex.message!!.contains("đã bị đăng xuất"))
        assertTrue(ex.message!!.contains("đổi mật khẩu"))
    }
}

