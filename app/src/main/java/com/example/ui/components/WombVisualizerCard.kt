package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AppLang
import com.example.core.tr
import com.example.data.model.PregnancyMultilingualData
import com.example.data.model.PregnancyWeekInfo
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.BrandRose
import com.example.ui.theme.WellnessSage
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private enum class FetalStage {
    CELLULAR,       // Weeks 1..4
    EMBRYO_HEART,   // Weeks 5..8
    BABY_FORMED,    // Weeks 9..13
    ACTIVE_MOVER,   // Weeks 14..25
    EYES_OPEN_BLINK // Weeks 26..42
}

@Composable
fun WombVisualizerCard(
    lang: AppLang,
    week: Int,
    weekInfo: PregnancyWeekInfo,
    babyNickname: String,
    modifier: Modifier = Modifier
) {
    val safeWeek = week.coerceIn(1, 42)
    val stage = remember(safeWeek) {
        when {
            safeWeek <= 4 -> FetalStage.CELLULAR
            safeWeek <= 8 -> FetalStage.EMBRYO_HEART
            safeWeek <= 13 -> FetalStage.BABY_FORMED
            safeWeek <= 25 -> FetalStage.ACTIVE_MOVER
            else -> FetalStage.EYES_OPEN_BLINK
        }
    }

    var isAnimating by remember { mutableStateOf(true) }
    var showArtworkView by remember { mutableStateOf(true) }
    var lovePulseTrigger by remember { mutableIntStateOf(0) }
    var showLoveWave by remember { mutableStateOf(false) }

    val fetalDrawableRes = remember(safeWeek) {
        when {
            safeWeek <= 12 -> R.drawable.img_fetal_trimester_1
            safeWeek <= 27 -> R.drawable.img_fetal_trimester_2
            else -> R.drawable.img_fetal_trimester_3
        }
    }
    val trimesterNum = remember(safeWeek) {
        when {
            safeWeek <= 12 -> 1
            safeWeek <= 27 -> 2
            else -> 3
        }
    }

    LaunchedEffect(lovePulseTrigger) {
        if (lovePulseTrigger > 0) {
            showLoveWave = true
            delay(900L)
            showLoveWave = false
        }
    }

    val loveWaveScale by animateFloatAsState(
        targetValue = if (showLoveWave) 1f else 0f,
        animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
        label = "love_wave"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "womb_anim")
    val heartbeatRaw by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 750, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "heartbeat"
    )
    val floatPhaseRaw by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "float_phase"
    )
    val eyeOpenRaw by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 3600
                1f at 0
                1f at 2200
                0.08f at 2400
                1f at 2650
                1f at 3100
                0.1f at 3250
                1f at 3500
            },
            repeatMode = RepeatMode.Restart
        ),
        label = "eye_blink"
    )

    val heartbeat = if (isAnimating) heartbeatRaw else 0.35f
    val floatPhase = if (isAnimating) floatPhaseRaw else 0f
    val eyeOpen = if (isAnimating) eyeOpenRaw else 1f

    val fruitLabel = remember(safeWeek, weekInfo, lang) {
        PregnancyMultilingualData.getFruitLabel(safeWeek, weekInfo.fruitEn, weekInfo.fruitHi, lang)
    }

    val milestoneBadge = remember(stage, safeWeek, lang) {
        when (stage) {
            FetalStage.CELLULAR -> tr(
                lang,
                "Weeks 1–4: Early cell cluster & implantation stage",
                "सप्ताह 1–4: प्रारंभिक कोशिका और इम्प्लांटेशन चरण",
                "Weeks 1–4: Shuruati cell cluster & implantation",
                "आठवडे १–४: प्रारंभिक पेशी व गर्भधारणा टप्पा",
                "সপ্তাহ ১–৪: প্রাথমিক কোষ গঠন পর্যায়",
                "வாரங்கள் 1–4: ஆரம்ப செல் வளர்ச்சி நிலை"
            )
            FetalStage.EMBRYO_HEART -> tr(
                lang,
                "Weeks 5–8: Early heartbeat pulse begins!",
                "सप्ताह 5–8: नन्हे दिल की पहली धड़कन शुरू!",
                "Weeks 5–8: Nanhe dil ki pehli dhadkan shuru!",
                "आठवडे ५–८: हृदयाची पहिली धडधड सुरू!",
                "সপ্তাহ ৫–৮: ছোট্ট হৃদস্পন্দন শুরু!",
                "வாரங்கள் 5–8: இதயத் துடிப்பு தொடங்குகிறது!"
            )
            FetalStage.BABY_FORMED -> tr(
                lang,
                "Week 9+ Scientific Milestone: Baby shape formed in womb!",
                "सप्ताह 9+ वैज्ञानिक पड़ाव: अब गर्भ में बेबी का आकार बन गया!",
                "Week 9+ Milestone: Ab garbh mein baby shape ban gaya!",
                "आठवडा ९+ टप्पा: आता गर्भात बाळाचा आकार तयार झाला आहे!",
                "সপ্তাহ ৯+ ধাপ: গর্ভে এখন শিশুর পূর্ণ আকার গঠিত!",
                "வாரம் 9+ மைல்கல்: கருப்பையில் குழந்தை வடிவம் உருவாகிவிட்டது!"
            )
            FetalStage.ACTIVE_MOVER -> tr(
                lang,
                if (safeWeek >= 18) "Weeks 18–25: Active kicks & hearing mother's voice!"
                else "Weeks 14–17: First gentle stretches & movement begin",
                if (safeWeek >= 18) "सप्ताह 18–25: हलचल, किक और माँ की आवाज़ सुनना शुरू!"
                else "सप्ताह 14–17: हाथ-पैर हिलाने और हल्की हलचल की शुरुआत",
                if (safeWeek >= 18) "Weeks 18–25: Kicks aur Maa ki aawaz sunna shuru!"
                else "Weeks 14–17: Haath-pair hilana aur halki halchal shuru",
                if (safeWeek >= 18) "आठवडे १८–२५: किक्स व आईचा आवाज ऐकू येणे सुरू!"
                else "आठवडे १४–१७: हलकी हालचाल सुरू",
                if (safeWeek >= 18) "সপ্তাহ ১৮–২৫: নড়াচড়া ও মায়ের কণ্ঠস্বর শোনা শুরু!"
                else "সপ্তাহ ১৪–১৭: হালকা নড়াচড়া শুরু",
                if (safeWeek >= 18) "வாரங்கள் 18–25: உதைகள் & அம்மாவின் குரலைக் கேட்டல்!"
                else "வாரங்கள் 14–17: மென்மையான அசைவுகள் தொடங்கும்"
            )
            FetalStage.EYES_OPEN_BLINK -> tr(
                lang,
                if (safeWeek >= 34) "Weeks 34–42: Eyelids blink, practicing breathing & birth posture!"
                else "Week 26+ Scientific Milestone: Eyes un-fuse, open & blink!",
                if (safeWeek >= 34) "सप्ताह 34–42: आँखें झपकाना, सांस लेने का अभ्यास और जन्म स्थिति!"
                else "सप्ताह 26+ वैज्ञानिक पड़ाव: शिशु गर्भ में आँखें खोलता-झपकाता है!",
                if (safeWeek >= 34) "Weeks 34–42: Aankhein jhapkana, breathing practice & birth position!"
                else "Week 26+ Milestone: Baby aankhein kholna aur band karna shuru karta hai!",
                if (safeWeek >= 34) "आठवडे ३४–४२: पापण्या उघडझाप, श्वासाचा सराव व प्रसूती स्थिती!"
                else "आठवडा २६+ टप्पा: बाळ गर्भात डोळे उघडते आणि मिचकावते!",
                if (safeWeek >= 34) "সপ্তাহ ৩৪–৪২: চোখের পলক ফেলা, শ্বাসের অনুশীলন ও জন্মের অবস্থান!"
                else "সপ্তাহ ২৬+ ধাপ: শিশু গর্ভে চোখ খুলতে ও পলক ফেলতে শুরু করে!",
                if (safeWeek >= 34) "வாரங்கள் 34–42: கண் சிமிட்டல், சுவாசப் பயிற்சி & பிறப்பு நிலை!"
                else "வாரம் 26+ மைல்கல்: குழந்தை கருப்பையில் கண்களைத் திறந்து சிமிட்டும்!"
            )
        }
    }

    val stageExplanation = remember(stage, safeWeek, lang) {
        when (stage) {
            FetalStage.CELLULAR -> tr(
                lang,
                "Tiny cells divide rapidly to form the gestational sac and future baby.",
                "अभी सूक्ष्म कोशिकाएं तेजी से बढ़कर गर्भ थैली और भ्रूण की नींव बना रही हैं।",
                "Abhi cells tezi se badhkar baby ki neev bana rahe hain.",
                "सध्या सूक्ष्म पेशी वेगाने वाढून गर्भपिशवी तयार करत आहेत.",
                "এখন ক্ষুদ্র কোষগুলো দ্রুত বেড়ে ভ্রূণের ভিত্তি তৈরি করছে।",
                "சிறிய செல்கள் வேகமாகப் பிரிந்து கருவின் அடித்தளத்தை உருவாக்குகின்றன."
            )
            FetalStage.EMBRYO_HEART -> tr(
                lang,
                "A C-shaped embryo develops with a steady rhythmic heartbeat and early buds for arms & eyes.",
                "भ्रूण C-आकार में है, दिल धड़क रहा है और हाथ-पैर व आँखों की बुनियाद बन रही है।",
                "Bhrun C-shape mein hai, dil dhadak raha hai aur haath-pair ban rahe hain.",
                "भ्रूण C-आकाराचा असून हृदय धडधडत आहे आणि हात-पाय तयार होत आहेत.",
                "ভ্রূণ C-আকৃতির এবং হৃদস্পন্দন শুরু হয়েছে; হাত-পা ও চোখ গঠিত হচ্ছে।",
                "கரு C-வடிவில் இதயத் துடிப்புடன் கை, கால் மற்றும் கண்கள் உருவாகின்றன."
            )
            FetalStage.BABY_FORMED -> tr(
                lang,
                "From Week 9 onward, your baby has a recognizable baby shape with head, body, fingers & toes; eyelids stay gently closed to protect developing eyes.",
                "सप्ताह 9 से शिशु पूरा बेबी जैसा दिखने लगता है (सिर, धड़, हाथ-पैर); आँखों की सुरक्षा के लिए अभी पलकें बंद रहती हैं।",
                "Week 9 se baby ka poora aakar ban jata hai; aankhon ki suraksha ke liye palkein abhi band rehti hain.",
                "आठवडा ९ पासून बाळाचा संपूर्ण आकार दिसतो; डोळ्यांच्या संरक्षणासाठी पापण्या बंद असतात.",
                "সপ্তাহ ৯ থেকে শিশুর সম্পূর্ণ আকার তৈরি হয়; চোখের সুরক্ষার জন্য পাতা বন্ধ থাকে।",
                "வாரம் 9 முதல் குழந்தையின் முழு வடிவம் உருவாகிறது; கண்கள் பாதுகாப்பாக மூடியிருக்கும்."
            )
            FetalStage.ACTIVE_MOVER -> tr(
                lang,
                "Your baby stretches, flips, and responds to soothing sounds inside warm amniotic fluid while eyes continue maturing behind closed lids.",
                "शिशु गर्भ के पानी में तैरता है, हाथ-पैर चलाता है और आपकी आवाज़ सुन सकता है; अभी आँखें अंदर विकसित हो रही हैं।",
                "Baby paani mein tairta hai, kicks marta hai aur Maa ki aawaz sun sakta hai.",
                "बाळ गर्भजलात हात-पाय हलवते आणि तुमचा आवाज ऐकू शकते; डोळे आत विकसित होत आहेत.",
                "শিশু গর্ভে সাঁতার কাটে, নড়াচড়া করে এবং আপনার কণ্ঠস্বর শুনতে পায়।",
                "குழந்தை கருப்பையில் நீந்தி, கை கால்களை அசைத்து உங்கள் குரலைக் கேட்கிறது."
            )
            FetalStage.EYES_OPEN_BLINK -> tr(
                lang,
                "Scientifically around Week 26–28, fetal eyelids open and blink! Baby actively kicks, swallows, and practices breathing rhythm.",
                "विज्ञान के अनुसार सप्ताह 26–28 से शिशु की पलकें खुलती हैं और वह गर्भ में आँखें खोलना-बंद करना, किक और सांस लेने का अभ्यास करता है।",
                "Science ke anusaar Week 26–28 se baby aankhein kholna-band karna, kicks aur breathing practice karta hai!",
                "विज्ञानानुसार आठवडा २६–२८ पासून बाळ डोळे उघडझाप करते, लाथा मारते आणि श्वासाचा सराव करते.",
                "বিজ্ঞান অনুযায়ী ২৬–২৮ সপ্তাহ থেকে শিশু চোখ খোলা-বন্ধ করা, কিক এবং শ্বাসের অনুশীলন করে।",
                "அறிவியல் படி 26–28 வாரங்களில் குழந்தை கண் சிமிட்டி, உதைத்து, சுவாசப் பயிற்சி செய்கிறது."
            )
        }
    }

    val stageScaleFactor = remember(safeWeek) {
        (0.45f + (safeWeek / 42f) * 0.52f).coerceIn(0.45f, 0.98f)
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFFFFF1F5),
        border = BorderStroke(1.dp, BrandRose.copy(alpha = 0.25f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("womb_visualizer_card")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr(
                            lang,
                            "${babyNickname.ifBlank { "Baby" }}'s Womb View — Week $safeWeek",
                            "${babyNickname.ifBlank { "बेबी" }} का गर्भ दृश्य — सप्ताह $safeWeek",
                            "${babyNickname.ifBlank { "Baby" }} ka Womb View — Week $safeWeek",
                            "${babyNickname.ifBlank { "बाळा" }}चे गर्भ दृश्य — आठवडा $safeWeek",
                            "${babyNickname.ifBlank { "শিশুর" }} গর্ভের দৃশ্য — সপ্তাহ $safeWeek",
                            "${babyNickname.ifBlank { "குழந்தையின்" }} கருப்பைக் காட்சி — வாரம் $safeWeek"
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = BrandIndigo
                    )
                    Text(
                        text = tr(
                            lang,
                            "Tap womb to send warmth • Compare: $fruitLabel",
                            "प्यार की लहर भेजने के लिए छूएं • तुलना: $fruitLabel",
                            "Pyaar bhejne ke liye tap karein • Size: $fruitLabel",
                            "प्रेम पाठवण्यासाठी स्पर्श करा • तुलना: $fruitLabel",
                            "ভালোবাসা পাঠাতে স্পর্শ করুন • আকার: $fruitLabel",
                            "அன்பு அனுப்பத் தொடவும் • அளவு: $fruitLabel"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (!showArtworkView) {
                    IconButton(
                        onClick = { isAnimating = !isAnimating },
                        modifier = Modifier.size(48.dp).testTag("womb_anim_toggle_btn")
                    ) {
                        Icon(
                            imageVector = if (isAnimating) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (isAnimating) "Pause womb animation" else "Play womb animation",
                            tint = BrandRose
                        )
                    }
                }
            }

            // Switch cleanly between Week-by-Week Fetal Image and Live Interactive Womb Motion
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                FilterChip(
                    selected = showArtworkView,
                    onClick = { showArtworkView = true },
                    leadingIcon = {
                        Icon(
                            Icons.Filled.Image,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            tr(lang, "Week $safeWeek Image", "सप्ताह $safeWeek फोटो", "Week $safeWeek Photo"),
                            maxLines = 1
                        )
                    },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("womb_mode_image_chip")
                )
                FilterChip(
                    selected = !showArtworkView,
                    onClick = { showArtworkView = false },
                    leadingIcon = {
                        Icon(
                            Icons.Filled.Favorite,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            tr(lang, "Live Womb Motion", "लाइव गर्भ हलचल", "Live Womb Motion"),
                            maxLines = 1
                        )
                    },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("womb_mode_live_chip")
                )
            }

            if (showArtworkView) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { lovePulseTrigger += 1 }
                ) {
                    Image(
                        painter = painterResource(id = fetalDrawableRes),
                        contentDescription = "Week $safeWeek Trimester $trimesterNum baby illustration",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = BrandIndigo.copy(alpha = 0.84f),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = tr(
                                lang,
                                "Week $safeWeek • Trimester $trimesterNum • Size: $fruitLabel",
                                "सप्ताह $safeWeek • तिमाही $trimesterNum • आकार: $fruitLabel",
                                "Week $safeWeek • Trimester $trimesterNum • $fruitLabel"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.Black.copy(alpha = 0.52f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = "${weekInfo.lengthCm} • ~${weekInfo.weightDesc}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            } else {
            // Live Interactive Animated Womb Canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { lovePulseTrigger += 1 }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val outerRadius = minOf(size.width, size.height) * 0.45f

                    // Deep warm maternal background
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF431637),
                                Color(0xFF280C24),
                                Color(0xFF1A0718)
                            ),
                            center = Offset(cx, cy),
                            radius = maxOf(size.width, size.height) * 0.72f
                        )
                    )

                    // Outer Uterine / Womb Wall Halo
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFF7AA2).copy(alpha = 0.30f + heartbeat * 0.08f),
                                Color(0xFFD84B7A).copy(alpha = 0.22f),
                                Color.Transparent
                            ),
                            center = Offset(cx, cy),
                            radius = outerRadius * 1.18f
                        ),
                        radius = outerRadius * 1.18f,
                        center = Offset(cx, cy)
                    )

                    // Warm Amniotic Sac Fluid
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFFB5CA).copy(alpha = 0.40f),
                                Color(0xFFE0527F).copy(alpha = 0.32f),
                                Color(0xFF9C254D).copy(alpha = 0.55f)
                            ),
                            center = Offset(cx, cy),
                            radius = outerRadius
                        ),
                        radius = outerRadius,
                        center = Offset(cx, cy)
                    )
                    drawCircle(
                        color = Color(0xFFFFC1D4).copy(alpha = 0.45f),
                        radius = outerRadius,
                        center = Offset(cx, cy),
                        style = Stroke(width = 3.dp.toPx())
                    )

                    // Soft floating amniotic sparkle bubbles
                    val bobOffset = sin(floatPhase) * 6.dp.toPx()
                    for (i in 0..5) {
                        val angle = floatPhase * 0.4f + i * (PI.toFloat() / 3f)
                        val bx = cx + cos(angle) * outerRadius * (0.62f + (i % 2) * 0.14f)
                        val by = cy + sin(angle) * outerRadius * (0.58f + (i % 3) * 0.08f)
                        drawCircle(
                            color = Color.White.copy(alpha = 0.14f),
                            radius = (2.5f + (i % 3)).dp.toPx(),
                            center = Offset(bx, by)
                        )
                    }

                    // Tap Love Ripple
                    if (showLoveWave && loveWaveScale > 0.02f) {
                        drawCircle(
                            color = Color(0xFFFF8FAB).copy(alpha = (1f - loveWaveScale) * 0.7f),
                            radius = outerRadius * loveWaveScale,
                            center = Offset(cx, cy),
                            style = Stroke(width = 3.dp.toPx())
                        )
                    }

                    // Draw Fetal Stage inside Womb
                    when (stage) {
                        FetalStage.CELLULAR -> drawCellularStage(cx, cy, outerRadius, heartbeat)
                        FetalStage.EMBRYO_HEART -> drawEmbryoStage(cx, cy, outerRadius, heartbeat, bobOffset)
                        FetalStage.BABY_FORMED,
                        FetalStage.ACTIVE_MOVER,
                        FetalStage.EYES_OPEN_BLINK -> drawFetusBabyStage(
                            cx = cx,
                            cy = cy,
                            outerRadius = outerRadius,
                            scaleFactor = stageScaleFactor,
                            stage = stage,
                            week = safeWeek,
                            heartbeat = heartbeat,
                            floatPhase = floatPhase,
                            eyeOpenFraction = eyeOpen
                        )
                    }
                }

                // Week & Fruit Pill Overlay
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.45f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                ) {
                    Text(
                        text = "${weekInfo.lengthCm} • ~${weekInfo.weightDesc}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
            }

            // Milestone Highlight Chip
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = when (stage) {
                    FetalStage.BABY_FORMED -> BrandIndigo.copy(alpha = 0.12f)
                    FetalStage.EYES_OPEN_BLINK -> WellnessSage.copy(alpha = 0.16f)
                    else -> BrandRose.copy(alpha = 0.12f)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = if (stage == FetalStage.EYES_OPEN_BLINK) Icons.Filled.Visibility else Icons.Filled.Favorite,
                        contentDescription = "Fetal milestone",
                        tint = if (stage == FetalStage.EYES_OPEN_BLINK) WellnessSage else BrandRose,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = milestoneBadge,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Text(
                text = stageExplanation,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun DrawScope.drawCellularStage(
    cx: Float,
    cy: Float,
    outerRadius: Float,
    heartbeat: Float
) {
    val pulseRadius = outerRadius * (0.20f + heartbeat * 0.06f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFE5B4), Color(0xFFFF9EB5), Color.Transparent),
            center = Offset(cx, cy),
            radius = pulseRadius * 1.8f
        ),
        radius = pulseRadius * 1.8f,
        center = Offset(cx, cy)
    )
    val cellOffsets = listOf(
        Offset(-0.35f, -0.25f), Offset(0.32f, -0.22f),
        Offset(0f, 0f), Offset(-0.28f, 0.30f), Offset(0.30f, 0.28f)
    )
    cellOffsets.forEach { rel ->
        val p = Offset(cx + rel.x * pulseRadius, cy + rel.y * pulseRadius)
        drawCircle(color = Color(0xFFFFD6E4), radius = pulseRadius * 0.34f, center = p)
        drawCircle(color = Color(0xFFFFF5E1), radius = pulseRadius * 0.14f, center = p)
    }
}

private fun DrawScope.drawEmbryoStage(
    cx: Float,
    cy: Float,
    outerRadius: Float,
    heartbeat: Float,
    bobOffset: Float
) {
    val embryoScale = outerRadius * 0.42f
    val centerY = cy + bobOffset * 0.5f

    // C-shaped embryo curve
    val bodyPath = Path().apply {
        moveTo(cx - embryoScale * 0.15f, centerY - embryoScale * 0.55f)
        cubicTo(
            cx + embryoScale * 0.65f, centerY - embryoScale * 0.55f,
            cx + embryoScale * 0.60f, centerY + embryoScale * 0.55f,
            cx - embryoScale * 0.10f, centerY + embryoScale * 0.62f
        )
    }
    drawPath(
        path = bodyPath,
        color = Color(0xFFFFD8CC),
        style = Stroke(width = embryoScale * 0.58f, cap = StrokeCap.Round)
    )
    // Developing head curve
    drawCircle(
        color = Color(0xFFFFDFD5),
        radius = embryoScale * 0.40f,
        center = Offset(cx - embryoScale * 0.18f, centerY - embryoScale * 0.45f)
    )
    // Early eye dot
    drawCircle(
        color = Color(0xFF5A3746),
        radius = embryoScale * 0.06f,
        center = Offset(cx - embryoScale * 0.32f, centerY - embryoScale * 0.48f)
    )
    // Visible rhythmic heartbeat glow!
    val heartPos = Offset(cx + embryoScale * 0.08f, centerY - embryoScale * 0.02f)
    drawCircle(
        color = Color(0xFFFF3366).copy(alpha = 0.35f + heartbeat * 0.45f),
        radius = embryoScale * (0.14f + heartbeat * 0.12f),
        center = heartPos
    )
    drawCircle(
        color = Color(0xFFFF5C8A),
        radius = embryoScale * (0.08f + heartbeat * 0.04f),
        center = heartPos
    )
}

private fun DrawScope.drawFetusBabyStage(
    cx: Float,
    cy: Float,
    outerRadius: Float,
    scaleFactor: Float,
    stage: FetalStage,
    week: Int,
    heartbeat: Float,
    floatPhase: Float,
    eyeOpenFraction: Float
) {
    val babyUnit = outerRadius * 0.56f * scaleFactor
    val floatY = cy + sin(floatPhase) * 7.dp.toPx()
    // Head-down tilt in late third trimester (weeks 34+)
    val tiltDeg = if (week >= 34) 172f + sin(floatPhase) * 3f else -12f + sin(floatPhase) * 4f
    val kickAngle = if (stage == FetalStage.ACTIVE_MOVER || stage == FetalStage.EYES_OPEN_BLINK) {
        sin(floatPhase * 2f) * 18f
    } else {
        sin(floatPhase) * 4f
    }
    val armWave = if (stage == FetalStage.ACTIVE_MOVER || stage == FetalStage.EYES_OPEN_BLINK) {
        cos(floatPhase * 1.8f) * 14f
    } else {
        0f
    }

    // Placenta + Umbilical Cord
    val cordPath = Path().apply {
        moveTo(cx + outerRadius * 0.72f, cy - outerRadius * 0.35f)
        cubicTo(
            cx + babyUnit * 0.75f, cy,
            cx + babyUnit * 0.35f, floatY + babyUnit * 0.35f,
            cx, floatY + babyUnit * 0.25f
        )
    }
    drawPath(
        path = cordPath,
        color = Color(0xFFF48FB1).copy(alpha = 0.75f),
        style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
    )

    // Sound waves when hearing matures (Week 18+)
    if (week >= 18) {
        val waveAlpha = 0.12f + heartbeat * 0.15f
        drawArc(
            color = Color(0xFFFFE082).copy(alpha = waveAlpha),
            startAngle = 150f,
            sweepAngle = 60f,
            useCenter = false,
            topLeft = Offset(cx - outerRadius * 0.78f, cy - outerRadius * 0.45f),
            size = Size(outerRadius * 0.55f, outerRadius * 0.55f),
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        )
    }

    rotate(degrees = tiltDeg, pivot = Offset(cx, floatY)) {
        val skinColor = Color(0xFFFFD8C8)
        val skinShade = Color(0xFFF6B9A6)

        // Curled Baby Torso
        drawRoundRect(
            color = skinColor,
            topLeft = Offset(cx - babyUnit * 0.36f, floatY - babyUnit * 0.18f),
            size = Size(babyUnit * 0.72f, babyUnit * 0.92f),
            cornerRadius = CornerRadius(babyUnit * 0.36f, babyUnit * 0.36f)
        )

        // Subtle Breathing Practice Glow on Chest (Week 26+)
        if (stage == FetalStage.EYES_OPEN_BLINK) {
            drawCircle(
                color = Color(0xFFFF9EBB).copy(alpha = 0.22f + heartbeat * 0.18f),
                radius = babyUnit * (0.22f + heartbeat * 0.04f),
                center = Offset(cx - babyUnit * 0.04f, floatY + babyUnit * 0.15f)
            )
        }

        // Animated Baby Legs (gentle kicking!)
        rotate(degrees = kickAngle, pivot = Offset(cx + babyUnit * 0.05f, floatY + babyUnit * 0.62f)) {
            drawLine(
                color = skinShade,
                start = Offset(cx + babyUnit * 0.05f, floatY + babyUnit * 0.62f),
                end = Offset(cx - babyUnit * 0.32f, floatY + babyUnit * 0.96f),
                strokeWidth = babyUnit * 0.25f,
                cap = StrokeCap.Round
            )
            drawCircle(
                color = skinColor,
                radius = babyUnit * 0.14f,
                center = Offset(cx - babyUnit * 0.34f, floatY + babyUnit * 0.96f)
            )
        }
        rotate(degrees = -kickAngle * 0.7f, pivot = Offset(cx + babyUnit * 0.20f, floatY + babyUnit * 0.58f)) {
            drawLine(
                color = skinColor,
                start = Offset(cx + babyUnit * 0.20f, floatY + babyUnit * 0.58f),
                end = Offset(cx - babyUnit * 0.16f, floatY + babyUnit * 1.02f),
                strokeWidth = babyUnit * 0.25f,
                cap = StrokeCap.Round
            )
        }

        // Animated Baby Arm
        rotate(degrees = armWave, pivot = Offset(cx - babyUnit * 0.12f, floatY + babyUnit * 0.05f)) {
            drawLine(
                color = skinColor,
                start = Offset(cx - babyUnit * 0.12f, floatY + babyUnit * 0.05f),
                end = Offset(cx - babyUnit * 0.46f, floatY + babyUnit * 0.28f),
                strokeWidth = babyUnit * 0.20f,
                cap = StrokeCap.Round
            )
            drawCircle(
                color = skinShade,
                radius = babyUnit * 0.11f,
                center = Offset(cx - babyUnit * 0.48f, floatY + babyUnit * 0.28f)
            )
        }

        // Baby Head
        val headCenter = Offset(cx - babyUnit * 0.08f, floatY - babyUnit * 0.50f)
        val headRadius = babyUnit * 0.46f
        drawCircle(color = skinColor, radius = headRadius, center = headCenter)
        // Soft rosy cheek
        drawCircle(
            color = Color(0xFFFF98B0).copy(alpha = 0.45f),
            radius = headRadius * 0.20f,
            center = Offset(headCenter.x - headRadius * 0.12f, headCenter.y + headRadius * 0.20f)
        )

        // Eyes: Closed until Week 25, Scientifically Opening & Blinking from Week 26+!
        val eyePos = Offset(headCenter.x - headRadius * 0.36f, headCenter.y - headRadius * 0.04f)
        if (stage == FetalStage.EYES_OPEN_BLINK) {
            val blinkHeight = (headRadius * 0.22f * eyeOpenFraction).coerceAtLeast(2f)
            // White sclera + dark iris when open, thin lash line when blinking!
            if (eyeOpenFraction > 0.25f) {
                drawOval(
                    color = Color.White,
                    topLeft = Offset(eyePos.x - headRadius * 0.13f, eyePos.y - blinkHeight / 2f),
                    size = Size(headRadius * 0.26f, blinkHeight)
                )
                drawCircle(
                    color = Color(0xFF332230),
                    radius = (headRadius * 0.08f * eyeOpenFraction).coerceAtLeast(1.5f),
                    center = eyePos
                )
                drawCircle(
                    color = Color.White,
                    radius = headRadius * 0.025f,
                    center = Offset(eyePos.x - headRadius * 0.02f, eyePos.y - headRadius * 0.02f)
                )
            } else {
                drawLine(
                    color = Color(0xFF5A3746),
                    start = Offset(eyePos.x - headRadius * 0.12f, eyePos.y),
                    end = Offset(eyePos.x + headRadius * 0.12f, eyePos.y),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        } else {
            // Peaceful closed sleeping eyelid arc (pre-Week 26)
            drawArc(
                color = Color(0xFF6A4052),
                startAngle = 20f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(eyePos.x - headRadius * 0.12f, eyePos.y - headRadius * 0.05f),
                size = Size(headRadius * 0.24f, headRadius * 0.14f),
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        // Gentle peaceful smile
        drawArc(
            color = Color(0xFFB55D76),
            startAngle = 15f,
            sweepAngle = 120f,
            useCenter = false,
            topLeft = Offset(headCenter.x - headRadius * 0.44f, headCenter.y + headRadius * 0.18f),
            size = Size(headRadius * 0.22f, headRadius * 0.16f),
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}
