package com.misbaha.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Stockage 100 % local (SharedPreferences privées de l'application). Aucun accès réseau. */
class Storage(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** Anciennes versions : la langue était mémorisée par l'écran des horaires de prière. */
    private fun legacyLang(): AppLang =
        AppLang.fromCode(
            appContext.getSharedPreferences("prayer_screen_prefs", Context.MODE_PRIVATE)
                .getString("lang", null)
        )

    fun load(): AppState =
        try {
            val text = prefs.getString(KEY, null)
            if (text == null) initialState() else parse(text)
        } catch (e: Exception) {
            // données illisibles : on repart de zéro plutôt que de planter au démarrage
            initialState()
        }

    fun save(state: AppState) {
        prefs.edit().putString(KEY, toJson(state)).apply()
    }

    fun clear() {
        prefs.edit().clear().apply()
    }

    private fun toJson(state: AppState): String {
        val root = JSONObject()
        root.put("v", 1)
        root.put("selected", state.selectedId)
        root.put("total", state.total)

        val arr = JSONArray()
        for (d in state.dhikrs) {
            val o = JSONObject()
            o.put("id", d.id)
            o.put("text", d.text)
            o.put("target", d.target)
            o.put("count", d.count)
            o.put("rounds", d.rounds)
            o.put("custom", d.custom)
            arr.put(o)
        }
        root.put("dhikrs", arr)
        root.put("favorites", JSONArray(state.favorites.toList()))

        val daily = JSONObject()
        for ((day, n) in state.daily) daily.put(day, n)
        root.put("daily", daily)

        val s = state.settings
        val so = JSONObject()
        so.put("haptics", s.haptics)
        so.put("completionVibration", s.completionVibration)
        so.put("volumeKeys", s.volumeKeys)
        so.put("keepScreenOn", s.keepScreenOn)
        so.put("arabicDigits", s.arabicDigits)
        so.put("theme", s.theme.name)
        so.put("clickSound", s.clickSound)
        so.put("autoAdvance", s.autoAdvance)
        so.put("hijriAdjust", s.hijriAdjust)
        so.put("lang", s.lang.code)
        so.put("use24h", s.use24h)
        so.put("beadType", s.beadType)
        so.put("beadTheme", s.beadTheme)
        so.put("vibrate100", s.vibrate100)
        root.put("settings", so)
        return root.toString()
    }

    private fun parse(text: String): AppState {
        val root = JSONObject(text)

        val saved = ArrayList<Dhikr>()
        val arr = root.optJSONArray("dhikrs") ?: JSONArray()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val target = o.optInt("target", 0).coerceIn(0, Logic.MAX_TARGET)
            var count = o.optInt("count", 0).coerceAtLeast(0)
            if (target > 0 && count > target) count = target
            saved.add(
                Dhikr(
                    id = o.getString("id"),
                    text = o.getString("text"),
                    target = target,
                    count = count,
                    rounds = o.optInt("rounds", 0).coerceAtLeast(0),
                    custom = o.optBoolean("custom", false),
                    group = if (o.optBoolean("custom", false)) "custom" else "tasbih"
                )
            )
        }
        // les أذكار prédéfinis existent toujours (même si une version future en ajoute) ;
        // leurs compteurs/cibles sauvegardés sont conservés
        val byId = saved.associateBy { it.id }
        val merged = Presets.list.map { p ->
            val s = byId[p.id]
            if (s == null) p else s.copy(text = p.text, custom = false, group = p.group, source = p.source, note = p.note)
        } + saved.filter { it.custom }

        val selectedRaw = root.optString("selected", "")
        val selected = if (merged.any { it.id == selectedRaw }) selectedRaw else merged.first().id

        val daily = HashMap<String, Int>()
        val dailyObj = root.optJSONObject("daily")
        if (dailyObj != null) {
            val keys = dailyObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val n = dailyObj.optInt(k, 0)
                if (n > 0) daily[k] = n
            }
        }

        val so = root.optJSONObject("settings")
        val defaults = Settings()
        val settings = if (so == null) {
            defaults.copy(lang = legacyLang())
        } else {
            Settings(
                haptics = so.optBoolean("haptics", defaults.haptics),
                completionVibration = so.optBoolean("completionVibration", defaults.completionVibration),
                volumeKeys = so.optBoolean("volumeKeys", defaults.volumeKeys),
                keepScreenOn = so.optBoolean("keepScreenOn", defaults.keepScreenOn),
                arabicDigits = so.optBoolean("arabicDigits", defaults.arabicDigits),
                clickSound = so.optBoolean("clickSound", defaults.clickSound),
                autoAdvance = so.optBoolean("autoAdvance", defaults.autoAdvance),
                hijriAdjust = so.optInt("hijriAdjust", defaults.hijriAdjust).coerceIn(-2, 2),
                use24h = so.optBoolean("use24h", defaults.use24h),
                beadType = so.optInt("beadType", 0).coerceIn(0, 3),
                beadTheme = so.optInt("beadTheme", 0),
                vibrate100 = so.optBoolean("vibrate100", false),
                lang = if (so.has("lang")) AppLang.fromCode(so.optString("lang", "")) else legacyLang(),
                theme = try {
                    ThemeMode.valueOf(so.optString("theme", ThemeMode.SYSTEM.name))
                } catch (e: IllegalArgumentException) {
                    ThemeMode.SYSTEM
                }
            )
        }

        val favArr = root.optJSONArray("favorites") ?: JSONArray()
        val ids = merged.map { it.id }.toSet()
        val favorites = (0 until favArr.length()).map { favArr.optString(it) }.filter { it in ids }.toSet()

        return AppState(
            favorites = favorites,
            dhikrs = merged,
            selectedId = selected,
            daily = daily,
            total = root.optLong("total", 0L).coerceAtLeast(0L),
            settings = settings
        )
    }

    private companion object {
        const val PREFS = "misbaha"
        const val KEY = "state"
    }
}
