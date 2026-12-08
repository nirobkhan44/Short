package com.example.data

import android.graphics.Color
import com.example.model.CaptionAnim
import com.example.model.CaptionTemplate
import com.example.model.SocialPostCardTemplate

object TemplateCatalog {

    val captionCategories: List<String> = listOf(
        "All",
        "Kinetic & Bounce",
        "Neon & Cyber",
        "Gaming & Punch",
        "Clean & Minimal",
        "Social & Pill",
        "Retro & Comic",
    )

    private data class Def(
        val name: String,
        val category: String,
        val font: String,
        val color: Int,
        val activeColor: Int,
        val boxColor: Int,
        val anim: CaptionAnim,
        val uppercase: Boolean,
    )

    private fun c(hex: Long): Int = hex.toInt()
    private fun rgba(r: Int, g: Int, b: Int, a: Float): Int =
        Color.argb((a * 255).toInt().coerceIn(0, 255), r, g, b)

    val captionTemplates: List<CaptionTemplate> by lazy {
        val defs = listOf(
            // Kinetic & Bounce (12)
            Def("Bounce", "Kinetic & Bounce", "Montserrat", c(0xFFFFFFFF), c(0xFFEC4899), c(0xFFFACC15), CaptionAnim.BOUNCE, true),
            Def("Pop Box Pink", "Kinetic & Bounce", "Poppins", c(0xFFFFFFFF), c(0xFFFFFFFF), c(0xFFEC4899), CaptionAnim.POP, true),
            Def("Pop Box Yellow", "Kinetic & Bounce", "Montserrat", c(0xFFFFFFFF), c(0xFF090B10), c(0xFFFACC15), CaptionAnim.POP, true),
            Def("Word Slam", "Kinetic & Bounce", "Anton", c(0xFFFFFFFF), c(0xFFFACC15), c(0xFF2F6BFF), CaptionAnim.BOUNCE, true),
            Def("Elastic Rise", "Kinetic & Bounce", "Poppins", c(0xFFF8FAFC), c(0xFF22C55E), rgba(15, 23, 42, 0.8f), CaptionAnim.BOUNCE, false),
            Def("Hyper Jump", "Kinetic & Bounce", "Bebas Neue", c(0xFFFFFFFF), c(0xFFEC4899), c(0xFFFACC15), CaptionAnim.BOUNCE, true),
            Def("Pulse Beat", "Kinetic & Bounce", "Montserrat", c(0xFFE2E8F0), c(0xFF38BDF8), c(0xFF1D4ED8), CaptionAnim.POP, true),
            Def("Zoom Punch", "Kinetic & Bounce", "Oswald", c(0xFFFFFFFF), c(0xFFF97316), c(0xFF000000), CaptionAnim.BOUNCE, true),
            Def("Tilt Kick", "Kinetic & Bounce", "Bangers", c(0xFFFFFBEB), c(0xFFEF4444), c(0xFFFACC15), CaptionAnim.BOUNCE, true),
            Def("Snap Type", "Kinetic & Bounce", "Inter", c(0xFFFFFFFF), c(0xFF2F6BFF), c(0xFFFFFFFF), CaptionAnim.POP, false),
            Def("Spring Stack", "Kinetic & Bounce", "Poppins", c(0xFFFFFFFF), c(0xFFA855F7), c(0xFFEC4899), CaptionAnim.BOUNCE, true),
            Def("Wave Hopper", "Kinetic & Bounce", "Montserrat", c(0xFFF1F5F9), c(0xFF14B8A6), c(0xFF0F172A), CaptionAnim.BOUNCE, false),

            // Neon & Cyber (12)
            Def("Cyber Neon Pink", "Neon & Cyber", "Montserrat", c(0xFFF8FAFC), c(0xFFEC4899), rgba(236, 72, 153, 0.28f), CaptionAnim.GLOW, true),
            Def("Electric Blue", "Neon & Cyber", "Inter", c(0xFFE0F2FE), c(0xFF38BDF8), rgba(47, 107, 255, 0.35f), CaptionAnim.GLOW, true),
            Def("Acid Lime Glow", "Neon & Cyber", "Anton", c(0xFFECFCCB), c(0xFF84CC16), rgba(132, 204, 22, 0.25f), CaptionAnim.GLOW, true),
            Def("Sunset Synth", "Neon & Cyber", "Oswald", c(0xFFFDE68A), c(0xFFF43F5E), rgba(244, 63, 94, 0.3f), CaptionAnim.GLOW, true),
            Def("Laser Crimson", "Neon & Cyber", "Bebas Neue", c(0xFFFFFFFF), c(0xFFEF4444), rgba(239, 68, 68, 0.35f), CaptionAnim.GLOW, true),
            Def("Ultraviolet", "Neon & Cyber", "Poppins", c(0xFFF3E8FF), c(0xFFC084FC), rgba(168, 85, 247, 0.35f), CaptionAnim.GLOW, false),
            Def("Hologram Cyan", "Neon & Cyber", "JetBrains Mono", c(0xFFCFFAFE), c(0xFF06B6D4), rgba(6, 182, 212, 0.3f), CaptionAnim.GLOW, true),
            Def("Matrix Terminal", "Neon & Cyber", "JetBrains Mono", c(0xFFBBF7D0), c(0xFF22C55E), rgba(20, 83, 45, 0.75f), CaptionAnim.POP, false),
            Def("Arcade Glow", "Neon & Cyber", "Bangers", c(0xFFFEF08A), c(0xFFEC4899), rgba(47, 107, 255, 0.35f), CaptionAnim.BOUNCE, true),
            Def("Plasma Edge", "Neon & Cyber", "Montserrat", c(0xFFFFFFFF), c(0xFF6366F1), rgba(99, 102, 241, 0.35f), CaptionAnim.GLOW, true),
            Def("Vaporwave", "Neon & Cyber", "Poppins", c(0xFFFBCFE8), c(0xFF22D3EE), rgba(236, 72, 153, 0.3f), CaptionAnim.GLOW, false),
            Def("Midnight Aura", "Neon & Cyber", "Inter", c(0xFFE2E8F0), c(0xFF60A5FA), rgba(30, 58, 138, 0.55f), CaptionAnim.GLOW, false),

            // Gaming & Punch (12)
            Def("Beast Mode", "Gaming & Punch", "Anton", c(0xFFFFFFFF), c(0xFFFACC15), c(0xFFDC2626), CaptionAnim.BOUNCE, true),
            Def("Esports Bold", "Gaming & Punch", "Montserrat", c(0xFFFFFFFF), c(0xFF2F6BFF), c(0xFFFACC15), CaptionAnim.POP, true),
            Def("Knock Out", "Gaming & Punch", "Bebas Neue", c(0xFFFFFFFF), c(0xFFEF4444), c(0xFF111827), CaptionAnim.BOUNCE, true),
            Def("Critical Hit", "Gaming & Punch", "Oswald", c(0xFFFEF08A), c(0xFFF97316), c(0xFF7C2D12), CaptionAnim.POP, true),
            Def("Victory Gold", "Gaming & Punch", "Montserrat", c(0xFFFEF9C3), c(0xFFFACC15), c(0xFF854D0E), CaptionAnim.GLOW, true),
            Def("Headshot Red", "Gaming & Punch", "Anton", c(0xFFFFFFFF), c(0xFFFFFFFF), c(0xFFEF4444), CaptionAnim.POP, true),
            Def("Streamer Shout", "Gaming & Punch", "Luckiest Guy", c(0xFFFFFFFF), c(0xFFEC4899), c(0xFF2F6BFF), CaptionAnim.BOUNCE, true),
            Def("Clutch Moment", "Gaming & Punch", "Poppins", c(0xFFFFFFFF), c(0xFF22C55E), c(0xFF14532D), CaptionAnim.BOUNCE, true),
            Def("Mega Outline", "Gaming & Punch", "Anton", c(0xFFFFFFFF), c(0xFFFACC15), c(0xFF000000), CaptionAnim.POP, true),
            Def("Double Stroke", "Gaming & Punch", "Bebas Neue", c(0xFFE2E8F0), c(0xFF38BDF8), c(0xFF090B10), CaptionAnim.BOUNCE, true),
            Def("Impact Heavy", "Gaming & Punch", "Oswald", c(0xFFFFFFFF), c(0xFFEC4899), c(0xFF000000), CaptionAnim.POP, true),
            Def("Combo Streak", "Gaming & Punch", "Montserrat", c(0xFFF8FAFC), c(0xFFFB923C), c(0xFF9A3412), CaptionAnim.BOUNCE, true),

            // Clean & Minimal (12)
            Def("Clean Inter", "Clean & Minimal", "Inter", c(0xFFFFFFFF), c(0xFFFACC15), rgba(0, 0, 0, 0.45f), CaptionAnim.NONE, false),
            Def("Minimal White", "Clean & Minimal", "Inter", c(0xFFFFFFFF), c(0xFF2F6BFF), rgba(255, 255, 255, 0.12f), CaptionAnim.NONE, false),
            Def("Editorial Serif", "Clean & Minimal", "Poppins", c(0xFFF8FAFC), c(0xFFFDE047), rgba(15, 23, 42, 0.55f), CaptionAnim.NONE, false),
            Def("Soft Pill Gray", "Clean & Minimal", "Inter", c(0xFFF1F5F9), c(0xFF0F172A), c(0xFFE2E8F0), CaptionAnim.POP, false),
            Def("Crisp Blackout", "Clean & Minimal", "Montserrat", c(0xFFFFFFFF), c(0xFFFACC15), c(0xFF090B10), CaptionAnim.NONE, false),
            Def("Airy Caps", "Clean & Minimal", "Inter", c(0xFFE2E8F0), c(0xFF60A5FA), rgba(15, 23, 42, 0.45f), CaptionAnim.NONE, true),
            Def("Subtle Shadow", "Clean & Minimal", "Poppins", c(0xFFFFFFFF), c(0xFFF472B6), Color.TRANSPARENT, CaptionAnim.NONE, false),
            Def("Nordic Slate", "Clean & Minimal", "Inter", c(0xFFCBD5E1), c(0xFF38BDF8), rgba(30, 41, 59, 0.75f), CaptionAnim.NONE, false),
            Def("Pure Mono", "Clean & Minimal", "JetBrains Mono", c(0xFFF8FAFC), c(0xFF22C55E), rgba(9, 11, 16, 0.75f), CaptionAnim.NONE, false),
            Def("News Ticker", "Clean & Minimal", "Oswald", c(0xFFFFFFFF), c(0xFFFEF08A), c(0xFF1E293B), CaptionAnim.POP, true),
            Def("Documentary", "Clean & Minimal", "Inter", c(0xFFF8FAFC), c(0xFFFBBF24), rgba(0, 0, 0, 0.65f), CaptionAnim.NONE, false),
            Def("Studio Lower", "Clean & Minimal", "Montserrat", c(0xFFFFFFFF), c(0xFF3B82F6), rgba(17, 24, 39, 0.72f), CaptionAnim.NONE, false),

            // Social & Pill (12)
            Def("TikTok Classic", "Social & Pill", "Poppins", c(0xFFFFFFFF), c(0xFFFE2C55), c(0xFF25F4EE), CaptionAnim.BOUNCE, false),
            Def("Reels Gradient", "Social & Pill", "Montserrat", c(0xFFFFFFFF), c(0xFFFACC15), c(0xFFDB2777), CaptionAnim.POP, false),
            Def("Shorts Punch", "Social & Pill", "Anton", c(0xFFFFFFFF), c(0xFFFFFFFF), c(0xFFFF0000), CaptionAnim.BOUNCE, true),
            Def("Creator Highlight", "Social & Pill", "Montserrat", c(0xFFFFFFFF), c(0xFF090B10), c(0xFFFACC15), CaptionAnim.POP, true),
            Def("Sticker White", "Social & Pill", "Luckiest Guy", c(0xFFFFFFFF), c(0xFFEC4899), c(0xFFFFFFFF), CaptionAnim.BOUNCE, true),
            Def("Sticker Yellow", "Social & Pill", "Luckiest Guy", c(0xFFFACC15), c(0xFF2F6BFF), c(0xFFFFFFFF), CaptionAnim.BOUNCE, true),
            Def("Highlighter Marker", "Social & Pill", "Poppins", c(0xFF0F172A), c(0xFF0F172A), c(0xFFFDE047), CaptionAnim.POP, false),
            Def("Dual Tone Pill", "Social & Pill", "Montserrat", c(0xFFFFFFFF), c(0xFF22C55E), c(0xFF1E293B), CaptionAnim.POP, true),
            Def("Badge Tag", "Social & Pill", "Inter", c(0xFFFFFFFF), c(0xFFFFFFFF), c(0xFF2F6BFF), CaptionAnim.POP, true),
            Def("Bubble Pop", "Social & Pill", "Poppins", c(0xFFFFFFFF), c(0xFFEC4899), c(0xFF831843), CaptionAnim.BOUNCE, false),
            Def("Coral Card", "Social & Pill", "Montserrat", c(0xFFFFF1F2), c(0xFF0F172A), c(0xFFFB7185), CaptionAnim.POP, false),
            Def("Mint Chip", "Social & Pill", "Poppins", c(0xFFECFDF5), c(0xFF064E3B), c(0xFF34D399), CaptionAnim.POP, false),

            // Retro & Comic (12)
            Def("Comic Bangers", "Retro & Comic", "Bangers", c(0xFFFEF08A), c(0xFFEC4899), c(0xFF2F6BFF), CaptionAnim.BOUNCE, true),
            Def("Retro 80s", "Retro & Comic", "Bebas Neue", c(0xFFFDF4FF), c(0xFFF472B6), c(0xFF4C1D95), CaptionAnim.GLOW, true),
            Def("VHS Tape", "Retro & Comic", "JetBrains Mono", c(0xFFE2E8F0), c(0xFF22D3EE), c(0xFFBE185D), CaptionAnim.POP, true),
            Def("Street Tag", "Retro & Comic", "Luckiest Guy", c(0xFFFFFFFF), c(0xFFF97316), c(0xFF18181B), CaptionAnim.BOUNCE, true),
            Def("Brutalist Box", "Retro & Comic", "Anton", c(0xFF000000), c(0xFFFFFFFF), c(0xFFFACC15), CaptionAnim.POP, true),
            Def("Gold Chrome", "Retro & Comic", "Oswald", c(0xFFFEF08A), c(0xFFF59E0B), c(0xFF451A03), CaptionAnim.GLOW, true),
            Def("Toxic Drip", "Retro & Comic", "Bangers", c(0xFFD9F99D), c(0xFF84CC16), c(0xFF365314), CaptionAnim.BOUNCE, true),
            Def("Fire Ember", "Retro & Comic", "Anton", c(0xFFFED7AA), c(0xFFEF4444), c(0xFF7F1D1D), CaptionAnim.GLOW, true),
            Def("Ice Frost", "Retro & Comic", "Montserrat", c(0xFFE0F2FE), c(0xFF38BDF8), c(0xFF0C4A6E), CaptionAnim.GLOW, true),
            Def("Shadow Cut", "Retro & Comic", "Bebas Neue", c(0xFFFFFFFF), c(0xFFFACC15), c(0xFF111827), CaptionAnim.POP, true),
            Def("Glitch Split", "Retro & Comic", "JetBrains Mono", c(0xFFFFFFFF), c(0xFFEC4899), c(0xFF06B6D4), CaptionAnim.BOUNCE, true),
            Def("Techno Signature", "Retro & Comic", "Montserrat", c(0xFFFFFFFF), c(0xFF2F6BFF), c(0xFFEC4899), CaptionAnim.BOUNCE, true),
        )
        defs.mapIndexed { idx, d ->
            CaptionTemplate(
                id = idx + 1,
                num = (idx + 1).toString().padStart(2, '0'),
                name = d.name,
                category = d.category,
                fontName = d.font,
                color = d.color,
                activeColor = d.activeColor,
                boxColor = d.boxColor,
                anim = d.anim,
                uppercase = d.uppercase,
            )
        }
    }

    val socialPostCards: List<SocialPostCardTemplate> = listOf(
        SocialPostCardTemplate(
            id = "x-dark",
            platform = "X",
            isDark = true,
            name = "Maya Lin",
            handle = "@mayalin_film",
            verified = true,
            avatarBg = 0xFF2F6BFF.toInt(),
            initials = "ML",
            comment = "Incredible capture! What camera did you use for this shot?",
        ),
        SocialPostCardTemplate(
            id = "x-light",
            platform = "X",
            isDark = false,
            name = "Kael Vance",
            handle = "@kaelvance",
            verified = true,
            avatarBg = 0xFFEC4899.toInt(),
            initials = "KV",
            comment = "Wait for that final combo at 0:12 — unreal timing!",
        ),
        SocialPostCardTemplate(
            id = "ig-dark",
            platform = "Instagram",
            isDark = true,
            name = "studio.aura",
            handle = "@studio.aura",
            verified = true,
            avatarBg = 0xFFF97316.toInt(),
            initials = "SA",
            comment = "The color grade and framing here look straight out of cinema.",
        ),
        SocialPostCardTemplate(
            id = "ig-light",
            platform = "Instagram",
            isDark = false,
            name = "tech.pulse",
            handle = "@tech.pulse",
            verified = true,
            avatarBg = 0xFF22C55E.toInt(),
            initials = "TP",
            comment = "Incredible capture! What camera did you use for this shot?",
        ),
        SocialPostCardTemplate(
            id = "x-creator",
            platform = "X",
            isDark = true,
            name = "Techno Arena",
            handle = "@technoarena",
            verified = true,
            avatarBg = 0xFF8B5CF6.toInt(),
            initials = "TA",
            comment = "Replying to @sumantkael — cleanest vertical edit I’ve seen today.",
        ),
    )
}
