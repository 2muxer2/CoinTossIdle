package com.cointoss.idle.data

import com.cointoss.idle.model.AutoClickMode
import com.cointoss.idle.model.CoinTier
import com.cointoss.idle.model.GameProgress
import com.cointoss.idle.model.GameSettings
import com.cointoss.idle.model.NumberFormatMode
import com.cointoss.idle.model.RebirthPerkId
import com.cointoss.idle.model.UpgradeId
import com.cointoss.idle.model.WidgetArenaState
import com.cointoss.idle.model.WidgetCoinSlot
import org.json.JSONArray
import org.json.JSONObject

object GameProgressSerializer {
    private const val SCHEMA_VERSION = 1

    fun toJsonString(progress: GameProgress): String {
        val root = JSONObject()
        root.put("schema", SCHEMA_VERSION)
        root.put("money", progress.money)
        root.put("runMoneyEarned", progress.runMoneyEarned)
        root.put("lifetimeMoneyEarned", progress.lifetimeMoneyEarned)
        root.put("lifetimeThrows", progress.lifetimeThrows)
        root.put("lifetimeCoinsClicked", progress.lifetimeCoinsClicked)
        root.put("totalCrits", progress.totalCrits)
        root.put("totalBuffCoinsCaught", progress.totalBuffCoinsCaught)
        root.put("highestBounceCaught", progress.highestBounceCaught)
        root.put("highestTierReached", progress.highestTierReached.name)
        root.put("rebirthPoints", progress.rebirthPoints)
        root.put("totalRebirthPointsEarned", progress.totalRebirthPointsEarned)
        root.put("totalRebirths", progress.totalRebirths)
        root.put("unseenAchievements", progress.unseenAchievements)
        root.put("lastSavedEpochMs", progress.lastSavedEpochMs)
        root.put("lastObservedMps", progress.lastObservedMps)
        root.put("saveRevision", progress.saveRevision)
        if (progress.keptUpgradeId != null) {
            root.put("keptUpgradeId", progress.keptUpgradeId.name)
        }

        val upgradesObj = JSONObject()
        for ((id, level) in progress.upgradeLevels) {
            if (level > 0) upgradesObj.put(id.name, level)
        }
        root.put("upgradeLevels", upgradesObj)

        val perksObj = JSONObject()
        for ((id, level) in progress.rebirthPerks) {
            if (level > 0) perksObj.put(id.name, level)
        }
        root.put("rebirthPerks", perksObj)

        val achArr = JSONArray()
        for (achId in progress.unlockedAchievements) {
            achArr.put(achId)
        }
        root.put("unlockedAchievements", achArr)

        val settingsObj = JSONObject()
        settingsObj.put("soundEnabled", progress.settings.soundEnabled)
        settingsObj.put("hapticsEnabled", progress.settings.hapticsEnabled)
        settingsObj.put("floatingTextEnabled", progress.settings.floatingTextEnabled)
        settingsObj.put("reducedEffects", progress.settings.reducedEffects)
        settingsObj.put("numberFormat", progress.settings.numberFormat.name)
        settingsObj.put("autoClickMode", progress.settings.autoClickMode.name)
        root.put("settings", settingsObj)

        return root.toString()
    }

    fun fromJsonString(raw: String?): GameProgress {
        if (raw.isNullOrBlank()) return GameProgress()
        return try {
            val root = JSONObject(raw)
            val upgrades = mutableMapOf<UpgradeId, Int>()
            root.optJSONObject("upgradeLevels")?.let { obj ->
                for (id in UpgradeId.entries) {
                    val lv = obj.optInt(id.name, 0)
                    if (lv > 0) upgrades[id] = lv.coerceAtMost(id.maxLevel)
                }
            }

            val perks = mutableMapOf<RebirthPerkId, Int>()
            root.optJSONObject("rebirthPerks")?.let { obj ->
                for (id in RebirthPerkId.entries) {
                    val lv = obj.optInt(id.name, 0)
                    if (lv > 0) perks[id] = lv.coerceAtMost(id.maxLevel)
                }
            }

            val achSet = mutableSetOf<String>()
            root.optJSONArray("unlockedAchievements")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val id = arr.optString(i, "")
                    if (id.isNotBlank()) achSet.add(id)
                }
            }

            val settings = root.optJSONObject("settings")?.let { s ->
                val fmtName = s.optString("numberFormat", NumberFormatMode.SHORT.name)
                val fmt = runCatching { NumberFormatMode.valueOf(fmtName) }.getOrDefault(NumberFormatMode.SHORT)
                val acmName = s.optString("autoClickMode", AutoClickMode.INSTANT.name)
                val acm = runCatching { AutoClickMode.valueOf(acmName) }.getOrDefault(AutoClickMode.INSTANT)
                GameSettings(
                    soundEnabled = s.optBoolean("soundEnabled", true),
                    hapticsEnabled = s.optBoolean("hapticsEnabled", true),
                    floatingTextEnabled = s.optBoolean("floatingTextEnabled", true),
                    reducedEffects = s.optBoolean("reducedEffects", false),
                    numberFormat = fmt,
                    autoClickMode = acm,
                )
            } ?: GameSettings()

            val tierName = root.optString("highestTierReached", CoinTier.COPPER_1.name)
            val tier = runCatching { CoinTier.valueOf(tierName) }.getOrDefault(CoinTier.COPPER_1)

            val keptName = root.optString("keptUpgradeId", "")
            val keptUpgrade = if (keptName.isNotBlank()) {
                runCatching { UpgradeId.valueOf(keptName) }.getOrNull()
            } else {
                null
            }

            GameProgress(
                money = root.optDouble("money", 0.0).coerceAtLeast(0.0),
                runMoneyEarned = root.optDouble("runMoneyEarned", 0.0).coerceAtLeast(0.0),
                lifetimeMoneyEarned = root.optDouble("lifetimeMoneyEarned", 0.0).coerceAtLeast(0.0),
                lifetimeThrows = root.optLong("lifetimeThrows", 0L).coerceAtLeast(0L),
                lifetimeCoinsClicked = root.optLong("lifetimeCoinsClicked", 0L).coerceAtLeast(0L),
                totalCrits = root.optLong("totalCrits", 0L).coerceAtLeast(0L),
                totalBuffCoinsCaught = root.optLong("totalBuffCoinsCaught", 0L).coerceAtLeast(0L),
                highestBounceCaught = root.optInt("highestBounceCaught", 0).coerceAtLeast(0),
                highestTierReached = tier,
                upgradeLevels = upgrades,
                rebirthPoints = root.optLong("rebirthPoints", 0L).coerceAtLeast(0L),
                totalRebirthPointsEarned = root.optLong("totalRebirthPointsEarned", 0L).coerceAtLeast(0L),
                totalRebirths = root.optLong("totalRebirths", 0L).coerceAtLeast(0L),
                rebirthPerks = perks,
                keptUpgradeId = keptUpgrade,
                unlockedAchievements = achSet,
                unseenAchievements = root.optInt("unseenAchievements", 0).coerceAtLeast(0),
                settings = settings,
                lastSavedEpochMs = root.optLong("lastSavedEpochMs", 0L).coerceAtLeast(0L),
                lastObservedMps = root.optDouble("lastObservedMps", 0.0).coerceAtLeast(0.0),
                saveRevision = root.optLong("saveRevision", 0L).coerceAtLeast(0L),
            )
        } catch (_: Throwable) {
            GameProgress()
        }
    }

    fun widgetToJsonString(arena: WidgetArenaState): String {
        val root = JSONObject()
        root.put("lastMessage", arena.lastMessage)
        val arr = JSONArray()
        for (i in 0 until WidgetArenaState.SLOT_COUNT) {
            val slot = arena.slots.getOrNull(i)
            if (slot == null) {
                arr.put(JSONObject.NULL)
            } else {
                val obj = JSONObject()
                obj.put("value", slot.value)
                obj.put("tier", slot.tier.name)
                arr.put(obj)
            }
        }
        root.put("slots", arr)
        return root.toString()
    }

    fun widgetFromJsonString(raw: String?): WidgetArenaState {
        if (raw.isNullOrBlank()) return WidgetArenaState()
        return try {
            val root = JSONObject(raw)
            val msg = root.optString("lastMessage", "Tap TOSS!")
            val arr = root.optJSONArray("slots")
            val slots = MutableList<WidgetCoinSlot?>(WidgetArenaState.SLOT_COUNT) { null }
            if (arr != null) {
                for (i in 0 until WidgetArenaState.SLOT_COUNT) {
                    val item = arr.optJSONObject(i)
                    if (item != null) {
                        val value = item.optDouble("value", 1.0).coerceAtLeast(1.0)
                        val tierName = item.optString("tier", CoinTier.forValue(value).name)
                        val tier = runCatching { CoinTier.valueOf(tierName) }.getOrDefault(CoinTier.forValue(value))
                        slots[i] = WidgetCoinSlot(value = value, tier = tier)
                    }
                }
            }
            WidgetArenaState(slots = slots, lastMessage = msg)
        } catch (_: Throwable) {
            WidgetArenaState()
        }
    }
}
