package com.vunameaut.powertimer

import com.vunameaut.powertimer.downloader.DirectVideoExtractor
import com.vunameaut.powertimer.downloader.LivePhotoMediaProcessor
import com.vunameaut.powertimer.downloader.MediaActionType
import com.vunameaut.powertimer.downloader.MediaType
import com.vunameaut.powertimer.downloader.VideoPlatform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LivePhotoSupportTest {

    @Test
    fun testCreateAndroidMotionPhotoPacksXmpAndAppendsMp4() {
        val tempDir = createTempDir("motion_photo_test")
        try {
            val jpegFile = File(tempDir, "frame.jpg")
            val mp4File = File(tempDir, "clip.mp4")
            val outMotionFile = File(tempDir, "MVIMG_test.MP.jpg")

            // Minimal valid JPEG SOI + APP0/DQT stub + EOI
            val jpegStub = byteArrayOf(
                0xFF.toByte(), 0xD8.toByte(),
                0xFF.toByte(), 0xE0.toByte(), 0x00, 0x04, 0x11, 0x22,
                0xFF.toByte(), 0xD9.toByte()
            )
            jpegFile.writeBytes(jpegStub)

            // Mock MP4 bytes starting with ftyp header
            val mp4Stub = ("....ftypmp42" + "0123456789ABCDEF".repeat(16)).toByteArray(Charsets.ISO_8859_1)
            mp4File.writeBytes(mp4Stub)

            val ok = LivePhotoMediaProcessor.createAndroidMotionPhoto(jpegFile, mp4File, outMotionFile)
            assertTrue("createAndroidMotionPhoto should return true", ok)
            assertTrue("Output file must exist", outMotionFile.exists())

            val outBytes = outMotionFile.readBytes()
            // Verify SOI + APP1 XMP marker
            assertEquals(0xFF.toByte(), outBytes[0])
            assertEquals(0xD8.toByte(), outBytes[1])
            assertEquals(0xFF.toByte(), outBytes[2])
            assertEquals(0xE1.toByte(), outBytes[3])

            val asciiText = String(outBytes, Charsets.ISO_8859_1)
            assertTrue("XMP must contain GCamera:MotionPhoto=\"1\"", asciiText.contains("GCamera:MotionPhoto=\"1\""))
            assertTrue("XMP must contain Item:Length=\"${mp4Stub.size}\"", asciiText.contains("Item:Length=\"${mp4Stub.size}\""))
            assertTrue(
                "XMP must contain legacy GCamera:MicroVideoOffset=\"${mp4Stub.size}\"",
                asciiText.contains("GCamera:MicroVideoOffset=\"${mp4Stub.size}\"")
            )

            // Verify exact trailing MP4 bytes
            val trailingBytes = outBytes.copyOfRange(outBytes.size - mp4Stub.size, outBytes.size)
            assertTrue("Trailing bytes must exactly match source MP4", trailingBytes.contentEquals(mp4Stub))
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun testParseTikTokWebJsonLivePhotoProducesLiveAndMusicVideoOptions() {
        val html = """
            <html><head></head><body>
            <script id="__UNIVERSAL_DATA_FOR_REHYDRATION__" type="application/json">
            {
              "__DEFAULT_SCOPE__": {
                "webapp.video-detail": {
                  "itemInfo": {
                    "itemStruct": {
                      "id": "7449876543210987654",
                      "desc": "Story ảnh live TikTok cực đẹp #livephoto",
                      "imagePost": {
                        "images": [
                          {
                            "imageURL": {
                              "urlList": [
                                "https://p16-sign.tiktokcdn.com/obj/live-cover-1.jpeg"
                              ]
                            },
                            "video": {
                              "playAddr": "https://v16-webapp-prime.tiktok.com/video/tos/live-clip-1.mp4"
                            }
                          }
                        ]
                      },
                      "music": {
                        "playUrl": "https://sf16-ies-music.tiktokcdn.com/obj/bgm-track.mp3"
                      }
                    }
                  }
                }
              }
            }
            </script>
            </body></html>
        """.trimIndent()

        val extracted = DirectVideoExtractor.parseTikTokWebJson(
            sourceUrl = "https://www.tiktok.com/@demo/photo/7449876543210987654",
            htmlOrJson = html,
            dlHeaders = mapOf("User-Agent" to "TestUA")
        )

        assertNotNull("Live Photo Story JSON should parse cleanly", extracted)
        assertEquals(VideoPlatform.TIKTOK, extracted!!.platform)
        assertEquals(MediaType.IMAGE, extracted.mediaType)
        assertEquals(1, extracted.mediaItems.size)
        assertEquals(
            "https://v16-webapp-prime.tiktok.com/video/tos/live-clip-1.mp4",
            extracted.mediaItems[0].liveVideoUrl
        )

        val motionOpt = extracted.formats.firstOrNull { it.actionType == MediaActionType.LIVE_PHOTO_MOTION_JPG }
        assertNotNull("Must expose Motion Photo (.jpg) option", motionOpt)
        assertEquals(
            "https://v16-webapp-prime.tiktok.com/video/tos/live-clip-1.mp4",
            motionOpt!!.secondaryUrl
        )

        val liveMusicOpt = extracted.formats.firstOrNull { it.actionType == MediaActionType.LIVE_VIDEO_WITH_MUSIC }
        assertNotNull("Must expose Live Video + Music (MP4) option", liveMusicOpt)
        assertEquals(
            "https://sf16-ies-music.tiktokcdn.com/obj/bgm-track.mp3",
            liveMusicOpt!!.secondaryUrl
        )

        assertTrue(
            "Must expose raw Live Clip MP4 option",
            extracted.formats.any { it.mediaType == MediaType.VIDEO && it.actionType == MediaActionType.DIRECT_STREAM }
        )
        assertTrue(
            "Must expose background MP3 audio option",
            extracted.formats.any { it.mediaType == MediaType.AUDIO }
        )
    }

    @Test
    fun testParseTikTokWebJsonStaticPhotoWithMusicProducesSlideshowVideoOption() {
        val html = """
            <html><body>
            <script id="__UNIVERSAL_DATA_FOR_REHYDRATION__" type="application/json">
            {
              "__DEFAULT_SCOPE__": {
                "webapp.video-detail": {
                  "itemInfo": {
                    "itemStruct": {
                      "id": "7449876543210987655",
                      "desc": "Story 2 ảnh tĩnh kèm nhạc",
                      "imagePost": {
                        "images": [
                          { "imageURL": { "urlList": ["https://p16-sign.tiktokcdn.com/obj/pic1.jpg"] } },
                          { "imageURL": { "urlList": ["https://p16-sign.tiktokcdn.com/obj/pic2.jpg"] } }
                        ]
                      },
                      "music": {
                        "playUrl": "https://sf16-ies-music.tiktokcdn.com/obj/story-bgm.mp3"
                      }
                    }
                  }
                }
              }
            }
            </script>
            </body></html>
        """.trimIndent()

        val extracted = DirectVideoExtractor.parseTikTokWebJson(
            sourceUrl = "https://www.tiktok.com/@demo/photo/7449876543210987655",
            htmlOrJson = html,
            dlHeaders = mapOf("User-Agent" to "TestUA")
        )

        assertNotNull(extracted)
        assertEquals(2, extracted!!.mediaItems.size)
        assertTrue(extracted.mediaItems.all { it.liveVideoUrl == null })

        val slideshowOpt = extracted.formats.firstOrNull {
            it.actionType == MediaActionType.PHOTO_SLIDESHOW_WITH_MUSIC
        }
        assertNotNull("Static photo story with music must expose Photo Slideshow -> MP4 option", slideshowOpt)
        assertEquals(
            "https://sf16-ies-music.tiktokcdn.com/obj/story-bgm.mp3",
            slideshowOpt!!.secondaryUrl
        )
        assertTrue(extracted.formats.any { it.mediaType == MediaType.AUDIO })
    }
}
