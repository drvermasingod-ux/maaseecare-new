package com.example.core

import org.json.JSONArray
import org.json.JSONObject

data class CelebrationMemory(
    val key: String,
    val kindCode: String,
    val title: String,
    val subtitle: String,
    val message: String,
    val badgeText: String,
    val voiceWish: String,
    val whatsAppShareText: String,
    val doctorVerified: Boolean,
    val dateIso: String
) {
    fun toEvent(): MilestoneCelebrationEvent {
        val kind = runCatching { CelebrationKind.valueOf(kindCode) }
            .getOrDefault(CelebrationKind.CONCEIVE_TO_PREGNANT)
        return MilestoneCelebrationEvent(
            key = key,
            kind = kind,
            title = title,
            subtitle = subtitle,
            message = message,
            badgeText = badgeText,
            voiceWish = voiceWish,
            whatsAppShareText = whatsAppShareText,
            doctorVerified = doctorVerified
        )
    }
}

object CelebrationScrapbookStore {

    fun upsertMemory(
        existing: List<CelebrationMemory>,
        event: MilestoneCelebrationEvent,
        dateIso: String,
        maxItems: Int = 25
    ): List<CelebrationMemory> {
        val next = CelebrationMemory(
            key = event.key,
            kindCode = event.kind.code,
            title = event.title,
            subtitle = event.subtitle,
            message = event.message,
            badgeText = event.badgeText,
            voiceWish = event.voiceWish,
            whatsAppShareText = event.whatsAppShareText,
            doctorVerified = event.doctorVerified,
            dateIso = dateIso
        )
        val filtered = existing.filterNot { it.key == event.key }
        return (listOf(next) + filtered).take(maxItems)
    }

    fun serializeMemories(list: List<CelebrationMemory>): String {
        val arr = JSONArray()
        list.forEach { m ->
            arr.put(JSONObject().apply {
                put("key", m.key)
                put("kindCode", m.kindCode)
                put("title", m.title)
                put("subtitle", m.subtitle)
                put("message", m.message)
                put("badgeText", m.badgeText)
                put("voiceWish", m.voiceWish)
                put("whatsAppShareText", m.whatsAppShareText)
                put("doctorVerified", m.doctorVerified)
                put("dateIso", m.dateIso)
            })
        }
        return arr.toString()
    }

    fun parseMemories(rawJson: String?): List<CelebrationMemory> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(rawJson)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val key = o.optString("key")
                    if (key.isBlank()) continue
                    add(
                        CelebrationMemory(
                            key = key,
                            kindCode = o.optString("kindCode", CelebrationKind.CONCEIVE_TO_PREGNANT.code),
                            title = o.optString("title"),
                            subtitle = o.optString("subtitle"),
                            message = o.optString("message"),
                            badgeText = o.optString("badgeText"),
                            voiceWish = o.optString("voiceWish"),
                            whatsAppShareText = o.optString("whatsAppShareText"),
                            doctorVerified = o.optBoolean("doctorVerified", false),
                            dateIso = o.optString("dateIso")
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
