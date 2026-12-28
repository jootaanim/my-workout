package com.jootaanim.myworkout

import android.graphics.Bitmap
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLExt
import android.opengl.EGLSurface
import android.opengl.GLES20
import android.opengl.GLUtils
import android.view.Surface
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** MP4 인코딩 계획 — 프레임 수·fps·각 프레임의 표시 시각(PTS). */
data class TimelapsePlan(
    val frameCount: Int,
    val fps: Int,
    val frameDurationUs: Long,
    val width: Int,
    val height: Int,
) {
    val totalDurationMs: Long get() = frameDurationUs * frameCount / 1000L

    /** i번째 프레임의 표시 시각(마이크로초). */
    fun presentationTimeUs(index: Int): Long = index * frameDurationUs

    companion object {
        /** 프레임이 2장 미만이면 null (타임랩스를 만들 수 없음). */
        fun from(frames: List<TimelapseFrame>, options: TimelapseOptions): TimelapsePlan? {
            if (frames.size < 2) return null
            return TimelapsePlan(
                frameCount = frames.size,
                fps = options.speed.fps,
                frameDurationUs = options.speed.frameDurationMs * 1000L,
                width = options.ratio.width,
                height = options.ratio.height,
            )
        }
    }
}

enum class TimelapseEncodeResult { SUCCESS, NEED_MORE_PHOTOS, FAILED }

/** 인코더 백엔드 — 실제 기기에서는 MediaCodec, 테스트에서는 가짜 구현으로 바꿔 끼운다. */
interface TimelapseCodecBackend {
    fun start(): Boolean
    fun renderFrame(index: Int, presentationTimeUs: Long, bitmap: Bitmap): Boolean
    fun finish(): Boolean
    fun release()
}

/**
 * 타임랩스 MP4 인코더 — 프레임 렌더·순서·PTS·진행률 처리를 맡고
 * 실제 H.264 인코딩은 [TimelapseCodecBackend] 에 맡긴다.
 */
object TimelapseEncoder {

    fun encode(
        frames: List<TimelapseFrame>,
        options: TimelapseOptions,
        outFile: File,
        renderFrame: (TimelapseFrame, TimelapsePlan) -> Bitmap,
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> },
        createBackend: (File, TimelapsePlan) -> TimelapseCodecBackend = { file, plan ->
            MediaCodecAvcBackend(file, plan.width, plan.height, plan.fps)
        },
    ): TimelapseEncodeResult {
        val plan = TimelapsePlan.from(frames, options) ?: return TimelapseEncodeResult.NEED_MORE_PHOTOS
        try {
            outFile.parentFile?.mkdirs()
        } catch (e: Exception) {
            return TimelapseEncodeResult.FAILED
        }
        val backend = try {
            createBackend(outFile, plan)
        } catch (e: Exception) {
            return TimelapseEncodeResult.FAILED
        }
        return try {
            if (!backend.start()) return TimelapseEncodeResult.FAILED
            for ((i, frame) in frames.withIndex()) {
                val bmp = renderFrame(frame, plan)
                if (!backend.renderFrame(i, plan.presentationTimeUs(i), bmp)) return TimelapseEncodeResult.FAILED
                onProgress(i + 1, frames.size)
            }
            if (backend.finish()) TimelapseEncodeResult.SUCCESS else TimelapseEncodeResult.FAILED
        } catch (e: Exception) {
            TimelapseEncodeResult.FAILED
        } finally {
            try {
                backend.release()
            } catch (e: Exception) {
                // 정리 중 오류는 결과에 영향을 주지 않는다
            }
        }
    }
}

/**
 * Android 표준 MediaCodec(H.264/AVC) + MediaMuxer + EGL 로 무음 MP4 를 기기 안에서 만든다.
 * 렌더된 프레임 비트맵을 EGL 텍스처로 올려 인코더 입력 Surface 에 그리고,
 * 인코더 출력을 그대로 MediaMuxer 로 흘려보낸다. 외부 라이브러리·서버를 쓰지 않는다.
 */
internal class MediaCodecAvcBackend(
    private val outFile: File,
    private val width: Int,
    private val height: Int,
    private val fps: Int,
) : TimelapseCodecBackend {

    private var codec: MediaCodec? = null
    private var muxer: MediaMuxer? = null
    private var inputSurface: Surface? = null
    private var gl: EglFrameSurface? = null
    private var trackIndex = -1
    private var muxerStarted = false
    private val bufferInfo = MediaCodec.BufferInfo()
    private var totalBytes = 0L

    override fun start(): Boolean {
        return try {
            val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                setInteger(MediaFormat.KEY_BIT_RATE, (width * height * 6).coerceAtLeast(2_000_000))
                setInteger(MediaFormat.KEY_FRAME_RATE, fps)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }
            val c = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
            c.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            val surface = c.createInputSurface()
            val egl = EglFrameSurface(surface, width, height)
            if (!egl.init()) {
                egl.release()
                surface.release()
                c.release()
                return false
            }
            c.start()
            val m = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            codec = c
            inputSurface = surface
            gl = egl
            muxer = m
            true
        } catch (e: Exception) {
            release()
            false
        }
    }

    override fun renderFrame(index: Int, presentationTimeUs: Long, bitmap: Bitmap): Boolean {
        val egl = gl ?: return false
        val c = codec ?: return false
        return try {
            if (!egl.draw(bitmap, presentationTimeUs * 1000L)) return false
            drainEncoder(c, endOfStream = false)
            true
        } catch (e: Exception) {
            false
        }
    }

    override fun finish(): Boolean {
        val c = codec ?: return false
        return try {
            c.signalEndOfInputStream()
            drainEncoder(c, endOfStream = true)
            muxerStarted && totalBytes > 0
        } catch (e: Exception) {
            false
        }
    }

    override fun release() {
        try {
            gl?.release()
        } catch (e: Exception) {
        }
        gl = null
        try {
            inputSurface?.release()
        } catch (e: Exception) {
        }
        inputSurface = null
        try {
            codec?.stop()
        } catch (e: Exception) {
        }
        try {
            codec?.release()
        } catch (e: Exception) {
        }
        codec = null
        try {
            if (muxerStarted) muxer?.stop()
        } catch (e: Exception) {
        }
        try {
            muxer?.release()
        } catch (e: Exception) {
        }
        muxer = null
    }

    private fun drainEncoder(c: MediaCodec, endOfStream: Boolean) {
        val m = muxer ?: return
        val timeoutUs = 10_000L
        val deadline = System.currentTimeMillis() + 20_000L
        while (true) {
            val idx = c.dequeueOutputBuffer(bufferInfo, timeoutUs)
            if (idx == MediaCodec.INFO_TRY_AGAIN_LATER) {
                if (!endOfStream) return
                if (System.currentTimeMillis() > deadline) throw IllegalStateException("encoder timeout")
            } else if (idx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                if (!muxerStarted) {
                    trackIndex = m.addTrack(c.outputFormat)
                    m.start()
                    muxerStarted = true
                }
            } else if (idx >= 0) {
                val outBuf = c.getOutputBuffer(idx)
                if (outBuf != null) {
                    if (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0) bufferInfo.size = 0
                    if (bufferInfo.size != 0) {
                        if (!muxerStarted) {
                            trackIndex = m.addTrack(c.outputFormat)
                            m.start()
                            muxerStarted = true
                        }
                        outBuf.position(bufferInfo.offset)
                        outBuf.limit(bufferInfo.offset + bufferInfo.size)
                        m.writeSampleData(trackIndex, outBuf, bufferInfo)
                        totalBytes += bufferInfo.size
                    }
                }
                c.releaseOutputBuffer(idx, false)
                if (bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break
            }
        }
    }
}

/**
 * 인코더 입력 Surface 에 비트맵을 그리기 위한 최소 EGL 렌더러 (GLES2, 전체 화면 사각형 + 텍스처).
 * eglPresentationTimeANDROID 로 프레임 표시 시각을 지정해 타임랩스 속도를 정확히 맞춘다.
 */
internal class EglFrameSurface(
    private val surface: Surface,
    private val width: Int,
    private val height: Int,
) {
    private var display: EGLDisplay = EGL14.EGL_NO_DISPLAY
    private var context: EGLContext = EGL14.EGL_NO_CONTEXT
    private var eglSurface: EGLSurface = EGL14.EGL_NO_SURFACE
    private var program = 0
    private var textureId = 0
    private var aPos = 0
    private var aTex = 0
    private var uTex = 0

    // (x, y, u, v) 전체 화면 사각형 4개 정점 — GL_TRIANGLE_STRIP.
    // 비트맵 첫 줄(top)이 텍스처 t=0 이므로 위쪽 정점에 t=0 을 준다.
    private val vertices = floatArrayOf(
        -1f, -1f, 0f, 1f,
        1f, -1f, 1f, 1f,
        -1f, 1f, 0f, 0f,
        1f, 1f, 1f, 0f,
    )
    private val vertexFloats: java.nio.FloatBuffer =
        ByteBuffer.allocateDirect(vertices.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
            put(vertices)
            position(0)
        }

    fun init(): Boolean {
        return try {
            display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
            if (display == EGL14.EGL_NO_DISPLAY) return false
            val version = IntArray(2)
            if (!EGL14.eglInitialize(display, version, 0, version, 1)) return false
            val configAttribs = intArrayOf(
                EGL14.EGL_RED_SIZE, 8,
                EGL14.EGL_GREEN_SIZE, 8,
                EGL14.EGL_BLUE_SIZE, 8,
                EGL14.EGL_ALPHA_SIZE, 8,
                EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                EGL14.EGL_NONE,
            )
            val configs = arrayOfNulls<EGLConfig>(1)
            val numConfigs = IntArray(1)
            if (!EGL14.eglChooseConfig(display, configAttribs, 0, configs, 0, 1, numConfigs, 0) || numConfigs[0] <= 0) return false
            val ctxAttribs = intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE)
            context = EGL14.eglCreateContext(display, configs[0], EGL14.EGL_NO_CONTEXT, ctxAttribs, 0)
            if (context == EGL14.EGL_NO_CONTEXT) return false
            val surfAttribs = intArrayOf(EGL14.EGL_NONE)
            eglSurface = EGL14.eglCreateWindowSurface(display, configs[0], surface, surfAttribs, 0)
            if (eglSurface == EGL14.EGL_NO_SURFACE) return false
            if (!EGL14.eglMakeCurrent(display, eglSurface, eglSurface, context)) return false

            val vSrc = """
                attribute vec4 aPos;
                attribute vec2 aTex;
                varying vec2 vTex;
                void main() {
                    gl_Position = aPos;
                    vTex = aTex;
                }
            """.trimIndent()
            val fSrc = """
                precision mediump float;
                varying vec2 vTex;
                uniform sampler2D uTex;
                void main() {
                    gl_FragColor = texture2D(uTex, vTex);
                }
            """.trimIndent()
            val vShader = loadShader(GLES20.GL_VERTEX_SHADER, vSrc)
            val fShader = loadShader(GLES20.GL_FRAGMENT_SHADER, fSrc)
            if (vShader == 0 || fShader == 0) return false
            program = GLES20.glCreateProgram()
            GLES20.glAttachShader(program, vShader)
            GLES20.glAttachShader(program, fShader)
            GLES20.glLinkProgram(program)
            val linked = IntArray(1)
            GLES20.glGetProgramiv(program, GLES20.GL_LINK_STATUS, linked, 0)
            GLES20.glDeleteShader(vShader)
            GLES20.glDeleteShader(fShader)
            if (linked[0] == 0) return false
            aPos = GLES20.glGetAttribLocation(program, "aPos")
            aTex = GLES20.glGetAttribLocation(program, "aTex")
            uTex = GLES20.glGetUniformLocation(program, "uTex")
            val tex = IntArray(1)
            GLES20.glGenTextures(1, tex, 0)
            textureId = tex[0]
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textureId)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
            true
        } catch (e: Exception) {
            false
        }
    }

    private fun loadShader(type: Int, source: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, source)
        GLES20.glCompileShader(shader)
        val compiled = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, compiled, 0)
        if (compiled[0] == 0) {
            GLES20.glDeleteShader(shader)
            return 0
        }
        return shader
    }

    fun draw(bitmap: Bitmap, presentationTimeNs: Long): Boolean {
        return try {
            GLES20.glViewport(0, 0, width, height)
            GLES20.glClearColor(0f, 0f, 0f, 1f)
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
            GLES20.glUseProgram(program)
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textureId)
            GLES20.glPixelStorei(GLES20.GL_UNPACK_ALIGNMENT, 1)
            GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bitmap, 0)
            GLES20.glUniform1i(uTex, 0)
            vertexFloats.position(0)
            GLES20.glEnableVertexAttribArray(aPos)
            GLES20.glVertexAttribPointer(aPos, 2, GLES20.GL_FLOAT, false, 16, vertexFloats)
            vertexFloats.position(2)
            GLES20.glEnableVertexAttribArray(aTex)
            GLES20.glVertexAttribPointer(aTex, 2, GLES20.GL_FLOAT, false, 16, vertexFloats)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
            GLES20.glDisableVertexAttribArray(aPos)
            GLES20.glDisableVertexAttribArray(aTex)
            EGLExt.eglPresentationTimeANDROID(display, eglSurface, presentationTimeNs)
            EGL14.eglSwapBuffers(display, eglSurface)
        } catch (e: Exception) {
            false
        }
    }

    fun release() {
        try {
            if (display != EGL14.EGL_NO_DISPLAY) {
                EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
                EGL14.eglDestroySurface(display, eglSurface)
                EGL14.eglDestroyContext(display, context)
                EGL14.eglReleaseThread()
                EGL14.eglTerminate(display)
            }
        } catch (e: Exception) {
        }
        display = EGL14.EGL_NO_DISPLAY
        context = EGL14.EGL_NO_CONTEXT
        eglSurface = EGL14.EGL_NO_SURFACE
    }
}
