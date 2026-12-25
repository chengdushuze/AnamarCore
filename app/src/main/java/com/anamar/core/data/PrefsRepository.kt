package com.anamar.core.data

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import org.json.JSONArray
import org.json.JSONObject

class PrefsRepository(private val context: Context) {
    private val prefs = context.getSharedPreferences("anamar_core_prefs", Context.MODE_PRIVATE)

    fun getAddedPackages(): List<String> {
        val raw = prefs.getString(KEY_ADDED_PACKAGES, null)
        if (raw == null) {
            val detected = detectInstalledGames().map { it.packageName }
            saveAddedPackages(detected)
            return detected
        }
        return try {
            val arr = JSONArray(raw)
            List(arr.length()) { arr.getString(it) }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveAddedPackages(packages: List<String>) {
        val arr = JSONArray()
        packages.distinct().forEach { arr.put(it) }
        prefs.edit().putString(KEY_ADDED_PACKAGES, arr.toString()).apply()
    }

    fun addGamePackage(packageName: String) {
        val current = getAddedPackages().toMutableList()
        if (!current.contains(packageName)) {
            current.add(0, packageName)
            saveAddedPackages(current)
        }
    }

    fun removeGamePackage(packageName: String) {
        val current = getAddedPackages().toMutableList()
        current.remove(packageName)
        saveAddedPackages(current)
    }

    fun getGameProfile(packageName: String): GameProfile {
        val raw = prefs.getString("profile_$packageName", null) ?: return GameProfile(packageName)
        return try {
            val obj = JSONObject(raw)
            GameProfile(
                packageName = packageName,
                gameMode = GameModeOption.entries.find { it.name == obj.optString("gameMode") }
                    ?: GameModeOption.STANDARD,
                downscalePercent = obj.optInt("downscalePercent", 100),
                fpsLimit = obj.optInt("fpsLimit", 0),
                lightTexture = LightTexturePreset.entries.find { it.name == obj.optString("lightTexture") }
                    ?: LightTexturePreset.OFF,
                customTextureScale = obj.optInt("customTextureScale", 70),
                useAngleDriver = obj.optBoolean("useAngleDriver", false),
                textureMipmapLevel = obj.optInt("textureMipmapLevel", 0),
                textureLodBias = obj.optDouble("textureLodBias", 0.0).toFloat(),
                textureFilterMode = obj.optString("textureFilterMode", "DEFAULT"),
                disablePostProcess = obj.optBoolean("disablePostProcess", false),
                forceLowShadow = obj.optBoolean("forceLowShadow", false),
                isCompiled = obj.optBoolean("isCompiled", false)
            )
        } catch (_: Exception) {
            GameProfile(packageName)
        }
    }

    fun saveGameProfile(profile: GameProfile) {
        val obj = JSONObject().apply {
            put("gameMode", profile.gameMode.name)
            put("downscalePercent", profile.downscalePercent)
            put("fpsLimit", profile.fpsLimit)
            put("lightTexture", profile.lightTexture.name)
            put("customTextureScale", profile.customTextureScale)
            put("useAngleDriver", profile.useAngleDriver)
            put("textureMipmapLevel", profile.textureMipmapLevel)
            put("textureLodBias", profile.textureLodBias.toDouble())
            put("textureFilterMode", profile.textureFilterMode)
            put("disablePostProcess", profile.disablePostProcess)
            put("forceLowShadow", profile.forceLowShadow)
            put("isCompiled", profile.isCompiled)
        }
        prefs.edit().putString("profile_${profile.packageName}", obj.toString()).apply()
    }

    fun recordGameLaunch(packageName: String) {
        prefs.edit()
            .putLong("last_played_$packageName", System.currentTimeMillis())
            .putString(KEY_LAST_GAME, packageName)
            .apply()
    }

    fun addPlayTimeMinutes(packageName: String, minutes: Int) {
        val cur = prefs.getInt("playtime_$packageName", 0)
        prefs.edit().putInt("playtime_$packageName", cur + minutes).apply()
    }

    fun getLoadedGames(): List<GameItem> {
        val pm = context.packageManager
        val monitor = com.anamar.core.engine.SystemMonitor(context)
        val added = getAddedPackages()
        val lastPkg = prefs.getString(KEY_LAST_GAME, null)
        return added.mapNotNull { pkg ->
            try {
                val appInfo = pm.getApplicationInfo(pkg, 0)
                val name = pm.getApplicationLabel(appInfo).toString()
                val realMinutes = monitor.getWeeklyPlayTimeMinutes(pkg)
                GameItem(
                    packageName = pkg,
                    name = name,
                    playTimeMinutes = if (realMinutes > 0) realMinutes else prefs.getInt("playtime_$pkg", 0),
                    lastPlayedMs = prefs.getLong("last_played_$pkg", 0L),
                    profile = getGameProfile(pkg)
                )
            } catch (_: PackageManager.NameNotFoundException) {
                null
            }
        }.sortedWith(compareByDescending<GameItem> { it.packageName == lastPkg }
            .thenByDescending { it.lastPlayedMs }
            .thenBy { it.name })
    }

    fun getAllLaunchableApps(): List<Pair<String, String>> {
        val pm = context.packageManager
        val intent = android.content.Intent(android.content.Intent.ACTION_MAIN).apply {
            addCategory(android.content.Intent.CATEGORY_LAUNCHER)
        }
        val infos = pm.queryIntentActivities(intent, 0)
        return infos.mapNotNull { ri ->
            val pkg = ri.activityInfo.packageName
            if (pkg == context.packageName) return@mapNotNull null
            val label = ri.loadLabel(pm).toString()
            pkg to label
        }.distinctBy { it.first }.sortedBy { it.second.lowercase() }
    }

    fun detectInstalledGames(): List<GameItem> {
        val pm = context.packageManager
        val apps = pm.getInstalledApplications(PackageManager.GET_META_DATA)
        return apps.filter { info ->
            if (info.packageName == context.packageName) return@filter false
            val isCategoryGame = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                info.category == ApplicationInfo.CATEGORY_GAME
            } else {
                @Suppress("DEPRECATION")
                (info.flags and ApplicationInfo.FLAG_IS_GAME) != 0
            }
            val pkgLower = info.packageName.lowercase()
            val matchesKnown = KNOWN_GAME_HINTS.any { pkgLower.contains(it) }
            isCategoryGame || matchesKnown
        }.map { info ->
            GameItem(
                packageName = info.packageName,
                name = pm.getApplicationLabel(info).toString(),
                profile = getGameProfile(info.packageName)
            )
        }.sortedBy { it.name.lowercase() }
    }

    fun getTweaksState(): TweaksState {
        return TweaksState(
            fpsMonitorEnabled = prefs.getBoolean("fps_monitor", false),
            hudShowFps = prefs.getBoolean("hud_show_fps", true),
            hudShowCpu = prefs.getBoolean("hud_show_cpu", true),
            hudShowTemp = prefs.getBoolean("hud_show_temp", true),
            hudShowRam = prefs.getBoolean("hud_show_ram", true),
            hudShowGraph = prefs.getBoolean("hud_show_graph", true),
            hudOpacity = prefs.getFloat("hud_opacity", 0.90f),
            crosshairEnabled = prefs.getBoolean("crosshair", false),
            crosshairStyle = CrosshairStyle.entries.find {
                it.name == prefs.getString("crosshair_style", CrosshairStyle.SCOPE.name)
            } ?: CrosshairStyle.SCOPE,
            crosshairSizeDp = prefs.getInt("crosshair_size", 24),
            crosshairThicknessPx = prefs.getInt("crosshair_thickness", 2),
            crosshairOpacity = prefs.getFloat("crosshair_opacity", 0.85f),
            crosshairOutline = prefs.getBoolean("crosshair_outline", true),
            crosshairColorHex = prefs.getLong("crosshair_color", 0xFFEF4444),
            inGamePanelEnabled = prefs.getBoolean("in_game_panel", true),
            panelStyle = PanelStyle.entries.find {
                it.name == prefs.getString("panel_style", PanelStyle.SIDE_RAIL.name)
            } ?: PanelStyle.SIDE_RAIL,
            panelColor1Hex = prefs.getLong("panel_color1", 0xFF00E5FF),
            panelColor2Hex = prefs.getLong("panel_color2", 0xFFA855F7),
            panelGlowEnabled = prefs.getBoolean("panel_glow", true),
            panelOpacity = prefs.getFloat("panel_opacity", 0.94f),
            panelQuickSliders = prefs.getBoolean("panel_quick_sliders", true),
            screenRecorderBitrateMbps = prefs.getInt("recorder_bitrate", 8),
            screenRecorderResolution = prefs.getString("recorder_res", "Auto") ?: "Auto",
            screenRecorderAudio = prefs.getString("recorder_audio", "No audio") ?: "No audio",
            touchSensitivityBoost = prefs.getBoolean("touch_sensitivity", false),
            sensPreset = prefs.getString("sens_preset", "MID") ?: "MID",
            sensHorizontal = prefs.getFloat("sens_h", 1.0f),
            sensVertical = prefs.getFloat("sens_v", 1.0f),
            sensBoost = prefs.getInt("sens_boost", 50),
            touchMappingEnabled = prefs.getBoolean("touch_mapping", false),
            touchMappingEditMode = prefs.getBoolean("touch_mapping_edit", false),
            zoneOpacity = prefs.getFloat("zone_opacity", 0.85f),
            zoneShowLabels = prefs.getBoolean("zone_show_labels", true),
            zoneShowOutlines = prefs.getBoolean("zone_show_outlines", true),
            animationSpeed = prefs.getFloat("animation_speed", 1.0f),
            networkFocus = prefs.getBoolean("network_focus", false),
            stopBackgroundScan = prefs.getBoolean("stop_bg_scan", false),
            refreshRateHz = prefs.getInt("refresh_rate", 0),
            smallestWidthDp = prefs.getInt("smallest_width", 0),
            turnOffVibration = prefs.getBoolean("turn_off_vibration", false),
            footstepBoost = FootstepBoostLevel.entries.find {
                it.name == prefs.getString("footstep_boost", FootstepBoostLevel.OFF.name)
            } ?: FootstepBoostLevel.OFF,
            fixedPerfMode = prefs.getBoolean("fixed_perf_mode", false),
            thermalOverride = prefs.getBoolean("thermal_override", false),
            focusModeHeadsUpOff = prefs.getBoolean("focus_mode_headsup_off", false),
            disableWindowBlurs = prefs.getBoolean("disable_window_blurs", false),
            globalResScalePercent = prefs.getInt("global_res_scale", 100),
            privateDnsOption = PrivateDnsOption.entries.find {
                it.name == prefs.getString("private_dns_opt", PrivateDnsOption.AUTO.name)
            } ?: PrivateDnsOption.AUTO,
            privateDnsCustomHost = prefs.getString("private_dns_custom", "") ?: "",
            samsungGosDisabled = prefs.getBoolean("samsung_gos_disabled", false),
            samsungRamPlusOff = prefs.getBoolean("samsung_ram_plus_off", false),
            samsungLoggingFrozen = prefs.getBoolean("samsung_logging_frozen", false),
            samsungSecurityFrozen = prefs.getBoolean("samsung_security_frozen", false),
            samsungBloatFrozen = prefs.getBoolean("samsung_bloat_frozen", false)
        )
    }

    fun saveTweaksState(state: TweaksState) {
        prefs.edit()
            .putBoolean("fps_monitor", state.fpsMonitorEnabled)
            .putBoolean("hud_show_fps", state.hudShowFps)
            .putBoolean("hud_show_cpu", state.hudShowCpu)
            .putBoolean("hud_show_temp", state.hudShowTemp)
            .putBoolean("hud_show_ram", state.hudShowRam)
            .putBoolean("hud_show_graph", state.hudShowGraph)
            .putFloat("hud_opacity", state.hudOpacity)
            .putBoolean("crosshair", state.crosshairEnabled)
            .putString("crosshair_style", state.crosshairStyle.name)
            .putInt("crosshair_size", state.crosshairSizeDp)
            .putInt("crosshair_thickness", state.crosshairThicknessPx)
            .putFloat("crosshair_opacity", state.crosshairOpacity)
            .putBoolean("crosshair_outline", state.crosshairOutline)
            .putLong("crosshair_color", state.crosshairColorHex)
            .putBoolean("in_game_panel", state.inGamePanelEnabled)
            .putString("panel_style", state.panelStyle.name)
            .putLong("panel_color1", state.panelColor1Hex)
            .putLong("panel_color2", state.panelColor2Hex)
            .putBoolean("panel_glow", state.panelGlowEnabled)
            .putFloat("panel_opacity", state.panelOpacity)
            .putBoolean("panel_quick_sliders", state.panelQuickSliders)
            .putInt("recorder_bitrate", state.screenRecorderBitrateMbps)
            .putString("recorder_res", state.screenRecorderResolution)
            .putString("recorder_audio", state.screenRecorderAudio)
            .putBoolean("touch_sensitivity", state.touchSensitivityBoost)
            .putString("sens_preset", state.sensPreset)
            .putFloat("sens_h", state.sensHorizontal)
            .putFloat("sens_v", state.sensVertical)
            .putInt("sens_boost", state.sensBoost)
            .putBoolean("touch_mapping", state.touchMappingEnabled)
            .putBoolean("touch_mapping_edit", state.touchMappingEditMode)
            .putFloat("zone_opacity", state.zoneOpacity)
            .putBoolean("zone_show_labels", state.zoneShowLabels)
            .putBoolean("zone_show_outlines", state.zoneShowOutlines)
            .putFloat("animation_speed", state.animationSpeed)
            .putBoolean("network_focus", state.networkFocus)
            .putBoolean("stop_bg_scan", state.stopBackgroundScan)
            .putInt("refresh_rate", state.refreshRateHz)
            .putInt("smallest_width", state.smallestWidthDp)
            .putBoolean("turn_off_vibration", state.turnOffVibration)
            .putString("footstep_boost", state.footstepBoost.name)
            .putBoolean("fixed_perf_mode", state.fixedPerfMode)
            .putBoolean("thermal_override", state.thermalOverride)
            .putBoolean("focus_mode_headsup_off", state.focusModeHeadsUpOff)
            .putBoolean("disable_window_blurs", state.disableWindowBlurs)
            .putInt("global_res_scale", state.globalResScalePercent)
            .putString("private_dns_opt", state.privateDnsOption.name)
            .putString("private_dns_custom", state.privateDnsCustomHost)
            .putBoolean("samsung_gos_disabled", state.samsungGosDisabled)
            .putBoolean("samsung_ram_plus_off", state.samsungRamPlusOff)
            .putBoolean("samsung_logging_frozen", state.samsungLoggingFrozen)
            .putBoolean("samsung_security_frozen", state.samsungSecurityFrozen)
            .putBoolean("samsung_bloat_frozen", state.samsungBloatFrozen)
            .apply()
    }

    fun isTutorialCompleted(): Boolean = prefs.getBoolean(KEY_TUTORIAL_DONE, false)

    fun setTutorialCompleted(done: Boolean) {
        prefs.edit().putBoolean(KEY_TUTORIAL_DONE, done).apply()
    }

    fun getLastGamePackage(): String? = prefs.getString(KEY_LAST_GAME, null)

    fun getTouchZones(packageName: String? = null): List<TouchZone> {
        val key = if (!packageName.isNullOrBlank()) "touch_zones_$packageName" else KEY_TOUCH_ZONES
        val raw = prefs.getString(key, null)
            ?: if (!packageName.isNullOrBlank()) prefs.getString(KEY_TOUCH_ZONES, null) else null
            ?: return DEFAULT_TOUCH_ZONES
        return try {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val obj = arr.getJSONObject(i)
                TouchZone(
                    id = obj.getString("id"),
                    label = obj.getString("label"),
                    xFraction = obj.optDouble("x", 0.5).toFloat().coerceIn(0.05f, 0.95f),
                    yFraction = obj.optDouble("y", 0.5).toFloat().coerceIn(0.05f, 0.95f),
                    sizeDp = obj.optInt("size", 56).coerceIn(36, 96),
                    keyCode = obj.optInt("keyCode", 0)
                )
            }
        } catch (_: Exception) {
            DEFAULT_TOUCH_ZONES
        }
    }

    fun saveTouchZones(zones: List<TouchZone>, packageName: String? = null) {
        val key = if (!packageName.isNullOrBlank()) "touch_zones_$packageName" else KEY_TOUCH_ZONES
        val arr = JSONArray()
        zones.forEach { z ->
            arr.put(
                JSONObject().apply {
                    put("id", z.id)
                    put("label", z.label)
                    put("x", z.xFraction.toDouble())
                    put("y", z.yFraction.toDouble())
                    put("size", z.sizeDp)
                    put("keyCode", z.keyCode)
                }
            )
        }
        prefs.edit().putString(key, arr.toString()).apply()
    }

    fun resetTouchZones(packageName: String? = null) {
        saveTouchZones(DEFAULT_TOUCH_ZONES, packageName)
    }

    fun getSelectedTouchMapGame(): String? = prefs.getString(KEY_TOUCH_MAP_GAME, null)

    fun setSelectedTouchMapGame(packageName: String?) {
        if (packageName.isNullOrBlank()) prefs.edit().remove(KEY_TOUCH_MAP_GAME).apply()
        else prefs.edit().putString(KEY_TOUCH_MAP_GAME, packageName).apply()
    }

    fun getSelectedLanguage(): String = prefs.getString(KEY_LANGUAGE, "system") ?: "system"

    fun setSelectedLanguage(code: String) {
        prefs.edit().putString(KEY_LANGUAGE, code).apply()
    }

    fun getFrozenPackages(): Set<String> {
        val raw = prefs.getString(KEY_FROZEN_PKGS, null) ?: return emptySet()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { arr.getString(it) }.toSet()
        } catch (_: Exception) {
            emptySet()
        }
    }

    fun saveFrozenPackages(pkgs: Set<String>) {
        val arr = JSONArray()
        pkgs.forEach { arr.put(it) }
        prefs.edit().putString(KEY_FROZEN_PKGS, arr.toString()).apply()
    }

    fun getTouchMacros(packageName: String? = null): List<TouchMacro> {
        val key = if (!packageName.isNullOrBlank()) "touch_macros_$packageName" else KEY_TOUCH_MACROS
        val raw = prefs.getString(key, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val obj = arr.getJSONObject(i)
                val sArr = obj.optJSONArray("steps") ?: JSONArray()
                val steps = List(sArr.length()) { j ->
                    val s = sArr.getJSONObject(j)
                    TouchMacroStep(
                        xFraction = s.optDouble("x", 0.5).toFloat(),
                        yFraction = s.optDouble("y", 0.5).toFloat(),
                        delayMs = s.optLong("delay", 80L).coerceIn(20L, 2000L)
                    )
                }
                TouchMacro(
                    id = obj.getString("id"),
                    name = obj.optString("name", "Macro"),
                    keyCode = obj.optInt("keyCode", 0),
                    steps = steps
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveTouchMacros(macros: List<TouchMacro>, packageName: String? = null) {
        val key = if (!packageName.isNullOrBlank()) "touch_macros_$packageName" else KEY_TOUCH_MACROS
        val arr = JSONArray()
        macros.forEach { m ->
            val sArr = JSONArray()
            m.steps.forEach { s ->
                sArr.put(JSONObject().apply {
                    put("x", s.xFraction.toDouble())
                    put("y", s.yFraction.toDouble())
                    put("delay", s.delayMs)
                })
            }
            arr.put(JSONObject().apply {
                put("id", m.id)
                put("name", m.name)
                put("keyCode", m.keyCode)
                put("steps", sArr)
            })
        }
        prefs.edit().putString(key, arr.toString()).apply()
    }

    fun getSessionSummaries(): List<GameSessionSummary> {
        val raw = prefs.getString(KEY_SESSIONS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                GameSessionSummary(
                    packageName = o.optString("pkg"),
                    gameName = o.optString("name"),
                    avgFps = o.optInt("avgFps", 0),
                    low1PercentFps = o.optInt("low1Fps", 0),
                    peakCpuTempC = o.optDouble("peakCpuTemp", 0.0).toFloat(),
                    peakBatteryTempC = o.optDouble("peakBatTemp", 0.0).toFloat(),
                    durationSec = o.optLong("durationSec", 0L),
                    timestampMs = o.optLong("ts", 0L)
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveSessionSummary(summary: GameSessionSummary) {
        val updated = (listOf(summary) + getSessionSummaries()).take(20)
        val arr = JSONArray()
        updated.forEach { s ->
            arr.put(JSONObject().apply {
                put("pkg", s.packageName)
                put("name", s.gameName)
                put("avgFps", s.avgFps)
                put("low1Fps", s.low1PercentFps)
                put("peakCpuTemp", s.peakCpuTempC.toDouble())
                put("peakBatTemp", s.peakBatteryTempC.toDouble())
                put("durationSec", s.durationSec)
                put("ts", s.timestampMs)
            })
        }
        prefs.edit().putString(KEY_SESSIONS, arr.toString()).apply()
    }

    companion object {
        private const val KEY_ADDED_PACKAGES = "added_packages"
        private const val KEY_LAST_GAME = "last_played_package"
        private const val KEY_TUTORIAL_DONE = "tutorial_v3_completed"
        private const val KEY_TOUCH_ZONES = "touch_zones_json"
        private const val KEY_TOUCH_MAP_GAME = "touch_map_selected_game"
        private const val KEY_LANGUAGE = "app_language_code"
        private const val KEY_FROZEN_PKGS = "frozen_packages_json"
        private const val KEY_TOUCH_MACROS = "touch_macros_json"
        private const val KEY_SESSIONS = "session_summaries_json"
        val DEFAULT_TOUCH_ZONES = listOf(
            TouchZone("fire", "FIRE", 0.82f, 0.72f, 64),
            TouchZone("aim", "AIM", 0.86f, 0.48f, 52),
            TouchZone("move", "MOVE", 0.16f, 0.74f, 68),
            TouchZone("scope", "SCOPE", 0.72f, 0.54f, 48)
        )
        private val KNOWN_GAME_HINTS = listOf(
            "freefire", "pubg", "ig.pubg", "codm", "activision.callofduty",
            "mobile.legends", "mihoyo", "genshin", "roblox", "mojang.minecraft",
            "supercell", "brawlstars", "clash", "gameloft", "asphalt", "ea.gp",
            "konami", "tencent", "garena", "netease", "epicgames", "unity"
        )
    }
}
