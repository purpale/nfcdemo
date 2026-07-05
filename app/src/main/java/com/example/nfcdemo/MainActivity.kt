package com.example.nfcdemo

import android.content.Intent
import android.nfc.NdefMessage
import android.nfc.NdefRecord
import android.nfc.NfcAdapter
import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONArray
import java.nio.charset.StandardCharsets

class MainActivity : AppCompatActivity() {

    private lateinit var label: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        label = findViewById(R.id.label)

        // 处理因 NFC 标签启动的 Intent
        if (intent?.action == NfcAdapter.ACTION_NDEF_DISCOVERED) {
            processNfcIntent(intent)
        } else {
            label.text = "等待扫描 NFC 标签..."
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // 当应用在前台时，新的 NFC 标签会触发此方法
        if (NfcAdapter.ACTION_NDEF_DISCOVERED == intent.action) {
            processNfcIntent(intent)
        }
    }

    /**
     * 解析 NFC Intent 中的 NDEF 消息，提取第一条文本记录中的 JSON 数组，
     * 根据末尾标识位更新界面。
     */
    private fun processNfcIntent(intent: Intent) {
        val rawMessages = intent.getParcelableArrayExtra(NfcAdapter.EXTRA_NDEF_MESSAGES)
        if (rawMessages == null) {
            label.text = "未找到 NDEF 消息"
            return
        }

        for (i in rawMessages.indices) {
            val message = rawMessages[i] as NdefMessage
            for (record in message.records) {
                // 查找纯文本记录（TNF_WELL_KNOWN + RTD_TEXT）
                if (record.tnf == NdefRecord.TNF_WELL_KNOWN &&
                    record.type.contentEquals(NdefRecord.RTD_TEXT)) {
                    val payload = record.payload
                    val text = decodeTextPayload(payload)
                    if (text != null) {
                        try {
                            val jsonArray = JSONArray(text)
                            // 取最后一个元素作为标识（"0" 或 "1"）
                            val flag = jsonArray.get(jsonArray.length() - 1).toString()
                            updateLabel(flag)
                        } catch (e: Exception) {
                            label.text = "解析 JSON 错误：${e.message}"
                        }
                        return  // 只处理第一条文本记录
                    }
                }
            }
        }
        label.text = "未找到文本记录"
    }

    /**
     * 解码 NDEF 文本记录的有效负载（RTD_TEXT 规范）
     */
    private fun decodeTextPayload(payload: ByteArray): String? {
        if (payload.isEmpty()) return null
        val statusByte = payload[0].toInt() and 0xFF
        val isUtf8 = (statusByte and 0x80) == 0
        val languageLength = statusByte and 0x3F
        val textStart = 1 + languageLength
        if (textStart > payload.size) return null
        val textBytes = payload.sliceArray(textStart until payload.size)
        return String(textBytes, if (isUtf8) StandardCharsets.UTF_8 else StandardCharsets.UTF_16)
    }

    /**
     * Demo 函数：根据标识位修改 label
     */
    private fun updateLabel(flag: String) {
        when (flag) {
            "0" -> label.text = "标签 0 被触发（标识 = 0）\n 赫奇帕奇"
            "1" -> label.text = "标签 1 被触发（标识 = 1）\n 拉文克劳"
            "2" -> label.text = "标签 1 被触发（标识 = 2）\n 格兰芬多"
            "3" -> label.text = "标签 1 被触发（标识 = 3）\n 斯莱特林"
            else -> label.text = "未知标识：$flag"
        }
    }
}