package com.mengpolar.ldrlife.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mengpolar.ldrlife.data.MessageEntity
import com.mengpolar.ldrlife.ui.theme.InkColors
import com.mengpolar.ldrlife.ui.theme.LetterType
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * 爱的热力图 · 日历形式：本月每一天一方小格，颜色深浅 = 当日双方对话条数（收发合计）。
 * 浅 → 深五档朱砂；今日方格描边；本月底部合计。
 */
private val ZONE: ZoneId = ZoneId.systemDefault()

@Composable
fun LoveHeatmap(messages: List<MessageEntity>, modifier: Modifier = Modifier) {
    val today = LocalDate.now(ZONE)
    // 当日消息计数（收发合计）
    val counts = remember(messages) {
        val m = HashMap<LocalDate, Int>()
        messages.forEach { e ->
            val d = Instant.ofEpochMilli(e.ts).atZone(ZONE).toLocalDate()
            m[d] = (m[d] ?: 0) + 1
        }
        m
    }
    val first = today.withDayOfMonth(1)
    val monthTotal = counts.filterKeys { it >= first && it <= today }.values.sum()
    val lead = (first.dayOfWeek.value + 6) % 7   // 周一为第一列
    val days = today.lengthOfMonth()
    val weeks = (lead + days + 6) / 7

    Column(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "爱的热力图 · ${today.monthValue} 月",
                style = LetterType.TitleSmall,
                color = InkColors.Ink,
            )
            Spacer(Modifier.weight(1f))
            Text(
                "本月对话 $monthTotal 条",
                style = LetterType.Footnote,
                color = InkColors.InkSoft,
            )
        }
        Spacer(Modifier.height(10.dp))
        // 星期表头
        Row(Modifier.fillMaxWidth()) {
            listOf("一", "二", "三", "四", "五", "六", "日").forEach { w ->
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(w, style = LetterType.Footnote, color = InkColors.InkSoft)
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        repeat(weeks) { w ->
            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                repeat(7) { c ->
                    val dayOffset = w * 7 + c - lead
                    val date = if (dayOffset in 0 until days) first.plusDays(dayOffset.toLong()) else null
                    Box(Modifier.weight(1f).padding(horizontal = 2.dp), contentAlignment = Alignment.Center) {
                        if (date != null) {
                            val count = counts[date] ?: 0
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(heatColor(count))
                                    .then(
                                        if (date == today) Modifier.border(
                                            1.2.dp, InkColors.Cinnabar, RoundedCornerShape(7.dp)
                                        ) else Modifier
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    "${date.dayOfMonth}",
                                    style = LetterType.Footnote,
                                    color = if (count > 0) Color(0xFFFFFFFF) else InkColors.InkSoft,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        // 图例
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("浅", style = LetterType.Footnote, color = InkColors.InkSoft)
            listOf(0, 1, 3, 6, 10).forEach { c ->
                Box(
                    Modifier
                        .padding(horizontal = 3.dp)
                        .height(10.dp)
                        .width(10.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(heatColor(c)),
                )
            }
            Text("深", style = LetterType.Footnote, color = InkColors.InkSoft)
            Spacer(Modifier.weight(1f))
            Text("颜色 = 当日对话条数", style = LetterType.Footnote, color = InkColors.InkSoft)
        }
    }
}

/** 热力色阶：当日对话条数 → 朱砂透明度（0 档极浅底） */
private fun heatColor(count: Int): Color = when {
    count <= 0 -> Color(0x12F25D8A)
    count == 1 -> Color(0x3DF25D8A)
    count <= 4 -> Color(0x66F25D8A)
    count <= 9 -> Color(0x99F25D8A)
    else -> Color(0xE6F25D8A)
}
