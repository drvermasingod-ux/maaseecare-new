package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.AppLang
import com.example.core.tr
import com.example.data.model.DailyLog
import com.example.data.model.DateUtilsCompat
import com.example.data.model.JourneyProfile
import com.example.data.model.JourneyType
import com.example.data.model.PregnancyCatalog
import com.example.data.model.TreatmentExpense
import com.example.data.model.UserProfile
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AlertCrimsonLight
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.BrandRose
import com.example.ui.theme.WarmAmber
import com.example.ui.theme.WarmAmberLight
import com.example.ui.theme.WellnessSage
import kotlinx.coroutines.delay

@Composable
fun HydrationGoalCard(
    lang: AppLang,
    todayWaterCount: Int,
    onAddWater: () -> Unit
) {
    val target = 8
    val fraction = (todayWaterCount.toFloat() / target.toFloat()).coerceIn(0f, 1f)
    CareSectionCard(
        title = tr(
            lang,
            "Daily Hydration Goal ($todayWaterCount / $target glasses)",
            "दैनिक पानी लक्ष्य ($todayWaterCount / $target गिलास)",
            "Daily Water Goal ($todayWaterCount / $target glasses)",
            "दैनंदिन पाणी लक्ष्य ($todayWaterCount / $target ग्लास)",
            "দৈনিক জলের লক্ষ্য ($todayWaterCount / $target গ্লাস)",
            "தினசரி தண்ணீர் இலக்கு ($todayWaterCount / $target கிளாஸ்)"
        ),
        icon = Icons.Filled.LocalDrink,
        action = {
            TextButton(onClick = onAddWater, modifier = Modifier.testTag("hydration_quick_add_btn")) {
                Text(tr(lang, "+1 Glass", "+1 गिलास", "+1 Glass", "+१ ग्लास", "+১ গ্লাস", "+1 கிளாஸ்"))
            }
        }
    ) {
        LinearProgressIndicator(
            progress = { fraction },
            color = BrandIndigo,
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(8.dp))
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = tr(
                lang,
                "${todayWaterCount * 250} ml of ${target * 250} ml today • Good hydration supports amniotic fluid, energy & recovery.",
                "आज ${todayWaterCount * 250} मिली / ${target * 250} मिली • पर्याप्त पानी माँ व शिशु दोनों के लिए लाभदायक है।",
                "Aaj ${todayWaterCount * 250} ml / ${target * 250} ml • Accha paani amniotic fluid aur energy ke liye zaroori hai.",
                "आज ${todayWaterCount * 250} ml / ${target * 250} ml • पुरेसे पाणी आई आणि बाळाच्या आरोग्यासाठी उत्तम आहे.",
                "আজ ${todayWaterCount * 250} ml / ${target * 250} ml • পর্যাপ্ত জল মা ও শিশুর সুস্থতার জন্য জরুরি।",
                "இன்று ${todayWaterCount * 250} ml / ${target * 250} ml • போதிய தண்ணீர் தாய் மற்றும் சேய் ஆரோக்கியத்திற்கு சிறந்தது."
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun WeeklyBabyLetterCard(
    lang: AppLang,
    week: Int,
    babyNickname: String,
    voiceLangCode: String = lang.code,
    onSpeakLetter: (String) -> Unit,
    onOpenAiVoice: () -> Unit
) {
    val letter = remember(week, babyNickname, lang, voiceLangCode) {
        PregnancyCatalog.getWeeklyBabyLetter(week, babyNickname, lang, voiceLangCode)
    }
    CareSectionCard(
        title = tr(
            lang,
            "Baby's Week $week Voice Letter",
            "सप्ताह $week — शिशु का प्यारा संदेश",
            "Baby ka Week $week Voice Letter",
            "आठवडा $week — बाळाचा गोड संदेश",
            "সপ্তাহ $week — শিশুর ভালোবাসার চিঠি",
            "வாரம் $week — குழந்தையின் அன்புக் கடிதம்"
        ),
        icon = Icons.Filled.Favorite
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = letter,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(14.dp)
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = { onSpeakLetter(letter) },
                colors = ButtonDefaults.buttonColors(containerColor = BrandRose),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("listen_baby_letter_btn")
            ) {
                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Listen to baby letter", modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(tr(lang, "Listen", "सुनें", "Sunein", "ऐका", "শুনুন", "கேளுங்கள்"), maxLines = 1)
            }
            OutlinedButton(
                onClick = onOpenAiVoice,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            ) {
                Text(tr(lang, "Talk to AI", "AI से बात", "Baby AI Baat", "AI शी बोला", "AI কথা বলুন", "AI உடன் பேசு"), maxLines = 1)
            }
        }
    }
}

@Composable
fun FetalKickCounterCard(
    lang: AppLang,
    kickCount: Int,
    elapsedSec: Int,
    todaySavedSessions: List<DailyLog>,
    onTapKick: () -> Unit,
    onReset: () -> Unit,
    onSaveSession: () -> Unit
) {
    val mins = elapsedSec / 60
    val secs = elapsedSec % 60

    CareSectionCard(
        title = tr(
            lang,
            "1-Tap Fetal Kick Counter",
            "1-टैप किक काउंटर (शिशु हलचल)",
            "1-Tap Kick Counter",
            "१-टॅप किक काऊंटर",
            "১-ট্যাপ কিক কাউন্টার",
            "1-தட்டல் அசைவு எண்ணி"
        ),
        icon = Icons.Filled.TouchApp
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Text(
                    text = tr(
                        lang,
                        "$kickCount / 10 Kicks",
                        "$kickCount / 10 किक्स",
                        "$kickCount / 10 Kicks",
                        "$kickCount / १० किक्स",
                        "$kickCount / ১০ কিক",
                        "$kickCount / 10 அசைவுகள்"
                    ),
                    style = MaterialTheme.typography.headlineSmall,
                    color = BrandIndigo
                )
                Text(
                    text = String.format("%02d:%02d", mins, secs),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(
                onClick = onTapKick,
                colors = ButtonDefaults.buttonColors(containerColor = BrandRose),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.heightIn(min = 52.dp).testTag("preg_tap_kick_btn")
            ) {
                Text(tr(lang, "+1 Kick", "+1 किक", "+1 Kick", "+१ किक", "+১ কিক", "+1 அசைவு"), color = Color.White)
            }
        }

        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { (kickCount / 10f).coerceIn(0f, 1f) },
            color = if (kickCount >= 10) WellnessSage else BrandRose,
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(8.dp))
        )

        if (elapsedSec >= 7200 && kickCount < 10) {
            Spacer(Modifier.height(8.dp))
            Surface(shape = RoundedCornerShape(10.dp), color = AlertCrimsonLight, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = tr(
                        lang,
                        "Fewer than 10 movements in 2 hours: please contact your doctor or maternity hospital promptly.",
                        "2 घंटे में 10 से कम हलचल होने पर कृपया तुरंत अपने डॉक्टर या अस्पताल से संपर्क करें।",
                        "2 ghante mein 10 se kam kicks hone par turant doctor ya hospital se sampark karein."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = AlertCrimson,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        if (todaySavedSessions.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = tr(lang, "Today's saved kick sessions:", "आज के सेव किए किक सत्र:", "Aaj ke saved kick sessions:"),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            todaySavedSessions.take(3).forEach { s ->
                Text("• ${s.timeStr} — ${s.metricValue}", style = MaterialTheme.typography.bodySmall, color = WellnessSage)
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = onReset,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            ) {
                Text(tr(lang, "Reset", "रीसेट", "Reset", "रीसेट", "রিসেট", "மீட்டமை"))
            }
            Button(
                enabled = kickCount > 0,
                onClick = onSaveSession,
                colors = ButtonDefaults.buttonColors(containerColor = WellnessSage),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("preg_save_kicks_btn")
            ) {
                Text(tr(lang, "Save Session", "सेव करें", "Save", "जतन करा", "সংরক্ষণ", "சேமி"))
            }
        }
    }
}

@Composable
fun ContractionTimerCard(
    lang: AppLang,
    isTiming: Boolean,
    elapsedSec: Int,
    recordedDurations: List<Int>,
    recordedIntervals: List<Int>,
    onToggleContraction: () -> Unit
) {
    CareSectionCard(
        title = tr(
            lang,
            "Contraction Timer (3rd Trimester)",
            "कॉन्ट्रैक्शन टाइमर (अंतिम तिमाही)",
            "Contraction Timer (3rd Trimester)",
            "संकुचन टायमर (तिसरी तिमाही)",
            "সংকোচন টাইমার (তৃতীয় ত্রৈমাসিক)",
            "சுருக்க நேரம் (மூன்றாம் மூன்று மாதம்)"
        ),
        icon = Icons.Filled.MonitorHeart
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isTiming) tr(lang, "Active: ${elapsedSec}s", "चालू: ${elapsedSec} सेकंड", "Chalu: ${elapsedSec}s")
                    else tr(lang, "Recorded: ${recordedDurations.size}", "दर्ज: ${recordedDurations.size}", "Saved: ${recordedDurations.size}"),
                    style = MaterialTheme.typography.titleMedium,
                    color = BrandIndigo
                )
                Text(
                    text = tr(
                        lang,
                        "5-1-1 Guide: Contractions 5 mins apart, ~1 min long, for 1 hour -> call hospital.",
                        "5-1-1 नियम: हर 5 मिनट में ~1 मिनट का दर्द 1 घंटे तक रहे तो अस्पताल जाएं।",
                        "5-1-1 Guide: Har 5 min mein ~1 min ka dard 1 ghante tak rahe to hospital jayein."
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = onToggleContraction,
                colors = ButtonDefaults.buttonColors(containerColor = if (isTiming) AlertCrimson else BrandIndigo),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.heightIn(min = 48.dp).testTag("contraction_toggle_btn")
            ) {
                Icon(
                    imageVector = if (isTiming) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                    contentDescription = "Contraction toggle",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(if (isTiming) tr(lang, "Stop", "रोकें", "Stop") else tr(lang, "Start", "शुरू", "Start"))
            }
        }
        if (recordedDurations.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            recordedDurations.take(3).forEachIndexed { idx, dur ->
                val gap = recordedIntervals.getOrNull(idx)
                Text(
                    text = "• Duration: ${dur}s" + if (gap != null) " • Interval: ~${gap} min" else "",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
fun PostpartumEmotionalCheckInCard(
    lang: AppLang,
    onSaveWellness: (score: Int, summary: String, urgentHelp: Boolean) -> Unit
) {
    var sleepMood by remember { mutableIntStateOf(0) } // 0..3
    var overwhelm by remember { mutableIntStateOf(0) } // 0..3
    var tearfulness by remember { mutableIntStateOf(0) } // 0..3
    var selfHarmThought by remember { mutableStateOf(false) }

    val totalScore = sleepMood + overwhelm + tearfulness
    val elevated = totalScore >= 5 || selfHarmThought

    CareSectionCard(
        title = tr(
            lang,
            "Postpartum Emotional Wellness Check",
            "माँ का मानसिक स्वास्थ्य चेक-इन",
            "Maa ka Emotional Check-In",
            "आईची मानसिक आरोग्य तपासणी",
            "মায়ের মানসিক সুস্থতা যাচাই",
            "தாயின் மனநல பரிசோதனை"
        ),
        icon = Icons.Filled.Psychology
    ) {
        Text(
            text = tr(
                lang,
                "Gentle weekly self-reflection (not a diagnosis). Rate how often you felt this way over the last 7 days:",
                "पिछले 7 दिनों में आपने कैसा महसूस किया (यह केवल सहायता के लिए है, निदान नहीं):",
                "Pichle 7 dinon mein aapne kaisa mehsoos kiya (sirf sahayata ke liye):",
                "मागील ७ दिवसांत तुम्हाला कसे वाटले (केवळ मदतीसाठी):",
                "গত ৭ দিনে আপনার কেমন লেগেছে (শুধুমাত্র সহায়তার জন্য):",
                "கடந்த 7 நாட்களில் உங்கள் மனநிலை எப்படி இருந்தது:"
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        WellnessQuestionRow(
            label = tr(
                lang,
                "Anxious or worried without clear reason",
                "बिना कारण चिंता या घबराहट",
                "Bina wajah chinta ya ghabrahat",
                "विनाकारण काळजी किंवा अस्वस्थता",
                "কারণ ছাড়াই উদ্বেগ বা দুশ্চিন্তা",
                "தெளிவான காரணமின்றி கவலை அல்லது பதற்றம்"
            ),
            value = sleepMood,
            lang = lang,
            onSelect = { sleepMood = it }
        )
        WellnessQuestionRow(
            label = tr(
                lang,
                "Overwhelmed / unable to cope",
                "बहुत अधिक बोझ महसूस होना",
                "Bahut zyada bojh ya thakaan mehsoos hona",
                "खूप दडपण किंवा ताण वाटणे",
                "অতিরিক্ত চাপ বা সামলাতে না পারা",
                "அதிக சுமையாக உணர்தல்"
            ),
            value = overwhelm,
            lang = lang,
            onSelect = { overwhelm = it }
        )
        WellnessQuestionRow(
            label = tr(
                lang,
                "So unhappy that I felt like crying",
                "उदास या रोने का मन होना",
                "Udaas rehna ya rone ka man hona",
                "उदास वाटणे किंवा रडायला येणे",
                "মন খারাপ বা কান্না পাওয়া",
                "சோகமாக அல்லது அழ வேண்டும் போல் உணர்தல்"
            ),
            value = tearfulness,
            lang = lang,
            onSelect = { tearfulness = it }
        )
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            FilterChip(
                selected = selfHarmThought,
                onClick = { selfHarmThought = !selfHarmThought },
                label = {
                    Text(
                        tr(
                            lang,
                            "Had thoughts of self-harm",
                            "खुद को नुकसान पहुंचाने के विचार आए",
                            "Khud ko nuksan pahunchane ke vichar aaye",
                            "स्वतःला इजा करण्याचे विचार आले",
                            "নিজের ক্ষতি করার চিন্তা এসেছে",
                            "தன்னைத்தானே காயப்படுத்தும் எண்ணம் வந்தது"
                        ),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            )
        }

        if (elevated) {
            Spacer(Modifier.height(8.dp))
            Surface(shape = RoundedCornerShape(12.dp), color = AlertCrimsonLight, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = tr(
                        lang,
                        "You deserve caring support right now. Please talk with your doctor, family, or call Tele-MANAS (14416) / Emergency (112).",
                        "कृपया अकेले न झेलें — तुरंत अपने डॉक्टर, परिवार से बात करें या Tele-MANAS (14416) / 112 पर मदद लें।",
                        "Aap akeli nahi hain — doctor, parivar se baat karein ya Tele-MANAS (14416) / 112 par call karein.",
                        "कृपया डॉक्टरांशी, कुटुंबाशी बोला किंवा Tele-MANAS (14416) / 112 वर संपर्क साधा.",
                        "একা সহ্য করবেন না — ডাক্তার, পরিবারের সাথে কথা বলুন বা Tele-MANAS (14416) / 112 নম্বরে কল করুন।",
                        "தயவுசெய்து மருத்துவர், குடும்பத்தினர் அல்லது Tele-MANAS (14416) / 112 உடன் பேசவும்."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = AlertCrimson,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Button(
            onClick = {
                val summary = tr(
                    lang,
                    "Emotional reflection score: $totalScore/9${if (selfHarmThought) " (Support flagged)" else ""}",
                    "मानसिक स्वास्थ्य स्कोर: $totalScore/9${if (selfHarmThought) " (सहायता आवश्यक)" else ""}"
                )
                onSaveWellness(totalScore, summary, elevated)
            },
            colors = ButtonDefaults.buttonColors(containerColor = if (elevated) AlertCrimson else BrandIndigo),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("pp_save_wellness_btn")
        ) {
            Text(tr(lang, "Save Wellness Reflection", "चेक-इन सेव करें", "Check-in Save Karein", "चेक-इन जतन करा", "সংরক্ষণ করুন", "பதிவை சேமிக்கவும்"))
        }
    }
}

@Composable
private fun WellnessQuestionRow(
    label: String,
    value: Int,
    lang: AppLang,
    onSelect: (Int) -> Unit
) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            val labels = when (lang) {
                AppLang.HI -> listOf("नहीं", "कभी-कभी", "अक्सर", "हमेशा")
                AppLang.HINGLISH -> listOf("Nahi", "Kabhi", "Aksar", "Hamesha")
                AppLang.MR -> listOf("नाही", "कधीतरी", "नेहमी", "सतत")
                AppLang.BN -> listOf("না", "কখনো", "প্রায়ই", "সবসময়")
                AppLang.TA -> listOf("இல்லை", "சில", "அடிக்கடி", "எப்போதும்")
                AppLang.EN -> listOf("Never", "Rarely", "Often", "Always")
            }
            labels.forEachIndexed { idx, txt ->
                FilterChip(
                    selected = value == idx,
                    onClick = { onSelect(idx) },
                    label = { Text(txt, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }
    }
}

@Composable
fun GrowthTrendChartCard(
    lang: AppLang,
    logs: List<DailyLog>
) {
    val points = remember(logs) {
        logs.filter { it.logType == "GROWTH" }
            .take(8)
            .reversed()
            .mapNotNull { log ->
                val weight = Regex("([0-9]+\\.?[0-9]*)\\s*kg", RegexOption.IGNORE_CASE)
                    .find(log.metricValue)?.groupValues?.getOrNull(1)?.toFloatOrNull()
                if (weight != null) log.dateStr to weight else null
            }
    }
    if (points.size < 2) return

    CareSectionCard(
        title = tr(
            lang,
            "Baby Weight Growth Trend (kg)",
            "शिशु वजन विकास ग्राफ (किग्रा)",
            "Baby Weight Trend (kg)",
            "बाळाच्या वजनाचा आलेख (किग्रॅ)",
            "শিশুর ওজন বৃদ্ধির গ্রাফ (কেজি)",
            "குழந்தை எடை வளர்ச்சி வரைபடம் (கி.கி)"
        )
    ) {
        val lineColor = WellnessSage
        val dotColor = BrandRose
        Canvas(modifier = Modifier.fillMaxWidth().height(120.dp).padding(vertical = 8.dp)) {
            val minW = (points.minOf { it.second } - 0.3f).coerceAtLeast(0f)
            val maxW = (points.maxOf { it.second } + 0.3f).coerceAtLeast(minW + 0.5f)
            val stepX = size.width / (points.size - 1).coerceAtLeast(1)
            val path = Path()
            points.forEachIndexed { idx, (_, weight) ->
                val x = idx * stepX
                val normY = (weight - minW) / (maxW - minW)
                val y = size.height - normY * size.height
                if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path, color = lineColor, style = Stroke(width = 6f, cap = StrokeCap.Round))
            points.forEachIndexed { idx, (_, weight) ->
                val x = idx * stepX
                val normY = (weight - minW) / (maxW - minW)
                val y = size.height - normY * size.height
                drawCircle(color = dotColor, radius = 9f, center = Offset(x, y))
            }
        }
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("${points.first().first}: ${points.first().second} kg", style = MaterialTheme.typography.labelSmall)
            Text("${points.last().first}: ${points.last().second} kg", style = MaterialTheme.typography.labelSmall, color = WellnessSage)
        }
    }
}

@Composable
fun ExpenseBreakdownChartCard(
    lang: AppLang,
    expenses: List<TreatmentExpense>
) {
    if (expenses.isEmpty()) return
    val grouped = remember(expenses) {
        expenses.groupBy { it.category }.mapValues { (_, list) -> list.sumOf { it.amountInr } }
    }
    val total = grouped.values.sum().coerceAtLeast(1.0)
    val palette = listOf(BrandIndigo, BrandRose, WellnessSage, WarmAmber)

    CareSectionCard(title = tr(lang, "Expense Category Breakdown", "खर्च श्रेणी चार्ट")) {
        val entries = grouped.entries.toList()
        Canvas(modifier = Modifier.fillMaxWidth().height(20.dp).clip(RoundedCornerShape(10.dp))) {
            var startX = 0f
            entries.forEachIndexed { idx, (_, amt) ->
                val w = (amt / total).toFloat() * size.width
                drawRect(
                    color = palette[idx % palette.size],
                    topLeft = Offset(startX, 0f),
                    size = Size(w, size.height)
                )
                startX += w
            }
        }
        Spacer(Modifier.height(10.dp))
        entries.forEachIndexed { idx, (cat, amt) ->
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)
            ) {
                Text(cat, style = MaterialTheme.typography.labelMedium, color = palette[idx % palette.size])
                Text("₹${amt.toInt()} (${((amt / total) * 100).toInt()}%)", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
fun CycleObservationsChartCard(
    lang: AppLang,
    logs: List<DailyLog>
) {
    if (logs.isEmpty()) return
    val counts = remember(logs) {
        listOf("PERIOD", "OVULATION", "SYMPTOM").map { type ->
            type to logs.count { it.logType.equals(type, ignoreCase = true) }
        }
    }
    val maxCount = counts.maxOf { it.second }.coerceAtLeast(1)
    CareSectionCard(title = tr(lang, "Fertility Log Overview", "साइकिल लॉग सारांश")) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier.fillMaxWidth().height(90.dp)
        ) {
            counts.forEachIndexed { idx, (label, count) ->
                val barColor = when (idx) {
                    0 -> BrandRose
                    1 -> WellnessSage
                    else -> BrandIndigo
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("$count", style = MaterialTheme.typography.labelSmall)
                    Spacer(Modifier.height(4.dp))
                    Canvas(modifier = Modifier.width(28.dp).height(((count.toFloat() / maxCount) * 48f).coerceAtLeast(6f).dp)) {
                        drawRect(color = barColor)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(label.take(6), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
fun EmergencySosDialog(
    lang: AppLang,
    userProfile: UserProfile,
    journeyProfile: JourneyProfile?,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val activeJourney = JourneyType.fromCode(userProfile.activeJourney)
    val stageSummary = when (activeJourney) {
        JourneyType.PREGNANT -> {
            val p = PregnancyCatalog.calculateProgress(journeyProfile?.lmpDate.orEmpty())
            "Pregnant Week ${p.currentWeek} Day ${p.currentDayOfWeek} (EDD: ${DateUtilsCompat.formatDisplay(p.computedEddDate)})"
        }
        JourneyType.POSTPARTUM -> "Postpartum Mother (${journeyProfile?.deliveryType ?: "Delivery"} on ${DateUtilsCompat.formatDisplay(journeyProfile?.deliveryDate.orEmpty())})"
        JourneyType.IVF_IUI -> "${journeyProfile?.treatmentType?.ifBlank { "IVF" } ?: "IVF"} Treatment — Stage: ${journeyProfile?.currentStage?.ifBlank { "Consultation" } ?: "Consultation"}"
        else -> activeJourney.titleEn
    }

    val sosMessage = buildString {
        appendLine("URGENT MATERNAL CARE SOS - Maa See Care")
        appendLine("Patient: ${userProfile.fullName}")
        appendLine("Stage: $stageSummary")
        appendLine("Blood Group: ${journeyProfile?.bloodGroup?.ifBlank { "Unknown" } ?: "Unknown"}")
        appendLine("Allergies: ${journeyProfile?.allergies?.ifBlank { "None noted" } ?: "None noted"}")
        appendLine("Hospital: ${journeyProfile?.hospitalName?.ifBlank { "Not specified" } ?: "Not specified"}")
        appendLine("Doctor: ${journeyProfile?.doctorName?.ifBlank { "Not specified" } ?: "Not specified"}")
    }

    fun dial(number: String) {
        val clean = number.filter { it.isDigit() || it == '+' }
        if (clean.isNotBlank()) {
            try {
                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean")))
            } catch (_: Exception) {
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.Emergency, contentDescription = "Emergency SOS", tint = AlertCrimson) },
        title = { Text(tr(lang, "Emergency Medical SOS", "आपातकालीन SOS सहायता"), color = AlertCrimson) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(shape = RoundedCornerShape(12.dp), color = AlertCrimsonLight, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(stageSummary, style = MaterialTheme.typography.labelLarge, color = AlertCrimson)
                        Text("Blood: ${journeyProfile?.bloodGroup?.ifBlank { "—" } ?: "—"} • Allergies: ${journeyProfile?.allergies?.ifBlank { "None" } ?: "None"}", style = MaterialTheme.typography.bodySmall)
                        Text("Hospital: ${journeyProfile?.hospitalName?.ifBlank { "—" } ?: "—"}", style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (userProfile.emergencyContact.isNotBlank()) {
                    Button(
                        onClick = { dial(userProfile.emergencyContact) },
                        colors = ButtonDefaults.buttonColors(containerColor = AlertCrimson),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("sos_call_family_btn")
                    ) {
                        Icon(Icons.Filled.Call, contentDescription = "Call Emergency Contact", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(tr(lang, "Call Emergency Contact (${userProfile.emergencyContact})", "आपातकालीन नंबर पर कॉल करें"))
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { dial("108") },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("sos_call_108_btn")
                    ) {
                        Text(tr(lang, "Call 108", "108 एम्बुलेंस"))
                    }
                    OutlinedButton(
                        onClick = { dial("112") },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("sos_call_112_btn")
                    ) {
                        Text(tr(lang, "Call 112", "112 मदद"))
                    }
                }
                OutlinedButton(
                    onClick = {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, sosMessage)
                        }
                        try {
                            context.startActivity(Intent.createChooser(intent, tr(lang, "Send SOS Info", "SOS जानकारी भेजें")))
                        } catch (_: Exception) {
                        }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("sos_share_info_btn")
                ) {
                    Icon(Icons.Filled.Share, contentDescription = "Share SOS info", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(tr(lang, "Share Medical SOS Summary", "SOS मेडिकल कार्ड साझा करें"))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(tr(lang, "Close", "बंद करें")) }
        }
    )
}
