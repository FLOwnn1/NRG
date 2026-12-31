package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import android.graphics.Bitmap
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.example.ui.theme.BroadcastBlue
import com.example.ui.theme.BroadcastSky
import com.example.ui.theme.FlameAmber
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.SignalEmerald
import kotlin.math.abs

private val LOGO_BG_COLOR = Color(0xFFEAF4FF)

private val WHITESPACE_REGEX = Regex("\\s+")

private data class ChannelBrandStyle(
    val shortBadge: String,
    val gradient: List<Color>,
    val backupLogoUrls: List<String> = emptyList(),
)

private val BRAND_CACHE = java.util.concurrent.ConcurrentHashMap<String, ChannelBrandStyle>()

private fun lookupChannelBrand(name: String): ChannelBrandStyle {
    BRAND_CACHE[name]?.let { return it }
    val n = name.lowercase()
    return when {
        n.contains("azad") || n == "atv" -> ChannelBrandStyle(
            shortBadge = "ATV",
            gradient = listOf(Color(0xFF0B3B8C), Color(0xFF2563EB)),
        )
        n.contains("xəzər") || n.contains("xezer") -> ChannelBrandStyle(
            shortBadge = "XƏZƏR",
            gradient = listOf(Color(0xFF0284C7), Color(0xFF38BDF8)),
        )
        n.contains("space") -> ChannelBrandStyle(
            shortBadge = "SPACE",
            gradient = listOf(Color(0xFF312E81), Color(0xFF4F46E5)),
            backupLogoUrls = listOf(
                "https://upload.wikimedia.org/wikipedia/commons/2/23/Space_TV_loqosu_%282021-2023%29.png"
            ),
        )
        n.contains("arb 24") -> ChannelBrandStyle(
            shortBadge = "ARB 24",
            gradient = listOf(Color(0xFFB91C1C), Color(0xFFEF4444)),
        )
        n.contains("günəş") || n.contains("gunes") -> ChannelBrandStyle(
            shortBadge = "GÜNƏŞ",
            gradient = listOf(Color(0xFFD97706), Color(0xFFFBBF24)),
        )
        n.contains("arb") -> ChannelBrandStyle(
            shortBadge = "ARB",
            gradient = listOf(Color(0xFF0F766E), Color(0xFF14B8A6)),
        )
        n.contains("kanal s") -> ChannelBrandStyle(
            shortBadge = "KANAL S",
            gradient = listOf(Color(0xFF991B1B), Color(0xFFDC2626)),
        )
        n.contains("dünya") || n.contains("dunya") -> ChannelBrandStyle(
            shortBadge = "DÜNYA",
            gradient = listOf(Color(0xFF0369A1), Color(0xFF0EA5E9)),
        )
        n.contains("az tv") || n.contains("aztv") -> ChannelBrandStyle(
            shortBadge = "AzTV",
            gradient = listOf(Color(0xFF1D4ED8), Color(0xFF38BDF8)),
            backupLogoUrls = listOf(
                "https://i.ibb.co/1tcZk8bV/channels4-profile.png"
            ),
        )
        n.contains("ictimai") || n.contains("i̇ctimai") || n == "itv" -> ChannelBrandStyle(
            shortBadge = "İTV",
            gradient = listOf(Color(0xFF0E7490), Color(0xFF22D3EE)),
            backupLogoUrls = listOf(
                "https://upload.wikimedia.org/wikipedia/commons/4/49/Ictimai_TV_yeni_logo_2019.png"
            ),
        )
        n.contains("idman") || n.contains("i̇dman") -> ChannelBrandStyle(
            shortBadge = "İDMAN",
            gradient = listOf(Color(0xFF065F46), Color(0xFF10B981)),
            backupLogoUrls = listOf(
                "https://upload.wikimedia.org/wikipedia/commons/2/2b/%C4%B0dman_TV_%282019%29.png",
                "https://upload.wikimedia.org/wikipedia/tr/d/dd/%C4%B0dman_Azerbaycan.jpg",
            ),
        )
        n.contains("cbc sport") -> ChannelBrandStyle(
            shortBadge = "CBC",
            gradient = listOf(Color(0xFF0F172A), Color(0xFF059669)),
        )
        n.contains("mədəniyyət") || n.contains("medeniyyet") -> ChannelBrandStyle(
            shortBadge = "MƏDƏN",
            gradient = listOf(Color(0xFF831843), Color(0xFFDB2777)),
        )
        n.contains("real tv") -> ChannelBrandStyle(
            shortBadge = "REAL",
            gradient = listOf(Color(0xFF7F1D1D), Color(0xFFEF4444)),
            backupLogoUrls = listOf(
                "https://i.ibb.co/JRTCSdRL/images.jpg"
            ),
        )
        n.contains("mtv") || n.contains("muz") -> ChannelBrandStyle(
            shortBadge = "MTV",
            gradient = listOf(Color(0xFF6B21A8), Color(0xFFD946EF)),
            backupLogoUrls = listOf(
                "https://i.ibb.co/0VRhZp96/Muz-TV-Az-rbaycan-2018-h-h.png"
            ),
        )
        n.contains("kanal 7 avrupa") -> ChannelBrandStyle(
            shortBadge = "K7 EU",
            gradient = listOf(Color(0xFF0E7490), Color(0xFF38BDF8)),
        )
        n.contains("kanal 7") -> ChannelBrandStyle(
            shortBadge = "KANAL 7",
            gradient = listOf(Color(0xFF1E3A8A), Color(0xFF0284C7)),
        )
        n.contains("trt 1") -> ChannelBrandStyle(
            shortBadge = "TRT 1",
            gradient = listOf(Color(0xFFB91C1C), Color(0xFFEF4444)),
        )
        n.contains("trt haber") -> ChannelBrandStyle(
            shortBadge = "TRT H",
            gradient = listOf(Color(0xFF991B1B), Color(0xFFDC2626)),
        )
        n.contains("trt spor") -> ChannelBrandStyle(
            shortBadge = "TRT S",
            gradient = listOf(Color(0xFF0F766E), Color(0xFF14B8A6)),
        )
        n.contains("trt belgesel") -> ChannelBrandStyle(
            shortBadge = "BELG",
            gradient = listOf(Color(0xFF14532D), Color(0xFF16A34A)),
        )
        n.contains("trt diyanet") -> ChannelBrandStyle(
            shortBadge = "ÇOCUK",
            gradient = listOf(Color(0xFFC2410C), Color(0xFFF59E0B)),
        )
        n.contains("trt çocuk") || n.contains("trt cocuk") -> ChannelBrandStyle(
            shortBadge = "ÇOCUK",
            gradient = listOf(Color(0xFFC2410C), Color(0xFFF59E0B)),
        )
        n.contains("cartoon") -> ChannelBrandStyle(
            shortBadge = "CN",
            gradient = listOf(Color(0xFF111827), Color(0xFF374151)),
        )
        n.contains("minika") -> ChannelBrandStyle(
            shortBadge = "MINIKA",
            gradient = listOf(Color(0xFF0284C7), Color(0xFFF59E0B)),
        )
        n.contains("a2tv") || n.contains("a2 ") -> ChannelBrandStyle(
            shortBadge = "A2TV",
            gradient = listOf(Color(0xFF1E3A8A), Color(0xFFDC2626)),
        )
        n.contains("cine 1") || n.contains("cine1") -> ChannelBrandStyle(
            shortBadge = "CINE 1",
            gradient = listOf(Color(0xFF4C1D95), Color(0xFFEC4899)),
        )
        n.contains("trt avaz") -> ChannelBrandStyle(
            shortBadge = "AVAZ",
            gradient = listOf(Color(0xFF0369A1), Color(0xFF0EA5E9)),
        )
        n.contains("trt müzik") || n.contains("trt muzik") -> ChannelBrandStyle(
            shortBadge = "MÜZİK",
            gradient = listOf(Color(0xFF7E22CE), Color(0xFFA855F7)),
        )
        n.contains("atv (türkiyə)") || n.contains("atv tr") -> ChannelBrandStyle(
            shortBadge = "ATV TR",
            gradient = listOf(Color(0xFF1D4ED8), Color(0xFF0EA5E9)),
        )
        n.contains("a haber") -> ChannelBrandStyle(
            shortBadge = "A HBR",
            gradient = listOf(Color(0xFF991B1B), Color(0xFFEF4444)),
        )
        n.contains("show tv") -> ChannelBrandStyle(
            shortBadge = "SHOW",
            gradient = listOf(Color(0xFF9D174D), Color(0xFFEC4899)),
        )
        n.contains("kanal d") -> ChannelBrandStyle(
            shortBadge = "KANAL D",
            gradient = listOf(Color(0xFF1E40AF), Color(0xFF3B82F6)),
        )
        n.contains("star tv") -> ChannelBrandStyle(
            shortBadge = "STAR",
            gradient = listOf(Color(0xFF0F172A), Color(0xFFEF4444)),
        )
        n.contains("now tv") || n == "now" -> ChannelBrandStyle(
            shortBadge = "NOW",
            gradient = listOf(Color(0xFF7F1D1D), Color(0xFFF97316)),
        )
        n.contains("beyaz tv") -> ChannelBrandStyle(
            shortBadge = "BEYAZ",
            gradient = listOf(Color(0xFF334155), Color(0xFF64748B)),
        )
        n.contains("ntv") -> ChannelBrandStyle(
            shortBadge = "NTV",
            gradient = listOf(Color(0xFF1E3A8A), Color(0xFF3B82F6)),
        )
        n.contains("tv8") -> ChannelBrandStyle(
            shortBadge = "TV8",
            gradient = listOf(Color(0xFF7C2D12), Color(0xFFEA580C)),
        )
        else -> {
            val palettes = listOf(
                listOf(BroadcastBlue, BroadcastSky),
                listOf(Color(0xFF0F766E), SignalEmerald),
                listOf(Color(0xFFB91C1C), LiveCrimson),
                listOf(Color(0xFFB45309), FlameAmber),
            )
            ChannelBrandStyle(
                shortBadge = buildMonogram(name),
                gradient = palettes[abs(name.hashCode()) % palettes.size],
            )
        }
    }.also { style ->
        if (BRAND_CACHE.size < 600) BRAND_CACHE[name] = style
    }
}

@Composable
fun ChannelLogo(
    name: String,
    logoUrl: String?,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 12.dp,
    padding: Dp = 6.dp,
    monogramOnly: Boolean = false,
) {
    val lowPower = LocalLowPowerMode.current || com.example.ui.theme.LocalIsTvTheme.current
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val brand = remember(name) { lookupChannelBrand(name) }
    val candidates = remember(logoUrl, brand, lowPower) {
        if (monogramOnly) {
            emptyList()
        } else {
            buildList {
                logoUrl?.trim()?.takeIf { it.isNotBlank() }?.let { add(it) }
                // Skip backup Wikimedia retries in low-power/TV mode to avoid extra HTTP spikes
                if (!lowPower) {
                    brand.backupLogoUrls.forEach { backup ->
                        if (backup !in this) add(backup)
                    }
                }
            }
        }
    }
    var attemptIndex by remember(candidates) { mutableIntStateOf(0) }
    var imageLoaded by remember(candidates) { mutableStateOf(false) }
    val activeUrl = candidates.getOrNull(attemptIndex)

    Box(
        modifier = modifier
            .clip(shape)
            .background(if (monogramOnly || !imageLoaded || activeUrl == null) brand.gradient.first() else LOGO_BG_COLOR),
        contentAlignment = Alignment.Center,
    ) {
        if (monogramOnly || !imageLoaded || activeUrl == null) {
            BrandMonogramBadge(brand = brand, flatBackground = lowPower || monogramOnly)
        }
        if (!monogramOnly && activeUrl != null) {
            val context = LocalContext.current
            val targetW = if (lowPower) 64 else 96
            val targetH = if (lowPower) 42 else 64
            val imageRequest = remember(activeUrl, lowPower) {
                ImageRequest.Builder(context)
                    .data(activeUrl)
                    .memoryCacheKey("${activeUrl}_${targetW}x$targetH")
                    .diskCacheKey(activeUrl)
                    .size(targetW, targetH)
                    .precision(Precision.INEXACT)
                    .bitmapConfig(if (lowPower) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888)
                    .allowHardware(!lowPower)
                    .crossfade(false)
                    .build()
            }
            AsyncImage(
                model = imageRequest,
                contentDescription = name,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                onSuccess = { imageLoaded = true },
                onError = {
                    imageLoaded = false
                    if (attemptIndex < candidates.lastIndex) {
                        attemptIndex++
                    }
                },
            )
        }
    }
}

@Composable
private fun BrandMonogramBadge(
    brand: ChannelBrandStyle,
    flatBackground: Boolean,
) {
    val bgModifier = if (flatBackground) {
        Modifier.background(brand.gradient.first())
    } else {
        val brush = remember(brand) { Brush.linearGradient(brand.gradient) }
        Modifier.background(brush)
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(bgModifier),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = brand.shortBadge,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = Color.White,
            maxLines = 1,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}

private fun buildMonogram(name: String): String {
    val words = name.trim().split(WHITESPACE_REGEX).filter { it.isNotBlank() }
    return when {
        words.isEmpty() -> "TV"
        words.size == 1 -> words[0].take(3).uppercase()
        else -> (words[0].take(1) + words[1].take(1)).uppercase()
    }
}
