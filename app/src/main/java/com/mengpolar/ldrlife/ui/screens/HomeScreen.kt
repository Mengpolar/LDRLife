package com.mengpolar.ldrlife.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mengpolar.ldrlife.R
import com.mengpolar.ldrlife.core.Geo
import com.mengpolar.ldrlife.core.PairCode
import com.mengpolar.ldrlife.session.ConnState
import com.mengpolar.ldrlife.session.Session
import com.mengpolar.ldrlife.ui.components.IncomingCard
import com.mengpolar.ldrlife.ui.components.LoveHeatmap
import com.mengpolar.ldrlife.ui.components.QrImage
import com.mengpolar.ldrlife.ui.components.UpdateBanner
import com.mengpolar.ldrlife.ui.components.rememberUpdater
import com.mengpolar.ldrlife.ui.theme.InkColors
import com.mengpolar.ldrlife.ui.theme.LetterType

/**
 * 主页 · 信笺版式：一封两人共同书写的信。
 * 距离写成文字（大字宋体），状态是信末落款（小字）；中部是爱的热力图（日历形式）；
 * 「想你了」入口是一行小爱心；对话 / 距离 / 设置由底部导航承载。
 */
@Composable
fun HomeScreen(
    session: Session,
    onPair: () -> Unit,
    onHaptic: () -> Unit,
) {
    val partner = session.partner.collectAsState().value
    val conn = session.conn.collectAsState().value
    val incoming = session.incoming.collectAsState().value
    val waiting = session.waiting.collectAsState().value
    val error = session.error.collectAsState().value
    val partnerLoc = session.partnerLoc.collectAsState().value
    val partnerUsage = session.partnerUsage.collectAsState().value
    val lastHaptic = session.lastHaptic.collectAsState().value
    val myLoc = session.myLoc.collectAsState().value
    val myUsage = session.myUsage.collectAsState().value
    val messages = session.messagesFlow.collectAsState(initial = emptyList()).value
    val clipboard = LocalClipboardManager.current
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var showQr by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 24.dp)
            .verticalScroll(rememberScrollState()),
    ) {
        Spacer(Modifier.height(18.dp))

        // 顶部居中：服务器连接状态（绿=连接 / 红=未连接）
        Row(
            modifier = Modifier.align(Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                painter = painterResource(
                    if (conn == ConnState.ONLINE) R.drawable.ic_conn_online else R.drawable.ic_conn_offline
                ),
                contentDescription = null,
                modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                if (conn == ConnState.ONLINE) "已连接" else "未连接",
                style = LetterType.Footnote,
                color = InkColors.InkSoft,
            )
        }
        UpdateBanner(rememberUpdater())

        Spacer(Modifier.height(26.dp))

        // 信的开头：距离写成文字
        if (partner != null && myLoc != null && partnerLoc != null) {
            val d = Geo.haversineKm(myLoc.lat, myLoc.lon, partnerLoc.lat, partnerLoc.lon)
            Text(
                "与卿相隔",
                style = LetterType.Title,
                color = InkColors.Ink,
            )
            Text(
                Geo.formatKm(d),
                style = LetterType.Title.copy(fontSize = 34.sp, letterSpacing = 2.sp),
                color = InkColors.Cinnabar,
            )
        } else if (partner != null) {
            Text(
                "已与卿绑定",
                style = LetterType.Title,
                color = InkColors.Ink,
            )
        } else {
            Text(
                "静候卿音",
                style = LetterType.Title,
                color = InkColors.Ink,
            )
        }

        Spacer(Modifier.height(14.dp))
        InkRule()
        Spacer(Modifier.height(12.dp))

        // 信末落款：一行一人，避免时间词堆叠成"系统日志"
        val myPosTxt = myLoc?.let { "位置刚刚更新" } ?: "位置未定位"
        Text(
            "我 · $myPosTxt，正在用 ${myUsage?.app ?: "未知"}",
            style = LetterType.Footnote,
            color = InkColors.InkSoft,
        )
        if (partner != null) {
            val posTxt = partnerLoc?.let { "位置${freshnessOf(it.ts)}" } ?: "位置未共享"
            val useTxt = partnerUsage?.let { u ->
                if (System.currentTimeMillis() - u.ts < 60 * 60 * 1000) "方才在用 ${u.app}" else "久未有动静"
            } ?: "状态未共享"
            Text(
                "卿 · $posTxt，$useTxt",
                style = LetterType.Footnote,
                color = InkColors.InkSoft,
            )
        }

        // 朱批：卿想你了（爱心小图 + 可爱口吻，不用 emoji）
        lastHaptic?.let { h ->
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(R.drawable.heart_float),
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "卿想你了",
                    style = LetterType.TitleSmall,
                    color = InkColors.Cinnabar,
                )
                Spacer(Modifier.width(10.dp))
                TextButton(onClick = {
                    session.replyHaptic()
                    com.mengpolar.ldrlife.core.Vibe.play(ctx, h)
                }) {
                    Text("回一枚印", color = InkColors.Cinnabar, style = LetterType.Footnote)
                }
            }
        }

        error?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, style = LetterType.Footnote, color = InkColors.Cinnabar)
        }

        // 中部：爱的热力图（日历形式，颜色 = 当日对话条数）
        Spacer(Modifier.height(22.dp))
        InkRule()
        Spacer(Modifier.height(18.dp))
        LoveHeatmap(messages)
        InkRule()

        Spacer(Modifier.height(16.dp))

        if (partner == null) {
            // 未配对：配对信物
            Text(
                PairCode.display(session.identity.pairCode),
                style = LetterType.Title.copy(
                    fontSize = 40.sp,
                    letterSpacing = 10.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = InkColors.Ink,
            )
            Text("这是你的配对码，交给 TA", style = LetterType.Footnote, color = InkColors.InkSoft)
            Spacer(Modifier.height(4.dp))
            Row {
                TextButton(onClick = {
                    clipboard.setText(AnnotatedString(session.identity.pairCode))
                }) { Text("复制", color = InkColors.Ink, style = LetterType.Footnote) }
                TextButton(onClick = { showQr = true }) {
                    Text("二维码", color = InkColors.Ink, style = LetterType.Footnote)
                }
            }
            Spacer(Modifier.height(14.dp))
            LetterButton("输入对方的配对码", onPair)
            if (waiting) {
                Spacer(Modifier.height(14.dp))
                Text(
                    "已寄出申请，等待对方确认…",
                    style = LetterType.Footnote,
                    color = InkColors.InkSoft,
                )
                TextButton(onClick = { session.cancelPairRequest() }) {
                    Text("取消申请", color = InkColors.InkSoft, style = LetterType.Footnote)
                }
            }
            if (incoming.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                Text("收到的配对申请", style = LetterType.TitleSmall, color = InkColors.Ink)
                Spacer(Modifier.height(6.dp))
                incoming.forEach { req ->
                    IncomingCard(
                        req = req,
                        onApprove = { session.decide(req.id, true) },
                        onDeny = { session.decide(req.id, false) },
                    )
                    Spacer(Modifier.height(8.dp))
                }
            }
        } else {
            // 已配对：想你了入口（小爱心一行，原居中大按钮移除）
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onHaptic() },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    painter = painterResource(R.drawable.heart_float),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "想 TA 了 · 点一颗小爱心",
                    style = LetterType.Footnote,
                    color = InkColors.Cinnabar,
                    textAlign = TextAlign.Center,
                )
            }
        }

        Spacer(Modifier.height(24.dp))
    }

    if (showQr) {
        AlertDialog(
            onDismissRequest = { showQr = false },
            containerColor = MaterialTheme.colorScheme.surface,
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    QrImage(content = "ldrlife://pair/${session.identity.pairCode}")
                    Text(
                        "扫码配对；也可复制码发给 TA",
                        style = LetterType.Footnote,
                        color = InkColors.InkSoft,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showQr = false }) { Text("关闭") }
            },
        )
    }
}

/** 一根淡墨细线：信笺的分隔 */
@Composable
private fun InkRule() {
    Box(
        Modifier
            .fillMaxWidth()
            .height(0.6.dp)
            .background(InkColors.Rule),
    )
}

/** 信笺底线按钮：一根淡墨细线作底线（信纸式），不用描边框 */
@Composable
private fun LetterButton(text: String, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text, style = LetterType.Footnote, color = InkColors.Ink)
        Spacer(Modifier.height(5.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(0.7.dp)
                .background(InkColors.Rule),
        )
    }
}

private fun freshnessOf(ts: Long): String {
    val mins = ((System.currentTimeMillis() - ts) / 60000).toInt()
    return when {
        mins < 1 -> "刚刚"
        mins < 60 -> "最近${mins}分钟"
        else -> "最近${mins / 60}小时"
    }
}
