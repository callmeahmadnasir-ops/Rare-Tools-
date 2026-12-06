package com.raremind.tools.domain.tools.categories

import com.raremind.tools.domain.tools.ToolCategory
import com.raremind.tools.domain.tools.ToolExec
import com.raremind.tools.domain.tools.ToolField
import com.raremind.tools.domain.tools.ToolResultMetric
import com.raremind.tools.domain.tools.ToolResultOutput
import com.raremind.tools.domain.tools.UtilityToolDef
import java.net.URLEncoder
import kotlin.math.ceil
import kotlin.random.Random

object SocialJellyTools {
    private fun so(
        id: String,
        title: String,
        subtitle: String,
        kw: List<String>,
        fields: List<ToolField>,
        action: String = "Generate",
        exec: (Map<String, String>) -> ToolResultOutput
    ) = UtilityToolDef(id, title, subtitle, ToolCategory.SOCIAL, kw, fields = fields, actionLabel = action, execute = exec)

    val all: List<UtilityToolDef> = listOf(
        // 1
        so("soc_yt_title_seo", "YouTube Title SEO Length Checker", "Check mobile truncation cutoff (60 chars) & word power", listOf("youtube", "title", "seo", "ctr"),
            listOf(ToolField.TextField("t", "Video Title", "5 Fast Android Tricks You Should Try in 2026!", "5 Fast Android Tricks You Should Try in 2026!")), "Analyze") { m ->
            val t = ToolExec.str(m, "t").trim()
            val status = when {
                t.length <= 60 -> "Optimal Mobile Fit"
                t.length <= 75 -> "Slightly Long (May Truncate)"
                else -> "Too Long (>75 chars)"
            }
            ToolResultOutput("${t.length}/60 chars · $status", metrics = listOf(ToolResultMetric("Words", "${t.split(Regex("\\s+")).filter { it.isNotEmpty() }.size}")))
        },
        // 2
        so("soc_yt_chapters", "YouTube Timestamp Chapters Formatter", "Format and validate 00:00 YouTube chapter descriptions", listOf("youtube", "chapters", "timestamps"),
            listOf(ToolField.TextField("c", "Lines (Time Title)", "00:00 Intro\n01:25 Setup\n04:10 Demo\n07:40 Wrap Up", "00:00 Intro\n01:25 Setup\n04:10 Demo", false, 4)), "Format") { m ->
            val lines = ToolExec.lines(ToolExec.str(m, "c")).map { it.trim() }.filter { it.isNotEmpty() }
            val fixed = if (lines.firstOrNull()?.startsWith("00:00") == true) lines else listOf("00:00 Intro") + lines
            val out = fixed.joinToString("\n")
            ToolResultOutput("${fixed.size} YouTube chapters", detailText = out, copyText = out)
        },
        // 3
        so("soc_yt_tags", "YouTube Comma Tags Formatter", "Clean duplicate keywords into comma-separated tag list (<500 chars)", listOf("youtube", "tags", "keywords"),
            listOf(ToolField.TextField("tags", "Tags", "android tools, productivity, android tools, fast apps, rare tools", "android tools, productivity, android tools, fast apps", false, 3)), "Clean Tags") { m ->
            val unique = ToolExec.str(m, "tags").split(",", "\n").map { it.trim().lowercase() }.filter { it.isNotEmpty() }.distinct()
            val out = unique.joinToString(", ")
            ToolResultOutput("${out.length}/500 chars (${unique.size} tags)", detailText = out, copyText = out)
        },
        // 4
        so("soc_yt_rpm", "YouTube Ad Revenue (RPM) Estimator", "Estimate monthly & yearly earnings from views & RPM ($)", listOf("youtube", "rpm", "earnings", "revenue"),
            listOf(
                ToolField.NumberField("views", "Monthly Views", "250000", "250000", false),
                ToolField.NumberField("rpm", "Channel RPM ($)", "3.50", "3.50")
            ), "Calculate") { m ->
            val views = ToolExec.num(m, "views", 250000.0)
            val rpm = ToolExec.num(m, "rpm", 3.5)
            val mo = (views / 1000.0) * rpm
            ToolResultOutput("$${ToolExec.fmt(mo)} / mo", metrics = listOf(ToolResultMetric("Yearly", "$${ToolExec.fmt(mo * 12)}"), ToolResultMetric("Per 1M Views", "$${ToolExec.fmt(1000 * rpm)}")))
        },
        // 5
        so("soc_engagement_rate", "Social Engagement Rate Calculator", "Compute post ER% from likes, comments, shares & followers", listOf("engagement", "instagram", "tiktok", "metrics"),
            listOf(
                ToolField.NumberField("likes", "Likes", "1240", "1240", false),
                ToolField.NumberField("comm", "Comments", "85", "85", false),
                ToolField.NumberField("shares", "Saves / Shares", "140", "140", false),
                ToolField.NumberField("fol", "Followers", "25000", "25000", false)
            ), "Calculate") { m ->
            val total = ToolExec.num(m, "likes") + ToolExec.num(m, "comm") + ToolExec.num(m, "shares")
            val fol = ToolExec.num(m, "fol", 25000.0).coerceAtLeast(1.0)
            val er = (total / fol) * 100.0
            val grade = when { er >= 6.0 -> "Viral / Elite"; er >= 3.0 -> "High"; er >= 1.5 -> "Healthy"; else -> "Low" }
            ToolResultOutput("${ToolExec.fmt(er, 2)}% ($grade)", metrics = listOf(ToolResultMetric("Interactions", "${total.toInt()}")))
        },
        // 6
        so("soc_sponsor_rate", "Creator Sponsorship Fee Estimator", "Calculate fair brand deal rate from average views & CPM", listOf("sponsor", "brand deal", "creator", "cpm"),
            listOf(
                ToolField.NumberField("views", "Avg Views / Post", "50000", "50000", false),
                ToolField.NumberField("cpm", "Niche CPM ($)", "25", "25")
            ), "Estimate") { m ->
            val v = ToolExec.num(m, "views", 50000.0)
            val cpm = ToolExec.num(m, "cpm", 25.0)
            val base = (v / 1000.0) * cpm
            ToolResultOutput("$${ToolExec.fmt(base * 0.85)} – $${ToolExec.fmt(base * 1.25)}", metrics = listOf(ToolResultMetric("Midpoint", "$${ToolExec.fmt(base)}")))
        },
        // 7
        so("soc_ig_linebreak", "Instagram Caption Invisible Space Fixer", "Insert clean invisible dot/space separators for IG paragraphs", listOf("instagram", "caption", "line break", "bio"),
            listOf(ToolField.TextField("cap", "Caption", "New tool update live!\n\nTry all 548 tools today.\n\nLink in bio.", "New tool update live!\n\nTry all 548 tools today.", false, 4))) { m ->
            val out = ToolExec.lines(ToolExec.str(m, "cap")).joinToString("\n") { if (it.isBlank()) "⠀" else it.trimEnd() }
            ToolResultOutput("Instagram Spacing Fixed", detailText = out, copyText = out)
        },
        // 8
        so("soc_hashtag_clean", "Hashtag Deduplicator & Formatter", "Normalize #tags, strip duplicates & count against 30-tag limit", listOf("hashtags", "instagram", "tiktok"),
            listOf(ToolField.TextField("tags", "Hashtags / Words", "android, #tech, design, #Android, apps, coding", "android, #tech, design, #Android, apps, coding", false, 3))) { m ->
            val tags = ToolExec.str(m, "tags").split(Regex("[\\s,]+")).map { it.trim().removePrefix("#").lowercase() }.filter { it.isNotEmpty() }.distinct().map { "#$it" }
            val out = tags.joinToString(" ")
            ToolResultOutput("${tags.size} Unique Hashtags", detailText = out, copyText = out)
        },
        // 9
        so("soc_og_tags", "OpenGraph Social Preview Meta Builder", "Generate og:title, og:description & og:image HTML tags", listOf("opengraph", "og", "facebook", "linkedin", "meta"),
            listOf(
                ToolField.TextField("t", "Page Title", "Rare Tools — 548 Fast Utilities", "Rare Tools — 548 Fast Utilities"),
                ToolField.TextField("d", "Description", "Compress images, convert files, generate QR & inspect PDFs.", "Compress images, convert files, generate QR & inspect PDFs."),
                ToolField.TextField("u", "Canonical URL", "https://raremind.tools", "https://raremind.tools"),
                ToolField.TextField("img", "Image URL", "https://raremind.tools/cover.png", "https://raremind.tools/cover.png")
            )) { m ->
            val out = "<meta property=\"og:type\" content=\"website\" />\n<meta property=\"og:title\" content=\"${ToolExec.str(m, "t")}\" />\n<meta property=\"og:description\" content=\"${ToolExec.str(m, "d")}\" />\n<meta property=\"og:url\" content=\"${ToolExec.str(m, "u")}\" />\n<meta property=\"og:image\" content=\"${ToolExec.str(m, "img")}\" />"
            ToolResultOutput("OpenGraph Meta Tags", detailText = out, copyText = out)
        },
        // 10
        so("soc_twitter_card", "X / Twitter Card Meta Tag Maker", "Build summary_large_image Twitter social share meta tags", listOf("twitter", "x", "card", "meta"),
            listOf(
                ToolField.TextField("h", "@Handle", "@raretools", "@raretools"),
                ToolField.TextField("t", "Card Title", "Rare Tools App", "Rare Tools App"),
                ToolField.TextField("d", "Card Summary", "548 mobile-ready tools in one clean app.", "548 mobile-ready tools in one clean app.")
            )) { m ->
            val out = "<meta name=\"twitter:card\" content=\"summary_large_image\" />\n<meta name=\"twitter:site\" content=\"${ToolExec.str(m, "h")}\" />\n<meta name=\"twitter:title\" content=\"${ToolExec.str(m, "t")}\" />\n<meta name=\"twitter:description\" content=\"${ToolExec.str(m, "d")}\" />"
            ToolResultOutput("Twitter Card Tags", detailText = out, copyText = out)
        },
        // 11
        so("soc_thread_splitter", "X / Threads Post Splitter", "Split long essays cleanly into numbered thread posts", listOf("thread", "twitter", "x", "split"),
            listOf(
                ToolField.TextField("txt", "Long Post", "Building clean mobile apps requires speed, responsive layouts, zero dead buttons, and respect for user privacy on every screen.", "Building clean mobile apps requires speed, responsive layouts, zero dead buttons, and respect for user privacy on every screen.", false, 4),
                ToolField.NumberField("lim", "Max Chars / Post", "260", "260", false)
            ), "Split Thread") { m ->
            val lim = ToolExec.intVal(m, "lim", 260).coerceIn(80, 500)
            val words = ToolExec.str(m, "txt").trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
            val chunks = mutableListOf<String>()
            var cur = StringBuilder()
            for (w in words) {
                if (cur.length + w.length + 1 > lim - 8 && cur.isNotEmpty()) { chunks.add(cur.toString().trim()); cur = StringBuilder() }
                cur.append(w).append(" ")
            }
            if (cur.isNotEmpty()) chunks.add(cur.toString().trim())
            val numbered = chunks.mapIndexed { i, c -> "${i + 1}/${chunks.size} $c" }.joinToString("\n\n")
            ToolResultOutput("${chunks.size} thread posts", detailText = numbered, copyText = numbered)
        },
        // 12
        so("soc_whatsapp_link", "WhatsApp Click-to-Chat Link Maker", "Create wa.me direct chat links with pre-filled message", listOf("whatsapp", "wa.me", "chat", "link"),
            listOf(
                ToolField.TextField("ph", "Phone (Country Code, no +)", "923001234567", "923001234567"),
                ToolField.TextField("msg", "Pre-filled Message", "Assalam-o-Alaikum, I want details!", "Assalam-o-Alaikum, I want details!")
            )) { m ->
            val ph = ToolExec.str(m, "ph").filter { it.isDigit() }
            val msg = URLEncoder.encode(ToolExec.str(m, "msg"), "UTF-8").replace("+", "%20")
            val link = "https://wa.me/$ph?text=$msg"
            ToolResultOutput("wa.me Link Ready", detailText = link, copyText = link)
        },
        // 13
        so("soc_telegram_link", "Telegram Share & Deep Link Maker", "Create t.me/share/url link for instant channel sharing", listOf("telegram", "share", "link"),
            listOf(
                ToolField.TextField("u", "URL to Share", "https://raremind.tools", "https://raremind.tools"),
                ToolField.TextField("t", "Caption", "Check out Rare Tools!", "Check out Rare Tools!")
            )) { m ->
            val u = URLEncoder.encode(ToolExec.str(m, "u"), "UTF-8")
            val t = URLEncoder.encode(ToolExec.str(m, "t"), "UTF-8")
            val link = "https://t.me/share/url?url=$u&text=$t"
            ToolResultOutput("Telegram Link Ready", detailText = link, copyText = link)
        },
        // 14
        so("soc_mailto_maker", "Mailto Email Link Builder", "Generate URL-encoded mailto: link with subject & body", listOf("mailto", "email", "html", "link"),
            listOf(
                ToolField.TextField("to", "Email", "hello@raremind.tools", "hello@raremind.tools"),
                ToolField.TextField("sub", "Subject", "Partnership Inquiry", "Partnership Inquiry"),
                ToolField.TextField("body", "Body", "Hi team,", "Hi team,")
            )) { m ->
            val out = "mailto:${ToolExec.str(m, "to")}?subject=${URLEncoder.encode(ToolExec.str(m, "sub"), "UTF-8").replace("+", "%20")}&body=${URLEncoder.encode(ToolExec.str(m, "body"), "UTF-8").replace("+", "%20")}"
            ToolResultOutput("Mailto Link Built", detailText = out, copyText = out)
        },
        // 15
        so("soc_utm_social", "Social Campaign UTM Link Builder", "Build tracked utm_source/medium/campaign URLs for bio links", listOf("utm", "analytics", "campaign", "tracking"),
            listOf(
                ToolField.TextField("u", "Base URL", "https://raremind.tools", "https://raremind.tools"),
                ToolField.ChoiceField("src", "Source", listOf("instagram", "youtube", "tiktok", "linkedin", "x"), 0),
                ToolField.TextField("camp", "Campaign Name", "launch_2026", "launch_2026")
            )) { m ->
            val u = ToolExec.str(m, "u", "https://raremind.tools").trim()
            val joiner = if ("?" in u) "&" else "?"
            val out = "${u}${joiner}utm_source=${ToolExec.str(m, "src")}&utm_medium=social&utm_campaign=${URLEncoder.encode(ToolExec.str(m, "camp"), "UTF-8")}"
            ToolResultOutput("UTM URL Built", detailText = out, copyText = out)
        },
        // 16
        so("soc_char_limits", "Platform Post Character Limit Checker", "Check your draft simultaneously against X, LinkedIn, IG & YT limits", listOf("character", "limit", "twitter", "linkedin"),
            listOf(ToolField.TextField("txt", "Post Draft", "Shipping 548 fast tools on Android today!", "Shipping 548 fast tools on Android today!", false, 3)), "Check All") { m ->
            val len = ToolExec.str(m, "txt").length
            val d = listOf("X / Twitter (280)" to 280, "Threads (500)" to 500, "Instagram Bio (150)" to 150, "Instagram Caption (2200)" to 2200, "LinkedIn Post (3000)" to 3000, "YouTube Desc (5000)" to 5000)
                .joinToString("\n") { (name, max) -> "$name: $len / $max ${if (len <= max) "OK" else "OVER"}" }
            ToolResultOutput("$len characters", detailText = d, copyText = d)
        },
        // 17
        so("soc_viral_kfactor", "Viral Loop Coefficient (K-Factor)", "Measure organic virality from invites per user & conversion %", listOf("viral", "kfactor", "growth"),
            listOf(
                ToolField.NumberField("inv", "Avg Invites / User", "4.5", "4.5"),
                ToolField.NumberField("conv", "Invite Accept Rate (%)", "28", "28")
            ), "Calculate") { m ->
            val k = ToolExec.num(m, "inv", 4.5) * (ToolExec.num(m, "conv", 28.0) / 100.0)
            ToolResultOutput("K = ${ToolExec.fmt(k, 2)}", metrics = listOf(ToolResultMetric("Growth", if (k > 1.0) "Viral (>1.0)" else if (k == 1.0) "Steady" else "Sub-viral")))
        },
        // 18
        so("soc_sub_milestone", "Subscriber Milestone Date Estimator", "Estimate days to reach target subscribers from daily growth", listOf("subscribers", "milestone", "youtube", "growth"),
            listOf(
                ToolField.NumberField("cur", "Current Followers", "12500", "12500", false),
                ToolField.NumberField("tgt", "Target Followers", "100000", "100000", false),
                ToolField.NumberField("day", "New Followers / Day", "320", "320")
            ), "Estimate") { m ->
            val rem = (ToolExec.num(m, "tgt") - ToolExec.num(m, "cur")).coerceAtLeast(0.0)
            val rate = ToolExec.num(m, "day", 1.0).coerceAtLeast(0.1)
            val days = ceil(rem / rate).toLong()
            ToolResultOutput("$days days (~${ToolExec.fmt(days / 30.4, 1)} months)")
        },
        // 19
        so("soc_yt_watchtime", "YouTube 4,000h Watch-Time Tracker", "Track monetization progress from current hours & daily view mins", listOf("watch time", "4000", "monetization", "youtube"),
            listOf(
                ToolField.NumberField("hrs", "Current Watch Hours", "1450", "1450"),
                ToolField.NumberField("dhrs", "Hours Gained / Day", "28", "28")
            ), "Calculate") { m ->
            val cur = ToolExec.num(m, "hrs", 1450.0)
            val left = (4000.0 - cur).coerceAtLeast(0.0)
            val days = ceil(left / ToolExec.num(m, "dhrs", 28.0).coerceAtLeast(0.1)).toLong()
            ToolResultOutput("${ToolExec.fmt((cur / 4000.0) * 100.0, 1)}% Complete", metrics = listOf(ToolResultMetric("Remaining", "${ToolExec.fmt(left, 0)} hrs"), ToolResultMetric("ETA", "$days days")))
        },
        // 20
        so("soc_giveaway_picker", "Giveaway Comment Winner Picker", "Pick N fair random winners from pasted usernames or entries", listOf("giveaway", "winner", "raffle", "comments"),
            listOf(
                ToolField.TextField("list", "Entries (1 per line)", "@ali_dev\n@sara_ui\n@hamza_k\n@noor_art\n@zain_99", "@ali_dev\n@sara_ui\n@hamza_k\n@noor_art\n@zain_99", false, 5),
                ToolField.NumberField("w", "Winners", "1", "1", false)
            ), "Pick Winner") { m ->
            val entries = ToolExec.lines(ToolExec.str(m, "list")).map { it.trim() }.filter { it.isNotEmpty() }.distinct()
            if (entries.isEmpty()) return@so ToolExec.err("Enter usernames")
            val cnt = ToolExec.intVal(m, "w", 1).coerceIn(1, entries.size)
            val winners = entries.shuffled(Random.Default).take(cnt)
            ToolResultOutput("Winner: ${winners.first()}", detailText = winners.joinToString("\n"), copyText = winners.joinToString("\n"))
        },
        // 21
        so("soc_podcast_notes", "Podcast Show Notes Markdown Maker", "Assemble clean episode show notes with guest, links & chapters", listOf("podcast", "shownotes", "markdown"),
            listOf(
                ToolField.TextField("ep", "Episode Title", "Ep 42: Fast Mobile Engineering", "Ep 42: Fast Mobile Engineering"),
                ToolField.TextField("guest", "Guest", "Alex Rivera", "Alex Rivera"),
                ToolField.TextField("sum", "Summary", "How small teams ship fast Android apps.", "How small teams ship fast Android apps.")
            )) { m ->
            val out = "## ${ToolExec.str(m, "ep")}\n**Guest:** ${ToolExec.str(m, "guest")}\n\n### Episode Summary\n${ToolExec.str(m, "sum")}\n\n### Timestamps\n- 00:00 Welcome\n- 05:00 Deep Dive\n- 25:00 Rapid Fire"
            ToolResultOutput("Show Notes Ready", detailText = out, copyText = out)
        },
        // 22
        so("soc_link_bio", "Link-in-Bio Markdown Page Builder", "Generate minimalist Markdown bio page with social links", listOf("bio", "linktree", "profile", "markdown"),
            listOf(
                ToolField.TextField("name", "Display Name", "Rare Mind Studio", "Rare Mind Studio"),
                ToolField.TextField("links", "Title | URL (per line)", "Website | https://raremind.tools\nYouTube | https://youtube.com/@rare", "Website | https://raremind.tools\nYouTube | https://youtube.com/@rare", false, 3)
            )) { m ->
            val items = ToolExec.lines(ToolExec.str(m, "links")).mapNotNull { l ->
                val p = l.split("|")
                if (p.size >= 2) "- [${p[0].trim()}](${p[1].trim()})" else null
            }
            val out = "# ${ToolExec.str(m, "name")}\n\n${items.joinToString("\n")}"
            ToolResultOutput("${items.size} Bio Links", detailText = out, copyText = out)
        },
        // 23
        so("soc_qr_vcard_txt", "Social Contact Card (vCard 3.0) Maker", "Create .vcf contact payload for networking QR codes", listOf("vcard", "contact", "vcf", "networking"),
            listOf(
                ToolField.TextField("fn", "Full Name", "Ali Khan", "Ali Khan"),
                ToolField.TextField("ph", "Phone", "+923001234567", "+923001234567"),
                ToolField.TextField("em", "Email", "ali@raremind.tools", "ali@raremind.tools")
            )) { m ->
            val vcf = "BEGIN:VCARD\nVERSION:3.0\nFN:${ToolExec.str(m, "fn")}\nTEL:${ToolExec.str(m, "ph")}\nEMAIL:${ToolExec.str(m, "em")}\nEND:VCARD"
            ToolResultOutput("vCard 3.0 Ready", detailText = vcf, copyText = vcf)
        },
        // 24
        so("soc_posting_cadence", "Content Calendar Output Estimator", "Project quarterly & yearly output from weekly Reels/Videos/Posts", listOf("calendar", "cadence", "content", "schedule"),
            listOf(
                ToolField.NumberField("vid", "Long Videos / Week", "2", "2", false),
                ToolField.NumberField("sht", "Shorts / Reels / Week", "5", "5", false),
                ToolField.NumberField("pst", "Text Posts / Week", "7", "7", false)
            ), "Plan Output") { m ->
            val w = ToolExec.intVal(m, "vid", 2) + ToolExec.intVal(m, "sht", 5) + ToolExec.intVal(m, "pst", 7)
            ToolResultOutput("$w pieces / week", metrics = listOf(ToolResultMetric("90 Days", "${w * 13} pieces"), ToolResultMetric("1 Year", "${w * 52} pieces")))
        }
    )
}
