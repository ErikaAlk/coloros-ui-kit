package click.erikaalk.coloroskit.sample

import click.erikaalk.coloroskit.components.coScrollBottomPadding

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import click.erikaalk.coloroskit.components.CoBackIcon
import click.erikaalk.coloroskit.components.CoBarAction
import click.erikaalk.coloroskit.components.CoTopBar
import click.erikaalk.coloroskit.motion.CoPhotoTransition
import click.erikaalk.coloroskit.tokens.CoTokens

/** 演示用照片：只用渐变色块，不放任何真实图片。宽高比各不相同，好看出缩略图裁剪到整图的变化。 */
private class DemoPhoto(val size: Size, val colors: List<Color>)

// 第一张是浅灰白，真机录屏时可按亮度阈值逐帧跟踪可见区域（其余色块的灰度都低于 230）
private val photos = List(24) { i ->
    if (i == 0) return@List DemoPhoto(Size(16f, 10f), listOf(Color(0xFFFFFFFF), Color(0xFFF0F0F0)))
    val ratios = listOf(Size(4f, 3f), Size(3f, 4f), Size(1f, 1f), Size(16f, 9f), Size(9f, 16f))
    val hue = (i * 47) % 360f
    DemoPhoto(ratios[i % ratios.size], listOf(Color.hsv(hue, 0.55f, 0.95f), Color.hsv((hue + 60) % 360f, 0.7f, 0.6f)))
}

@Composable
private fun PhotoFill(p: DemoPhoto, modifier: Modifier = Modifier) =
    Box(modifier.background(Brush.linearGradient(p.colors)))

/** 照片网格进入全屏（spec 07 §10）：点缩略图打开，返回键或点全屏照片关闭。 */
@Composable
internal fun PhotoScreen(onBack: () -> Unit) {
    val grid = rememberLazyGridState()
    val bounds = remember { mutableStateMapOf<Int, Rect>() }
    var opened by remember { mutableStateOf<Int?>(null) }
    var expanded by remember { mutableStateOf(false) }
    BackHandler(expanded) { expanded = false }
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + CoTokens.TopBar.height
    val corner = 0.dp // 相册照片网格的缩略图是直角（PJZ110 17.0.1.202 录屏）
    Box(Modifier.fillMaxSize().background(CoTokens.Color.bgGrouped.current)) {
        LazyVerticalGrid(
            GridCells.Fixed(4), Modifier.fillMaxSize(), grid, PaddingValues(top = top, start = 2.dp, end = 2.dp, bottom = coScrollBottomPadding()),
            verticalArrangement = Arrangement.spacedBy(2.dp), horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            items(photos.size) { i ->
                PhotoFill(
                    photos[i],
                    Modifier
                        .aspectRatio(1f)
                        // 转场期间藏起来源缩略图，否则放大的照片底下还留着一张（相册同样隐藏）
                        .alpha(if (opened == i) 0f else 1f)
                        .clip(RoundedCornerShape(corner))
                        .onGloballyPositioned { bounds[i] = it.boundsInRoot() }
                        .clickable { opened = i; expanded = true },
                )
            }
        }
        CoTopBar(title = "照片转场", scrolledPx = { (grid.firstVisibleItemIndex * 1000 + grid.firstVisibleItemScrollOffset).toFloat() },
            navigation = CoBarAction("返回", onBack, icon = { CoBackIcon(it) }))
        opened?.let { i ->
            // 缩略图滚出可见区域后 LazyGrid 不再报告位置，传 null：关闭时只淡出
            val visible = grid.layoutInfo.visibleItemsInfo.any { it.index == i }
            CoPhotoTransition(
                expanded, if (visible) bounds[i] else null, photos[i].size, sourceCornerRadius = corner,
                onSettled = { if (!it) opened = null },
            ) { PhotoFill(photos[i], Modifier.fillMaxSize().clickable { expanded = false }) }
        }
    }
}
