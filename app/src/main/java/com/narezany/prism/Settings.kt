package com.narezany.prism

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import org.json.JSONArray

enum class StylePreset(val title: String, val subtitle: String) {
    MATERIAL("Material 3", "Material You"),
    GLASS("Liquid Glass", "Стекло и свет"),
    NOTHING("Nothing OS", "Точки и глифы")
}

enum class ThemeMode(val title: String) {
    SYSTEM("Система"),
    LIGHT("Светлая"),
    DARK("Тёмная")
}

enum class ButtonShapeOption(val title: String) {
    CIRCLE("Круглые"),
    SOFT("Скруглённые"),
    SQUARE("Квадрат")
}

enum class MotionLevel(val title: String) {
    FULL("Полные"),
    SUBTLE("Спокойные"),
    OFF("Выкл")
}

enum class WallpaperPreset(val title: String) {
    STYLE("Стиль"),
    AURORA("Аврора"),
    SUNSET("Закат"),
    OCEAN("Океан"),
    NEON("Неон"),
    CUSTOM("Фото")
}

enum class EntranceStyle(val title: String) {
    STYLE("Стиль"),
    FADE("Плавно"),
    SPRING("Пружина"),
    WAVE("Волна"),
    SLIDE("Сверху"),
    NONE("Выкл")
}

enum class EntranceSpeed(val title: String) {
    FAST("Быстро"),
    NORMAL("Обычно"),
    SLOW("Медленно")
}

@Immutable
data class AccentOption(
    val id: String,
    val title: String,
    val color: Color
)

val ACCENTS = listOf(
    AccentOption("blue", "Синий", Color(0xFF1A73E8)),
    AccentOption("indigo", "Индиго", Color(0xFF5B5BD6)),
    AccentOption("violet", "Фиолетовый", Color(0xFF8B5CF6)),
    AccentOption("pink", "Розовый", Color(0xFFE0457B)),
    AccentOption("red", "Красный", Color(0xFFE23B3B)),
    AccentOption("orange", "Оранжевый", Color(0xFFF57C00)),
    AccentOption("green", "Зелёный", Color(0xFF2E9E5B)),
    AccentOption("teal", "Бирюзовый", Color(0xFF009688))
)

fun accentById(id: String): AccentOption = ACCENTS.firstOrNull { it.id == id } ?: ACCENTS[0]

@Immutable
data class CalcSettings(
    val style: StylePreset = StylePreset.MATERIAL,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accentId: String = "blue",
    val dynamicColor: Boolean = false,
    val shape: ButtonShapeOption = ButtonShapeOption.CIRCLE,
    val grouping: Boolean = true,
    val haptics: Boolean = true,
    val sound: Boolean = true,
    val motion: MotionLevel = MotionLevel.FULL,
    val wallpaper: WallpaperPreset = WallpaperPreset.STYLE,
    val wallpaperUri: String? = null,
    val entrance: EntranceStyle = EntranceStyle.STYLE,
    val entranceSpeed: EntranceSpeed = EntranceSpeed.NORMAL
)

class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("prism", Context.MODE_PRIVATE)

    private inline fun <reified T : Enum<T>> enumValue(name: String?, fallback: T): T =
        enumValues<T>().firstOrNull { it.name == name } ?: fallback

    fun loadSettings(): CalcSettings = CalcSettings(
        style = enumValue(sp.getString("style", null), StylePreset.MATERIAL),
        themeMode = enumValue(sp.getString("theme", null), ThemeMode.SYSTEM),
        accentId = sp.getString("accent", "blue") ?: "blue",
        dynamicColor = sp.getBoolean("dynamic", false),
        shape = enumValue(sp.getString("shape", null), ButtonShapeOption.CIRCLE),
        grouping = sp.getBoolean("grouping", true),
        haptics = sp.getBoolean("haptics", true),
        sound = sp.getBoolean("sound", true),
        motion = enumValue(sp.getString("motion", null), MotionLevel.FULL),
        wallpaper = enumValue(sp.getString("wallpaper", null), WallpaperPreset.STYLE),
        wallpaperUri = sp.getString("wallpaperUri", null),
        entrance = enumValue(sp.getString("entrance", null), EntranceStyle.STYLE),
        entranceSpeed = enumValue(sp.getString("entranceSpeed", null), EntranceSpeed.NORMAL)
    )

    fun saveSettings(s: CalcSettings) {
        sp.edit()
            .putString("style", s.style.name)
            .putString("theme", s.themeMode.name)
            .putString("accent", s.accentId)
            .putBoolean("dynamic", s.dynamicColor)
            .putString("shape", s.shape.name)
            .putBoolean("grouping", s.grouping)
            .putBoolean("haptics", s.haptics)
            .putBoolean("sound", s.sound)
            .putString("motion", s.motion.name)
            .putString("wallpaper", s.wallpaper.name)
            .putString("wallpaperUri", s.wallpaperUri)
            .putString("entrance", s.entrance.name)
            .putString("entranceSpeed", s.entranceSpeed.name)
            .apply()
    }

    var memory: Double
        get() = sp.getFloat("memory", 0f).toDouble()
        set(value) {
            sp.edit().putFloat("memory", value.toFloat()).apply()
        }

    var memorySet: Boolean
        get() = sp.getBoolean("memorySet", false)
        set(value) {
            sp.edit().putBoolean("memorySet", value).apply()
        }

    fun loadHistory(): List<HistoryEntry> {
        val raw = sp.getString("history", null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            val list = ArrayList<HistoryEntry>(array.length())
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val expression = obj.optString("e", "")
                val result = obj.optString("r", "")
                if (expression.isNotEmpty() && result.isNotEmpty()) {
                    list.add(HistoryEntry(expression, result, obj.optLong("t", 0L)))
                }
            }
            list
        } catch (_: Throwable) {
            emptyList()
        }
    }

    fun saveHistory(history: List<HistoryEntry>) {
        val array = JSONArray()
        for (item in history.take(50)) {
            val obj = org.json.JSONObject()
            obj.put("e", item.expression)
            obj.put("r", item.resultRaw)
            obj.put("t", item.time)
            array.put(obj)
        }
        sp.edit().putString("history", array.toString()).apply()
    }
}
