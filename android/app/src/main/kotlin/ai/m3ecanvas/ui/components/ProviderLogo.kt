package ai.m3ecanvas.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ai.m3ecanvas.R

/**
 * Each provider's own mark, drawn as a vector and tinted with nothing: the brand colours are the
 * brand's. Four of the twenty have no faithful mark here — Ollama's llama, LM Studio's wordmark and
 * the custom slot — so they keep a monogram in the provider's colour rather than a wrong logo.
 */
object ProviderBrand {

    private val marks = mapOf(
        "openai" to R.drawable.provider_openai,
        "claude" to R.drawable.provider_claude,
        "gemini" to R.drawable.provider_gemini,
        "deepseek" to R.drawable.provider_deepseek,
        "xai" to R.drawable.provider_xai,
        "mistral" to R.drawable.provider_mistral,
        "groq" to R.drawable.provider_groq,
        "openrouter" to R.drawable.provider_openrouter,
        "together" to R.drawable.provider_together,
        "fireworks" to R.drawable.provider_fireworks,
        "cohere" to R.drawable.provider_cohere,
        "perplexity" to R.drawable.provider_perplexity,
        "qwen" to R.drawable.provider_qwen,
        "moonshot" to R.drawable.provider_moonshot,
        "zhipu" to R.drawable.provider_zhipu,
        "nvidia" to R.drawable.provider_nvidia,
        "azure" to R.drawable.provider_azure,
    )

    private val colours = mapOf(
        "openai" to Color(0xFF0A0A0A),
        "claude" to Color(0xFFD97757),
        "gemini" to Color(0xFF4285F4),
        "deepseek" to Color(0xFF4D6BFE),
        "xai" to Color(0xFF0A0A0A),
        "mistral" to Color(0xFFFA520F),
        "groq" to Color(0xFFF55036),
        "openrouter" to Color(0xFF6467F2),
        "together" to Color(0xFF0F6FFF),
        "fireworks" to Color(0xFF5019C5),
        "cohere" to Color(0xFF39594D),
        "perplexity" to Color(0xFF1FB8CD),
        "qwen" to Color(0xFF615CED),
        "moonshot" to Color(0xFF1A1A1A),
        "zhipu" to Color(0xFF3859FF),
        "nvidia" to Color(0xFF76B900),
        "azure" to Color(0xFF0078D4),
        "ollama" to Color(0xFF0A0A0A),
        "lmstudio" to Color(0xFF6C4CF1),
        "custom" to Color(0xFF5B5B63),
    )

    fun mark(key: String): Int? = marks[key]

    fun colour(key: String): Color = colours[key] ?: Color(0xFF5B5B63)

    /** the letters a provider keeps when there is no mark: LM Studio reads "LM", the rest one letter */
    fun monogram(key: String, label: String): String = when (key) {
        "lmstudio" -> "LM"
        else -> label.take(1).uppercase()
    }
}

/** the mark on a soft disc, so a black logo still reads on a dark surface */
@Composable
fun ProviderLogo(key: String, label: String, size: Dp = 32.dp, onPrimary: Boolean = false) {
    val res = ProviderBrand.mark(key)
    val disc = if (onPrimary) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f)
    else MaterialTheme.colorScheme.surfaceContainerHighest
    Box(
        Modifier.size(size).clip(CircleShape).background(disc),
        contentAlignment = Alignment.Center,
    ) {
        when {
            key == "custom" -> Icon(
                M3Icons.of("settings"),
                null,
                Modifier.size(size * 0.58f),
                tint = if (onPrimary) MaterialTheme.colorScheme.onPrimary else ProviderBrand.colour(key),
            )
            res != null -> Image(
                painter = painterResource(res),
                contentDescription = label,
                modifier = Modifier.size(size * 0.66f),
                contentScale = ContentScale.Fit,
            )
            else -> Box(
                Modifier.size(size * 0.78f).clip(CircleShape).background(ProviderBrand.colour(key)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    ProviderBrand.monogram(key, label),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                )
            }
        }
    }
}
