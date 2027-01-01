package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.AppLang
import com.example.core.tr
import com.example.ui.components.LanguageTogglePill
import com.example.ui.theme.BrandIndigoDark
import com.example.ui.theme.BrandIndigoLight
import com.example.ui.theme.BrandRose
import com.example.ui.theme.BrandRoseLight
import com.example.ui.theme.DeepPlumInk
import com.example.ui.theme.LavenderBorder
import com.example.ui.theme.MutedPlum
import com.example.ui.theme.RoyalPurpleAccent
import com.example.ui.theme.RoyalPurpleDeep
import com.example.ui.theme.SoftLavenderBg
import com.example.ui.theme.VerifiedGreen
import kotlinx.coroutines.delay

@Composable
internal fun SplashWelcomeLayout(
    lang: AppLang,
    onLangChange: (AppLang) -> Unit,
    onGetStarted: () -> Unit,
    onCreateAccount: () -> Unit
) {
    var showGetStarted by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(1000L)
        showGetStarted = true
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color.White, SoftLavenderBg, BrandIndigoLight)
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            val backWave = Path().apply {
                moveTo(0f, h * 0.45f)
                quadraticTo(w * 0.36f, h * 0.39f, w * 0.72f, h * 0.47f)
                quadraticTo(w * 0.88f, h * 0.51f, w, h * 0.44f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(
                path = backWave,
                color = RoyalPurpleAccent.copy(alpha = 0.24f)
            )

            val mainWave = Path().apply {
                moveTo(0f, h * 0.52f)
                quadraticTo(w * 0.32f, h * 0.44f, w * 0.68f, h * 0.53f)
                quadraticTo(w * 0.88f, h * 0.58f, w, h * 0.50f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(
                path = mainWave,
                brush = Brush.verticalGradient(
                    colors = listOf(RoyalPurpleAccent, RoyalPurpleDeep),
                    startY = h * 0.45f,
                    endY = h
                )
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .widthIn(max = 560.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.End,
                modifier = Modifier.fillMaxWidth()
            ) {
                LanguageTogglePill(currentLang = lang, onToggle = onLangChange)
            }

            Spacer(Modifier.height(6.dp))

            // Top: Maa See Care Logo & Tagline matching design
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = Color.White,
                shadowElevation = 3.dp,
                border = BorderStroke(1.2.dp, LavenderBorder),
                modifier = Modifier.fillMaxWidth(0.84f)
            ) {
                AsyncImage(
                    model = R.drawable.img_maa_see_care_logo,
                    contentDescription = "Maa See Care Logo",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .padding(10.dp)
                )
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = "Maa See Care",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = BrandIndigoDark,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = tr(
                    lang,
                    "Healthy Mother • Healthy Baby\nHappy Family",
                    "स्वस्थ माँ • स्वस्थ शिशु\nखुशहाल परिवार"
                ),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = DeepPlumInk,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(16.dp))

            // Bottom Hero Row matching attached screen: large pregnant mother portrait on left + partner message on right
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = 24.dp, bottomEnd = 24.dp),
                    color = SoftLavenderBg,
                    shadowElevation = 6.dp,
                    border = BorderStroke(2.dp, Color.White.copy(alpha = 0.70f)),
                    modifier = Modifier
                        .width(176.dp)
                        .height(242.dp)
                ) {
                    AsyncImage(
                        model = R.drawable.img_welcome_pregnant_mother_1797094775597,
                        contentDescription = "Happy expecting mother cradling her baby bump",
                        contentScale = ContentScale.Crop,
                        alignment = Alignment.TopCenter,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Column(
                    verticalArrangement = Arrangement.Bottom,
                    modifier = Modifier
                        .weight(1f)
                        .padding(bottom = 14.dp)
                ) {
                    Text(
                        text = tr(
                            lang,
                            "Your Complete Pregnancy & Fertility Care Partner",
                            "आपका संपूर्ण गर्भावस्था और फर्टिलिटी केयर साथी"
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = tr(
                            lang,
                            "Voice companion in Hindi & English • Smart Report OCR • 4 Journeys",
                            "हिंदी व अंग्रेज़ी वॉयस साथी • रिपोर्ट OCR • 4 स्वास्थ्य यात्राएं"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.90f)
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(20.dp)
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                        )
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.45f))
                        )
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.45f))
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            // 1-second pause before revealing Get Started
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 104.dp)
            ) {
                if (!showGetStarted) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = tr(lang, "Preparing Maa See Care...", "Maa See Care तैयार हो रहा है..."),
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White.copy(alpha = 0.90f)
                        )
                    }
                }

                this@Column.AnimatedVisibility(
                    visible = showGetStarted,
                    enter = fadeIn(animationSpec = tween(420)) +
                        slideInVertically(animationSpec = tween(420)) { it / 3 }
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = onGetStarted,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = RoyalPurpleDeep
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 54.dp)
                                .testTag("get_started_button")
                        ) {
                            Text(
                                text = tr(lang, "Get Started", "शुरू करें (Get Started)"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(Modifier.height(6.dp))

                        TextButton(
                            onClick = onCreateAccount,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("splash_create_account_btn")
                        ) {
                            Text(
                                text = tr(lang, "New here? Sign Up with Google", "नए हैं? Google से साइन अप करें"),
                                color = Color.White,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AccountCreatedSuccessScreen(
    lang: AppLang,
    userName: String,
    accountId: String = "",
    ctaText: String? = null,
    onContinue: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color.White, SoftLavenderBg, BrandRoseLight.copy(alpha = 0.35f))
                )
            )
            .safeDrawingPadding()
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            fun drawHeart(cx: Float, cy: Float, r: Float, color: Color) {
                val hp = Path().apply {
                    moveTo(cx, cy + r * 0.85f)
                    cubicTo(cx - r * 1.4f, cy - r * 0.1f, cx - r * 0.9f, cy - r * 1.1f, cx, cy - r * 0.35f)
                    cubicTo(cx + r * 0.9f, cy - r * 1.1f, cx + r * 1.4f, cy - r * 0.1f, cx, cy + r * 0.85f)
                    close()
                }
                drawPath(hp, color = color)
            }
            drawHeart(w * 0.16f, h * 0.62f, 18.dp.toPx(), BrandRose.copy(alpha = 0.45f))
            drawHeart(w * 0.84f, h * 0.56f, 14.dp.toPx(), BrandRose.copy(alpha = 0.55f))
            drawHeart(w * 0.14f, h * 0.72f, 11.dp.toPx(), BrandRoseLight)
            drawHeart(w * 0.86f, h * 0.70f, 12.dp.toPx(), RoyalPurpleAccent.copy(alpha = 0.35f))
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 24.dp)
        ) {
            Spacer(Modifier.height(10.dp))

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .background(VerifiedGreen)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = "Account created",
                        tint = Color.White,
                        modifier = Modifier.size(46.dp)
                    )
                }

                Spacer(Modifier.height(18.dp))

                Text(
                    text = tr(
                        lang,
                        "Account Created\nSuccessfully!",
                        "खाता सफलतापूर्वक\nबन गया!"
                    ),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = DeepPlumInk,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    text = tr(
                        lang,
                        "Welcome to Maa See Care${if (userName.isNotBlank()) ", $userName" else ""}\nYour health partner for life.",
                        "Maa See Care में स्वागत है${if (userName.isNotBlank()) ", $userName" else ""}\nजीवन भर का आपका स्वास्थ्य साथी।"
                    ),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MutedPlum,
                    textAlign = TextAlign.Center
                )

                if (accountId.isNotBlank()) {
                    Spacer(Modifier.height(14.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SoftLavenderBg,
                        border = BorderStroke(1.2.dp, RoyalPurpleAccent.copy(alpha = 0.45f)),
                        modifier = Modifier.testTag("created_account_id_badge")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Badge,
                                contentDescription = "Unique Account ID",
                                tint = RoyalPurpleAccent,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = tr(lang, "Unique Account ID: $accountId", "यूनिक खाता ID: $accountId"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = RoyalPurpleDeep
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(220.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(4.dp, BrandRose.copy(alpha = 0.25f), CircleShape)
            ) {
                AsyncImage(
                    model = R.drawable.img_postpartum_care,
                    contentDescription = "Warm mother and baby illustration",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                )
            }

            Spacer(Modifier.height(20.dp))

            Button(
                onClick = onContinue,
                colors = ButtonDefaults.buttonColors(containerColor = RoyalPurpleAccent),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .testTag("account_created_continue_btn")
            ) {
                Text(
                    text = ctaText ?: tr(lang, "Continue to Login", "लॉगिन पेज पर जाएं"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}
