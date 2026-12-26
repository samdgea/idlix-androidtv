package com.idlix.mobile.player

import android.content.Context
import android.graphics.SurfaceTexture
import android.os.Build
import android.util.Log
import android.util.Xml
import android.view.Surface
import android.view.SurfaceView
import android.view.TextureView
import androidx.media3.ui.PlayerView
import com.idlix.data.player.RefreshRate
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader

object PlayerFilters {

    private const val TAG = "PlayerFilters"

    fun createPlayerView(context: Context): PlayerView {
        val view = try {
            val xml =
                "<androidx.media3.ui.PlayerView " +
                    "xmlns:app=\"http://schemas.android.com/apk/res-auto\" " +
                    "app:surface_type=\"texture_view\" />"
            val parser: XmlPullParser = Xml.newPullParser()
            parser.setInput(StringReader(xml))
            parser.nextTag()
            PlayerView(context, Xml.asAttributeSet(parser))
        } catch (_: Exception) {
            PlayerView(context)
        }
        Log.d(TAG, "videoSurfaceView is TextureView=${view.videoSurfaceView is TextureView}")
        return view
    }

    fun applyRefreshRate(
        playerView: PlayerView,
        videoFps: Float,
        supportedRates: List<Float>
    ): Float? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        val rate = RefreshRate.chooseFrameRate(videoFps, supportedRates) ?: return null
        return try {
            val surface = videoSurface(playerView) ?: return null
            surface.setFrameRate(rate, Surface.FRAME_RATE_COMPATIBILITY_DEFAULT)
            if (playerView.videoSurfaceView is TextureView) surface.release()
            rate
        } catch (_: Exception) {
            null
        }
    }

    fun clearRefreshRate(playerView: PlayerView) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
        try {
            val surface = videoSurface(playerView) ?: return
            surface.clearFrameRate()
            if (playerView.videoSurfaceView is TextureView) surface.release()
        } catch (_: Exception) {
        }
    }

    private fun videoSurface(playerView: PlayerView): Surface? {
        return when (val surfaceView = playerView.videoSurfaceView) {
            is SurfaceView -> surfaceView.holder.surface
            is TextureView -> surfaceView.surfaceTexture?.let { texture: SurfaceTexture ->
                Surface(texture)
            }
            else -> null
        }
    }
}
