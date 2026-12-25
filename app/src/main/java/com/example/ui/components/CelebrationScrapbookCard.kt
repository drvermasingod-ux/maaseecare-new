package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AppLang
import com.example.core.CelebrationMemory
import com.example.core.GoodNewsPosterGenerator
import com.example.core.MilestoneCelebrationEvent
import com.example.core.tr
import com.example.data.model.DateUtilsCompat
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.BrandRose
import com.example.ui.theme.WellnessSage

@Composable
fun CelebrationScrapbookCard(
    lang: AppLang,
    memories: List<CelebrationMemory>,
    mamaName: String,
    babyNickname: String,
    onReplayMemory: (MilestoneCelebrationEvent) -> Unit,
    onStatusMessage: (String) -> Unit
) {
    val context = LocalContext.current
    CareSectionCard(
        title = tr(lang, "Joyful Moments Scrapbook", "खुशखबरी स्क्रैपबुक (यादगार पल)"),
        icon = Icons.Filled.Collections
    ) {
        if (memories.isEmpty()) {
            Text(
                text = tr(
                    lang,
                    "Every confirmed pregnancy, IVF milestone, and baby arrival celebration will be saved here safely so you can replay or share the Good News poster anytime with Papa & family.",
                    "हर पक्की खुशखबरी, IVF माइलस्टोन और शिशु आगमन का सेलिब्रेशन यहाँ सुरक्षित सेव होगा — ताकि आप कभी भी इसे दोबारा देख सकें या पोस्टर शेयर कर सकें।"
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return@CareSectionCard
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            memories.take(8).forEach { mem ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = BrandRose.copy(alpha = 0.06f),
                    border = BorderStroke(1.dp, BrandRose.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth().testTag("scrapbook_item_${mem.key}")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (mem.doctorVerified) WellnessSage.copy(alpha = 0.16f) else BrandIndigo.copy(alpha = 0.12f)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Icon(
                                        imageVector = if (mem.doctorVerified) Icons.Filled.Verified else Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        tint = if (mem.doctorVerified) WellnessSage else BrandIndigo,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (mem.doctorVerified) tr(lang, "Verified", "प्रमाणित") else tr(lang, "Milestone", "माइलस्टोन"),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (mem.doctorVerified) WellnessSage else BrandIndigo
                                    )
                                }
                            }
                            if (mem.dateIso.isNotBlank()) {
                                Text(
                                    text = DateUtilsCompat.formatDisplay(mem.dateIso),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            text = mem.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = BrandRose
                        )
                        Text(
                            text = mem.subtitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(2.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { onReplayMemory(mem.toEvent()) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("scrapbook_replay_${mem.key}")
                            ) {
                                Icon(Icons.Filled.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(tr(lang, "Replay", "दोबारा देखें"))
                            }
                            OutlinedButton(
                                onClick = {
                                    val res = GoodNewsPosterGenerator.generateAndSharePoster(
                                        context = context,
                                        event = mem.toEvent(),
                                        mamaName = mamaName,
                                        babyNickname = babyNickname,
                                        lang = lang
                                    )
                                    if (res.isFailure) {
                                        onStatusMessage(tr(lang, "Could not create poster card.", "पोस्टर कार्ड बन नहीं सका।"))
                                    }
                                },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = BrandIndigo),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("scrapbook_poster_${mem.key}")
                            ) {
                                Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(tr(lang, "Poster", "पोस्टर शेयर"))
                            }
                        }
                    }
                }
            }
        }
    }
}
