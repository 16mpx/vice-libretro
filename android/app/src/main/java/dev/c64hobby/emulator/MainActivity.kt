package dev.c64hobby.emulator

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.WindowInsets
import android.widget.Button
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** Temporary machine picker. */
class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val d = resources.displayMetrics.density
        val pad = (16 * d).toInt()
        val grid = GridLayout(this).apply {
            columnCount = (resources.configuration.screenWidthDp / 280).coerceIn(1, 3)
        }
        for (m in Machine.entries) {
            val button = Button(this).apply {
                text = "${m.title}\n${m.detail}"
                isAllCaps = false
                textSize = 17f
                setOnClickListener {
                    startActivity(Intent(context, EmulatorActivity::class.java)
                        .putExtra(EmulatorActivity.MACHINE, m.name))
                }
            }
            grid.addView(button, GridLayout.LayoutParams(
                GridLayout.spec(GridLayout.UNDEFINED), GridLayout.spec(GridLayout.UNDEFINED, 1f)
            ).apply { width = 0; height = (96 * d).toInt() })
        }
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(TextView(context).apply {
                text = getString(R.string.choose_machine)
                textSize = 24f
                gravity = Gravity.CENTER
                setPadding(0, pad, 0, pad)
            })
            addView(grid)
        }
        setContentView(ScrollView(this).apply {
            addView(column)
            setBackgroundColor(Color.rgb(28, 28, 36))
            setOnApplyWindowInsetsListener { v, insets ->
                val i = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
                v.setPadding(i.left + pad, i.top, i.right + pad, i.bottom)
                insets
            }
        })
    }
}
