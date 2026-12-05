package com.tvremoteplayer

import android.app.Service
import android.content.Intent
import android.os.IBinder
import io.ktor.server.application.*
import io.ktor.server.cio.CIO
import io.ktor.server.engine.EmbeddedServer
import io.ktor.server.engine.embeddedServer
import io.ktor.server.response.*
import io.ktor.server.routing.*

class HttpServerService : Service() {
    // 使用具体的类型避免泛型报错
    private var server: EmbeddedServer<*, *>? = null

    companion object { 
        var playerCommandSink: PlayerCommandSink? = null 
    }

    override fun onCreate() { 
        super.onCreate()
        startServer() 
    }

    private fun startServer() {
        server = embeddedServer(CIO, port = 8080) {
            routing {
                get("/") {
                    val html = """
<!DOCTYPE html>
<html>
<head>
<meta charset="utf-8">
<title>TV Remote Player</title>
</head>
<body style="font-size:24px;">
<h3>输入电脑视频HTTP地址</h3>
<input id="url" style="width:80%;font-size:22px;">
<button onclick="playUrl()" style="font-size:22px;">播放</button>
<br><br>
<button onclick="cmd('play')">播放</button>
<button onclick="cmd('pause')">暂停</button>
<button onclick="cmd('stop')">停止</button>
<button onclick="cmd('vol+')">音量+</button>
<button onclick="cmd('vol-')">音量-</button>
<button onclick="cmd('loopOn')">开启循环</button>
<button onclick="cmd('loopOff')">关闭循环</button>
<script>
function playUrl(){
    let u = document.getElementById("url").value;
    fetch("/api/play?url="+encodeURIComponent(u));
}
function cmd(action){
    fetch("/api/cmd?act="+action);
}
</script>
</body>
</html>
                    """.trimIndent()
                    call.respondText(html, io.ktor.http.ContentType.Text.Html)
                }
                get("/api/play") {
                    val url = call.parameters["url"] ?: return@get
                    playerCommandSink?.onPlayUrl(url)
                    call.respondText("ok play: $url")
                }
                get("/api/cmd") {
                    val act = call.parameters["act"] ?: return@get
                    playerCommandSink?.onCommand(act)
                    call.respondText("ok cmd: $act")
                }
            }
        }.start(wait = false)
    }

    override fun onDestroy() { 
        server?.stop()
        super.onDestroy() 
    }

    override fun onBind(intent: Intent?): IBinder? = null

    interface PlayerCommandSink {
        fun onPlayUrl(url: String)
        fun onCommand(act: String)
    }
}
