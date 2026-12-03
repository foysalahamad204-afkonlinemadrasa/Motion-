package com.example.engine

import android.graphics.RectF
import com.example.i18n.BnStrings
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

data class Project(
    val version: Int = 1,
    val meta: ProjectMeta = ProjectMeta(),
    val scenes: List<Scene> = emptyList(),
    val audio: List<AudioClip> = emptyList()
) {
    val totalDuration: Float
        get() = scenes.sumOf { it.duration.toDouble() }.toFloat().coerceAtLeast(1f)
}

data class ProjectMeta(
    val title: String = "আমার ইন্ট্রো",
    val width: Int = 1080,
    val height: Int = 1920,
    val fps: Int = 30,
    val background: String = "#08121E"
)

data class Scene(
    val id: String,
    val name: String,
    val duration: Float = 5f,
    val background: Fill = Fill.Gradient(
        kind = "linear",
        angle = 135f,
        stops = listOf("#06101E" to 0f, "#0D2B3E" to 0.55f, "#071422" to 1f)
    ),
    val transition: TransitionConfig? = null,
    val layers: List<SceneLayer> = emptyList()
)

sealed class Fill {
    data class Solid(val color: String) : Fill()
    data class Gradient(
        val kind: String = "linear", // linear | radial
        val angle: Float = 135f,
        val stops: List<Pair<String, Float>> = listOf("#071526" to 0f, "#0E344A" to 1f)
    ) : Fill()
    data class Pattern(
        val name: String = "grid", // grid | dots | lines | noise | waves | aurora | mesh | bokeh | stripes | radial | geometric | grain
        val color: String = "#25F4EE",
        val baseColor: String = "#081018",
        val size: Float = 48f,
        val opacity: Float = 0.25f
    ) : Fill()
}

data class TransitionConfig(
    val type: String = "fade",
    val duration: Float = 0.4f,
    val ease: String = "easeInOut"
)

data class ShadowConfig(
    val color: String = "#99000000",
    val blur: Float = 16f,
    val x: Float = 0f,
    val y: Float = 6f
)

data class GlowConfig(
    val color: String = "#25F4EE",
    val blur: Float = 24f
)

data class AnimConfig(
    val preset: String = "popIn",
    val at: Float = 0f,
    val duration: Float = 0.6f,
    val ease: String = "easeOutBack",
    val from: Float? = null,
    val to: Float? = null,
    val stagger: Float = 0.08f
)

data class KeyframePoint(
    val time: Float,
    val value: String,
    val ease: String = "easeInOut"
)

data class AudioClip(
    val id: String = "sfx-1",
    val src: String = "sfx:whoosh", // sfx:whoosh | music:calm | assetId
    val name: String = "whoosh",
    val start: Float = 0f,
    val duration: Float = 1.6f,
    val volume: Float = 0.8f
)

data class SceneLayer(
    val id: String,
    val name: String = id,
    val type: String = "text", // text | shape | path | image | icon | counter | chart | codeblock | particles | group
    val x: Float = 540f,
    val y: Float = 960f,
    val anchor: String = "center",
    val rotation: Float = 0f,
    val scaleX: Float = 1f,
    val scaleY: Float = 1f,
    val opacity: Float = 1f,
    val blend: String = "normal",
    val start: Float = 0f,
    val end: Float = 5f,
    val shadow: ShadowConfig? = null,
    val glow: GlowConfig? = null,
    val blur: Float = 0f,
    val anim: List<AnimConfig> = emptyList(),
    val keys: Map<String, List<KeyframePoint>> = emptyMap(),
    val locked: Boolean = false,
    val hidden: Boolean = false,

    // Text / Counter props
    val text: String = "",
    val font: String = "Hind Siliguri",
    val size: Float = 96f,
    val weight: Int = 700,
    val color: String = "#FFFFFF",
    val align: String = "center", // left | center | right
    val maxWidth: Float = 900f,
    val lineHeight: Float = 1.4f,
    val strokeColor: String? = null,
    val strokeWidth: Float = 0f,
    val bgPillColor: String? = null,
    val effect: String = "none", // none | typewriter | wordByWord | charByChar | glitch | neon | outline | highlighter | karaoke

    // Shape / Path / Image / Icon props
    val shape: String = "rect", // rect | roundedCard | circle | ellipse | polygon | star | line | arrow | ring | blob | speechBubble | waveDivider | badge | ribbon
    val width: Float = 240f,
    val height: Float = 240f,
    val radius: Float = 44f,
    val fill: String = "#25F4EE",
    val dash: Float = 0f,
    val pathData: String = "",
    val drawOn: Float = 1f,
    val iconName: String = "zap",
    val iconColor: String = "#000000",
    val assetUri: String = "",
    val fit: String = "cover",

    // Counter props
    val counterFrom: Float = 0f,
    val counterTo: Float = 100f,
    val counterFormat: String = "bn-digits", // bn-digits | en-digits | currency | percent
    val decimals: Int = 0,

    // Chart props
    val chartKind: String = "bar", // bar | line | pie | donut | progress
    val chartData: List<Pair<String, Float>> = listOf("জানু" to 45f, "ফেব্রু" to 72f, "মার্চ" to 94f),
    val chartPalette: List<String> = listOf("#25F4EE", "#FF5C8A", "#6D6DFF", "#FFB020"),

    // Codeblock props
    val codeLanguage: String = "json",
    val codeTheme: String = "dark",

    // Particles props
    val particlePreset: String = "sparks", // confetti | sparks | snow | bubbles | stars | rain | dust
    val particleCount: Int = 32,
    val particleColors: List<String> = listOf("#25F4EE", "#FF5C8A", "#FFFFFF"),
    val particleSeed: Int = 42,

    // Group children
    val children: List<SceneLayer> = emptyList()
)

data class LayerBounds(
    val layerId: String,
    val rect: RectF
)

sealed class ParseResult {
    data class Success(
        val project: Project,
        val lineMap: Map<String, IntRange>
    ) : ParseResult()

    data class Error(
        val line: Int,
        val messageBn: String
    ) : ParseResult()
}

object SceneJsonParser {

    /**
     * Lenient JSON5 cleaner: strips single-line // comments, block comments,
     * and trailing commas before } or ] while preserving strings and line count.
     */
    fun cleanJson5(raw: String): String {
        val sb = StringBuilder(raw.length)
        var i = 0
        var inString = false
        var stringQuote = '"'
        while (i < raw.length) {
            val c = raw[i]
            if (inString) {
                sb.append(c)
                if (c == '\\' && i + 1 < raw.length) {
                    sb.append(raw[i + 1])
                    i += 2
                    continue
                } else if (c == stringQuote) {
                    inString = false
                }
                i++
            } else {
                if (c == '"' || c == '\'') {
                    inString = true
                    stringQuote = c
                    sb.append('"')
                    i++
                } else if (c == '/' && i + 1 < raw.length && raw[i + 1] == '/') {
                    // Skip until newline
                    i += 2
                    while (i < raw.length && raw[i] != '\n') i++
                } else if (c == '/' && i + 1 < raw.length && raw[i + 1] == '*') {
                    i += 2
                    while (i + 1 < raw.length && !(raw[i] == '*' && raw[i + 1] == '/')) {
                        if (raw[i] == '\n') sb.append('\n')
                        i++
                    }
                    i += 2
                } else {
                    sb.append(c)
                    i++
                }
            }
        }
        // Remove trailing commas before } or ]
        return sb.toString().replace(Regex(",(\\s*[}\\]])"), "$1")
    }

    fun parseAndValidate(rawJson: String): ParseResult {
        if (rawJson.isBlank()) {
            return ParseResult.Error(1, "কোড ফাঁকা রাখা যাবে না। বৈধ JSON কোড দিন।")
        }
        val cleaned = cleanJson5(rawJson)
        val root = try {
            JSONObject(cleaned)
        } catch (e: JSONException) {
            val line = estimateErrorLine(cleaned, e.message ?: "")
            return ParseResult.Error(
                line = line,
                messageBn = "${BnStrings.CODE_INVALID_PREFIX}${BnStrings.toBnDigits(line)}): JSON সিনট্যাক্স সঠিক নয় — ব্র্যাকেট বা কমা যাচাই করুন।"
            )
        }

        return try {
            val version = root.optInt("version", 1)
            val metaObj = root.optJSONObject("meta") ?: JSONObject()
            val width = metaObj.optInt("width", 1080).coerceIn(240, 3840)
            val height = metaObj.optInt("height", 1920).coerceIn(240, 3840)
            val fpsRaw = metaObj.optInt("fps", 30)
            val fps = if (fpsRaw in listOf(24, 30, 60)) fpsRaw else 30
            val meta = ProjectMeta(
                title = metaObj.optString("title", "আমার ইন্ট্রো"),
                width = width,
                height = height,
                fps = fps,
                background = metaObj.optString("background", "#08121E")
            )

            val scenesArr = root.optJSONArray("scenes")
                ?: return ParseResult.Error(1, "কোডে 'scenes' তালিকা পাওয়া যায়নি।")
            if (scenesArr.length() == 0) {
                return ParseResult.Error(1, "কমপক্ষে একটি দৃশ্য (scene) থাকতে হবে।")
            }

            val scenes = mutableListOf<Scene>()
            for (sIdx in 0 until scenesArr.length()) {
                val sObj = scenesArr.optJSONObject(sIdx)
                    ?: return ParseResult.Error(sIdx + 1, "দৃশ্য #${BnStrings.toBnDigits(sIdx + 1)} সঠিক অবজেক্ট নয়।")
                val sceneId = sObj.optString("id", "scene-${sIdx + 1}")
                val sceneName = sObj.optString("name", "দৃশ্য ${BnStrings.toBnDigits(sIdx + 1)}")
                val duration = sObj.optDouble("duration", 5.0).toFloat().coerceIn(0.5f, 120f)
                val bgFill = parseFill(sObj.optJSONObject("background"), meta.background)
                val transitionObj = sObj.optJSONObject("transition")
                val transition = transitionObj?.let {
                    TransitionConfig(
                        type = it.optString("type", "fade"),
                        duration = it.optDouble("duration", 0.4).toFloat(),
                        ease = it.optString("ease", "easeInOut")
                    )
                }

                val layersArr = sObj.optJSONArray("layers") ?: JSONArray()
                val layers = mutableListOf<SceneLayer>()
                for (lIdx in 0 until layersArr.length()) {
                    val lObj = layersArr.optJSONObject(lIdx) ?: continue
                    layers.add(parseLayer(lObj, duration, lIdx))
                }
                scenes.add(
                    Scene(
                        id = sceneId,
                        name = sceneName,
                        duration = duration,
                        background = bgFill,
                        transition = transition,
                        layers = layers
                    )
                )
            }

            val audioArr = root.optJSONArray("audio") ?: JSONArray()
            val audioClips = mutableListOf<AudioClip>()
            for (aIdx in 0 until audioArr.length()) {
                val aObj = audioArr.optJSONObject(aIdx) ?: continue
                val src = aObj.optString("src", "sfx:whoosh")
                audioClips.add(
                    AudioClip(
                        id = aObj.optString("id", "audio-${aIdx + 1}"),
                        src = src,
                        name = aObj.optString("name", src.substringAfter(":")),
                        start = aObj.optDouble("start", 0.0).toFloat().coerceAtLeast(0f),
                        duration = aObj.optDouble("duration", 1.5).toFloat().coerceAtLeast(0.2f),
                        volume = aObj.optDouble("volume", 0.8).toFloat().coerceIn(0f, 1f)
                    )
                )
            }

            val project = Project(
                version = version,
                meta = meta,
                scenes = scenes,
                audio = audioClips
            )
            ParseResult.Success(project, computeLayerLineRanges(rawJson))
        } catch (e: Exception) {
            ParseResult.Error(1, "কোড যাচাই ব্যর্থ হয়েছে: ${e.localizedMessage ?: "অজানা ত্রুটি"}")
        }
    }

    private fun parseFill(obj: JSONObject?, defaultColor: String): Fill {
        if (obj == null) return Fill.Solid(defaultColor)
        return when (obj.optString("type", "solid")) {
            "gradient" -> {
                val stopsArr = obj.optJSONArray("stops")
                val stops = mutableListOf<Pair<String, Float>>()
                if (stopsArr != null) {
                    for (i in 0 until stopsArr.length()) {
                        val item = stopsArr.optJSONArray(i)
                        if (item != null && item.length() >= 2) {
                            stops.add(item.optString(0, "#08121E") to item.optDouble(1, i.toDouble()).toFloat())
                        }
                    }
                }
                if (stops.size < 2) {
                    stops.clear()
                    stops.add("#071526" to 0f)
                    stops.add("#123C52" to 1f)
                }
                Fill.Gradient(
                    kind = obj.optString("kind", "linear"),
                    angle = obj.optDouble("angle", 135.0).toFloat(),
                    stops = stops
                )
            }
            "pattern" -> Fill.Pattern(
                name = obj.optString("name", "grid"),
                color = obj.optString("color", "#25F4EE"),
                baseColor = obj.optString("baseColor", defaultColor),
                size = obj.optDouble("size", 48.0).toFloat(),
                opacity = obj.optDouble("opacity", 0.22).toFloat()
            )
            else -> Fill.Solid(obj.optString("color", defaultColor))
        }
    }

    private fun parseLayer(obj: JSONObject, sceneDuration: Float, index: Int): SceneLayer {
        val id = obj.optString("id", "layer-${index + 1}").ifBlank { "layer-${index + 1}" }
        val type = obj.optString("type", if (obj.has("text")) "text" else "shape")
        val animArr = obj.optJSONArray("anim")
        val anims = mutableListOf<AnimConfig>()
        if (animArr != null) {
            for (i in 0 until animArr.length()) {
                val a = animArr.optJSONObject(i) ?: continue
                anims.add(
                    AnimConfig(
                        preset = a.optString("preset", "popIn"),
                        at = a.optDouble("at", 0.0).toFloat(),
                        duration = a.optDouble("duration", 0.6).toFloat().coerceAtLeast(0.05f),
                        ease = a.optString("ease", "easeOutBack"),
                        from = if (a.has("from")) a.optDouble("from").toFloat() else null,
                        to = if (a.has("to")) a.optDouble("to").toFloat() else null,
                        stagger = a.optDouble("stagger", 0.08).toFloat()
                    )
                )
            }
        }

        val shadowObj = obj.optJSONObject("shadow")
        val shadow = shadowObj?.let {
            ShadowConfig(
                color = it.optString("color", "#88000000"),
                blur = it.optDouble("blur", 14.0).toFloat(),
                x = it.optDouble("x", 0.0).toFloat(),
                y = it.optDouble("y", 6.0).toFloat()
            )
        }

        val glowObj = obj.optJSONObject("glow")
        val glow = glowObj?.let {
            GlowConfig(
                color = it.optString("color", "#25F4EE"),
                blur = it.optDouble("blur", 24.0).toFloat()
            )
        }

        val keysObj = obj.optJSONObject("keys")
        val keysMap = mutableMapOf<String, List<KeyframePoint>>()
        if (keysObj != null) {
            val names = keysObj.keys()
            while (names.hasNext()) {
                val prop = names.next()
                val kArr = keysObj.optJSONArray(prop) ?: continue
                val pts = mutableListOf<KeyframePoint>()
                for (i in 0 until kArr.length()) {
                    val tuple = kArr.optJSONArray(i) ?: continue
                    if (tuple.length() >= 2) {
                        pts.add(
                            KeyframePoint(
                                time = tuple.optDouble(0, 0.0).toFloat(),
                                value = tuple.optString(1, "0"),
                                ease = tuple.optString(2, "easeInOut")
                            )
                        )
                    }
                }
                if (pts.isNotEmpty()) keysMap[prop] = pts
            }
        }

        val chartDataArr = obj.optJSONArray("data")
        val chartData = mutableListOf<Pair<String, Float>>()
        if (chartDataArr != null) {
            for (i in 0 until chartDataArr.length()) {
                val item = chartDataArr.optJSONObject(i)
                if (item != null) {
                    chartData.add(
                        item.optString("label", "${i + 1}") to item.optDouble("value", 50.0).toFloat()
                    )
                } else {
                    val num = chartDataArr.optDouble(i, Double.NaN)
                    if (!num.isNaN()) {
                        chartData.add(BnStrings.toBnDigits(i + 1) to num.toFloat())
                    }
                }
            }
        }

        val childrenArr = obj.optJSONArray("children")
        val children = mutableListOf<SceneLayer>()
        if (childrenArr != null) {
            for (i in 0 until childrenArr.length()) {
                val cObj = childrenArr.optJSONObject(i) ?: continue
                children.add(parseLayer(cObj, sceneDuration, i))
            }
        }

        val pColorsArr = obj.optJSONArray("colors")
        val pColors = mutableListOf<String>()
        if (pColorsArr != null) {
            for (i in 0 until pColorsArr.length()) {
                pColors.add(pColorsArr.optString(i, "#25F4EE"))
            }
        }
        if (pColors.isEmpty()) {
            pColors.addAll(listOf("#25F4EE", "#FF5C8A", "#FFFFFF"))
        }

        return SceneLayer(
            id = id,
            name = obj.optString("name", id),
            type = type,
            x = obj.optDouble("x", 540.0).toFloat(),
            y = obj.optDouble("y", 960.0).toFloat(),
            anchor = obj.optString("anchor", "center"),
            rotation = obj.optDouble("rotation", 0.0).toFloat(),
            scaleX = obj.optDouble("scaleX", 1.0).toFloat(),
            scaleY = obj.optDouble("scaleY", 1.0).toFloat(),
            opacity = obj.optDouble("opacity", 1.0).toFloat().coerceIn(0f, 1f),
            blend = obj.optString("blend", "normal"),
            start = obj.optDouble("start", 0.0).toFloat().coerceAtLeast(0f),
            end = obj.optDouble("end", sceneDuration.toDouble()).toFloat().coerceAtMost(sceneDuration),
            shadow = shadow,
            glow = glow,
            blur = obj.optDouble("blur", 0.0).toFloat(),
            anim = anims,
            keys = keysMap,
            locked = obj.optBoolean("locked", false),
            hidden = obj.optBoolean("hidden", false),
            text = obj.optString("text", if (type == "text") "স্বাগতম" else ""),
            font = obj.optString("font", "Hind Siliguri"),
            size = obj.optDouble("size", if (type == "icon") 88.0 else 96.0).toFloat(),
            weight = obj.optInt("weight", 700),
            color = obj.optString("color", "#FFFFFF"),
            align = obj.optString("align", "center"),
            maxWidth = obj.optDouble("maxWidth", 900.0).toFloat(),
            lineHeight = obj.optDouble("lineHeight", 1.4).toFloat(),
            strokeColor = if (obj.has("strokeColor")) obj.optString("strokeColor") else null,
            strokeWidth = obj.optDouble("strokeWidth", 0.0).toFloat(),
            bgPillColor = if (obj.has("bgPillColor")) obj.optString("bgPillColor") else null,
            effect = obj.optString("effect", "none"),
            shape = obj.optString("shape", "roundedCard"),
            width = obj.optDouble("width", 220.0).toFloat(),
            height = obj.optDouble("height", 220.0).toFloat(),
            radius = obj.optDouble("radius", 48.0).toFloat(),
            fill = obj.optString("fill", "#25F4EE"),
            dash = obj.optDouble("dash", 0.0).toFloat(),
            pathData = obj.optString("d", ""),
            drawOn = obj.optDouble("drawOn", 1.0).toFloat(),
            iconName = obj.optString("iconName", obj.optString("icon", "zap")),
            iconColor = obj.optString("iconColor", "#000000"),
            assetUri = obj.optString("src", ""),
            fit = obj.optString("fit", "cover"),
            counterFrom = obj.optDouble("from", 0.0).toFloat(),
            counterTo = obj.optDouble("to", 100.0).toFloat(),
            counterFormat = obj.optString("format", "bn-digits"),
            decimals = obj.optInt("decimals", 0),
            chartKind = obj.optString("kind", "bar"),
            chartData = if (chartData.isNotEmpty()) chartData else listOf("ক" to 45f, "খ" to 78f, "গ" to 95f),
            codeLanguage = obj.optString("language", "json"),
            codeTheme = obj.optString("theme", "dark"),
            particlePreset = obj.optString("preset", "sparks"),
            particleCount = obj.optInt("count", 28),
            particleColors = pColors,
            particleSeed = obj.optInt("seed", 42),
            children = children
        )
    }

    private fun estimateErrorLine(text: String, message: String): Int {
        val charRegex = Regex("character (\\d+)")
        val match = charRegex.find(message)
        if (match != null) {
            val charIdx = match.groupValues[1].toIntOrNull() ?: 0
            return text.take(charIdx.coerceAtMost(text.length)).count { it == '\n' } + 1
        }
        return 1
    }

    /**
     * Serializes Project to deterministic 2-space indented JSON
     * and returns both the formatted string and the line ranges for every layer id.
     */
    fun serialize(project: Project): Pair<String, Map<String, IntRange>> {
        val root = JSONObject()
        root.put("version", project.version)

        val metaObj = JSONObject()
        metaObj.put("title", project.meta.title)
        metaObj.put("width", project.meta.width)
        metaObj.put("height", project.meta.height)
        metaObj.put("fps", project.meta.fps)
        metaObj.put("background", project.meta.background)
        root.put("meta", metaObj)

        val scenesArr = JSONArray()
        for (scene in project.scenes) {
            val sObj = JSONObject()
            sObj.put("id", scene.id)
            sObj.put("name", scene.name)
            sObj.put("duration", roundFloat(scene.duration))
            sObj.put("background", serializeFill(scene.background))
            scene.transition?.let { t ->
                val tObj = JSONObject()
                tObj.put("type", t.type)
                tObj.put("duration", roundFloat(t.duration))
                tObj.put("ease", t.ease)
                sObj.put("transition", tObj)
            }
            val layersArr = JSONArray()
            for (layer in scene.layers) {
                layersArr.put(serializeLayer(layer))
            }
            sObj.put("layers", layersArr)
            scenesArr.put(sObj)
        }
        root.put("scenes", scenesArr)

        if (project.audio.isNotEmpty()) {
            val audioArr = JSONArray()
            for (clip in project.audio) {
                val aObj = JSONObject()
                aObj.put("id", clip.id)
                aObj.put("src", clip.src)
                aObj.put("name", clip.name)
                aObj.put("start", roundFloat(clip.start))
                aObj.put("duration", roundFloat(clip.duration))
                aObj.put("volume", roundFloat(clip.volume))
                audioArr.put(aObj)
            }
            root.put("audio", audioArr)
        }

        val formatted = root.toString(2)
        return formatted to computeLayerLineRanges(formatted)
    }

    private fun serializeFill(fill: Fill): JSONObject {
        val obj = JSONObject()
        when (fill) {
            is Fill.Solid -> {
                obj.put("type", "solid")
                obj.put("color", fill.color)
            }
            is Fill.Gradient -> {
                obj.put("type", "gradient")
                obj.put("kind", fill.kind)
                obj.put("angle", roundFloat(fill.angle))
                val stopsArr = JSONArray()
                for ((c, p) in fill.stops) {
                    val pair = JSONArray()
                    pair.put(c)
                    pair.put(roundFloat(p))
                    stopsArr.put(pair)
                }
                obj.put("stops", stopsArr)
            }
            is Fill.Pattern -> {
                obj.put("type", "pattern")
                obj.put("name", fill.name)
                obj.put("color", fill.color)
                obj.put("baseColor", fill.baseColor)
                obj.put("size", roundFloat(fill.size))
                obj.put("opacity", roundFloat(fill.opacity))
            }
        }
        return obj
    }

    private fun serializeLayer(layer: SceneLayer): JSONObject {
        val obj = JSONObject()
        obj.put("id", layer.id)
        obj.put("name", layer.name)
        obj.put("type", layer.type)
        obj.put("x", roundFloat(layer.x))
        obj.put("y", roundFloat(layer.y))
        if (layer.rotation != 0f) obj.put("rotation", roundFloat(layer.rotation))
        if (layer.scaleX != 1f) obj.put("scaleX", roundFloat(layer.scaleX))
        if (layer.scaleY != 1f) obj.put("scaleY", roundFloat(layer.scaleY))
        if (layer.opacity != 1f) obj.put("opacity", roundFloat(layer.opacity))
        obj.put("start", roundFloat(layer.start))
        obj.put("end", roundFloat(layer.end))

        when (layer.type) {
            "text", "codeblock" -> {
                obj.put("text", layer.text)
                obj.put("font", layer.font)
                obj.put("size", roundFloat(layer.size))
                obj.put("weight", layer.weight)
                obj.put("color", layer.color)
                obj.put("align", layer.align)
                obj.put("maxWidth", roundFloat(layer.maxWidth))
                obj.put("lineHeight", roundFloat(layer.lineHeight))
                if (layer.effect != "none") obj.put("effect", layer.effect)
                layer.bgPillColor?.let { obj.put("bgPillColor", it) }
                layer.strokeColor?.let {
                    obj.put("strokeColor", it)
                    obj.put("strokeWidth", roundFloat(layer.strokeWidth))
                }
            }
            "shape" -> {
                obj.put("shape", layer.shape)
                obj.put("width", roundFloat(layer.width))
                obj.put("height", roundFloat(layer.height))
                obj.put("radius", roundFloat(layer.radius))
                obj.put("fill", layer.fill)
                layer.strokeColor?.let {
                    obj.put("strokeColor", it)
                    obj.put("strokeWidth", roundFloat(layer.strokeWidth))
                }
            }
            "icon" -> {
                obj.put("iconName", layer.iconName)
                obj.put("size", roundFloat(layer.size))
                obj.put("fill", layer.fill)
                obj.put("iconColor", layer.iconColor)
                obj.put("width", roundFloat(layer.width))
                obj.put("height", roundFloat(layer.height))
                obj.put("radius", roundFloat(layer.radius))
            }
            "counter" -> {
                obj.put("from", roundFloat(layer.counterFrom))
                obj.put("to", roundFloat(layer.counterTo))
                obj.put("format", layer.counterFormat)
                obj.put("font", layer.font)
                obj.put("size", roundFloat(layer.size))
                obj.put("color", layer.color)
            }
            "chart" -> {
                obj.put("kind", layer.chartKind)
                obj.put("width", roundFloat(layer.width))
                obj.put("height", roundFloat(layer.height))
                val dArr = JSONArray()
                for ((label, v) in layer.chartData) {
                    val item = JSONObject()
                    item.put("label", label)
                    item.put("value", roundFloat(v))
                    dArr.put(item)
                }
                obj.put("data", dArr)
            }
            "particles" -> {
                obj.put("preset", layer.particlePreset)
                obj.put("count", layer.particleCount)
                obj.put("seed", layer.particleSeed)
                val cArr = JSONArray()
                layer.particleColors.forEach { cArr.put(it) }
                obj.put("colors", cArr)
            }
            "path" -> {
                obj.put("d", layer.pathData)
                obj.put("fill", layer.fill)
                obj.put("drawOn", roundFloat(layer.drawOn))
            }
            "image" -> {
                obj.put("src", layer.assetUri)
                obj.put("width", roundFloat(layer.width))
                obj.put("height", roundFloat(layer.height))
                obj.put("radius", roundFloat(layer.radius))
                obj.put("fit", layer.fit)
            }
        }

        layer.shadow?.let { s ->
            val sObj = JSONObject()
            sObj.put("color", s.color)
            sObj.put("blur", roundFloat(s.blur))
            sObj.put("x", roundFloat(s.x))
            sObj.put("y", roundFloat(s.y))
            obj.put("shadow", sObj)
        }

        layer.glow?.let { g ->
            val gObj = JSONObject()
            gObj.put("color", g.color)
            gObj.put("blur", roundFloat(g.blur))
            obj.put("glow", gObj)
        }

        if (layer.anim.isNotEmpty()) {
            val animArr = JSONArray()
            for (a in layer.anim) {
                val aObj = JSONObject()
                aObj.put("preset", a.preset)
                aObj.put("at", roundFloat(a.at))
                aObj.put("duration", roundFloat(a.duration))
                aObj.put("ease", a.ease)
                animArr.put(aObj)
            }
            obj.put("anim", animArr)
        }

        if (layer.locked) obj.put("locked", true)
        if (layer.hidden) obj.put("hidden", true)
        return obj
    }

    private fun roundFloat(v: Float): Number {
        val intVal = v.toInt()
        return if (kotlin.math.abs(v - intVal) < 0.001f) intVal else (kotlin.math.round(v * 100f) / 100.0)
    }

    fun computeLayerLineRanges(jsonText: String): Map<String, IntRange> {
        val lines = jsonText.lines()
        val result = mutableMapOf<String, IntRange>()
        val idRegex = Regex("\"id\"\\s*:\\s*\"([^\"]+)\"")

        for (i in lines.indices) {
            val match = idRegex.find(lines[i]) ?: continue
            val id = match.groupValues[1]
            // Find enclosing '{' on or just above line i
            var startLine = i
            while (startLine > 0 && !lines[startLine].contains("{")) {
                startLine--
            }
            // Walk forward counting brace balance
            var depth = 0
            var endLine = i
            for (j in startLine until lines.size) {
                for (ch in lines[j]) {
                    if (ch == '{') depth++
                    else if (ch == '}') depth--
                }
                if (depth <= 0 && j >= i) {
                    endLine = j
                    break
                }
            }
            result[id] = (startLine + 1)..(endLine + 1) // 1-indexed line range
        }
        return result
    }

    fun findLayerIdAtLine(lineMap: Map<String, IntRange>, oneBasedLine: Int): String? {
        return lineMap.entries
            .filter { oneBasedLine in it.value }
            .minByOrNull { it.value.last - it.value.first }
            ?.key
    }
}
