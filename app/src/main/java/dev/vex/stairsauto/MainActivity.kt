package dev.vex.stairsauto

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.app.Activity

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 96, 48, 48)
        }

        root.addView(Button(this).apply {
            text = "1. 접근성 설정 열기"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        })

        root.addView(Button(this).apply {
            text = "2. 오버레이 시작"
            setOnClickListener {
                startService(Intent(this@MainActivity, OverlayService::class.java))
            }
        })

        root.addView(Button(this).apply {
            text = "3. 정지"
            setOnClickListener {
                AutoService.instance?.stop()
                stopService(Intent(this@MainActivity, OverlayService::class.java))
            }
        })

        setContentView(root)
    }
}
