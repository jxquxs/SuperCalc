package com.supercalc.app.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.supercalc.app.BuildConfig
import com.supercalc.app.core.localization.LocalStrings
import com.supercalc.app.data.network.GithubAvatar
import com.supercalc.app.ui.components.PrimaryActionButton
import com.supercalc.app.ui.theme.LocalMotionConfig
import com.supercalc.app.ui.theme.LocalUltraColors
import com.supercalc.app.ui.theme.UltraMotion

private const val GITHUB_USER = "jxquxs"
private const val GITHUB_URL = "https://github.com/jxquxs"

@Composable
fun CreditsCard(allowNetwork: Boolean) {
    val colors = LocalUltraColors.current
    val strings = LocalStrings.current
    val motion = LocalMotionConfig.current
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current

    var avatar by remember { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(allowNetwork) {
        GithubAvatar.cached(context)?.let { avatar = it.asImageBitmap() }
        if (allowNetwork) {
            GithubAvatar.fetch(context, GITHUB_USER)?.let { avatar = it.asImageBitmap() }
        }
    }

    val ringScale by animateFloatAsState(
        targetValue = if (avatar != null) 1f else 0.94f,
        animationSpec = if (motion.effectiveEnabled) UltraMotion.PillSpring else tween(0),
        label = "credits_avatar_scale",
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 24.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(106.dp)
                .graphicsLayer {
                    scaleX = ringScale
                    scaleY = ringScale
                }
                .background(
                    Brush.sweepGradient(
                        listOf(
                            colors.operatorKey,
                            colors.operatorKey.copy(alpha = 0.25f),
                            Color(0xFF9AC5FF),
                            colors.operatorKey,
                        ),
                    ),
                    CircleShape,
                )
                .padding(3.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(colors.surfaceElevated),
            ) {
                Crossfade(
                    targetState = avatar,
                    animationSpec = tween(if (motion.effectiveEnabled) 380 else 0),
                    label = "credits_avatar",
                ) { image ->
                    if (image != null) {
                        Image(
                            bitmap = image,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Text(
                            text = "J",
                            fontSize = 42.sp,
                            fontWeight = FontWeight.Light,
                            color = colors.operatorKey,
                        )
                    }
                }
            }
        }

        Text(
            text = strings.madeByLabel,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = colors.textPrimary,
            textAlign = TextAlign.Center,
        )
        Text(
            text = strings.madeBySubtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
        )

        PrimaryActionButton(
            text = "${strings.githubLabel}  /  $GITHUB_USER",
            icon = Icons.Outlined.Code,
            modifier = Modifier.padding(top = 8.dp),
            onClick = { uriHandler.openUri(GITHUB_URL) },
        )

        Text(
            text = "SuperCalc ${BuildConfig.VERSION_NAME}",
            style = MaterialTheme.typography.labelSmall,
            color = colors.textTertiary,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}
