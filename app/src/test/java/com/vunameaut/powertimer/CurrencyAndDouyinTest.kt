package com.vunameaut.powertimer

import com.vunameaut.powertimer.currency.CurrencyManager
import com.vunameaut.powertimer.currency.CurrencyRatesSnapshot
import com.vunameaut.powertimer.downloader.DirectVideoExtractor
import com.vunameaut.powertimer.downloader.MediaType
import com.vunameaut.powertimer.downloader.VideoPlatform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.HttpURLConnection
import java.net.URL

class CurrencyAndDouyinTest {

    @Test
    fun testParseOpenErApiAndFawazJson() {
        val openErJson = """
            {
              "result": "success",
              "time_last_update_unix": 1733702400,
              "base_code": "USD",
              "rates": {
                "USD": 1,
                "VND": 25400.5,
                "CNY": 7.26,
                "JPY": 150.2,
                "EUR": 0.94
              }
            }
        """.trimIndent()

        val snap1 = CurrencyManager.parseOpenErApiJson(openErJson)
        assertNotNull(snap1)
        assertEquals("USD", snap1!!.baseCode)
        assertEquals(25400.5, snap1.rates["VND"]!!, 0.001)
        assertEquals(7.26, snap1.rates["CNY"]!!, 0.001)
        assertEquals(1733702400_000L, snap1.updatedAtMillis)

        val fawazJson = """
            {
              "date": "2026-12-09",
              "usd": {
                "vnd": 25410.0,
                "cny": 7.25,
                "jpy": 151.0
              }
            }
        """.trimIndent()

        val snap2 = CurrencyManager.parseFawazCurrencyApiJson(fawazJson, "USD")
        assertNotNull(snap2)
        assertEquals("USD", snap2!!.baseCode)
        assertEquals(25410.0, snap2.rates["VND"]!!, 0.001)
        assertEquals(1.0, snap2.rates["USD"]!!, 0.001)
        assertEquals(7.25, snap2.rates["CNY"]!!, 0.001)
    }

    @Test
    fun testCurrencyConversionMathAndFormatting() {
        val snapshot = CurrencyRatesSnapshot(
            baseCode = "USD",
            rates = mapOf(
                "USD" to 1.0,
                "VND" to 25400.0,
                "CNY" to 7.25,
                "JPY" to 150.0,
                "EUR" to 0.95
            ),
            updatedAtMillis = System.currentTimeMillis(),
            sourceLabel = "Test"
        )

        // Identity
        assertEquals(123.45, CurrencyManager.convert(123.45, "USD", "USD", snapshot)!!, 0.0001)

        // USD -> VND
        val usdToVnd = CurrencyManager.convert(100.0, "USD", "VND", snapshot)!!
        assertEquals(2_540_000.0, usdToVnd, 0.01)

        // Cross rate CNY -> VND: 100 * (25400 / 7.25)
        val cnyToVnd = CurrencyManager.convert(100.0, "CNY", "VND", snapshot)!!
        assertEquals(100.0 * (25400.0 / 7.25), cnyToVnd, 0.01)

        // Cross rate VND -> JPY: 25400 * (150 / 25400) = 150
        val vndToJpy = CurrencyManager.convert(25400.0, "VND", "JPY", snapshot)!!
        assertEquals(150.0, vndToJpy, 0.01)

        // Formatting rules
        assertEquals("2,540,000", CurrencyManager.formatAmount(2540000.4, "VND"))
        assertEquals("150", CurrencyManager.formatAmount(150.2, "JPY"))
        assertEquals("123.46", CurrencyManager.formatAmount(123.456, "USD"))
        val tinyUsd = CurrencyManager.formatAmount(0.000039, "USD")
        assertTrue("Tiny USD amount should keep precision: $tinyUsd", tinyUsd.contains("0.000039"))
    }

    @Test
    fun testLiveExchangeRateApiSmoke() {
        val conn = (URL("https://open.er-api.com/v6/latest/USD").openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10000
            readTimeout = 10000
            setRequestProperty("Accept", "application/json")
        }
        assertEquals(200, conn.responseCode)
        val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        val snap = CurrencyManager.parseOpenErApiJson(body)
        assertNotNull("Live open.er-api.com response must parse cleanly", snap)
        val vndRate = snap!!.rates["VND"] ?: 0.0
        assertTrue("Expected live VND rate > 10000, got $vndRate", vndRate > 10000.0)
        println("Live USD -> VND rate verified: $vndRate")
    }

    @Test
    fun testDouyinUrlExtractionPlatformDetectAndItemId() {
        val shareText = "4.89 c@A.nQ 09/12 rEH:/ 复制打开抖音，看看【测试账号的作品】超高清风景视频！ https://v.douyin.com/iRNBxyz123/，直接点击观看！"
        val url = VideoPlatform.extractFirstUrl(shareText)
        assertEquals("https://v.douyin.com/iRNBxyz123/", url)
        assertEquals(VideoPlatform.DOUYIN, VideoPlatform.detect(url!!))

        assertEquals(
            VideoPlatform.DOUYIN,
            VideoPlatform.detect("https://www.iesdouyin.com/share/video/7441234567890123456/")
        )
        assertEquals(
            VideoPlatform.TIKTOK,
            VideoPlatform.detect("https://www.tiktok.com/@tiktok/video/7106594312292453675")
        )

        assertEquals(
            "7441234567890123456",
            DirectVideoExtractor.extractDouyinItemId("https://www.douyin.com/video/7441234567890123456")
        )
        assertEquals(
            "7441234567890123457",
            DirectVideoExtractor.extractDouyinItemId("https://www.douyin.com/note/7441234567890123457")
        )
        assertEquals(
            "7441234567890123458",
            DirectVideoExtractor.extractDouyinItemId("https://www.iesdouyin.com/share/slides/7441234567890123458/")
        )
        assertEquals(
            "7441234567890123459",
            DirectVideoExtractor.extractDouyinItemId("https://www.douyin.com/discover?modal_id=7441234567890123459")
        )
    }

    @Test
    fun testParseDouyinRouterDataVideoAndSlideshow() {
        val videoHtml = """
            <html><head></head><body>
            <script>
            window._ROUTER_DATA = {
              "loaderData": {
                "video_(id)/page": {
                  "videoInfoRes": {
                    "item_list": [{
                      "aweme_id": "7441234567890123456",
                      "desc": "Cảnh đẹp Trung Quốc 4K #douyin",
                      "author": { "nickname": "TravelCN" },
                      "duration": 18000,
                      "video": {
                        "cover": { "url_list": ["https://p3-sign.douyinpic.com/cover.jpg"] },
                        "play_addr": { "url_list": ["https://aweme.snssdk.com/aweme/v1/playwm/?video_id=abc123&ratio=1080p"] },
                        "bit_rate": [
                          {
                            "gear_name": "normal_1080_0",
                            "bit_rate": 2400000,
                            "play_addr": {
                              "data_size": 5242880,
                              "url_list": ["https://aweme.snssdk.com/aweme/v1/playwm/?video_id=abc123&ratio=1080p"]
                            }
                          },
                          {
                            "gear_name": "normal_540_0",
                            "bit_rate": 800000,
                            "play_addr": {
                              "data_size": 2097152,
                              "url_list": ["https://aweme.snssdk.com/aweme/v1/playwm/?video_id=abc123&ratio=540p"]
                            }
                          }
                        ]
                      },
                      "music": {
                        "play_url": { "url_list": ["https://sf6-cdn-tos.douyinstatic.com/obj/ies-music/bg.mp3"] }
                      }
                    }]
                  }
                }
              }
            };
            </script>
            </body></html>
        """.trimIndent()

        val extractedVideo = DirectVideoExtractor.parseDouyinRouterData(
            sourceUrl = "https://v.douyin.com/iRNBxyz123/",
            html = videoHtml,
            awemeId = "7441234567890123456",
            headers = mapOf("User-Agent" to "TestUA")
        )
        assertNotNull("Douyin router data video should parse", extractedVideo)
        assertEquals(VideoPlatform.DOUYIN, extractedVideo!!.platform)
        assertEquals(MediaType.VIDEO, extractedVideo.mediaType)
        assertEquals("TravelCN", extractedVideo.author)
        assertEquals(18L, extractedVideo.durationSec)
        assertFalse("Watermark playwm must be stripped to play", extractedVideo.downloadUrl.contains("playwm"))
        assertTrue("Expected /play/ in watermark-free URL", extractedVideo.downloadUrl.contains("/play/"))
        assertTrue("Expected HD, SD and Audio formats", extractedVideo.formats.size >= 3)
        assertTrue("Expected at least one AUDIO format", extractedVideo.formats.any { it.mediaType == MediaType.AUDIO })

        val slideshowHtml = """
            <html><body><script>
            window._ROUTER_DATA = {
              "loaderData": {
                "note_(id)/page": {
                  "videoInfoRes": {
                    "item_list": [{
                      "aweme_id": "7441234567890123457",
                      "desc": "Bộ ảnh Douyin đẹp",
                      "author": { "nickname": "PhotoCreator" },
                      "images": [
                        { "url_list": ["https://p3-sign.douyinpic.com/img1.jpg"] },
                        { "url_list": ["https://p3-sign.douyinpic.com/img2.jpg"] }
                      ],
                      "music": {
                        "play_url": { "url_list": ["https://sf6-cdn-tos.douyinstatic.com/obj/ies-music/note.mp3"] }
                      }
                    }]
                  }
                }
              }
            };
            </script></body></html>
        """.trimIndent()

        val extractedNote = DirectVideoExtractor.parseDouyinRouterData(
            sourceUrl = "https://www.douyin.com/note/7441234567890123457",
            html = slideshowHtml,
            awemeId = "7441234567890123457",
            headers = mapOf("User-Agent" to "TestUA")
        )
        assertNotNull("Douyin router data photo note should parse", extractedNote)
        assertEquals(VideoPlatform.DOUYIN, extractedNote!!.platform)
        assertEquals(MediaType.IMAGE, extractedNote.mediaType)
        assertEquals(2, extractedNote.mediaItems.size)
        assertEquals("https://p3-sign.douyinpic.com/img1.jpg", extractedNote.mediaItems[0].url)
        assertTrue("Expected background MP3 audio format", extractedNote.formats.any { it.mediaType == MediaType.AUDIO })
    }
}
