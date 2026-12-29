@file:OptIn(ExperimentalMaterial3Api::class)

package spam.blocker.ui.widgets

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.SwipeToDismissBoxValue.EndToStart
import androidx.compose.material3.SwipeToDismissBoxValue.StartToEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import spam.blocker.G
import spam.blocker.R
import spam.blocker.ui.M
import spam.blocker.util.Lambda
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign


const val AnimationDuration = 200
private const val QuickSwipeVelocityThreshold = 1_000f
private const val HorizontalDominance = 2f

enum class Anchor { Left, Center, Right }


data class SwipeInfo(
    val onSwipe: Lambda,

    // When it gets swiped and triggers the onSwipe, whether to veto the swiping state or not.
    // It's used for history record, when right swiped, it opens the conversation in the
    //   system call/sms app without removing the record from UI.
    val veto: Boolean = false,

    val background: (@Composable () -> Unit)? = null
)


@Composable
fun SwipeWrapper(
    left: SwipeInfo? = null,
    right: SwipeInfo? = null,
    triggerDistance: Int = 110,
    minimalQuickSwipeDistance: Int = triggerDistance,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current

    val openOffsetPx = with(density) { triggerDistance.dp.toPx() }
    val minimalQuickSwipeOffsetPx = with(density) { minimalQuickSwipeDistance.dp.toPx() }

    val anchors = remember(density) {
        DraggableAnchors {
            Anchor.Center at 0f

            if (left != null)
                Anchor.Left at -openOffsetPx

            if (right != null)
                Anchor.Right at openOffsetPx
        }
    }

    val state = remember {
        AnchoredDraggableState(
            initialValue = Anchor.Center,
            anchors = anchors,
        )
    }
    val currentLeft by rememberUpdatedState(left)
    val currentRight by rememberUpdatedState(right)

    val scope = rememberCoroutineScope()


    val alpha = remember {
        derivedStateOf {
            abs(state.offset.div(openOffsetPx))
        }
    }

    SideEffect {
        state.updateAnchors(anchors)
    }

    LaunchedEffect(state) {
        snapshotFlow { state.settledValue }
            .collectLatest {
                if (it == Anchor.Left) {
                    currentLeft?.onSwipe?.invoke()
                    if (currentLeft?.veto == true)
                        state.animateTo(Anchor.Center)
                }
                if (it == Anchor.Right) {
                    currentRight?.onSwipe?.invoke()
                    if (currentRight?.veto == true)
                        state.animateTo(Anchor.Center)
                }
            }
    }

    // Track the height of the foreground rule card, adjust the background to have the same height as the foreground card.
    var cardHeight by remember { mutableIntStateOf(0) }

    Box {
        // 1. Background
        Row(modifier = M
            .clip(RoundedCornerShape(6.dp))
            .height(cardHeight.dp)
        ) {
            if (state.offset > 0) { // swiping <-
                RowVCenter(modifier = M.alpha(alpha.value)) {
                    right?.background?.let { it() }
                }
            } else { // swiping ->
                RowVCenter(modifier = M.alpha(alpha.value)) {
                    left?.background?.let { it() }
                }
            }
        }

        // 2. Content
        val density = LocalDensity.current
        Box(
            modifier = Modifier
                // Synchronize the background height with this
                .onSizeChanged{ size->
                    cardHeight =  (size.height / density.density).roundToInt()
                }
                .horizontalSwipe(
                    state = state,
                    swipeDistance = openOffsetPx,
                    minimalQuickSwipeDistance = minimalQuickSwipeOffsetPx,
                    scope = scope,
                )
                .offset {
                    IntOffset(
                        x = state.requireOffset().roundToInt(),
                        y = 0
                    )
                },
        ) {
            content()
        }
        }
}

private fun DraggableAnchors<Anchor>.hasAnchor(anchor: Anchor): Boolean {
    return !positionOf(anchor).isNaN()
}

// Fixes issue: fast-short-swipe always trigger the swipe regardless of the swiping distance,
// A workaround to https://issuetracker.google.com/issues/367660226
private fun settleTarget(
    currentOffset: Float,
    velocityX: Float,
    swipeDistance: Float,
    minimalQuickSwipeDistance: Float,
    anchors: DraggableAnchors<Anchor>,
): Anchor {
    val isQuickSwipe = abs(velocityX) >= QuickSwipeVelocityThreshold
    return when {
        currentOffset <= -swipeDistance && anchors.hasAnchor(Anchor.Left) -> Anchor.Left
        currentOffset >= swipeDistance && anchors.hasAnchor(Anchor.Right) -> Anchor.Right
        isQuickSwipe && currentOffset <= -minimalQuickSwipeDistance && velocityX < 0 && anchors.hasAnchor(Anchor.Left) -> Anchor.Left
        isQuickSwipe && currentOffset >= minimalQuickSwipeDistance && velocityX > 0 && anchors.hasAnchor(Anchor.Right) -> Anchor.Right
        else -> Anchor.Center
    }
}

// Only captures horizontal drags when |dx| > 2 * |dy| so vertical LazyColumn scrolling wins otherwise.
private fun Modifier.horizontalSwipe(
    state: AnchoredDraggableState<Anchor>,
    swipeDistance: Float,
    minimalQuickSwipeDistance: Float,
    scope: CoroutineScope,
): Modifier = pointerInput(state, swipeDistance, minimalQuickSwipeDistance) {
    var settleJob: Job? = null
    val touchSlop = viewConfiguration.touchSlop
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val velocityTracker = VelocityTracker()
        velocityTracker.addPosition(down.uptimeMillis, down.position)

        var totalDelta = Offset.Zero
        var isHorizontal: Boolean? = null

        while (true) {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            if (!change.pressed) {
                break
            }

            val delta = change.positionChange()
            velocityTracker.addPosition(change.uptimeMillis, change.position)

            if (isHorizontal == null) {
                if (change.isConsumed) {
                    break
                }
                totalDelta += delta
                val absX = abs(totalDelta.x)
                val absY = abs(totalDelta.y)
                if (absX > touchSlop || absY > touchSlop) {
                    val hasDirAnchor = if (totalDelta.x < 0f) {
                        state.anchors.hasAnchor(Anchor.Left)
                    } else {
                        state.anchors.hasAnchor(Anchor.Right)
                    }
                    if (absX > absY * HorizontalDominance && hasDirAnchor) {
                        isHorizontal = true
                        settleJob?.cancel()
                        change.consume()
                        val minOffset = if (state.anchors.hasAnchor(Anchor.Left)) -swipeDistance else 0f
                        val maxOffset = if (state.anchors.hasAnchor(Anchor.Right)) swipeDistance else 0f
                        val startOffset = state.requireOffset()
                        val initialDrag = if (abs(totalDelta.x) > touchSlop) {
                            totalDelta.x - sign(totalDelta.x) * touchSlop
                        } else {
                            0f
                        }
                        state.dispatchRawDelta(
                            (startOffset + initialDrag).coerceIn(minOffset, maxOffset) - startOffset
                        )
                    } else {
                        isHorizontal = false
                        break
                    }
                }
            } else if (isHorizontal) {
                if (delta != Offset.Zero) {
                    change.consume()
                    val minOffset = if (state.anchors.hasAnchor(Anchor.Left)) -swipeDistance else 0f
                    val maxOffset = if (state.anchors.hasAnchor(Anchor.Right)) swipeDistance else 0f
                    val cur = state.requireOffset()
                    state.dispatchRawDelta((cur + delta.x).coerceIn(minOffset, maxOffset) - cur)
                }
            }
        }

        if (isHorizontal == true) {
            val target = settleTarget(
                currentOffset = state.requireOffset(),
                velocityX = velocityTracker.calculateVelocity().x,
                swipeDistance = swipeDistance,
                minimalQuickSwipeDistance = minimalQuickSwipeDistance,
                anchors = state.anchors,
            )
            settleJob = scope.launch {
                state.animateTo(target)
            }
        }
    }
}

// Wraps `content` with animation
@Composable
fun LeftDeleteSwipeWrapper(
    left: SwipeInfo? = null,
    right: SwipeInfo? = null,
    content: @Composable () -> Unit,
) {
    var isDeleted by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()

    // Animate content+backgrounds to the left when the deletion is confirmed
    SwipeWrapper(
        left = left?.copy(
            onSwipe = {
                isDeleted = true
                scope.launch {
                    delay(AnimationDuration.toLong())
                    left.onSwipe()
                }
            },
            background = if (left.background != null) {
                left.background
            } else {
                {
                    AnimatedVisibility(
                        visible = !isDeleted,
                        exit = shrinkHorizontally(
                            animationSpec = tween(durationMillis = AnimationDuration),
                            shrinkTowards = Alignment.Start
                        )
                    ) {
                        BgDelete(EndToStart)
                    }
                }
            }
        ),
        right = right,
        content = {
            AnimatedVisibility(
                visible = !isDeleted,
                exit = shrinkHorizontally(
                    animationSpec = tween(durationMillis = AnimationDuration),
                    shrinkTowards = Alignment.Start
                )
            ) {
                content()
            }
        }
    )
}


// Red background with a "recycle bin" icon.
@Composable
fun BgDelete(
    direction: SwipeToDismissBoxValue = EndToStart,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(6.dp))
            .background(G.palette.error)
            .padding(horizontal = 16.dp),
        contentAlignment = if (direction == StartToEnd) {
            Alignment.CenterStart
        } else {
            Alignment.CenterEnd
        }
    ) {
        ResIcon(
            iconId = R.drawable.ic_recycle_bin,
            color = Color.White
        )
    }
}

// Blue background with an "Exit" icon.
@Composable
fun BgLaunchApp(
    direction: SwipeToDismissBoxValue = StartToEnd,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(6.dp))
            .background(G.palette.infoBlue)
            .padding(horizontal = 16.dp),
        contentAlignment = if (direction == StartToEnd) {
            Alignment.CenterStart
        } else {
            Alignment.CenterEnd
        }
    ) {
        ResIcon(
            iconId = R.drawable.ic_exit,
            color = Color.White,
        )
    }
}

// Fulfilled with solid color.
@Composable
fun BgFulfilled(
    color: Color
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(6.dp))
            .background(color)
            .padding(horizontal = 16.dp, vertical = 4.dp),
    ) {}
}
