package io.github.guimc233.oplusprivacyguard.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private object AppIconCache {
    const val DEFAULT_ICON_KEY = "__android_default__"
    val lru = LruCache<String, ImageBitmap>(64)

    fun drawableToBitmap(drawable: Drawable, sizePx: Int = 128): ImageBitmap? {
        if (drawable is BitmapDrawable) {
            val bmp = drawable.bitmap
            if (bmp != null && !bmp.isRecycled && bmp.width > 0 && bmp.height > 0) {
                return bmp.asImageBitmap()
            }
        }
        val width = drawable.intrinsicWidth.takeIf { it > 0 } ?: sizePx
        val height = drawable.intrinsicHeight.takeIf { it > 0 } ?: sizePx
        val targetW = width.coerceAtMost(sizePx)
        val targetH = height.coerceAtMost(sizePx)
        val bitmap = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap.asImageBitmap()
    }
}

@Composable
fun AppIconImage(
    packageName: String,
    fallbackLabel: String,
    size: Dp,
    cornerRadius: Dp = 10.dp,
    shape: Shape = RoundedCornerShape(cornerRadius),
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val iconState = produceState<ImageBitmap?>(
        initialValue = AppIconCache.lru.get(packageName),
        key1 = packageName,
    ) {
        if (value == null) {
            value = withContext(Dispatchers.IO) {
                val pm = context.packageManager
                val appBitmap = runCatching {
                    val drawable = pm.getApplicationIcon(packageName)
                    AppIconCache.drawableToBitmap(drawable)?.also { bmp ->
                        AppIconCache.lru.put(packageName, bmp)
                    }
                }.getOrNull()
                if (appBitmap != null) {
                    appBitmap
                } else {
                    AppIconCache.lru.get(AppIconCache.DEFAULT_ICON_KEY) ?: runCatching {
                        AppIconCache.drawableToBitmap(pm.defaultActivityIcon)?.also { bmp ->
                            AppIconCache.lru.put(AppIconCache.DEFAULT_ICON_KEY, bmp)
                        }
                    }.getOrNull()
                }
            }
        }
    }

    val bitmap = iconState.value
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = fallbackLabel,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(size)
                .clip(shape),
        )
    } else {
        Spacer(modifier = modifier.size(size))
    }
}
