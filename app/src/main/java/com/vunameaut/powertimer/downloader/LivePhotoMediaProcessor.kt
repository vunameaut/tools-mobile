package com.vunameaut.powertimer.downloader

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.util.Log
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Xử lý đa phương tiện hoàn toàn offline trên thiết bị (không tăng dung lượng APK):
 * - Đóng gói Ảnh tĩnh (JPEG) + Clip chuyển động (MP4) thành Android Motion Photo (.MP.jpg) chuẩn Google XMP.
 * - Ghép clip Live Photo / chuỗi ảnh slideshow với nhạc nền (MP3/M4A -> AAC) thành video MP4.
 */
object LivePhotoMediaProcessor {

    private const val TAG = "LivePhotoProcessor"
    private const val XMP_HEADER = "http://ns.adobe.com/xap/1.0/\u0000"

    /**
     * Tạo file Android Motion Photo (.MP.jpg):
     * - Chèn đoạn metadata XMP APP1 ngay sau SOI (`0xFF 0xD8`) khai báo cả Container:Directory hiện đại
     *   lẫn GCamera:MicroVideoOffset tương thích ngược.
     * - Nối toàn bộ dữ liệu MP4 vào cuối ảnh JPEG.
     */
    fun createAndroidMotionPhoto(jpegFile: File, mp4File: File, outputJpg: File): Boolean {
        if (!jpegFile.exists() || !mp4File.exists()) return false
        return try {
            val jpegBytes = jpegFile.readBytes()
            val mp4Bytes = mp4File.readBytes()
            if (jpegBytes.size < 4 || mp4Bytes.isEmpty()) return false

            // Kiểm tra JPEG SOI (0xFF, 0xD8)
            if (jpegBytes[0] != 0xFF.toByte() || jpegBytes[1] != 0xD8.toByte()) {
                return false
            }

            val mp4Len = mp4Bytes.size
            val xmpXml = buildMotionPhotoXmp(mp4Len)
            val xmpPayload = (XMP_HEADER + xmpXml).toByteArray(Charsets.UTF_8)
            val app1Length = xmpPayload.size + 2
            if (app1Length > 0xFFFF) return false

            outputJpg.parentFile?.mkdirs()
            // Nếu ngay sau SOI (0xFF 0xD8) là APP0 JFIF (0xFF 0xE0), chèn XMP APP1 sau APP0 để tương thích JFIF tuyệt đối
            var insertOffset = 2
            if (jpegBytes.size > 6 && jpegBytes[2] == 0xFF.toByte() && jpegBytes[3] == 0xE0.toByte()) {
                val app0Len = ((jpegBytes[4].toInt() and 0xFF) shl 8) or (jpegBytes[5].toInt() and 0xFF)
                val afterApp0 = 4 + app0Len
                if (app0Len >= 2 && afterApp0 <= jpegBytes.size) {
                    insertOffset = afterApp0
                }
            }

            FileOutputStream(outputJpg).use { out ->
                // 1. JPEG SOI (+ APP0 nếu có)
                out.write(jpegBytes, 0, insertOffset)
                // 2. APP1 XMP marker (0xFF 0xE1 + 2-byte big-endian length + payload)
                out.write(0xFF)
                out.write(0xE1)
                out.write((app1Length shr 8) and 0xFF)
                out.write(app1Length and 0xFF)
                out.write(xmpPayload)
                // 3. Phần còn lại của ảnh JPEG gốc
                out.write(jpegBytes, insertOffset, jpegBytes.size - insertOffset)
                // 4. Dữ liệu video MP4 nối ở cuối
                out.write(mp4Bytes)
            }
            outputJpg.exists() && outputJpg.length() > jpegBytes.size.toLong() + mp4Len.toLong()
        } catch (e: Throwable) {
            Log.e(TAG, "createAndroidMotionPhoto failed: ${e.message}", e)
            false
        }
    }

    private fun buildMotionPhotoXmp(mp4ByteLength: Int): String {
        return """
            <x:xmpmeta xmlns:x="adobe:ns:meta/" x:xmptk="Adobe XMP Core 5.1.0-jc003">
              <rdf:RDF xmlns:rdf="http://www.w3.org/1999/02/22-rdf-syntax-ns#">
                <rdf:Description rdf:about=""
                  xmlns:GCamera="http://ns.google.com/photos/1.0/camera/"
                  xmlns:Container="http://ns.google.com/photos/1.0/container/"
                  xmlns:Item="http://ns.google.com/photos/1.0/container/item/"
                  GCamera:MotionPhoto="1"
                  GCamera:MotionPhotoVersion="1"
                  GCamera:MotionPhotoPresentationTimestampUs="0"
                  GCamera:MicroVideo="1"
                  GCamera:MicroVideoVersion="1"
                  GCamera:MicroVideoOffset="$mp4ByteLength"
                  GCamera:MicroVideoPresentationTimestampUs="0">
                  <Container:Directory>
                    <rdf:Seq>
                      <rdf:li rdf:parseType="Resource">
                        <Container:Item
                          Item:Mime="image/jpeg"
                          Item:Semantic="Primary"
                          Item:Length="0"
                          Item:Padding="0"/>
                      </rdf:li>
                      <rdf:li rdf:parseType="Resource">
                        <Container:Item
                          Item:Mime="video/mp4"
                          Item:Semantic="MotionPhoto"
                          Item:Length="$mp4ByteLength"
                          Item:Padding="0"/>
                      </rdf:li>
                    </rdf:Seq>
                  </Container:Directory>
                </rdf:Description>
              </rdf:RDF>
            </x:xmpmeta>
        """.trimIndent()
    }

    /** Đảm bảo file ảnh đầu vào là JPEG chuẩn (nếu là WebP/PNG thì decode và nén sang JPEG). */
    fun ensureJpegFile(inputImage: File, outputJpg: File): File {
        if (!inputImage.exists()) return inputImage
        val header = ByteArray(2)
        runCatching {
            inputImage.inputStream().use { it.read(header) }
        }
        if (header[0] == 0xFF.toByte() && header[1] == 0xD8.toByte()) {
            return inputImage
        }
        val bmp = BitmapFactory.decodeFile(inputImage.absolutePath) ?: return inputImage
        return try {
            outputJpg.parentFile?.mkdirs()
            FileOutputStream(outputJpg).use { out ->
                bmp.compress(Bitmap.CompressFormat.JPEG, 95, out)
            }
            if (outputJpg.exists() && outputJpg.length() > 100L) outputJpg else inputImage
        } finally {
            bmp.recycle()
        }
    }

    /** Chuyển MP3/audio bất kỳ sang chuẩn AAC (.m4a) dùng MediaCodec để mux an toàn vào MP4. */
    @SuppressLint("WrongConstant")
    fun transcodeAudioToAac(
        inputAudio: File,
        outputM4a: File,
        maxDurationUs: Long = 30_000_000L
    ): Boolean {
        if (!inputAudio.exists()) return false
        val extractor = MediaExtractor()
        var decoder: MediaCodec? = null
        var encoder: MediaCodec? = null
        var muxer: MediaMuxer? = null

        return try {
            extractor.setDataSource(inputAudio.absolutePath)
            var audioTrackIndex = -1
            var inputFormat: MediaFormat? = null
            var inputMime = ""
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    inputFormat = fmt
                    inputMime = mime
                    break
                }
            }
            if (audioTrackIndex < 0 || inputFormat == null) return false
            extractor.selectTrack(audioTrackIndex)

            // Nếu đã là AAC -> copy thẳng không cần decode/encode lại
            if (inputMime.equals(MediaFormat.MIMETYPE_AUDIO_AAC, ignoreCase = true)) {
                muxer = MediaMuxer(outputM4a.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
                val dstTrack = muxer.addTrack(inputFormat)
                muxer.start()
                val bufSize = runCatching { inputFormat.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE) }
                    .getOrDefault(128 * 1024).coerceAtLeast(32 * 1024)
                val buf = ByteBuffer.allocate(bufSize)
                val info = MediaCodec.BufferInfo()
                while (true) {
                    val sampleSize = extractor.readSampleData(buf, 0)
                    if (sampleSize < 0) break
                    val pts = extractor.sampleTime
                    if (pts > maxDurationUs) break
                    info.offset = 0
                    info.size = sampleSize
                    info.presentationTimeUs = pts
                    info.flags = extractor.sampleFlags
                    muxer.writeSampleData(dstTrack, buf, info)
                    extractor.advance()
                }
                muxer.stop()
                return outputM4a.exists() && outputM4a.length() > 512L
            }

            // Decode MP3/audio -> PCM -> AAC
            decoder = MediaCodec.createDecoderByType(inputMime).apply {
                configure(inputFormat, null, null, 0)
                start()
            }

            val defaultSampleRate = runCatching { inputFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE) }
                .getOrDefault(44100).coerceIn(8000, 48000)
            val defaultChannelCount = runCatching { inputFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT) }
                .getOrDefault(2).coerceIn(1, 2)

            var activeSampleRate = defaultSampleRate
            var activeChannelCount = defaultChannelCount

            fun startEncoder(sampleRate: Int, channelCount: Int): MediaCodec {
                activeSampleRate = sampleRate.coerceIn(8000, 48000)
                activeChannelCount = channelCount.coerceIn(1, 2)
                val encFmt = MediaFormat.createAudioFormat(
                    MediaFormat.MIMETYPE_AUDIO_AAC,
                    activeSampleRate,
                    activeChannelCount
                ).apply {
                    setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                    setInteger(MediaFormat.KEY_BIT_RATE, 128_000)
                    setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 64 * 1024)
                }
                return MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC).apply {
                    configure(encFmt, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                    start()
                }
            }

            val decInfo = MediaCodec.BufferInfo()
            val encInfo = MediaCodec.BufferInfo()
            var muxerTrack = -1
            var muxerStarted = false
            var extractorDone = false
            var decoderDone = false
            var encoderDone = false
            var encoderSentEos = false
            var pendingPcmBytes: ByteArray? = null
            var totalPcmBytesFed = 0L

            fun drainEncoder(enc: MediaCodec) {
                while (true) {
                    val outIdx = enc.dequeueOutputBuffer(encInfo, 2_000)
                    when {
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            if (!muxerStarted) {
                                muxer = MediaMuxer(outputM4a.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
                                muxerTrack = muxer!!.addTrack(enc.outputFormat)
                                muxer!!.start()
                                muxerStarted = true
                            }
                        }
                        outIdx >= 0 -> {
                            val outBuf = enc.getOutputBuffer(outIdx)
                            val isConfig = (encInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0
                            if (!isConfig && encInfo.size > 0 && outBuf != null && muxerStarted) {
                                outBuf.position(encInfo.offset)
                                outBuf.limit(encInfo.offset + encInfo.size)
                                muxer!!.writeSampleData(muxerTrack, outBuf, encInfo)
                            }
                            enc.releaseOutputBuffer(outIdx, false)
                            if ((encInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                encoderDone = true
                                return
                            }
                        }
                        else -> return
                    }
                }
            }

            fun feedEncoder(enc: MediaCodec, pcm: ByteArray): Boolean {
                var offset = 0
                val bytesPerSec = activeSampleRate.toLong() * activeChannelCount.toLong() * 2L
                while (offset < pcm.size) {
                    val inIdx = enc.dequeueInputBuffer(5_000)
                    if (inIdx < 0) {
                        drainEncoder(enc)
                        continue
                    }
                    val inBuf = enc.getInputBuffer(inIdx) ?: return false
                    inBuf.clear()
                    val chunk = min(inBuf.remaining(), pcm.size - offset)
                    val chunkPtsUs = totalPcmBytesFed * 1_000_000L / bytesPerSec.coerceAtLeast(1L)
                    inBuf.put(pcm, offset, chunk)
                    enc.queueInputBuffer(inIdx, 0, chunk, chunkPtsUs, 0)
                    totalPcmBytesFed += chunk.toLong()
                    offset += chunk
                    drainEncoder(enc)
                }
                return true
            }

            var loops = 0
            while (!encoderDone && loops < 25_000) {
                loops++
                if (!extractorDone) {
                    val inIdx = decoder.dequeueInputBuffer(2_000)
                    if (inIdx >= 0) {
                        val inBuf = decoder.getInputBuffer(inIdx)!!
                        inBuf.clear()
                        val sampleSize = extractor.readSampleData(inBuf, 0)
                        val pts = extractor.sampleTime
                        if (sampleSize < 0 || pts > maxDurationUs) {
                            decoder.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            extractorDone = true
                        } else {
                            decoder.queueInputBuffer(inIdx, 0, sampleSize, pts, 0)
                            extractor.advance()
                        }
                    }
                }

                if (!decoderDone) {
                    val outIdx = decoder.dequeueOutputBuffer(decInfo, 2_000)
                    when {
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            val decFmt = decoder.outputFormat
                            val sr = runCatching { decFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE) }
                                .getOrDefault(defaultSampleRate)
                            val ch = runCatching { decFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT) }
                                .getOrDefault(defaultChannelCount)
                            if (encoder == null) {
                                encoder = startEncoder(sr, ch)
                            }
                        }
                        outIdx >= 0 -> {
                            val outBuf = decoder.getOutputBuffer(outIdx)
                            if (decInfo.size > 0 && outBuf != null) {
                                if (encoder == null) {
                                    encoder = startEncoder(defaultSampleRate, defaultChannelCount)
                                }
                                outBuf.position(decInfo.offset)
                                outBuf.limit(decInfo.offset + decInfo.size)
                                val copy = ByteArray(decInfo.size)
                                outBuf.get(copy)
                                pendingPcmBytes = copy
                            }
                            decoder.releaseOutputBuffer(outIdx, false)
                            if (pendingPcmBytes != null && encoder != null) {
                                feedEncoder(encoder!!, pendingPcmBytes!!)
                                pendingPcmBytes = null
                            }
                            if ((decInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                decoderDone = true
                            }
                        }
                    }
                } else {
                    val enc = encoder ?: break
                    if (!encoderSentEos) {
                        val inIdx = enc.dequeueInputBuffer(5_000)
                        if (inIdx >= 0) {
                            enc.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            encoderSentEos = true
                        }
                    }
                    drainEncoder(enc)
                }
            }

            if (muxerStarted) {
                runCatching { muxer?.stop() }
            }
            muxerStarted && outputM4a.exists() && outputM4a.length() > 512L
        } catch (e: Throwable) {
            Log.e(TAG, "transcodeAudioToAac failed: ${e.message}", e)
            false
        } finally {
            runCatching { extractor.release() }
            runCatching { decoder?.stop(); decoder?.release() }
            runCatching { encoder?.stop(); encoder?.release() }
            runCatching { muxer?.release() }
        }
    }

    /**
     * Ghép clip video (thường không có tiếng từ Live Photo hoặc video tạo từ ảnh) với file nhạc MP3/M4A.
     * Tự động lặp video vừa đủ độ dài nhạc (tối đa [maxDurationUs], mặc định 15 giây).
     */
    @SuppressLint("WrongConstant")
    fun muxVideoWithAudio(
        videoFile: File,
        audioFile: File,
        outputMp4: File,
        maxDurationUs: Long = 15_000_000L
    ): Boolean {
        if (!videoFile.exists() || !audioFile.exists()) return false
        val aacTemp = File(outputMp4.parentFile ?: videoFile.parentFile, "tmp_aac_${System.nanoTime()}.m4a")
        val vidExtractor = MediaExtractor()
        val audExtractor = MediaExtractor()
        var muxer: MediaMuxer? = null

        return try {
            vidExtractor.setDataSource(videoFile.absolutePath)
            var vTrack = -1
            var vFormat: MediaFormat? = null
            for (i in 0 until vidExtractor.trackCount) {
                val fmt = vidExtractor.getTrackFormat(i)
                if (fmt.getString(MediaFormat.KEY_MIME).orEmpty().startsWith("video/")) {
                    vTrack = i
                    vFormat = fmt
                    break
                }
            }
            if (vTrack < 0 || vFormat == null) return false

            // Kiểm tra định dạng âm thanh, chuyển sang AAC nếu là MP3
            if (!transcodeAudioToAac(audioFile, aacTemp, maxDurationUs)) {
                return false
            }
            audExtractor.setDataSource(aacTemp.absolutePath)
            var aTrack = -1
            var aFormat: MediaFormat? = null
            for (i in 0 until audExtractor.trackCount) {
                val fmt = audExtractor.getTrackFormat(i)
                if (fmt.getString(MediaFormat.KEY_MIME).orEmpty().startsWith("audio/")) {
                    aTrack = i
                    aFormat = fmt
                    break
                }
            }
            if (aTrack < 0 || aFormat == null) return false

            val videoDurationUs = runCatching { vFormat.getLong(MediaFormat.KEY_DURATION) }
                .getOrDefault(0L).coerceAtLeast(1_500_000L)
            val audioDurationUs = runCatching { aFormat.getLong(MediaFormat.KEY_DURATION) }
                .getOrDefault(maxDurationUs)
            val targetDurationUs = min(
                maxOf(videoDurationUs, min(audioDurationUs, maxDurationUs)),
                maxDurationUs
            ).coerceAtLeast(videoDurationUs.coerceAtMost(maxDurationUs))

            outputMp4.parentFile?.mkdirs()
            muxer = MediaMuxer(outputMp4.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            runCatching {
                if (vFormat.containsKey(MediaFormat.KEY_ROTATION)) {
                    muxer!!.setOrientationHint(vFormat.getInteger(MediaFormat.KEY_ROTATION))
                }
            }
            val dstV = muxer.addTrack(vFormat)
            val dstA = muxer.addTrack(aFormat)
            muxer.start()

            val buf = ByteBuffer.allocate(512 * 1024)
            val info = MediaCodec.BufferInfo()

            // Ghi video track (lặp lại nếu clip Live Photo ngắn hơn thời lượng mục tiêu)
            vidExtractor.selectTrack(vTrack)
            var loopOffsetUs = 0L
            var loopPass = 0
            while (loopOffsetUs < targetDurationUs && loopPass < 15) {
                loopPass++
                vidExtractor.seekTo(0L, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
                var maxSamplePtsInPass = 0L
                while (true) {
                    val size = vidExtractor.readSampleData(buf, 0)
                    if (size < 0) break
                    val rawPts = vidExtractor.sampleTime.coerceAtLeast(0L)
                    val outPts = loopOffsetUs + rawPts
                    if (outPts > targetDurationUs && loopPass > 1) break
                    info.offset = 0
                    info.size = size
                    info.presentationTimeUs = outPts
                    info.flags = vidExtractor.sampleFlags
                    muxer.writeSampleData(dstV, buf, info)
                    if (rawPts > maxSamplePtsInPass) maxSamplePtsInPass = rawPts
                    vidExtractor.advance()
                }
                val step = (maxSamplePtsInPass + 33_333L).coerceAtLeast(videoDurationUs)
                loopOffsetUs += step
                if (maxSamplePtsInPass <= 0L) break
            }

            // Ghi audio track khớp tới độ dài video thực tế đã ghi
            val audioCapUs = min(loopOffsetUs.coerceAtLeast(videoDurationUs), maxDurationUs)
            audExtractor.selectTrack(aTrack)
            audExtractor.seekTo(0L, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
            while (true) {
                val size = audExtractor.readSampleData(buf, 0)
                if (size < 0) break
                val pts = audExtractor.sampleTime.coerceAtLeast(0L)
                if (pts > audioCapUs) break
                info.offset = 0
                info.size = size
                info.presentationTimeUs = pts
                info.flags = audExtractor.sampleFlags
                muxer.writeSampleData(dstA, buf, info)
                audExtractor.advance()
            }

            muxer.stop()
            outputMp4.exists() && outputMp4.length() > 1024L
        } catch (e: Throwable) {
            Log.e(TAG, "muxVideoWithAudio failed: ${e.message}", e)
            false
        } finally {
            runCatching { vidExtractor.release() }
            runCatching { audExtractor.release() }
            runCatching { muxer?.release() }
            runCatching { aacTemp.delete() }
        }
    }

    /**
     * Kết xuất danh sách ảnh tĩnh thành video slideshow H.264 MP4 và ghép cùng nhạc nền (nếu có).
     */
    @SuppressLint("WrongConstant")
    fun renderPhotosWithAudioToMp4(
        photoFiles: List<File>,
        audioFile: File?,
        outputMp4: File,
        secPerPhoto: Float = 3.0f,
        maxDurationSec: Float = 15.0f
    ): Boolean {
        val validFiles = photoFiles.filter { it.exists() && it.length() > 256L }.take(12)
        if (validFiles.isEmpty()) return false

        val decodedBitmaps = validFiles.mapNotNull { decodeScaledBitmap(it, 1080) }
        if (decodedBitmaps.isEmpty()) return false

        val firstBmp = decodedBitmaps.first()
        val isPortrait = firstBmp.height >= firstBmp.width
        val outWidth = if (isPortrait) 720 else 1280
        val outHeight = if (isPortrait) 1280 else 720
        val fps = 15
        val actualSecPerPhoto = min(secPerPhoto, maxDurationSec / decodedBitmaps.size)
            .coerceAtLeast(1.2f)
        val framesPerPhoto = (actualSecPerPhoto * fps).roundToInt().coerceAtLeast(12)
        val totalDurationUs = ((decodedBitmaps.size * framesPerPhoto) * 1_000_000L / fps)
            .coerceAtMost((maxDurationSec * 1_000_000L).toLong())

        val tempVideo = File(outputMp4.parentFile ?: validFiles.first().parentFile, "tmp_slide_${System.nanoTime()}.mp4")
        var encoder: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var inputSurface: android.view.Surface? = null

        return try {
            val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, outWidth, outHeight).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                setInteger(MediaFormat.KEY_BIT_RATE, 2_200_000)
                setInteger(MediaFormat.KEY_FRAME_RATE, fps)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }
            encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC).apply {
                configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            }
            inputSurface = encoder.createInputSurface()
            encoder.start()

            tempVideo.parentFile?.mkdirs()
            muxer = MediaMuxer(tempVideo.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            var trackIndex = -1
            var muxerStarted = false
            val bufInfo = MediaCodec.BufferInfo()

            var writtenFrames = 0L
            val frameStepUs = 1_000_000L / fps

            fun drain(endOfStream: Boolean) {
                if (endOfStream) encoder!!.signalEndOfInputStream()
                var tries = 0
                while (tries < 500) {
                    tries++
                    val outIdx = encoder!!.dequeueOutputBuffer(bufInfo, 5_000)
                    when {
                        outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> if (!endOfStream) return
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            if (!muxerStarted) {
                                trackIndex = muxer!!.addTrack(encoder!!.outputFormat)
                                muxer!!.start()
                                muxerStarted = true
                            }
                        }
                        outIdx >= 0 -> {
                            val encodedBuf = encoder!!.getOutputBuffer(outIdx)
                            val isConfig = (bufInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0
                            if (!isConfig && bufInfo.size > 0 && encodedBuf != null && muxerStarted) {
                                bufInfo.presentationTimeUs = writtenFrames * frameStepUs
                                writtenFrames++
                                encodedBuf.position(bufInfo.offset)
                                encodedBuf.limit(bufInfo.offset + bufInfo.size)
                                muxer!!.writeSampleData(trackIndex, encodedBuf, bufInfo)
                            }
                            encoder!!.releaseOutputBuffer(outIdx, false)
                            if ((bufInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) return
                        }
                    }
                }
            }

            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            var frameIndex = 0L
            decodedBitmaps.forEach { bmp ->
                repeat(framesPerPhoto) {
                    val canvas = inputSurface!!.lockCanvas(null)
                    try {
                        drawAspectFitFrame(canvas, bmp, outWidth, outHeight, paint)
                    } finally {
                        inputSurface!!.unlockCanvasAndPost(canvas)
                    }
                    drain(endOfStream = false)
                    frameIndex++
                }
            }
            drain(endOfStream = true)
            if (muxerStarted) runCatching { muxer.stop() }
            runCatching { muxer.release() }; muxer = null
            runCatching { encoder.stop(); encoder.release() }; encoder = null
            runCatching { inputSurface.release() }; inputSurface = null

            if (!tempVideo.exists() || tempVideo.length() < 512L) return false

            if (audioFile != null && audioFile.exists() && audioFile.length() > 512L) {
                val muxed = muxVideoWithAudio(tempVideo, audioFile, outputMp4, totalDurationUs)
                if (muxed) return true
            }
            tempVideo.copyTo(outputMp4, overwrite = true)
            outputMp4.exists() && outputMp4.length() > 512L
        } catch (e: Throwable) {
            Log.e(TAG, "renderPhotosWithAudioToMp4 failed: ${e.message}", e)
            false
        } finally {
            decodedBitmaps.forEach { runCatching { if (!it.isRecycled) it.recycle() } }
            runCatching { inputSurface?.release() }
            runCatching { encoder?.stop(); encoder?.release() }
            runCatching { muxer?.release() }
            runCatching { tempVideo.delete() }
        }
    }

    private fun decodeScaledBitmap(file: File, maxDim: Int): Bitmap? {
        return runCatching {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, opts)
            if (opts.outWidth <= 0 || opts.outHeight <= 0) return null
            var sample = 1
            while (opts.outWidth / sample > maxDim * 2 || opts.outHeight / sample > maxDim * 2) {
                sample *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeFile(file.absolutePath, decodeOpts)
        }.getOrNull()
    }

    private fun drawAspectFitFrame(
        canvas: Canvas,
        bmp: Bitmap,
        canvasW: Int,
        canvasH: Int,
        paint: Paint
    ) {
        canvas.drawColor(Color.BLACK)
        val scale = min(canvasW.toFloat() / bmp.width, canvasH.toFloat() / bmp.height)
        val drawW = bmp.width * scale
        val drawH = bmp.height * scale
        val left = (canvasW - drawW) / 2f
        val top = (canvasH - drawH) / 2f
        canvas.drawBitmap(bmp, null, RectF(left, top, left + drawW, top + drawH), paint)
    }
}
