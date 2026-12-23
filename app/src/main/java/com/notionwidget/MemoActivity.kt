package com.notionwidget

import android.app.Activity
import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.notionwidget.data.TaskRepository
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** Small dialog-themed window that sends one line to the Notion Inbox, from the widget's "メモ" button. */
class MemoActivity : Activity() {

    private val scope = MainScope()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repo = TaskRepository(this)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(8))
        }
        layout.addView(TextView(this).apply {
            textSize = 20f
            setTypeface(typeface, Typeface.BOLD)
            text = "Inboxにメモ"
        })
        val memo = EditText(this).apply {
            id = MEMO_ID // An id keeps the text across rotation.
            hint = "思いついたことを1行で"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            imeOptions = EditorInfo.IME_ACTION_SEND
        }
        layout.addView(memo)
        val forClaude = CheckBox(this).apply {
            id = FOR_CLAUDE_ID
            text = "朝、Claudeに仕分けてもらう"
            isChecked = true
        }
        layout.addView(forClaude)
        val error = TextView(this).apply { setTextColor(0xFFD93025.toInt()); textSize = 13f }
        layout.addView(error)

        val send = Button(this).apply { text = "送る" }
        layout.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END
            val share = { LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f) }
            addView(Button(context).apply {
                text = "タスクを追加"
                setOnClickListener {
                    startActivity(Intent(context, AddTaskActivity::class.java))
                    finish()
                }
            }, share())
            addView(send, share())
        })

        fun submit() {
            val text = memo.text.toString().trim()
            if (text.isEmpty()) {
                memo.error = "1文字以上入れてください"
                return
            }
            if (!send.isEnabled) return // Already sending.
            send.isEnabled = false
            error.text = ""
            scope.launch {
                repo.addMemo(text, forClaude.isChecked)
                    .onSuccess {
                        Toast.makeText(this@MemoActivity, "Inboxに入れました", Toast.LENGTH_SHORT).show()
                        finish()
                    }
                    .onFailure {
                        // The text stays in the field, so nothing is lost.
                        error.text = "送れませんでした：${it.message}"
                        send.isEnabled = true
                    }
            }
        }
        send.setOnClickListener { submit() }
        memo.setOnEditorActionListener { _, action, _ ->
            (action == EditorInfo.IME_ACTION_SEND).also { if (it) submit() }
        }

        setContentView(layout)
        memo.requestFocus()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private companion object {
        const val MEMO_ID = 1
        const val FOR_CLAUDE_ID = 2
    }
}
