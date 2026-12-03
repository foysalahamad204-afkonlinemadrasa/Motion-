package com.example.engine

data class ColorPalettePreset(
    val name: String,
    val nameBn: String,
    val colors: List<String> // background, primary, accent, text, muted
)

data class IconAssetItem(
    val id: String,
    val labelBn: String,
    val categoryBn: String
)

data class ShapeAssetItem(
    val id: String,
    val labelBn: String
)

data class TemplatePreset(
    val id: String,
    val titleBn: String,
    val categoryBn: String,
    val ratioLabelBn: String,
    val project: Project
)

data class VideoSizePreset(
    val ratioCode: String,       // "৯:১৬" | "১৬:৯" | "১:১" | "৪:৫" | "৪:৩" | "২১:৯"
    val titleBn: String,         // e.g. "টিকটক, রিলস ও শর্টস"
    val platformHintBn: String,  // e.g. "TikTok • Reels • YouTube Shorts"
    val width: Int,
    val height: Int
)

object BuiltInAssets {

    val videoSizePresets: List<VideoSizePreset> = listOf(
        VideoSizePreset(
            ratioCode = "৯:১৬",
            titleBn = "টিকটক, রিলস ও শর্টস (৯:১৬)",
            platformHintBn = "ফোন ভার্টিক্যাল • ১০৮০ × ১৯২০ px",
            width = 1080,
            height = 1920
        ),
        VideoSizePreset(
            ratioCode = "১৬:৯",
            titleBn = "ইউটিউব ও ল্যান্ডস্কেপ ভিডিও (১৬:৯)",
            platformHintBn = "ইউটিউব, টিভি ও পিসি • ১৯২০ × ১০৮০ px",
            width = 1920,
            height = 1080
        ),
        VideoSizePreset(
            ratioCode = "১:১",
            titleBn = "সোশ্যাল মিডিয়া স্কয়ার পোস্ট (১:১)",
            platformHintBn = "ফেসবুক ও ইনস্টাগ্রাম পোস্ট • ১০৮০ × ১০৮০ px",
            width = 1080,
            height = 1080
        ),
        VideoSizePreset(
            ratioCode = "৪:৫",
            titleBn = "সোশ্যাল ফিড পোর্ট্রেট (৪:৫)",
            platformHintBn = "ফেসবুক ও ইনস্টাগ্রাম ফিড • ১০৮০ × ১৩৫০ px",
            width = 1080,
            height = 1350
        ),
        VideoSizePreset(
            ratioCode = "৪:৩",
            titleBn = "ক্লাসিক প্রেজেন্টেশন ও স্লাইড (৪:৩)",
            platformHintBn = "ক্লাসিক ভিডিও • ১৪৪০ × ১০৮০ px",
            width = 1440,
            height = 1080
        ),
        VideoSizePreset(
            ratioCode = "২১:৯",
            titleBn = "সিনেমাটিক ওয়াইডস্ক্রিন (২১:৯)",
            platformHintBn = "আল্ট্রা-ওয়াইড ফিল্ম • ২৫২০ × ১০৮০ px",
            width = 2520,
            height = 1080
        )
    )

    fun resolveDimensionsForRatio(ratioCode: String): Pair<Int, Int> {
        val preset = videoSizePresets.firstOrNull { it.ratioCode == ratioCode }
        return if (preset != null) preset.width to preset.height else 1080 to 1920
    }

    /**
     * Creates a 100% clean, empty project without any pre-populated demo text, icons, or audio
     * so users can build their new project from scratch at their chosen aspect ratio.
     */
    fun blankProject(
        title: String = "নতুন প্রজেক্ট",
        width: Int = 1080,
        height: Int = 1920,
        durationSec: Float = 30f
    ): Project = Project(
        meta = ProjectMeta(
            title = title,
            width = width,
            height = height,
            fps = 30,
            background = "#061A14"
        ),
        scenes = listOf(
            Scene(
                id = "scene-1",
                name = "দৃশ্য ১",
                duration = durationSec.coerceIn(3f, 180f),
                background = Fill.Solid("#061A14"),
                layers = emptyList()
            )
        ),
        audio = emptyList()
    )

    val colorPalettes: List<ColorPalettePreset> = listOf(
        ColorPalettePreset("Ocean Cyan", "ওশান সায়ান", listOf("#06101E", "#FFFFFF", "#25F4EE", "#FF5C8A", "#FFB020", "#34D399", "#6D6DFF")),
        ColorPalettePreset("Midnight Violet", "মিডনাইট ভায়োলেট", listOf("#0B0719", "#FFFFFF", "#6D6DFF", "#25F4EE", "#FF5C8A", "#A855F7")),
        ColorPalettePreset("Sunset Gold", "সানসেট গোল্ড", listOf("#160B06", "#FFF8EB", "#FFB020", "#FF5C8A", "#F97316", "#FACC15")),
        ColorPalettePreset("Emerald Night", "এমেরাল্ড নাইট", listOf("#041612", "#ECFDF5", "#34D399", "#25F4EE", "#10B981", "#A7F3D0")),
        ColorPalettePreset("Rose Dawn", "রোজ ডন", listOf("#190711", "#FFF1F2", "#FF5C8A", "#FB7185", "#F43F5E", "#FFB020")),
        ColorPalettePreset("Monochrome", "মনোক্রোম", listOf("#000000", "#FFFFFF", "#E4E4E7", "#A1A1AA", "#52525B", "#27272A")),
        ColorPalettePreset("Neon Pop", "নিয়ন পপ", listOf("#05050A", "#FFFFFF", "#25F4EE", "#FF007F", "#CCFF00", "#7000FF")),
        ColorPalettePreset("News Red", "নিউজ রেড", listOf("#140406", "#FFFFFF", "#FF4D5E", "#FFB020", "#E11D48", "#F8FAFC")),
        ColorPalettePreset("Corporate Blue", "কর্পোরেট ব্লু", listOf("#071324", "#F8FAFC", "#38BDF8", "#25F4EE", "#0284C7", "#94A3B8")),
        ColorPalettePreset("Warm Paper", "ওয়ার্ম পেপার", listOf("#1C1917", "#FEF3C7", "#F59E0B", "#EA580C", "#D97706", "#78716C")),
        ColorPalettePreset("Cyber Lime", "সাইবার লাইম", listOf("#091405", "#F7FEE7", "#A3E635", "#25F4EE", "#4D7C0F", "#84CC16")),
        ColorPalettePreset("Royal Gold", "রয়্যাল গোল্ড", listOf("#0F0C04", "#FEF9C3", "#EAB308", "#FACC15", "#CA8A04", "#FFFFFF"))
    )

    val animationPresets: List<Pair<String, String>> = listOf(
        "popIn" to "পপ ইন",
        "fadeIn" to "ফেড ইন",
        "slideUp" to "স্লাইড আপ",
        "slideDown" to "স্লাইড ডাউন",
        "slideLeft" to "স্লাইড বাম",
        "slideRight" to "স্লাইড ডান",
        "scaleIn" to "স্কেল ইন",
        "bounceIn" to "বাউন্স ইন",
        "rotateIn" to "রোটেট ইন",
        "flipIn" to "ফ্লিপ ইন",
        "blurIn" to "ব্লার ইন",
        "wipeLeft" to "ওয়াইপ বাম",
        "wipeRight" to "ওয়াইপ ডান",
        "typewriter" to "টাইপরাইটার",
        "wordByWord" to "শব্দে শব্দে",
        "charByChar" to "অক্ষরে অক্ষরে",
        "drawOn" to "ড্র অন",
        "countUp" to "কাউন্ট আপ",
        "pulse" to "পালস",
        "float" to "ফ্লোট",
        "shake" to "শেক",
        "wobble" to "ওয়াবল",
        "glitch" to "গ্লিচ",
        "spin" to "স্পিন",
        "heartbeat" to "হার্টবিট",
        "colorShift" to "কালার শিফট",
        "kenBurns" to "কেন বার্নস",
        "fadeOut" to "ফেড আউট",
        "scaleOut" to "স্কেল আউট"
    )

    val easings: List<String> = listOf(
        "easeOutBack",
        "easeOutExpo",
        "easeInOut",
        "easeOut",
        "easeIn",
        "easeOutElastic",
        "easeOutBounce",
        "easeInOutCubic",
        "easeInBack",
        "spring",
        "linear"
    )

    val textEffects: List<Pair<String, String>> = listOf(
        "none" to "সাধারণ",
        "typewriter" to "টাইপরাইটার",
        "wordByWord" to "শব্দে শব্দে",
        "charByChar" to "অক্ষরে অক্ষরে",
        "glitch" to "গ্লিচ",
        "neon" to "নিয়ন গ্লো",
        "outline" to "আউটলাইন",
        "highlighter" to "হাইলাইটার সোয়াইপ",
        "karaoke" to "কারাওকে সাবটাইটেল"
    )

    val shapes: List<ShapeAssetItem> = listOf(
        ShapeAssetItem("roundedCard", "রাউন্ডেড কার্ড"),
        ShapeAssetItem("rect", "আয়তক্ষেত্র"),
        ShapeAssetItem("circle", "বৃত্ত"),
        ShapeAssetItem("ring", "রিং"),
        ShapeAssetItem("ellipse", "উপবৃত্ত"),
        ShapeAssetItem("star", "তারা"),
        ShapeAssetItem("polygon", "বহুভুজ"),
        ShapeAssetItem("arrow", "তীর"),
        ShapeAssetItem("line", "রেখা"),
        ShapeAssetItem("speechBubble", "স্পিচ বাবল"),
        ShapeAssetItem("blob", "ব্লব"),
        ShapeAssetItem("waveDivider", "ওয়েভ ডিভাইডার"),
        ShapeAssetItem("badge", "ব্যাজ"),
        ShapeAssetItem("ribbon", "রিবন")
    )

    val icons: List<IconAssetItem> = listOf(
        IconAssetItem("zap", "বজ্র / গতি", "সাধারণ"),
        IconAssetItem("play", "প্লে", "মিডিয়া"),
        IconAssetItem("sparkles", "এআই স্পার্কেল", "প্রযুক্তি"),
        IconAssetItem("star", "তারা", "সাধারণ"),
        IconAssetItem("heart", "হার্ট", "সোশ্যাল"),
        IconAssetItem("bell", "নোটিফিকেশন", "সোশ্যাল"),
        IconAssetItem("check", "টিক চিহ্ন", "সাধারণ"),
        IconAssetItem("flame", "ফায়ার / ট্রেন্ডিং", "সোশ্যাল"),
        IconAssetItem("mic", "মাইক্রোফোন", "মিডিয়া"),
        IconAssetItem("video", "ভিডিও ক্যামেরা", "মিডিয়া"),
        IconAssetItem("code", "কোড ব্র্যাকেট", "প্রযুক্তি"),
        IconAssetItem("trendingUp", "গ্রোথ চার্ট", "ব্যবসা"),
        IconAssetItem("shield", "সিকিউরিটি শিল্ড", "প্রযুক্তি"),
        IconAssetItem("award", "অ্যাওয়ার্ড ব্যাজ", "ব্যবসা"),
        IconAssetItem("globe", "গ্লোব / ওয়েব", "প্রযুক্তি"),
        IconAssetItem("arrowRight", "ডান তীর", "তীর ও দিকনির্দেশ"),
        IconAssetItem("megaphone", "মেগাফোন / ঘোষণা", "ব্যবসা"),
        IconAssetItem("clock", "ঘড়ি / সময়", "সাধারণ")
    )

    val soundEffects: List<Pair<String, String>> = listOf(
        "sfx:whoosh" to "হুশ (Whoosh)",
        "sfx:pop" to "পপ (Pop)",
        "sfx:click" to "ক্লিক (Click)",
        "sfx:ding" to "ডিং (Ding)",
        "sfx:success" to "সাকসেস (Success)",
        "sfx:impact" to "ইমপ্যাক্ট (Impact)",
        "sfx:riser" to "রাইজার (Riser)",
        "sfx:typewriter" to "টাইপরাইটার টিক",
        "sfx:swipe" to "সোয়াইপ (Swipe)",
        "sfx:shutter" to "ক্যামেরা শাটার",
        "sfx:error" to "এরর বাজ",
        "music:calm" to "মিউজিক: শান্ত (Calm)",
        "music:upbeat" to "মিউজিক: আপবিট (Upbeat)",
        "music:cinematic" to "মিউজিক: সিনেমাটিক"
    )

    val patternPresets: List<Pair<String, String>> = listOf(
        "grid" to "গ্রিড প্যাটার্ন",
        "dots" to "ডট ম্যাট্রিক্স",
        "lines" to "ডায়াগনাল লাইন",
        "waves" to "অ্যানিমেটেড ওয়েভ",
        "noise" to "সিনেমাটিক গ্রেইন",
        "aurora" to "অরোরা গ্লো",
        "mesh" to "মেশ গ্রেডিয়েন্ট",
        "bokeh" to "বোকেহ লাইট",
        "stripes" to "স্ট্রাইপস",
        "radial" to "রেডিয়াল বার্স্ট",
        "geometric" to "জিওমেট্রিক",
        "grain" to "ফিল্ম গ্রেইন"
    )

    /**
     * Default 9:16 Hook Project matching the reference screenshot:
     * Gradient dark-cyan background, cyan rounded lightning icon tile at top,
     * "স্বাগতম" large white bold Bengali title in centre,
     * "কোড থেকে ভিডিও" subtitle below, and "whoosh" sound effect track!
     */
    fun defaultHookProject(): Project = Project(
        version = 1,
        meta = ProjectMeta(
            title = "আমার ইন্ট্রো",
            width = 1080,
            height = 1920,
            fps = 30,
            background = "#071422"
        ),
        scenes = listOf(
            Scene(
                id = "intro",
                name = "ব্যাকগ্রাউন্ড",
                duration = 10f,
                background = Fill.Gradient(
                    kind = "linear",
                    angle = 135f,
                    stops = listOf(
                        "#071320" to 0f,
                        "#123D4E" to 0.45f,
                        "#071320" to 1f
                    )
                ),
                layers = listOf(
                    SceneLayer(
                        id = "icon-bolt",
                        name = "আইকন",
                        type = "icon",
                        iconName = "zap",
                        x = 540f,
                        y = 660f,
                        width = 230f,
                        height = 230f,
                        radius = 64f,
                        fill = "#25F4EE",
                        iconColor = "#000000",
                        size = 110f,
                        start = 0.8f,
                        end = 6.2f,
                        glow = GlowConfig(color = "#25F4EE", blur = 28f),
                        anim = listOf(
                            AnimConfig(preset = "popIn", at = 0f, duration = 0.55f, ease = "easeOutBack"),
                            AnimConfig(preset = "float", at = 0.6f, duration = 4.5f, ease = "easeInOut")
                        )
                    ),
                    SceneLayer(
                        id = "title-welcome",
                        name = "স্বাগতম",
                        type = "text",
                        text = "স্বাগতম",
                        font = "Hind Siliguri",
                        size = 128f,
                        weight = 700,
                        color = "#FFFFFF",
                        x = 540f,
                        y = 980f,
                        start = 2.0f,
                        end = 9.0f,
                        shadow = ShadowConfig(color = "#99000000", blur = 20f, x = 0f, y = 8f),
                        anim = listOf(
                            AnimConfig(preset = "popIn", at = 0f, duration = 0.6f, ease = "easeOutBack")
                        )
                    ),
                    SceneLayer(
                        id = "subtitle-line",
                        name = "কোড থেকে ভিডিও",
                        type = "text",
                        text = "কোড থেকে ভিডিও",
                        font = "Hind Siliguri",
                        size = 62f,
                        weight = 500,
                        color = "#A1A1AA",
                        x = 540f,
                        y = 1190f,
                        start = 2.3f,
                        end = 9.0f,
                        anim = listOf(
                            AnimConfig(preset = "slideUp", at = 0f, duration = 0.55f, ease = "easeOutExpo")
                        )
                    )
                )
            )
        ),
        audio = listOf(
            AudioClip(
                id = "sfx-whoosh",
                src = "sfx:whoosh",
                name = "whoosh",
                start = 2.0f,
                duration = 2.4f,
                volume = 0.8f
            )
        )
    )

    val templates: List<TemplatePreset> by lazy {
        listOf(
            TemplatePreset(
                id = "reels-hook",
                titleBn = "রিলস হুক",
                categoryBn = "সোশ্যাল রিলস",
                ratioLabelBn = "৯:১৬",
                project = defaultHookProject()
            ),
            TemplatePreset(
                id = "youtube-intro",
                titleBn = "ইউটিউব ইন্ট্রো",
                categoryBn = "ইউটিউব",
                ratioLabelBn = "১৬:৯",
                project = Project(
                    meta = ProjectMeta("ইউটিউব ইন্ট্রো", 1920, 1080, 30, "#060B16"),
                    scenes = listOf(
                        Scene(
                            id = "yt-1",
                            name = "মেইন ইন্ট্রো",
                            duration = 6f,
                            background = Fill.Gradient("linear", 120f, listOf("#050A14" to 0f, "#0F2942" to 1f)),
                            layers = listOf(
                                SceneLayer(
                                    id = "yt-particles",
                                    name = "স্পার্কস",
                                    type = "particles",
                                    particlePreset = "sparks",
                                    particleCount = 30,
                                    x = 960f,
                                    y = 540f,
                                    start = 0f,
                                    end = 6f
                                ),
                                SceneLayer(
                                    id = "yt-icon",
                                    name = "প্লে আইকন",
                                    type = "icon",
                                    iconName = "play",
                                    x = 960f,
                                    y = 360f,
                                    width = 180f,
                                    height = 180f,
                                    radius = 48f,
                                    fill = "#25F4EE",
                                    iconColor = "#000000",
                                    start = 0.3f,
                                    end = 5.8f,
                                    anim = listOf(AnimConfig("popIn", 0f, 0.5f, "easeOutBack"))
                                ),
                                SceneLayer(
                                    id = "yt-title",
                                    name = "চ্যানেলের নাম",
                                    type = "text",
                                    text = "অটোমেশন বাংলা স্টুডিও",
                                    font = "Hind Siliguri",
                                    size = 104f,
                                    weight = 700,
                                    color = "#FFFFFF",
                                    x = 960f,
                                    y = 600f,
                                    start = 0.6f,
                                    end = 5.8f,
                                    anim = listOf(AnimConfig("slideUp", 0f, 0.55f, "easeOutExpo"))
                                ),
                                SceneLayer(
                                    id = "yt-sub",
                                    name = "সাবটাইটেল",
                                    type = "text",
                                    text = "সাবস্ক্রাইব করুন ও বেল আইকন চাপুন",
                                    font = "Noto Sans Bengali",
                                    size = 54f,
                                    color = "#25F4EE",
                                    x = 960f,
                                    y = 750f,
                                    start = 1.1f,
                                    end = 5.8f,
                                    anim = listOf(AnimConfig("fadeIn", 0f, 0.5f, "easeOut"))
                                )
                            )
                        )
                    ),
                    audio = listOf(AudioClip("a1", "sfx:impact", "impact", 0.3f, 1.5f, 0.85f))
                )
            ),
            TemplatePreset(
                id = "lower-third",
                titleBn = "লোয়ার থার্ড",
                categoryBn = "ব্রডকাস্ট",
                ratioLabelBn = "১৬:৯",
                project = Project(
                    meta = ProjectMeta("লোয়ার থার্ড", 1920, 1080, 30, "#0A0D14"),
                    scenes = listOf(
                        Scene(
                            id = "lt-scene",
                            name = "লোয়ার থার্ড",
                            duration = 6f,
                            background = Fill.Pattern("grid", "#25F4EE", "#080C14", 64f, 0.16f),
                            layers = listOf(
                                SceneLayer(
                                    id = "lt-bar",
                                    name = "নেম কার্ড",
                                    type = "shape",
                                    shape = "roundedCard",
                                    x = 560f,
                                    y = 850f,
                                    width = 760f,
                                    height = 170f,
                                    radius = 24f,
                                    fill = "#1C1C1F",
                                    strokeColor = "#25F4EE",
                                    strokeWidth = 4f,
                                    start = 0.2f,
                                    end = 5.6f,
                                    anim = listOf(AnimConfig("slideLeft", 0f, 0.5f, "easeOutExpo"))
                                ),
                                SceneLayer(
                                    id = "lt-name",
                                    name = "বক্তার নাম",
                                    type = "text",
                                    text = "ফয়সাল আহমেদ",
                                    font = "Hind Siliguri",
                                    size = 64f,
                                    weight = 700,
                                    color = "#FFFFFF",
                                    x = 560f,
                                    y = 820f,
                                    start = 0.4f,
                                    end = 5.6f,
                                    anim = listOf(AnimConfig("fadeIn", 0f, 0.4f, "easeOut"))
                                ),
                                SceneLayer(
                                    id = "lt-role",
                                    name = "পদবি",
                                    type = "text",
                                    text = "মোশন গ্রাফিক্স ডিরেক্টর",
                                    font = "Noto Sans Bengali",
                                    size = 42f,
                                    color = "#25F4EE",
                                    x = 560f,
                                    y = 890f,
                                    start = 0.55f,
                                    end = 5.6f,
                                    anim = listOf(AnimConfig("fadeIn", 0f, 0.4f, "easeOut"))
                                )
                            )
                        )
                    ),
                    audio = listOf(AudioClip("a-lt", "sfx:swipe", "swipe", 0.2f, 1.2f, 0.7f))
                )
            ),
            TemplatePreset(
                id = "news-ticker",
                titleBn = "নিউজ টিকার",
                categoryBn = "সংবাদ",
                ratioLabelBn = "১৬:৯",
                project = Project(
                    meta = ProjectMeta("নিউজ হেডলাইন", 1920, 1080, 30, "#140406"),
                    scenes = listOf(
                        Scene(
                            id = "news-1",
                            name = "ব্রেকিং নিউজ",
                            duration = 7f,
                            background = Fill.Gradient("linear", 135f, listOf("#1A0508" to 0f, "#3B0710" to 1f)),
                            layers = listOf(
                                SceneLayer(
                                    id = "news-badge",
                                    name = "ব্রেকিং ব্যাজ",
                                    type = "text",
                                    text = "ব্রেকিং নিউজ",
                                    font = "Hind Siliguri",
                                    size = 64f,
                                    weight = 700,
                                    color = "#FFFFFF",
                                    bgPillColor = "#FF4D5E",
                                    x = 960f,
                                    y = 320f,
                                    start = 0.2f,
                                    end = 6.8f,
                                    anim = listOf(AnimConfig("popIn", 0f, 0.45f, "easeOutBack"))
                                ),
                                SceneLayer(
                                    id = "news-headline",
                                    name = "প্রধান শিরোনাম",
                                    type = "text",
                                    text = "কোড থেকেই তৈরি হচ্ছে পেশাদার বাংলা ভিডিও",
                                    font = "Hind Siliguri",
                                    size = 92f,
                                    weight = 700,
                                    color = "#FFFFFF",
                                    maxWidth = 1500f,
                                    x = 960f,
                                    y = 560f,
                                    start = 0.5f,
                                    end = 6.8f,
                                    anim = listOf(AnimConfig("slideUp", 0f, 0.5f, "easeOutExpo"))
                                )
                            )
                        )
                    ),
                    audio = listOf(AudioClip("a-news", "sfx:impact", "impact", 0.2f, 1.5f, 0.85f))
                )
            ),
            TemplatePreset(
                id = "quote-card",
                titleBn = "কোট কার্ড",
                categoryBn = "সোশ্যাল রিলস",
                ratioLabelBn = "৯:১৬",
                project = Project(
                    meta = ProjectMeta("অনুপ্রেরণামূলক উক্তি", 1080, 1920, 30, "#0B0719"),
                    scenes = listOf(
                        Scene(
                            id = "quote-s1",
                            name = "উক্তি দৃশ্য",
                            duration = 8f,
                            background = Fill.Gradient("linear", 150f, listOf("#0B0719" to 0f, "#1E1238" to 1f)),
                            layers = listOf(
                                SceneLayer(
                                    id = "quote-text",
                                    name = "উক্তি",
                                    type = "text",
                                    text = "“স্বপ্ন সেটা নয় যা মানুষ ঘুমিয়ে দেখে, স্বপ্ন সেটাই যা পূরণের প্রত্যাশা মানুষকে ঘুমাতে দেয় না।”",
                                    font = "Noto Serif Bengali",
                                    size = 76f,
                                    weight = 700,
                                    color = "#FFFFFF",
                                    maxWidth = 880f,
                                    x = 540f,
                                    y = 880f,
                                    start = 0.3f,
                                    end = 7.8f,
                                    effect = "wordByWord",
                                    anim = listOf(AnimConfig("fadeIn", 0f, 0.6f, "easeOut"))
                                ),
                                SceneLayer(
                                    id = "quote-author",
                                    name = "লেখক",
                                    type = "text",
                                    text = "— এ পি জে আবদুল কালাম",
                                    font = "Hind Siliguri",
                                    size = 54f,
                                    color = "#25F4EE",
                                    x = 540f,
                                    y = 1320f,
                                    start = 1.2f,
                                    end = 7.8f,
                                    anim = listOf(AnimConfig("slideUp", 0f, 0.5f, "easeOutBack"))
                                )
                            )
                        )
                    )
                )
            ),
            TemplatePreset(
                id = "stats-counter",
                titleBn = "পরিসংখ্যান কাউন্টার",
                categoryBn = "ডেটা ও ইনফো",
                ratioLabelBn = "৯:১৬",
                project = Project(
                    meta = ProjectMeta("পরিসংখ্যান কাউন্টার", 1080, 1920, 30, "#041612"),
                    scenes = listOf(
                        Scene(
                            id = "cnt-1",
                            name = "কাউন্টার",
                            duration = 6f,
                            background = Fill.Gradient("linear", 135f, listOf("#041612" to 0f, "#0C382E" to 1f)),
                            layers = listOf(
                                SceneLayer(
                                    id = "cnt-num",
                                    name = "সংখ্যা কাউন্টার",
                                    type = "counter",
                                    counterFrom = 0f,
                                    counterTo = 50000f,
                                    counterFormat = "bn-digits",
                                    font = "Hind Siliguri",
                                    size = 160f,
                                    weight = 700,
                                    color = "#34D399",
                                    x = 540f,
                                    y = 880f,
                                    start = 0.2f,
                                    end = 5.8f,
                                    anim = listOf(AnimConfig("countUp", 0f, 2.5f, "easeOutExpo"))
                                ),
                                SceneLayer(
                                    id = "cnt-label",
                                    name = "বিবরণ",
                                    type = "text",
                                    text = "সক্রিয় বাংলা ক্রিয়েটর",
                                    font = "Hind Siliguri",
                                    size = 72f,
                                    color = "#FFFFFF",
                                    x = 540f,
                                    y = 1080f,
                                    start = 0.5f,
                                    end = 5.8f,
                                    anim = listOf(AnimConfig("slideUp", 0f, 0.5f, "easeOutBack"))
                                )
                            )
                        )
                    ),
                    audio = listOf(AudioClip("a-cnt", "sfx:ding", "ding", 2.5f, 1.2f, 0.8f))
                )
            ),
            TemplatePreset(
                id = "countdown",
                titleBn = "কাউন্টডাউন",
                categoryBn = "ইন্ট্রো",
                ratioLabelBn = "৯:১৬",
                project = Project(
                    meta = ProjectMeta("কাউন্টডাউন", 1080, 1920, 30, "#000000"),
                    scenes = listOf(
                        Scene(
                            id = "cd-1",
                            name = "কাউন্টডাউন",
                            duration = 5f,
                            background = Fill.Pattern("radial", "#25F4EE", "#050A12", 80f, 0.25f),
                            layers = listOf(
                                SceneLayer(
                                    id = "cd-ring",
                                    name = "রিং",
                                    type = "shape",
                                    shape = "ring",
                                    x = 540f,
                                    y = 960f,
                                    width = 460f,
                                    height = 460f,
                                    fill = "#25F4EE",
                                    strokeColor = "#25F4EE",
                                    strokeWidth = 14f,
                                    start = 0f,
                                    end = 5f,
                                    anim = listOf(AnimConfig("pulse", 0f, 5f, "easeInOut"))
                                ),
                                SceneLayer(
                                    id = "cd-number",
                                    name = "কাউন্ট",
                                    type = "counter",
                                    counterFrom = 5f,
                                    counterTo = 1f,
                                    counterFormat = "bn-digits",
                                    font = "Hind Siliguri",
                                    size = 210f,
                                    weight = 700,
                                    color = "#FFFFFF",
                                    x = 540f,
                                    y = 960f,
                                    start = 0f,
                                    end = 5f
                                )
                            )
                        )
                    )
                )
            ),
            TemplatePreset(
                id = "bar-chart",
                titleBn = "বার চার্ট ব্যাখ্যা",
                categoryBn = "ডেটা ও ইনফো",
                ratioLabelBn = "৯:১৬",
                project = Project(
                    meta = ProjectMeta("বার চার্ট বিশ্লেষণ", 1080, 1920, 30, "#071324"),
                    scenes = listOf(
                        Scene(
                            id = "chart-s1",
                            name = "বার চার্ট",
                            duration = 7f,
                            background = Fill.Gradient("linear", 135f, listOf("#071324" to 0f, "#0E294B" to 1f)),
                            layers = listOf(
                                SceneLayer(
                                    id = "chart-title",
                                    name = "চার্ট শিরোনাম",
                                    type = "text",
                                    text = "মাসিক ভিডিও ভিউ বৃদ্ধি",
                                    font = "Hind Siliguri",
                                    size = 78f,
                                    weight = 700,
                                    color = "#FFFFFF",
                                    x = 540f,
                                    y = 420f,
                                    start = 0.2f,
                                    end = 6.8f,
                                    anim = listOf(AnimConfig("slideDown", 0f, 0.5f, "easeOutBack"))
                                ),
                                SceneLayer(
                                    id = "chart-main",
                                    name = "চার্ট ডেটা",
                                    type = "chart",
                                    chartKind = "bar",
                                    x = 540f,
                                    y = 1040f,
                                    width = 820f,
                                    height = 760f,
                                    chartData = listOf("জানু" to 35f, "ফেব্রু" to 58f, "মার্চ" to 82f, "এপ্রিল" to 100f),
                                    start = 0.4f,
                                    end = 6.8f,
                                    anim = listOf(AnimConfig("scaleIn", 0f, 0.8f, "easeOutExpo"))
                                )
                            )
                        )
                    )
                )
            ),
            TemplatePreset(
                id = "logo-reveal",
                titleBn = "লোগো রিভিল",
                categoryBn = "ব্র্যান্ডিং",
                ratioLabelBn = "১:১",
                project = Project(
                    meta = ProjectMeta("লোগো রিভিল", 1080, 1080, 30, "#000000"),
                    scenes = listOf(
                        Scene(
                            id = "lr-1",
                            name = "লোগো দৃশ্য",
                            duration = 5f,
                            background = Fill.Gradient("radial", 0f, listOf("#102A3A" to 0f, "#000000" to 1f)),
                            layers = listOf(
                                SceneLayer(
                                    id = "lr-icon",
                                    name = "ব্র্যান্ড লোগো",
                                    type = "icon",
                                    iconName = "code",
                                    x = 540f,
                                    y = 440f,
                                    width = 220f,
                                    height = 220f,
                                    radius = 60f,
                                    fill = "#25F4EE",
                                    iconColor = "#000000",
                                    start = 0.2f,
                                    end = 4.8f,
                                    glow = GlowConfig("#25F4EE", 34f),
                                    anim = listOf(AnimConfig("popIn", 0f, 0.6f, "easeOutBack"))
                                ),
                                SceneLayer(
                                    id = "lr-title",
                                    name = "ব্র্যান্ড নাম",
                                    type = "text",
                                    text = "অটোমেশন বাংলা",
                                    font = "Hind Siliguri",
                                    size = 92f,
                                    weight = 700,
                                    color = "#FFFFFF",
                                    x = 540f,
                                    y = 700f,
                                    start = 0.5f,
                                    end = 4.8f,
                                    anim = listOf(AnimConfig("slideUp", 0f, 0.5f, "easeOutExpo"))
                                )
                            )
                        )
                    )
                )
            ),
            TemplatePreset(
                id = "bangla-subtitle",
                titleBn = "বাংলা সাবটাইটেল",
                categoryBn = "সাবটাইটেল",
                ratioLabelBn = "৯:১৬",
                project = Project(
                    meta = ProjectMeta("বাংলা সাবটাইটেল", 1080, 1920, 30, "#090D16"),
                    scenes = listOf(
                        Scene(
                            id = "sub-1",
                            name = "কারাওকে সাবটাইটেল",
                            duration = 6f,
                            background = Fill.Gradient("linear", 135f, listOf("#090D16" to 0f, "#1A1E2E" to 1f)),
                            layers = listOf(
                                SceneLayer(
                                    id = "sub-line",
                                    name = "সাবটাইটেল টেক্সট",
                                    type = "text",
                                    text = "মাত্র এক ক্লিকেই আপনার রিলস ভিডিওতে যুক্ত করুন আকর্ষণীয় বাংলা ক্যাপশন",
                                    font = "Hind Siliguri",
                                    size = 76f,
                                    weight = 700,
                                    color = "#25F4EE",
                                    bgPillColor = "#CC121214",
                                    maxWidth = 900f,
                                    effect = "karaoke",
                                    x = 540f,
                                    y = 1380f,
                                    start = 0.2f,
                                    end = 5.8f,
                                    anim = listOf(AnimConfig("popIn", 0f, 0.4f, "easeOutBack"))
                                )
                            )
                        )
                    )
                )
            ),
            TemplatePreset(
                id = "product-promo",
                titleBn = "প্রোডাক্ট প্রমো",
                categoryBn = "মার্কেটিং",
                ratioLabelBn = "৪:৫",
                project = Project(
                    meta = ProjectMeta("প্রোডাক্ট প্রমো", 1080, 1350, 30, "#160B06"),
                    scenes = listOf(
                        Scene(
                            id = "pp-1",
                            name = "অফার দৃশ্য",
                            duration = 6f,
                            background = Fill.Gradient("linear", 135f, listOf("#160B06" to 0f, "#3D180A" to 1f)),
                            layers = listOf(
                                SceneLayer(
                                    id = "pp-badge",
                                    name = "ছাড় ব্যাজ",
                                    type = "text",
                                    text = "৫০% বিশেষ ছাড়",
                                    font = "Hind Siliguri",
                                    size = 64f,
                                    weight = 700,
                                    color = "#000000",
                                    bgPillColor = "#FFB020",
                                    x = 540f,
                                    y = 380f,
                                    start = 0.2f,
                                    end = 5.8f,
                                    anim = listOf(AnimConfig("bounceIn", 0f, 0.6f, "easeOutBounce"))
                                ),
                                SceneLayer(
                                    id = "pp-title",
                                    name = "পণ্যের নাম",
                                    type = "text",
                                    text = "প্রো মোশন বান্ডেল ২০২৬",
                                    font = "Hind Siliguri",
                                    size = 96f,
                                    weight = 700,
                                    color = "#FFFFFF",
                                    x = 540f,
                                    y = 660f,
                                    start = 0.4f,
                                    end = 5.8f,
                                    anim = listOf(AnimConfig("slideUp", 0f, 0.5f, "easeOutExpo"))
                                ),
                                SceneLayer(
                                    id = "pp-cta",
                                    name = "কল টু অ্যাকশন",
                                    type = "text",
                                    text = "আজই অর্ডার করুন",
                                    font = "Hind Siliguri",
                                    size = 60f,
                                    weight = 700,
                                    color = "#25F4EE",
                                    x = 540f,
                                    y = 950f,
                                    start = 0.8f,
                                    end = 5.8f,
                                    anim = listOf(AnimConfig("pulse", 0f, 4f, "easeInOut"))
                                )
                            )
                        )
                    )
                )
            ),
            TemplatePreset(
                id = "story-slide",
                titleBn = "স্টোরি স্লাইড",
                categoryBn = "সোশ্যাল রিলস",
                ratioLabelBn = "৯:১৬",
                project = Project(
                    meta = ProjectMeta("স্টোরি স্লাইড", 1080, 1920, 30, "#190711"),
                    scenes = listOf(
                        Scene(
                            id = "st-1",
                            name = "স্টোরি",
                            duration = 6f,
                            background = Fill.Gradient("linear", 145f, listOf("#190711" to 0f, "#3F0E2A" to 1f)),
                            layers = listOf(
                                SceneLayer(
                                    id = "st-title",
                                    name = "শিরোনাম",
                                    type = "text",
                                    text = "নতুন ফিচার আপডেট",
                                    font = "Baloo Da 2",
                                    size = 104f,
                                    weight = 700,
                                    color = "#FF5C8A",
                                    x = 540f,
                                    y = 820f,
                                    start = 0.2f,
                                    end = 5.8f,
                                    anim = listOf(AnimConfig("popIn", 0f, 0.5f, "easeOutBack"))
                                ),
                                SceneLayer(
                                    id = "st-sub",
                                    name = "বিস্তারিত",
                                    type = "text",
                                    text = "সোয়াইপ আপ করে এখনই দেখুন",
                                    font = "Hind Siliguri",
                                    size = 60f,
                                    color = "#FFFFFF",
                                    x = 540f,
                                    y = 1060f,
                                    start = 0.5f,
                                    end = 5.8f,
                                    anim = listOf(AnimConfig("slideUp", 0f, 0.5f, "easeOutExpo"))
                                )
                            )
                        )
                    )
                )
            ),
            TemplatePreset(
                id = "thank-you-outro",
                titleBn = "ধন্যবাদ / সাবস্ক্রাইব",
                categoryBn = "আউট্রো",
                ratioLabelBn = "১৬:৯",
                project = Project(
                    meta = ProjectMeta("ধন্যবাদ আউট্রো", 1920, 1080, 30, "#050B14"),
                    scenes = listOf(
                        Scene(
                            id = "ty-1",
                            name = "ধন্যবাদ দৃশ্য",
                            duration = 6f,
                            background = Fill.Gradient("linear", 135f, listOf("#050B14" to 0f, "#142E46" to 1f)),
                            layers = listOf(
                                SceneLayer(
                                    id = "ty-confetti",
                                    name = "কনফেটি",
                                    type = "particles",
                                    particlePreset = "confetti",
                                    particleCount = 40,
                                    x = 960f,
                                    y = 540f,
                                    start = 0f,
                                    end = 6f
                                ),
                                SceneLayer(
                                    id = "ty-text",
                                    name = "ধন্যবাদ টেক্সট",
                                    type = "text",
                                    text = "দেখার জন্য ধন্যবাদ!",
                                    font = "Galada",
                                    size = 128f,
                                    weight = 700,
                                    color = "#25F4EE",
                                    x = 960f,
                                    y = 480f,
                                    start = 0.2f,
                                    end = 5.8f,
                                    anim = listOf(AnimConfig("popIn", 0f, 0.6f, "easeOutBack"))
                                ),
                                SceneLayer(
                                    id = "ty-sub",
                                    name = "সাবস্ক্রাইব বাটন",
                                    type = "text",
                                    text = "সাবস্ক্রাইব করতে ভুলবেন না",
                                    font = "Hind Siliguri",
                                    size = 60f,
                                    weight = 700,
                                    color = "#000000",
                                    bgPillColor = "#25F4EE",
                                    x = 960f,
                                    y = 700f,
                                    start = 0.6f,
                                    end = 5.8f,
                                    anim = listOf(AnimConfig("slideUp", 0f, 0.5f, "easeOutExpo"))
                                )
                            )
                        )
                    ),
                    audio = listOf(AudioClip("a-ty", "sfx:success", "success", 0.3f, 1.8f, 0.85f))
                )
            )
        )
    }
}
