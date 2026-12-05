package com.raremind.tools.domain.tools.categories

import com.raremind.tools.domain.tools.ToolCategory
import com.raremind.tools.domain.tools.ToolExec
import com.raremind.tools.domain.tools.ToolField
import com.raremind.tools.domain.tools.ToolResultMetric
import com.raremind.tools.domain.tools.ToolResultOutput
import com.raremind.tools.domain.tools.UtilityToolDef
import kotlin.math.ceil

object CreatorTools {
    val all: List<UtilityToolDef> = listOf(
        // 1
        UtilityToolDef(
            id = "yt_title_checker",
            title = "YouTube Title Length Checker",
            subtitle = "Check character & mobile truncation limits for video titles",
            category = ToolCategory.YOUTUBERS,
            keywords = listOf("youtube", "title", "length", "seo", "truncation"),
            fields = listOf(
                ToolField.TextField("title", "Video Title", "How I Built 200 Tools in One Android App!", "How I Built 200 Tools in One Android App!")
            ),
            execute = { inputs ->
                val title = ToolExec.str(inputs, "title")
                val len = title.length
                val words = title.trim().split(Regex("\\s+")).filter { it.isNotBlank() }.size
                val status = when {
                    len == 0 -> "Enter a title"
                    len <= 60 -> "Optimal (fits desktop & mobile)"
                    len <= 70 -> "Good (may trim slightly on narrow phones)"
                    len <= 100 -> "Long (will truncate at ~65–70 chars)"
                    else -> "Too long (max 100 chars)"
                }
                ToolResultOutput(
                    headline = "$len / 100 characters",
                    metrics = listOf(
                        ToolResultMetric("Words", "$words"),
                        ToolResultMetric("Preview Fit", status)
                    ),
                    detailText = if (len > 65) "Mobile preview: ${title.take(65)}…" else title
                )
            }
        ),
        // 2
        UtilityToolDef(
            id = "yt_hashtag_formatter",
            title = "Hashtag Generator & Cleaner",
            subtitle = "Turn topic keywords into clean, deduplicated YouTube hashtags",
            category = ToolCategory.YOUTUBERS,
            keywords = listOf("hashtag", "youtube", "shorts", "reels", "tags"),
            fields = listOf(
                ToolField.TextField("topics", "Topics (comma or space separated)", "android dev, kotlin compose, tech tips", "android dev, kotlin compose, tech tips", false, 2),
                ToolField.ChoiceField("style", "Formatting", listOf("camelCase", "lowercase"), 0)
            ),
            execute = { inputs ->
                val raw = ToolExec.str(inputs, "topics")
                val camel = ToolExec.str(inputs, "style") == "camelCase"
                val tags = raw.split(",", "\n", ";")
                    .map { it.trim().removePrefix("#") }
                    .filter { it.isNotBlank() }
                    .map { phrase ->
                        val parts = phrase.split(Regex("\\s+")).filter { it.isNotBlank() }
                        val body = if (camel && parts.size > 1) {
                            parts.mapIndexed { i, w ->
                                val clean = w.filter { it.isLetterOrDigit() }
                                if (i == 0) clean.lowercase() else clean.lowercase().replaceFirstChar { it.uppercase() }
                            }.joinToString("")
                        } else {
                            parts.joinToString("") { it.filter { c -> c.isLetterOrDigit() }.lowercase() }
                        }
                        "#$body"
                    }
                    .filter { it.length > 1 }
                    .distinct()
                val out = tags.joinToString(" ")
                ToolResultOutput(
                    headline = "${tags.size} Hashtags Ready",
                    detailText = out,
                    copyText = out
                )
            }
        ),
        // 3
        UtilityToolDef(
            id = "yt_tag_csv_counter",
            title = "YouTube Tag CSV & 500-Char Check",
            subtitle = "Deduplicate tags and track YouTube's 500-character limit",
            category = ToolCategory.YOUTUBERS,
            keywords = listOf("tags", "csv", "500", "youtube", "keywords"),
            fields = listOf(
                ToolField.TextField("tags", "Tags (comma or newline)", "android app, photo compressor, qr generator, tech review", "android app, photo compressor, qr generator, tech review", false, 3)
            ),
            execute = { inputs ->
                val tags = ToolExec.str(inputs, "tags")
                    .split(",", "\n")
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                    .distinctBy { it.lowercase() }
                val csv = tags.joinToString(", ")
                val charCount = csv.length
                ToolResultOutput(
                    headline = "$charCount / 500 chars (${tags.size} tags)",
                    metrics = listOf(
                        ToolResultMetric("Limit Status", if (charCount <= 500) "${500 - charCount} chars left" else "Over by ${charCount - 500}")
                    ),
                    detailText = csv,
                    copyText = csv
                )
            }
        ),
        // 4
        UtilityToolDef(
            id = "yt_rpm_revenue",
            title = "YouTube RPM & Revenue Estimator",
            subtitle = "Estimate ad revenue from views and RPM/CPM rates",
            category = ToolCategory.YOUTUBERS,
            keywords = listOf("rpm", "cpm", "revenue", "earnings", "monetization"),
            fields = listOf(
                ToolField.NumberField("views", "Monthly Views", "150000", "150000", allowDecimal = false),
                ToolField.NumberField("rpm", "Estimated RPM ($)", "2.80", "2.80")
            ),
            execute = { inputs ->
                val views = ToolExec.num(inputs, "views", 150000.0).coerceAtLeast(0.0)
                val rpm = ToolExec.num(inputs, "rpm", 2.80).coerceAtLeast(0.0)
                val rev = (views / 1000.0) * rpm
                ToolResultOutput(
                    headline = "$${ToolExec.fmt(rev)} / month",
                    metrics = listOf(
                        ToolResultMetric("Yearly Est.", "$${ToolExec.fmt(rev * 12.0)}"),
                        ToolResultMetric("Per 10K Views", "$${ToolExec.fmt(rpm * 10.0)}")
                    )
                )
            }
        ),
        // 5
        UtilityToolDef(
            id = "yt_watch_hours",
            title = "Monetization 4,000 Watch Hours",
            subtitle = "Calculate views needed to reach 4,000 public watch hours",
            category = ToolCategory.YOUTUBERS,
            keywords = listOf("watch", "hours", "4000", "monetization", "partner"),
            fields = listOf(
                ToolField.NumberField("currentHours", "Current Watch Hours", "1250", "1250"),
                ToolField.NumberField("avgMins", "Avg View Duration (minutes)", "4.5", "4.5")
            ),
            execute = { inputs ->
                val cur = ToolExec.num(inputs, "currentHours", 1250.0).coerceAtLeast(0.0)
                val avgMins = ToolExec.num(inputs, "avgMins", 4.5).coerceAtLeast(0.1)
                val remaining = (4000.0 - cur).coerceAtLeast(0.0)
                val viewsNeeded = ceil((remaining * 60.0) / avgMins).toLong()
                ToolResultOutput(
                    headline = "${ToolExec.fmt(viewsNeeded.toDouble(), 0)} views needed",
                    metrics = listOf(
                        ToolResultMetric("Hours Remaining", "${ToolExec.fmt(remaining)} hrs"),
                        ToolResultMetric("Progress", "${ToolExec.fmt((cur / 4000.0) * 100.0)}%")
                    )
                )
            }
        ),
        // 6
        UtilityToolDef(
            id = "yt_engagement_rate",
            title = "Video Engagement Rate",
            subtitle = "Measure likes + comments relative to total views",
            category = ToolCategory.YOUTUBERS,
            keywords = listOf("engagement", "likes", "comments", "views", "analytics"),
            fields = listOf(
                ToolField.NumberField("views", "Total Views", "25000", "25000", allowDecimal = false),
                ToolField.NumberField("likes", "Likes", "1450", "1450", allowDecimal = false),
                ToolField.NumberField("comments", "Comments", "180", "180", allowDecimal = false)
            ),
            execute = { inputs ->
                val views = ToolExec.num(inputs, "views", 25000.0).coerceAtLeast(1.0)
                val likes = ToolExec.num(inputs, "likes", 1450.0).coerceAtLeast(0.0)
                val comments = ToolExec.num(inputs, "comments", 180.0).coerceAtLeast(0.0)
                val rate = ((likes + comments) / views) * 100.0
                val tier = when {
                    rate >= 8.0 -> "Viral / High"
                    rate >= 4.0 -> "Strong"
                    rate >= 2.0 -> "Average"
                    else -> "Needs stronger CTA"
                }
                ToolResultOutput(
                    headline = "${ToolExec.fmt(rate)}%",
                    metrics = listOf(
                        ToolResultMetric("Like Ratio", "${ToolExec.fmt((likes / views) * 100.0)}%"),
                        ToolResultMetric("Benchmark", tier)
                    )
                )
            }
        ),
        // 7
        UtilityToolDef(
            id = "yt_ctr_calc",
            title = "Thumbnail CTR Calculator",
            subtitle = "Compute click-through rate from impressions and clicks",
            category = ToolCategory.YOUTUBERS,
            keywords = listOf("ctr", "impressions", "clicks", "thumbnail"),
            fields = listOf(
                ToolField.NumberField("impressions", "Impressions", "80000", "80000", allowDecimal = false),
                ToolField.NumberField("clicks", "Clicks (Views from Impressions)", "5600", "5600", allowDecimal = false)
            ),
            execute = { inputs ->
                val imp = ToolExec.num(inputs, "impressions", 80000.0).coerceAtLeast(1.0)
                val clicks = ToolExec.num(inputs, "clicks", 5600.0).coerceAtLeast(0.0)
                val ctr = (clicks / imp) * 100.0
                val bench = when {
                    ctr >= 10.0 -> "Exceptional"
                    ctr >= 6.0 -> "Above Average"
                    ctr >= 3.5 -> "Normal"
                    else -> "Test New Title/Thumbnail"
                }
                ToolResultOutput(
                    headline = "${ToolExec.fmt(ctr)}% CTR",
                    metrics = listOf(ToolResultMetric("Rating", bench))
                )
            }
        ),
        // 8
        UtilityToolDef(
            id = "yt_script_timer",
            title = "Script & Teleprompter Duration",
            subtitle = "Estimate spoken video length from your script word count",
            category = ToolCategory.YOUTUBERS,
            keywords = listOf("script", "teleprompter", "voiceover", "speaking", "wpm"),
            fields = listOf(
                ToolField.TextField("script", "Paste Video Script", "Hey everyone, today we are testing...", "Hey everyone, today we are testing the fastest way to shrink photos on your phone without losing sharpness.", false, 4),
                ToolField.ChoiceField("speed", "Speaking Pace", listOf("Calm (125 wpm)", "Natural YouTube (150 wpm)", "Fast Shorts (180 wpm)"), 1)
            ),
            execute = { inputs ->
                val script = ToolExec.str(inputs, "script")
                val words = script.trim().split(Regex("\\s+")).filter { it.isNotBlank() }.size
                val speed = ToolExec.str(inputs, "speed")
                val wpm = when {
                    speed.contains("125") -> 125.0
                    speed.contains("180") -> 180.0
                    else -> 150.0
                }
                val seconds = ((words / wpm) * 60.0).toLong()
                ToolResultOutput(
                    headline = ToolExec.formatDurationSeconds(seconds),
                    metrics = listOf(
                        ToolResultMetric("Word Count", "$words"),
                        ToolResultMetric("Pace", "${wpm.toInt()} wpm")
                    )
                )
            }
        ),
        // 9
        UtilityToolDef(
            id = "yt_chapter_formatter",
            title = "YouTube Chapter Formatter",
            subtitle = "Ensure timestamps start at 00:00 and sort cleanly",
            category = ToolCategory.YOUTUBERS,
            keywords = listOf("chapters", "timestamps", "description", "00:00"),
            fields = listOf(
                ToolField.TextField("chapters", "Chapters (time title per line)", "0:00 Intro\n1:15 Setup\n3:40 Final Results", "0:00 Intro\n1:15 Setup\n3:40 Final Results", false, 4)
            ),
            execute = { inputs ->
                val formatted = ToolExec.lines(ToolExec.str(inputs, "chapters"))
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                    .map { line ->
                        val parts = line.split(Regex("\\s+"), limit = 2)
                        val time = parts[0]
                        val normalizedTime = if (time.length == 4 && time[1] == ':') "0$time" else time
                        if (parts.size > 1) "$normalizedTime ${parts[1]}" else normalizedTime
                    }
                if (formatted.isEmpty()) return@UtilityToolDef ToolExec.err("Add timestamps like 0:00 Intro")
                val startsZero = formatted.first().startsWith("00:00") || formatted.first().startsWith("0:00")
                val out = formatted.joinToString("\n")
                ToolResultOutput(
                    headline = if (startsZero && formatted.size >= 3) "Valid Chapter Block" else "Check: Start at 00:00 (min 3)",
                    metrics = listOf(ToolResultMetric("Chapters", "${formatted.size}")),
                    detailText = out,
                    copyText = out
                )
            }
        ),
        // 10
        UtilityToolDef(
            id = "yt_upload_time",
            title = "Video Upload Time Estimator",
            subtitle = "Estimate upload duration from file size and internet speed",
            category = ToolCategory.YOUTUBERS,
            keywords = listOf("upload", "internet", "mbps", "gb", "time"),
            fields = listOf(
                ToolField.NumberField("sizeGb", "Video Size (GB)", "2.5", "2.5"),
                ToolField.NumberField("mbps", "Upload Speed (Mbps)", "20", "20")
            ),
            execute = { inputs ->
                val gb = ToolExec.num(inputs, "sizeGb", 2.5).coerceAtLeast(0.0)
                val mbps = ToolExec.num(inputs, "mbps", 20.0).coerceAtLeast(0.1)
                val megabits = gb * 1024.0 * 8.0
                val seconds = (megabits / mbps).toLong()
                ToolResultOutput(
                    headline = ToolExec.formatDurationSeconds(seconds),
                    metrics = listOf(
                        ToolResultMetric("Effective Speed", "${ToolExec.fmt(mbps / 8.0)} MB/s"),
                        ToolResultMetric("File Size", "${ToolExec.fmt(gb * 1024.0, 0)} MB")
                    )
                )
            }
        ),
        // 11
        UtilityToolDef(
            id = "yt_video_filesize",
            title = "Video Bitrate & Size Estimator",
            subtitle = "Calculate exported MP4 size from bitrate and duration",
            category = ToolCategory.YOUTUBERS,
            keywords = listOf("bitrate", "mp4", "size", "export", "video"),
            fields = listOf(
                ToolField.NumberField("minutes", "Duration (minutes)", "12", "12"),
                ToolField.NumberField("videoMbps", "Video Bitrate (Mbps)", "18", "18"),
                ToolField.NumberField("audioKbps", "Audio Bitrate (kbps)", "192", "192")
            ),
            execute = { inputs ->
                val mins = ToolExec.num(inputs, "minutes", 12.0).coerceAtLeast(0.0)
                val vMbps = ToolExec.num(inputs, "videoMbps", 18.0).coerceAtLeast(0.0)
                val aKbps = ToolExec.num(inputs, "audioKbps", 192.0).coerceAtLeast(0.0)
                val totalKbps = vMbps * 1000.0 + aKbps
                val sizeMb = (totalKbps * (mins * 60.0)) / 8192.0
                ToolResultOutput(
                    headline = "${ToolExec.fmt(sizeMb)} MB (${ToolExec.fmt(sizeMb / 1024.0)} GB)",
                    metrics = listOf(ToolResultMetric("Combined Bitrate", "${ToolExec.fmt(totalKbps / 1000.0)} Mbps"))
                )
            }
        ),
        // 12
        UtilityToolDef(
            id = "yt_comment_picker",
            title = "Giveaway Comment Winner Picker",
            subtitle = "Pick a fair random winner from a list of commenters",
            category = ToolCategory.YOUTUBERS,
            keywords = listOf("giveaway", "comment", "winner", "random", "picker"),
            fields = listOf(
                ToolField.TextField("names", "Participants (one per line)", "@ali_tech\n@sara_edits\n@hamza_yt\n@noor_studio", "@ali_tech\n@sara_edits\n@hamza_yt\n@noor_studio", false, 4)
            ),
            actionLabel = "Pick Winner",
            execute = { inputs ->
                val list = ToolExec.lines(ToolExec.str(inputs, "names")).map { it.trim() }.filter { it.isNotBlank() }.distinct()
                if (list.isEmpty()) return@UtilityToolDef ToolExec.err("Paste at least one participant")
                val winner = list.random()
                ToolResultOutput(
                    headline = "Winner: $winner",
                    metrics = listOf(ToolResultMetric("Unique Entries", "${list.size}")),
                    copyText = winner
                )
            }
        ),
        // 13
        UtilityToolDef(
            id = "yt_sub_goal_pace",
            title = "Subscriber Goal Pace",
            subtitle = "Predict how many days to reach your subscriber milestone",
            category = ToolCategory.YOUTUBERS,
            keywords = listOf("subscribers", "milestone", "growth", "days"),
            fields = listOf(
                ToolField.NumberField("current", "Current Subscribers", "650", "650", allowDecimal = false),
                ToolField.NumberField("goal", "Target Milestone", "1000", "1000", allowDecimal = false),
                ToolField.NumberField("daily", "Avg New Subs / Day", "14", "14")
            ),
            execute = { inputs ->
                val cur = ToolExec.num(inputs, "current", 650.0)
                val goal = ToolExec.num(inputs, "goal", 1000.0)
                val daily = ToolExec.num(inputs, "daily", 14.0)
                if (daily <= 0.0) return@UtilityToolDef ToolExec.err("Daily gain must be > 0")
                val rem = (goal - cur).coerceAtLeast(0.0)
                val days = ceil(rem / daily).toInt()
                ToolResultOutput(
                    headline = if (rem == 0.0) "Goal Reached!" else "$days days to target",
                    metrics = listOf(
                        ToolResultMetric("Subs Remaining", ToolExec.fmt(rem, 0)),
                        ToolResultMetric("Weeks", ToolExec.fmt(days / 7.0, 1))
                    )
                )
            }
        ),
        // 14
        UtilityToolDef(
            id = "yt_desc_cleaner",
            title = "Description Bio Formatter",
            subtitle = "Normalize line breaks and remove extra spaces for IG/YT bios",
            category = ToolCategory.YOUTUBERS,
            keywords = listOf("bio", "description", "instagram", "youtube", "format"),
            fields = listOf(
                ToolField.TextField("bio", "Bio / Description Text", "Subscribe for weekly tech.\n\n\nBusiness: mail@example.com   ", "Subscribe for weekly tech.\n\n\nBusiness: mail@example.com   ", false, 4)
            ),
            execute = { inputs ->
                val cleaned = ToolExec.lines(ToolExec.str(inputs, "bio"))
                    .map { it.trim().replace(Regex(" {2,}"), " ") }
                    .joinToString("\n")
                    .replace(Regex("\\n{3,}"), "\n\n")
                    .trim()
                ToolResultOutput(
                    headline = "${cleaned.length} characters",
                    detailText = cleaned,
                    copyText = cleaned
                )
            }
        ),
        // 15
        UtilityToolDef(
            id = "yt_hook_checker",
            title = "Shorts / Reels Hook Timing",
            subtitle = "Check if your opening hook fits inside the critical first 3s",
            category = ToolCategory.YOUTUBERS,
            keywords = listOf("hook", "shorts", "reels", "tiktok", "3 seconds"),
            fields = listOf(
                ToolField.TextField("hook", "Opening Hook Sentence", "Stop doing this one mistake when exporting photos!", "Stop doing this one mistake when exporting photos!")
            ),
            execute = { inputs ->
                val hook = ToolExec.str(inputs, "hook")
                val words = hook.trim().split(Regex("\\s+")).filter { it.isNotBlank() }.size
                val estSecs = words / 2.8
                val verdict = when {
                    words == 0 -> "Enter your hook"
                    estSecs <= 3.0 -> "Punchy! Fits under 3 seconds"
                    estSecs <= 4.5 -> "Slightly long — trim 2–3 words"
                    else -> "Too slow for Shorts/Reels"
                }
                ToolResultOutput(
                    headline = "~${ToolExec.fmt(estSecs, 1)}s spoken ($words words)",
                    metrics = listOf(ToolResultMetric("Hook Verdict", verdict))
                )
            }
        ),
        // 16
        UtilityToolDef(
            id = "yt_sponsor_rate",
            title = "Sponsorship Rate Estimator",
            subtitle = "Estimate fair brand integration pricing from avg views",
            category = ToolCategory.YOUTUBERS,
            keywords = listOf("sponsor", "brand", "deal", "cpm", "pricing"),
            fields = listOf(
                ToolField.NumberField("avgViews", "Avg Views per Video (30d)", "40000", "40000", allowDecimal = false),
                ToolField.NumberField("cpm", "Niche CPM ($15–$50)", "25", "25")
            ),
            execute = { inputs ->
                val views = ToolExec.num(inputs, "avgViews", 40000.0).coerceAtLeast(0.0)
                val cpm = ToolExec.num(inputs, "cpm", 25.0).coerceAtLeast(1.0)
                val integration = (views / 1000.0) * cpm
                val dedicated = integration * 2.2
                ToolResultOutput(
                    headline = "$${ToolExec.fmt(integration)} (60s Integration)",
                    metrics = listOf(ToolResultMetric("Dedicated Video", "$${ToolExec.fmt(dedicated)}"))
                )
            }
        ),
        // 17
        UtilityToolDef(
            id = "yt_shorts_res",
            title = "Shorts / 4K Resolution Helper",
            subtitle = "Quick dimensions for YouTube 16:9, Shorts 9:16, & Thumbnails",
            category = ToolCategory.YOUTUBERS,
            keywords = listOf("resolution", "shorts", "4k", "1080p", "thumbnail"),
            fields = listOf(
                ToolField.ChoiceField(
                    "preset",
                    "Target Format",
                    listOf("YouTube 1080p", "YouTube 4K UHD", "Shorts / Reels 9:16", "YouTube Thumbnail", "Square 1:1 Post"),
                    0
                )
            ),
            execute = { inputs ->
                val p = ToolExec.str(inputs, "preset")
                val (dims, ratio, tip) = when {
                    p.contains("4K") -> Triple("3840 × 2160 px", "16:9", "Export 35–45 Mbps H.264/HEVC")
                    p.contains("Shorts") -> Triple("1080 × 1920 px", "9:16", "Keep text clear of bottom 25% UI")
                    p.contains("Thumbnail") -> Triple("1280 × 720 px", "16:9", "Max 2 MB JPG/PNG")
                    p.contains("Square") -> Triple("1080 × 1080 px", "1:1", "Best for Community posts")
                    else -> Triple("1920 × 1080 px", "16:9", "Export 12–18 Mbps MP4")
                }
                ToolResultOutput(
                    headline = dims,
                    metrics = listOf(ToolResultMetric("Aspect Ratio", ratio)),
                    detailText = tip,
                    copyText = dims
                )
            }
        ),
        // 18
        UtilityToolDef(
            id = "yt_ab_winner",
            title = "Thumbnail A/B Test Analyzer",
            subtitle = "Compare clicks/impressions of Variant A vs B to see lift",
            category = ToolCategory.YOUTUBERS,
            keywords = listOf("ab", "test", "thumbnail", "ctr", "split"),
            fields = listOf(
                ToolField.NumberField("impA", "Thumbnail A Impressions", "5000", "5000", allowDecimal = false),
                ToolField.NumberField("clkA", "Thumbnail A Clicks", "260", "260", allowDecimal = false),
                ToolField.NumberField("impB", "Thumbnail B Impressions", "5000", "5000", allowDecimal = false),
                ToolField.NumberField("clkB", "Thumbnail B Clicks", "340", "340", allowDecimal = false)
            ),
            execute = { inputs ->
                val ia = ToolExec.num(inputs, "impA", 5000.0).coerceAtLeast(1.0)
                val ca = ToolExec.num(inputs, "clkA", 260.0).coerceAtLeast(0.0)
                val ib = ToolExec.num(inputs, "impB", 5000.0).coerceAtLeast(1.0)
                val cb = ToolExec.num(inputs, "clkB", 340.0).coerceAtLeast(0.0)
                val ctrA = (ca / ia) * 100.0
                val ctrB = (cb / ib) * 100.0
                val winner = when {
                    ctrB > ctrA -> "B leads (+${ToolExec.fmt(ctrB - ctrA)}% pts)"
                    ctrA > ctrB -> "A leads (+${ToolExec.fmt(ctrA - ctrB)}% pts)"
                    else -> "Tied"
                }
                ToolResultOutput(
                    headline = winner,
                    metrics = listOf(
                        ToolResultMetric("CTR A", "${ToolExec.fmt(ctrA)}%"),
                        ToolResultMetric("CTR B", "${ToolExec.fmt(ctrB)}%")
                    )
                )
            }
        ),
        // 19
        UtilityToolDef(
            id = "yt_frame_timecode",
            title = "Frame Number to Timecode",
            subtitle = "Convert frame counts to HH:MM:SS:FF at 24/30/60 fps",
            category = ToolCategory.YOUTUBERS,
            keywords = listOf("frame", "timecode", "fps", "premiere", "resolve"),
            fields = listOf(
                ToolField.NumberField("frames", "Total Frames", "5400", "5400", allowDecimal = false),
                ToolField.ChoiceField("fps", "Frame Rate", listOf("24 fps", "25 fps", "30 fps", "60 fps"), 2)
            ),
            execute = { inputs ->
                val total = ToolExec.intVal(inputs, "frames", 5400).coerceAtLeast(0)
                val fps = ToolExec.str(inputs, "fps", "30 fps").substringBefore(" ").toIntOrNull() ?: 30
                val ff = total % fps
                val totalSec = total / fps
                val ss = totalSec % 60
                val mm = (totalSec / 60) % 60
                val hh = totalSec / 3600
                val tc = "%02d:%02d:%02d:%02d".format(hh, mm, ss, ff)
                ToolResultOutput(
                    headline = tc,
                    metrics = listOf(ToolResultMetric("Seconds", ToolExec.fmt(total.toDouble() / fps))),
                    copyText = tc
                )
            }
        ),
        // 20
        UtilityToolDef(
            id = "yt_podcast_size",
            title = "Podcast Audio Size Estimator",
            subtitle = "Estimate MP3 or WAV audio recording storage per episode",
            category = ToolCategory.YOUTUBERS,
            keywords = listOf("podcast", "audio", "mp3", "wav", "storage"),
            fields = listOf(
                ToolField.NumberField("mins", "Episode Length (minutes)", "45", "45"),
                ToolField.ChoiceField("format", "Audio Quality", listOf("MP3 128 kbps", "MP3 320 kbps", "WAV 16-bit Stereo", "WAV 24-bit Stereo"), 0)
            ),
            execute = { inputs ->
                val mins = ToolExec.num(inputs, "mins", 45.0).coerceAtLeast(0.0)
                val fmtLabel = ToolExec.str(inputs, "format")
                val kbps = when {
                    fmtLabel.contains("320") -> 320.0
                    fmtLabel.contains("16-bit") -> 1411.2
                    fmtLabel.contains("24-bit") -> 2116.8
                    else -> 128.0
                }
                val mb = (kbps * mins * 60.0) / 8192.0
                ToolResultOutput(
                    headline = "${ToolExec.fmt(mb)} MB",
                    metrics = listOf(ToolResultMetric("Bitrate", "${ToolExec.fmt(kbps, 0)} kbps"))
                )
            }
        )
    )
}
