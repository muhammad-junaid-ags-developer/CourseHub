package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.ui.theme.GlassAccentBlue
import com.example.ui.theme.GlassBackground
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassEmeraldDot
import com.example.ui.theme.GlassIndigoOrb
import com.example.ui.theme.GlassPrimaryBlue
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.GlassSurfaceDark
import com.example.ui.theme.GlassTextMuted
import com.example.ui.theme.GlassTextPrimary
import com.example.ui.theme.GlassTextSecondary
import com.example.ui.theme.GlassVioletOrb

@Composable
fun StartupSplashScreen(
  modifier: Modifier = Modifier,
) {
  var revealed by remember { mutableStateOf(false) }
  LaunchedEffect(Unit) {
    revealed = true
  }

  val infiniteTransition = rememberInfiniteTransition(label = "splash_glow")
  val glowAlpha by infiniteTransition.animateFloat(
    initialValue = 0.22f,
    targetValue = 0.48f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "glow_alpha",
  )

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          colors = listOf(
            GlassBackground,
            GlassSurfaceDark.copy(alpha = 0.96f),
            GlassBackground,
          ),
        ),
      )
      .drawBehind {
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(
              GlassPrimaryBlue.copy(alpha = glowAlpha * 0.45f),
              Color.Transparent,
            ),
            center = Offset(size.width * 0.2f, size.height * 0.22f),
            radius = size.maxDimension * 0.45f,
          ),
          center = Offset(size.width * 0.2f, size.height * 0.22f),
          radius = size.maxDimension * 0.45f,
        )
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(
              GlassIndigoOrb.copy(alpha = glowAlpha * 0.4f),
              Color.Transparent,
            ),
            center = Offset(size.width * 0.85f, size.height * 0.78f),
            radius = size.maxDimension * 0.5f,
          ),
          center = Offset(size.width * 0.85f, size.height * 0.78f),
          radius = size.maxDimension * 0.5f,
        )
      }
      .windowInsetsPadding(WindowInsets.safeDrawing)
      .padding(horizontal = 24.dp, vertical = 20.dp)
      .testTag("startup_splash_screen"),
  ) {
    Column(
      modifier = Modifier
        .align(Alignment.Center)
        .fillMaxWidth()
        .widthIn(max = 520.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      AnimatedVisibility(
        visible = revealed,
        enter = fadeIn(tween(260)) + scaleIn(
          initialScale = 0.88f,
          animationSpec = spring(dampingRatio = 0.75f, stiffness = 420f),
        ),
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Box(
            modifier = Modifier
              .size(116.dp)
              .clip(RoundedCornerShape(30.dp))
              .background(
                Brush.linearGradient(
                  colors = listOf(
                    GlassPrimaryBlue.copy(alpha = 0.25f),
                    GlassVioletOrb.copy(alpha = 0.20f),
                  ),
                ),
              )
              .border(
                BorderStroke(
                  width = 1.5.dp,
                  brush = Brush.linearGradient(
                    colors = listOf(
                      GlassAccentBlue.copy(alpha = glowAlpha + 0.25f),
                      GlassBorder,
                    ),
                  ),
                ),
                shape = RoundedCornerShape(30.dp),
              )
              .padding(8.dp),
            contentAlignment = Alignment.Center,
          ) {
            Image(
              painter = painterResource(id = R.drawable.img_course_app_icon),
              contentDescription = stringResource(id = R.string.splash_logo_cd),
              contentScale = ContentScale.Crop,
              modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(22.dp))
                .testTag("startup_splash_logo"),
            )
          }

          Spacer(modifier = Modifier.height(22.dp))

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text = stringResource(id = R.string.app_name),
              style = MaterialTheme.typography.displayLarge,
              fontWeight = FontWeight.ExtraBold,
              color = GlassTextPrimary,
              modifier = Modifier.testTag("startup_splash_title"),
            )
            Surface(
              color = GlassPrimaryBlue.copy(alpha = 0.20f),
              shape = RoundedCornerShape(100.dp),
              border = BorderStroke(1.dp, GlassAccentBlue.copy(alpha = 0.45f)),
            ) {
              Text(
                text = "v${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = GlassAccentBlue,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
          }

          Spacer(modifier = Modifier.height(10.dp))

          Text(
            text = stringResource(id = R.string.splash_app_tagline),
            style = MaterialTheme.typography.bodyLarge,
            color = GlassTextSecondary,
            textAlign = TextAlign.Center,
            lineHeight = 22.sp,
            modifier = Modifier.padding(horizontal = 8.dp),
          )
        }
      }

      Spacer(modifier = Modifier.height(28.dp))

      AnimatedVisibility(
        visible = revealed,
        enter = fadeIn(tween(300, delayMillis = 120)) + slideInVertically(
          initialOffsetY = { it / 5 },
          animationSpec = tween(280, delayMillis = 120),
        ),
      ) {
        Card(
          modifier = Modifier
            .fillMaxWidth()
            .border(BorderStroke(1.dp, GlassBorder), RoundedCornerShape(20.dp))
            .testTag("startup_splash_founder_card"),
          colors = CardDefaults.cardColors(containerColor = GlassSurface),
          shape = RoundedCornerShape(20.dp),
        ) {
          Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Surface(
              color = GlassEmeraldDot.copy(alpha = 0.14f),
              shape = RoundedCornerShape(100.dp),
              border = BorderStroke(1.dp, GlassEmeraldDot.copy(alpha = 0.4f)),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  imageVector = Icons.Default.School,
                  contentDescription = null,
                  tint = GlassEmeraldDot,
                  modifier = Modifier.size(14.dp),
                )
                Text(
                  text = stringResource(id = R.string.splash_founder_badge),
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  letterSpacing = 0.6.sp,
                  color = GlassEmeraldDot,
                )
              }
            }

            Text(
              text = stringResource(id = R.string.splash_founder_story),
              style = MaterialTheme.typography.bodyMedium,
              color = GlassTextSecondary,
              textAlign = TextAlign.Center,
              lineHeight = 20.sp,
            )
          }
        }
      }
    }

    Surface(
      color = GlassSurface,
      shape = RoundedCornerShape(100.dp),
      border = BorderStroke(1.dp, GlassBorder),
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .padding(bottom = 12.dp),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        CircularProgressIndicator(
          modifier = Modifier.size(16.dp),
          strokeWidth = 2.dp,
          color = GlassAccentBlue,
          trackColor = Color.Transparent,
        )
        Text(
          text = stringResource(id = R.string.splash_loading_status),
          style = MaterialTheme.typography.labelLarge,
          color = GlassTextMuted,
        )
      }
    }
  }
}
