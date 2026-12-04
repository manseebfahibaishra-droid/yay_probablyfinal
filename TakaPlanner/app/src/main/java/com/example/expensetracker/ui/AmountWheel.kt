package com.example.expensetracker.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.example.expensetracker.util.Fmt
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * A 3D-style drum wheel with 5, 10, 15 ... 100 Taka. Spin it (or tap a value); when it settles on a
 * value, [onPick] is called with that amount.
 */
@Composable
fun AmountWheel(onPick: (Int) -> Unit, modifier: Modifier = Modifier) {
    val values = remember { (5..100 step 5).toList() }
    val itemHeight = 28.dp
    val itemPx = with(LocalDensity.current) { itemHeight.toPx() }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val currentOnPick by rememberUpdatedState(onPick)

    // When scrolling stops: snap to the nearest value, then report it.
    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress }
            .drop(1)
            .filter { !it }
            .collect {
                val scroll = listState.firstVisibleItemIndex * itemPx + listState.firstVisibleItemScrollOffset
                val index = (scroll / itemPx).roundToInt().coerceIn(0, values.lastIndex)
                if (abs(scroll - index * itemPx) > 1f) {
                    scope.launch { listState.animateScrollToItem(index) }
                } else {
                    currentOnPick(values[index])
                }
            }
    }

    Box(
        modifier
            .fillMaxWidth()
            .height(itemHeight * 3)
            .clip(RoundedCornerShape(6.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, LocalExtra.current.line, RoundedCornerShape(6.dp))
    ) {
        // Highlight band behind the centre slot.
        Box(
            Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .height(itemHeight)
                .padding(horizontal = 4.dp)
                .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(4.dp))
        )
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(vertical = itemHeight)
        ) {
            itemsIndexed(values) { index, value ->
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(itemHeight)
                        .graphicsLayer {
                            val scroll = listState.firstVisibleItemIndex * itemPx + listState.firstVisibleItemScrollOffset
                            val d = (index * itemPx - scroll) / itemPx // 0 = centred
                            val a = abs(d).coerceAtMost(2f)
                            alpha = (1f - 0.4f * a).coerceIn(0.15f, 1f)
                            rotationX = (d * 35f).coerceIn(-70f, 70f)
                            scaleX = 1f - 0.1f * a
                            scaleY = 1f - 0.1f * a
                            cameraDistance = 12f * density
                        }
                        .clickable { scope.launch { listState.animateScrollToItem(index) } },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "${Fmt.CURRENCY} $value",
                        style = CT.row,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
