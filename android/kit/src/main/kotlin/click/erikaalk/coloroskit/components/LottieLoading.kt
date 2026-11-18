package click.erikaalk.coloroskit.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.rememberLottieComposition
import click.erikaalk.coloroskit.tokens.CoTokens
import click.erikaalk.coloroskit.tokens.LocalCoDark

/** COUILottieLoadingView：使用应用提供的合法亮暗 Lottie 资产，生命周期不可见时暂停播放。 */
@Composable
fun CoLottieLoading(
    lightAsset: String,
    darkAsset: String,
    modifier: Modifier = Modifier,
    small: Boolean = false,
    playing: Boolean = true,
    label: String = "正在加载",
) {
    require(lightAsset.isNotBlank() && darkAsset.isNotBlank())
    val owner = LocalLifecycleOwner.current
    var resumed by remember(owner) { mutableStateOf(owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) }
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, _ -> resumed = owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    val asset = if (LocalCoDark.current) darkAsset else lightAsset
    val result = rememberLottieComposition(LottieCompositionSpec.Asset(asset))
    result.error?.let { throw it }
    Box(modifier.size(if (small) CoTokens.LottieLoading.small else CoTokens.LottieLoading.large)
        .semantics { contentDescription = label; progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate }) {
        LottieAnimation(result.value, isPlaying = playing && resumed, iterations = LottieConstants.IterateForever)
    }
}
