package com.mengpolar.ldrlife.ui.screens

import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.amap.api.maps.AMap
import com.amap.api.maps.CameraUpdateFactory
import com.amap.api.maps.MapView
import com.amap.api.maps.model.LatLng
import com.amap.api.maps.model.LatLngBounds
import com.amap.api.maps.model.MarkerOptions
import com.amap.api.maps.model.PolylineOptions
import com.mengpolar.ldrlife.core.Geo
import com.mengpolar.ldrlife.session.Session

/**
 * 生命周期持有者：MapView / AMap 都是 native 资源，不能用 Compose State 承载
 * （state 写入会触发重组，而地图对象本身不需要参与重组）。
 */
private class MapHolder {
    var view: MapView? = null
    var map: AMap? = null
    var destroyed: Boolean = false
}

/**
 * 位置页。
 *
 * 崩溃教训（v0.0.15）：高德 3dmap 的引擎类在 `com.autonavi.**` 下，由 native 层按类名
 * JNI FindClass 加载；R8 只 keep 了 `com.amap.**`，导致一进本页就 SIGABRT。
 * 除 proguard 修复外，这里再做两层兜底：
 *  1) MapView 创建/绘制全部 runCatching，异常降级为文字面板而不是闪退；
 *  2) 销毁只发生在 AndroidView.onRelease（view 已脱离窗口之后），且只销毁一次，
 *     避免"地图引擎已销毁但 view 仍在绘制"的 native 崩溃。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapScreen(session: Session, onBack: () -> Unit) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val myLoc = session.myLoc.collectAsState().value
    val partnerLoc = session.partnerLoc.collectAsState().value

    val holder = remember { MapHolder() }
    var mapError by remember { mutableStateOf<String?>(null) }

    // 前后台切换：只转发 resume/pause，销毁交给 onRelease
    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, event ->
            val mv = holder.view ?: return@LifecycleEventObserver
            if (holder.destroyed) return@LifecycleEventObserver
            runCatching {
                when (event) {
                    Lifecycle.Event.ON_RESUME -> mv.onResume()
                    Lifecycle.Event.ON_PAUSE -> mv.onPause()
                    else -> {}
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    // 打开地图页自动上报一次自己的位置（双方各开一次即互相可见）
    LaunchedEffect(Unit) { session.sendMyLocation() }

    // markers + 连线 + 视角自适应（设计文档 §6.4：fitBounds，缩放上限 16）
    LaunchedEffect(myLoc, partnerLoc) {
        val a = holder.map ?: return@LaunchedEffect
        if (holder.destroyed) return@LaunchedEffect
        runCatching {
            a.clear()
            val builder = LatLngBounds.Builder()
            var any = false
            myLoc?.let {
                a.addMarker(MarkerOptions().position(LatLng(it.lat, it.lon)).title("我的位置"))
                builder.include(LatLng(it.lat, it.lon))
                any = true
            }
            partnerLoc?.let {
                a.addMarker(MarkerOptions().position(LatLng(it.lat, it.lon)).title("TA 的位置"))
                builder.include(LatLng(it.lat, it.lon))
                any = true
            }
            if (myLoc != null && partnerLoc != null) {
                a.addPolyline(
                    PolylineOptions()
                        .add(LatLng(myLoc.lat, myLoc.lon), LatLng(partnerLoc.lat, partnerLoc.lon))
                        .width(6f).color(0xE85A71.toInt())
                )
            }
            if (any) {
                try {
                    a.moveCamera(CameraUpdateFactory.newLatLngBounds(builder.build(), 140))
                } catch (_: Exception) {
                    a.moveCamera(CameraUpdateFactory.newLatLngZoom(LatLng(39.9042, 116.4074), 4f))
                }
            } else {
                a.moveCamera(CameraUpdateFactory.newLatLngZoom(LatLng(39.9042, 116.4074), 4f))
            }
        }.onFailure { e ->
            mapError = e.message ?: e.javaClass.simpleName
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("位置 · 已加密") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
            )
        },
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                if (mapError == null) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            try {
                                MapView(ctx).apply { onCreate(null) }.also { mv ->
                                    holder.view = mv
                                    holder.map = runCatching { mv.map }.getOrNull()
                                }
                            } catch (e: Throwable) {
                                // 构造失败（SDK 未初始化/类缺失）：降级为文字面板，
                                // 状态更新放到主线程队列，避免在组合期间写 state
                                android.os.Handler(android.os.Looper.getMainLooper()).post {
                                    mapError = e.message ?: e.javaClass.simpleName
                                }
                                View(ctx)
                            }
                        },
                        onRelease = { view ->
                            (view as? MapView)?.let { mv ->
                                holder.destroyed = true
                                holder.map = null
                                holder.view = null
                                runCatching { mv.onDestroy() }
                            }
                        },
                    )
                } else {
                    // 地图不可用：仍把距离信息展示出来，页面不崩
                    Box(
                        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "地图暂时无法加载\n${mapError ?: ""}\n\n距离信息仍可查看",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                // 顶部信息条：距离 + 双方精度 + 新鲜度
                Surface(
                    modifier = Modifier.align(Alignment.TopCenter).padding(12.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                ) {
                    Column(Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                        val my = myLoc
                        val partner = partnerLoc
                        Text(
                            if (my != null && partner != null) {
                                "直线距离约 ${Geo.formatKm(Geo.haversineKm(my.lat, my.lon, partner.lat, partner.lon))}"
                            } else "等待双方位置...",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            buildString {
                                append("我的精度：精确 ~100m")
                                partnerLoc?.let { append(" ｜ TA：${it.precisionLabel} · ${freshness(it.ts)}") }
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            Button(
                onClick = { session.sendMyLocation() },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(bottom = 12.dp),
            ) { Text("刷新我的位置并共享") }
        }
    }
}

private fun freshness(ts: Long): String {
    val mins = (System.currentTimeMillis() - ts) / 60000
    return when {
        mins < 1 -> "刚刚"
        mins < 60 -> "$mins 分钟前"
        else -> "${mins / 60} 小时前"
    }
}
