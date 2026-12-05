package com.tvremoteplayer

import android.os.Bundle
import android.os.PowerManager
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.tvremoteplayer.databinding.ActivityMainBinding
import java.net.Inet4Address
import java.net.NetworkInterface

class MainActivity : AppCompatActivity(), HttpServerService.PlayerCommandSink {
    private lateinit var binding: ActivityMainBinding
    private var exoPlayer: ExoPlayer? = null
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val powerMgr = getSystemService(POWER_SERVICE) as PowerManager
        wakeLock = powerMgr.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "TvPlayer::WakeLock")
        wakeLock?.acquire()

        exoPlayer = ExoPlayer.Builder(this).build()
        binding.playerView.player = exoPlayer

        HttpServerService.playerCommandSink = this
        startService(Intent(this, HttpServerService::class.java))

        Toast.makeText(this, "遥控地址: http://${getLocalIp()}:8080", Toast.LENGTH_LONG).show()
    }

    private fun getLocalIp(): String {
        return try {
            NetworkInterface.getNetworkInterfaces().toList()
                .flatMap { it.inetAddresses.toList() }
                .firstOrNull { !it.isLoopbackAddress && it is Inet4Address }
                ?.hostAddress ?: "电视IP"
        } catch (e: Exception) {
            "电视IP"
        }
    }

    override fun onPlayUrl(url: String) {
        runOnUiThread {
            val item = MediaItem.fromUri(url)
            exoPlayer?.setMediaItem(item)
            exoPlayer?.prepare()
            exoPlayer?.play()
        }
    }

    override fun onCommand(act: String) {
        runOnUiThread {
            when (act) {
                "play" -> exoPlayer?.play()
                "pause" -> exoPlayer?.pause()
                "stop" -> exoPlayer?.stop()
                "vol+" -> {
                    val v = ((exoPlayer?.volume ?: 0f) + 0.1f).coerceAtMost(1f)
                    exoPlayer?.volume = v
                }
                "vol-" -> {
                    val v = ((exoPlayer?.volume ?: 0f) - 0.1f).coerceAtLeast(0f)
                    exoPlayer?.volume = v
                }
                "loopOn" -> exoPlayer?.repeatMode = Player.REPEAT_MODE_ONE
                "loopOff" -> exoPlayer?.repeatMode = Player.REPEAT_MODE_OFF
            }
        }
    }

    override fun onDestroy() {
        wakeLock?.release()
        exoPlayer?.release()
        HttpServerService.playerCommandSink = null
        super.onDestroy()
    }
}