package com.raremind.tools.domain.tools.categories

import com.raremind.tools.domain.tools.ToolCategory
import com.raremind.tools.domain.tools.ToolExec
import com.raremind.tools.domain.tools.ToolField
import com.raremind.tools.domain.tools.ToolKind
import com.raremind.tools.domain.tools.ToolResultMetric
import com.raremind.tools.domain.tools.ToolResultOutput
import com.raremind.tools.domain.tools.UtilityToolDef
import java.util.Locale
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt

object MediaJellyTools {
    private fun m(
        id: String,
        title: String,
        subtitle: String,
        kw: List<String>,
        fields: List<ToolField> = emptyList(),
        action: String = "Calculate",
        exec: (Map<String, String>) -> ToolResultOutput
    ) = UtilityToolDef(id, title, subtitle, ToolCategory.MEDIA, kw, fields = fields, actionLabel = action, execute = exec)

    private fun nativeMedia(
        id: String,
        title: String,
        subtitle: String,
        op: String,
        kw: List<String>,
        fields: List<ToolField> = emptyList()
    ) = UtilityToolDef(id, title, subtitle, ToolCategory.MEDIA, kw, kind = ToolKind.NATIVE_MEDIA_OP, nativeOp = op, fields = fields)

    val all: List<UtilityToolDef> = listOf(
        // 1
        nativeMedia("media_inspector", "Audio & Video Metadata Inspector", "Read duration, resolution, codec MIME, bitrate & sample rate", "media_inspect", listOf("metadata", "video", "audio", "inspect")),
        // 2
        nativeMedia("media_video_frame", "Video Frame Snapshot Extractor", "Extract a crisp PNG frame from any video timestamp (ms)", "video_frame", listOf("video", "frame", "screenshot", "png"),
            listOf(ToolField.NumberField("a", "Timestamp (ms)", "1500", "1500", false))),
        // 3
        UtilityToolDef("media_tap_bpm", "Live Tap Tempo & BPM Counter", "Tap on the beat to measure exact tempo BPM and ms interval", ToolCategory.MEDIA,
            listOf("bpm", "tempo", "music", "tap"), kind = ToolKind.TAP_TEMPO_BPM),
        // 4
        m("media_video_size", "Video File Size & Bitrate Estimator", "Estimate MP4/MKV size from video + audio bitrate & duration", listOf("video", "bitrate", "mb", "gb"),
            listOf(
                ToolField.NumberField("min", "Duration (minutes)", "10", "10"),
                ToolField.NumberField("vmbps", "Video Bitrate (Mbps)", "8", "8"),
                ToolField.NumberField("akbps", "Audio Bitrate (kbps)", "192", "192", false)
            )) { p ->
            val sec = ToolExec.num(p, "min", 10.0) * 60.0
            val totalKbps = ToolExec.num(p, "vmbps", 8.0) * 1000.0 + ToolExec.num(p, "akbps", 192.0)
            val totalMb = (totalKbps * sec) / 8192.0
            ToolResultOutput(
                headline = if (totalMb >= 1024) "${ToolExec.fmt(totalMb / 1024.0)} GB" else "${ToolExec.fmt(totalMb, 1)} MB",
                metrics = listOf(
                    ToolResultMetric("Total Bitrate", "${ToolExec.fmt(totalKbps, 0)} kbps"),
                    ToolResultMetric("Duration", "${ToolExec.fmt(sec, 0)} sec")
                )
            )
        },
        // 5
        m("media_audio_size", "Uncompressed WAV / PCM Audio Size", "Calculate WAV file size by sample rate, bit depth, channels & duration", listOf("wav", "audio", "pcm", "bitrate"),
            listOf(
                ToolField.NumberField("min", "Duration (minutes)", "4", "4"),
                ToolField.ChoiceField("sr", "Sample Rate", listOf("44100 Hz", "48000 Hz", "96000 Hz"), 1),
                ToolField.ChoiceField("bd", "Bit Depth", listOf("16-bit", "24-bit", "32-bit"), 1),
                ToolField.ChoiceField("ch", "Channels", listOf("Stereo (2)", "Mono (1)"), 0)
            )) { p ->
            val sec = ToolExec.num(p, "min", 4.0) * 60.0
            val sr = ToolExec.str(p, "sr", "48000 Hz").substringBefore(" ").toDoubleOrNull() ?: 48000.0
            val bd = ToolExec.str(p, "bd", "24-bit").substringBefore("-").toDoubleOrNull() ?: 24.0
            val ch = if (ToolExec.str(p, "ch").startsWith("Mono")) 1.0 else 2.0
            val mb = (sr * bd * ch * sec) / (8.0 * 1024.0 * 1024.0)
            val kbps = (sr * bd * ch) / 1000.0
            ToolResultOutput("${ToolExec.fmt(mb)} MB WAV", metrics = listOf(ToolResultMetric("Bitrate", "${ToolExec.fmt(kbps, 0)} kbps")))
        },
        // 6
        m("media_180_shutter", "180° Shutter Angle & Motion Blur", "Calculate cinema shutter speed and ND stop helper from FPS", listOf("fps", "shutter", "cinema", "camera"),
            listOf(ToolField.NumberField("fps", "Frame Rate (FPS)", "24", "24"))) { p ->
            val fps = ToolExec.num(p, "fps", 24.0).coerceAtLeast(1.0)
            val denom = (fps * 2.0).roundToInt()
            val frameMs = 1000.0 / fps
            ToolResultOutput("1/${denom} sec", metrics = listOf(ToolResultMetric("Frame Time", "${ToolExec.fmt(frameMs)} ms"), ToolResultMetric("360° Shutter", "1/${fps.roundToInt()} s")))
        },
        // 7
        m("media_slow_mo_fps", "Slow-Motion Playback Speed Calc", "Compute playback duration and slow-down factor from shoot & timeline FPS", listOf("slowmo", "fps", "speed"),
            listOf(
                ToolField.NumberField("shoot", "Camera FPS", "120", "120", false),
                ToolField.NumberField("base", "Timeline FPS", "24", "24", false),
                ToolField.NumberField("clip", "Recorded Clip (sec)", "5", "5")
            )) { p ->
            val shoot = ToolExec.num(p, "shoot", 120.0).coerceAtLeast(1.0)
            val base = ToolExec.num(p, "base", 24.0).coerceAtLeast(1.0)
            val clip = ToolExec.num(p, "clip", 5.0)
            val factor = shoot / base
            val speedPct = (base / shoot) * 100.0
            ToolResultOutput("${ToolExec.fmt(clip * factor)} sec output", metrics = listOf(ToolResultMetric("Speed", "${ToolExec.fmt(speedPct, 1)}%"), ToolResultMetric("Slow Factor", "${ToolExec.fmt(factor, 1)}x")))
        },
        // 8
        m("media_timelapse_shots", "Timelapse Interval & Shot Count", "Calculate total shots, storage MB & shooting interval", listOf("timelapse", "interval", "camera"),
            listOf(
                ToolField.NumberField("outSec", "Final Clip Length (sec)", "15", "15"),
                ToolField.NumberField("fps", "Output FPS", "30", "30", false),
                ToolField.NumberField("realMin", "Real-World Event (min)", "60", "60")
            )) { p ->
            val outSec = ToolExec.num(p, "outSec", 15.0)
            val fps = ToolExec.num(p, "fps", 30.0)
            val realSec = ToolExec.num(p, "realMin", 60.0) * 60.0
            val shots = (outSec * fps).roundToInt().coerceAtLeast(1)
            val interval = realSec / shots
            ToolResultOutput("$shots photos · Every ${ToolExec.fmt(interval, 1)}s", metrics = listOf(ToolResultMetric("Est. RAW (25MB)", "${ToolExec.fmt(shots * 25.0 / 1024.0)} GB")))
        },
        // 9
        m("media_bpm_delay", "BPM to Delay (ms) & Reverb Pre-Delay", "Convert song BPM to 1/4, 1/8, 1/16, dotted & triplet ms values", listOf("bpm", "delay", "reverb", "music"),
            listOf(ToolField.NumberField("bpm", "Tempo (BPM)", "128", "128"))) { p ->
            val bpm = ToolExec.num(p, "bpm", 128.0).coerceIn(20.0, 350.0)
            val quarter = 60000.0 / bpm
            val d = buildString {
                appendLine("1/1 Whole: ${ToolExec.fmt(quarter * 4.0, 1)} ms")
                appendLine("1/2 Half: ${ToolExec.fmt(quarter * 2.0, 1)} ms")
                appendLine("1/4 Quarter: ${ToolExec.fmt(quarter, 1)} ms")
                appendLine("1/8 Eighth: ${ToolExec.fmt(quarter / 2.0, 1)} ms")
                appendLine("1/8 Dotted: ${ToolExec.fmt((quarter / 2.0) * 1.5, 1)} ms")
                appendLine("1/8 Triplet: ${ToolExec.fmt((quarter / 2.0) * (2.0 / 3.0), 1)} ms")
                append("1/16 Sixteenth: ${ToolExec.fmt(quarter / 4.0, 1)} ms")
            }
            ToolResultOutput("${ToolExec.fmt(quarter, 1)} ms (1/4 note)", detailText = d, copyText = d)
        },
        // 10
        m("media_note_freq", "Musical Note Frequency (Hz) & MIDI", "Get exact Hz frequency and MIDI note number for A4=440Hz", listOf("pitch", "hz", "note", "midi"),
            listOf(
                ToolField.ChoiceField("note", "Note", listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B"), 9),
                ToolField.NumberField("oct", "Octave (-1 to 8)", "4", "4", false),
                ToolField.NumberField("a4", "A4 Tuning (Hz)", "440", "440")
            )) { p ->
            val names = listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")
            val idx = names.indexOf(ToolExec.str(p, "note", "A")).coerceAtLeast(0)
            val oct = ToolExec.intVal(p, "oct", 4).coerceIn(-1, 8)
            val a4 = ToolExec.num(p, "a4", 440.0).coerceIn(400.0, 480.0)
            val midi = (oct + 1) * 12 + idx
            val hz = a4 * 2.0.pow((midi - 69) / 12.0)
            ToolResultOutput("${ToolExec.fmt(hz, 2)} Hz", metrics = listOf(ToolResultMetric("MIDI #", "$midi"), ToolResultMetric("Note", "${names[idx]}$oct")))
        },
        // 11
        m("media_semitone_bpm", "Audio Pitch Shift ↔ BPM Change", "Calculate semitone shift when speeding/slowing audio tempo", listOf("pitch", "semitone", "bpm", "dj"),
            listOf(
                ToolField.NumberField("oldBpm", "Original BPM", "120", "120"),
                ToolField.NumberField("newBpm", "Target BPM", "128", "128")
            )) { p ->
            val o = ToolExec.num(p, "oldBpm", 120.0).coerceAtLeast(1.0)
            val n = ToolExec.num(p, "newBpm", 128.0).coerceAtLeast(1.0)
            val pct = ((n - o) / o) * 100.0
            val semis = 12.0 * (ln(n / o) / ln(2.0))
            ToolResultOutput("${if (pct >= 0) "+" else ""}${ToolExec.fmt(pct, 2)}% speed", metrics = listOf(ToolResultMetric("Pitch Shift", "${ToolExec.fmt(semis, 2)} st")))
        },
        // 12
        m("media_srt_to_vtt", "SRT ↔ WebVTT Subtitle Converter", "Convert SubRip (.srt) timestamps into HTML5 WebVTT (.vtt)", listOf("srt", "vtt", "subtitle", "captions"),
            listOf(ToolField.TextField("srt", "SRT Input", "1\n00:00:01,200 --> 00:00:04,500\nWelcome to Rare Tools.\n\n2\n00:00:05,000 --> 00:00:08,100\nFast local processing.", "1\n00:00:01,200 --> 00:00:04,500\nWelcome to Rare Tools.", false, 5)), "Convert") { p ->
            val raw = ToolExec.str(p, "srt").trim()
            val body = raw.replace(Regex("(\\d{2}:\\d{2}:\\d{2}),(\\d{3})"), "$1.$2")
            val out = if (body.startsWith("WEBVTT")) body else "WEBVTT\n\n$body"
            ToolResultOutput("Converted to WebVTT", detailText = out, copyText = out)
        },
        // 13
        m("media_srt_shift", "Subtitle Timestamp Shifter", "Delay or advance all SRT/VTT cue times by N milliseconds", listOf("subtitle", "sync", "shift", "srt"),
            listOf(
                ToolField.TextField("srt", "SRT/VTT Text", "00:00:05,000 --> 00:00:08,500\nAudio synced line.", "00:00:05,000 --> 00:00:08,500\nAudio synced line.", false, 4),
                ToolField.NumberField("ms", "Offset (ms, +/-)", "1500", "1500", false)
            ), "Shift") { p ->
            val offset = ToolExec.intVal(p, "ms", 1500).toLong()
            val regex = Regex("(\\d{2}):(\\d{2}):(\\d{2})([,.])(\\d{3})")
            val out = regex.replace(ToolExec.str(p, "srt")) { mr ->
                val h = mr.groupValues[1].toLong()
                val min = mr.groupValues[2].toLong()
                val s = mr.groupValues[3].toLong()
                val sep = mr.groupValues[4]
                val ms = mr.groupValues[5].toLong()
                val total = (h * 3600000L + min * 60000L + s * 1000L + ms + offset).coerceAtLeast(0L)
                val nh = total / 3600000L
                val nm = (total % 3600000L) / 60000L
                val ns = (total % 60000L) / 1000L
                val nms = total % 1000L
                String.format(Locale.US, "%02d:%02d:%02d%s%03d", nh, nm, ns, sep, nms)
            }
            ToolResultOutput("Shifted by ${offset}ms", detailText = out, copyText = out)
        },
        // 14
        m("media_podcast_bandwidth", "Podcast Monthly Bandwidth Estimator", "Estimate hosting GB needed from episode MB and downloads", listOf("podcast", "bandwidth", "mp3"),
            listOf(
                ToolField.NumberField("min", "Episode Length (min)", "45", "45"),
                ToolField.NumberField("kbps", "MP3 Bitrate (kbps)", "128", "128", false),
                ToolField.NumberField("dl", "Downloads / Episode", "2500", "2500", false),
                ToolField.NumberField("eps", "Episodes / Month", "4", "4", false)
            )) { p ->
            val epMb = (ToolExec.num(p, "min", 45.0) * 60.0 * ToolExec.num(p, "kbps", 128.0)) / 8192.0
            val totalGb = (epMb * ToolExec.num(p, "dl", 2500.0) * ToolExec.num(p, "eps", 4.0)) / 1024.0
            ToolResultOutput("${ToolExec.fmt(totalGb, 1)} GB / month", metrics = listOf(ToolResultMetric("Episode Size", "${ToolExec.fmt(epMb, 1)} MB")))
        },
        // 15
        m("media_lufs_targets", "Streaming Audio Loudness (LUFS) Guide", "Reference LUFS & True Peak ceilings for YouTube, Spotify, Podcasts & TV", listOf("lufs", "mastering", "loudness"),
            listOf(ToolField.ChoiceField("plat", "Platform", listOf("Spotify (-14 LUFS)", "YouTube (-14 LUFS)", "Apple Music (-16 LUFS)", "Podcasts (-16 LUFS)", "TikTok / Reels (-14 LUFS)", "Broadcast EBU R128 (-23 LUFS)"), 0)), "Check Target") { p ->
            val sel = ToolExec.str(p, "plat")
            val peak = if (sel.contains("Apple")) "-1.0 dBTP" else if (sel.contains("Broadcast")) "-1.0 dBTP" else "-1.0 dBTP (or -2 dBTP for loud tracks)"
            ToolResultOutput(sel, metrics = listOf(ToolResultMetric("Max True Peak", peak)))
        },
        // 16
        m("media_ffmpeg_builder", "FFmpeg Video Command Builder", "Generate clean FFmpeg CLI commands for compress, trim, GIF & MP3", listOf("ffmpeg", "cli", "video", "convert"),
            listOf(
                ToolField.TextField("inF", "Input File", "input.mp4", "input.mp4"),
                ToolField.ChoiceField("task", "Preset", listOf("Compress H.264 (CRF 23)", "Extract MP3 Audio", "Trim Clip (00:10 -> 00:30)", "Convert to Loop GIF", "Strip Audio Track"), 0)
            ), "Generate") { p ->
            val inp = ToolExec.str(p, "inF", "input.mp4")
            val cmd = when (ToolExec.str(p, "task")) {
                "Extract MP3 Audio" -> "ffmpeg -i \"$inp\" -vn -acodec libmp3lame -q:a 2 \"output.mp3\""
                "Trim Clip (00:10 -> 00:30)" -> "ffmpeg -ss 00:00:10 -to 00:00:30 -i \"$inp\" -c copy \"trimmed.mp4\""
                "Convert to Loop GIF" -> "ffmpeg -i \"$inp\" -vf \"fps=15,scale=640:-1:flags=lanczos\" \"loop.gif\""
                "Strip Audio Track" -> "ffmpeg -i \"$inp\" -c copy -an \"muted.mp4\""
                else -> "ffmpeg -i \"$inp\" -vcodec libx264 -crf 23 -preset medium -acodec aac -b:a 128k \"compressed.mp4\""
            }
            ToolResultOutput("FFmpeg Command Ready", detailText = cmd, copyText = cmd)
        },
        // 17
        m("media_timecode_calc", "SMPTE Timecode Frame Converter", "Convert HH:MM:SS:FF timecode to total frames and seconds", listOf("timecode", "smpte", "frames"),
            listOf(
                ToolField.TextField("tc", "Timecode (HH:MM:SS:FF)", "00:02:15:12", "00:02:15:12"),
                ToolField.NumberField("fps", "FPS", "24", "24", false)
            )) { p ->
            val parts = ToolExec.str(p, "tc", "00:02:15:12").split(":").mapNotNull { it.toLongOrNull() }
            if (parts.size != 4) return@m ToolExec.err("Use HH:MM:SS:FF format")
            val fps = ToolExec.intVal(p, "fps", 24).coerceAtLeast(1)
            val totalSec = parts[0] * 3600 + parts[1] * 60 + parts[2]
            val frames = totalSec * fps + parts[3]
            ToolResultOutput("$frames frames", metrics = listOf(ToolResultMetric("Seconds", "${ToolExec.fmt(frames.toDouble() / fps)} s")))
        },
        // 18
        m("media_stream_bitrate", "Live Stream Recommended Bitrate", "Find upload Mbps & OBS bitrate for 720p/1080p/4K at 30/60fps", listOf("obs", "twitch", "youtube", "streaming"),
            listOf(
                ToolField.ChoiceField("res", "Resolution", listOf("720p HD", "1080p FHD", "1440p QHD", "2160p 4K"), 1),
                ToolField.ChoiceField("fps", "Framerate", listOf("30 FPS", "60 FPS"), 1)
            ), "Recommend") { p ->
            val is60 = ToolExec.str(p, "fps").contains("60")
            val kbps = when (ToolExec.str(p, "res")) {
                "720p HD" -> if (is60) 4500 else 3000
                "1440p QHD" -> if (is60) 18000 else 12000
                "2160p 4K" -> if (is60) 40000 else 25000
                else -> if (is60) 6000 else 4500
            }
            ToolResultOutput("$kbps kbps Video", metrics = listOf(ToolResultMetric("Min Upload", "${ToolExec.fmt((kbps * 1.35) / 1000.0, 1)} Mbps"), ToolResultMetric("Audio", "160 kbps AAC")))
        },
        // 19
        m("media_decibel_ratio", "Decibel (dB) Power & Voltage Gain", "Convert voltage/amplitude ratio or power ratio to dB", listOf("decibel", "db", "gain", "audio"),
            listOf(ToolField.NumberField("r", "Amplitude Ratio (e.g. 2.0)", "2.0", "2.0"))) { p ->
            val r = ToolExec.num(p, "r", 2.0).coerceAtLeast(0.0001)
            val dbAmp = 20.0 * kotlin.math.log10(r)
            val dbPow = 10.0 * kotlin.math.log10(r)
            ToolResultOutput("${ToolExec.fmt(dbAmp, 2)} dB (Amp)", metrics = listOf(ToolResultMetric("Power Ratio", "${ToolExec.fmt(dbPow, 2)} dB")))
        },
        // 20
        m("media_crop_sensor", "Camera Crop Factor & Equivalent Lens", "Calculate 35mm full-frame focal length & aperture equivalent", listOf("camera", "lens", "crop factor", "mm"),
            listOf(
                ToolField.NumberField("mm", "Lens Focal Length (mm)", "35", "35"),
                ToolField.NumberField("f", "Aperture f/", "1.8", "1.8"),
                ToolField.ChoiceField("sensor", "Sensor", listOf("APS-C Canon (1.6x)", "APS-C Sony/Nikon (1.5x)", "Micro 4/3 (2.0x)", "1-inch (2.7x)"), 1)
            )) { p ->
            val factor = when {
                ToolExec.str(p, "sensor").contains("1.6") -> 1.6
                ToolExec.str(p, "sensor").contains("2.0") -> 2.0
                ToolExec.str(p, "sensor").contains("2.7") -> 2.7
                else -> 1.5
            }
            val eqMm = ToolExec.num(p, "mm", 35.0) * factor
            val eqF = ToolExec.num(p, "f", 1.8) * factor
            ToolResultOutput("${ToolExec.fmt(eqMm, 0)}mm eq. · f/${ToolExec.fmt(eqF, 1)}")
        },
        // 21
        m("media_yt_timestamp_url", "YouTube Timestamp Link Generator", "Build deep-link ?t=XXs URLs for specific video moments", listOf("youtube", "timestamp", "url"),
            listOf(
                ToolField.TextField("url", "YouTube URL", "https://youtu.be/dQw4w9WgXcQ", "https://youtu.be/dQw4w9WgXcQ"),
                ToolField.NumberField("min", "Minutes", "2", "2", false),
                ToolField.NumberField("sec", "Seconds", "15", "15", false)
            ), "Build Link") { p ->
            val u = ToolExec.str(p, "url", "https://youtu.be/dQw4w9WgXcQ").trim()
            val sec = ToolExec.intVal(p, "min", 0) * 60 + ToolExec.intVal(p, "sec", 0)
            val joiner = if ("?" in u) "&" else "?"
            val out = "${u}${joiner}t=${sec}s"
            ToolResultOutput("Starts at ${sec}s", detailText = out, copyText = out)
        },
        // 22
        m("media_voiceover_words", "Voiceover & Script Timing Calc", "Estimate spoken voiceover duration from word count and WPM", listOf("voiceover", "script", "narrator", "wpm"),
            listOf(
                ToolField.NumberField("words", "Script Words", "450", "450", false),
                ToolField.ChoiceField("pace", "Delivery Pace", listOf("Slow / Documentary (120 WPM)", "Normal / Natural (150 WPM)", "Fast / Ad Read (175 WPM)"), 1)
            )) { p ->
            val words = ToolExec.num(p, "words", 450.0)
            val wpm = when {
                ToolExec.str(p, "pace").contains("120") -> 120.0
                ToolExec.str(p, "pace").contains("175") -> 175.0
                else -> 150.0
            }
            val sec = ((words / wpm) * 60.0).toLong()
            ToolResultOutput(ToolExec.formatDurationSeconds(sec), metrics = listOf(ToolResultMetric("Pace", "${wpm.toInt()} WPM")))
        },
        // 23
        m("media_speaker_delay", "Sound Distance & Speaker Delay", "Calculate sound travel delay (ms) at temperature (°C)", listOf("sound", "speed", "delay", "audio"),
            listOf(
                ToolField.NumberField("m", "Distance (meters)", "15", "15"),
                ToolField.NumberField("temp", "Air Temp (°C)", "22", "22")
            )) { p ->
            val c = 331.3 + 0.606 * ToolExec.num(p, "temp", 22.0)
            val ms = (ToolExec.num(p, "m", 15.0) / c) * 1000.0
            ToolResultOutput("${ToolExec.fmt(ms, 2)} ms", metrics = listOf(ToolResultMetric("Speed of Sound", "${ToolExec.fmt(c, 1)} m/s")))
        },
        // 24
        m("media_room_mode", "Acoustic Standing Wave (Room Mode)", "Compute lowest axial bass resonance Hz from room length", listOf("acoustics", "studio", "bass", "hz"),
            listOf(ToolField.NumberField("len", "Room Length (meters)", "4.5", "4.5"))) { p ->
            val l = ToolExec.num(p, "len", 4.5).coerceAtLeast(0.5)
            val f1 = 343.0 / (2.0 * l)
            ToolResultOutput("${ToolExec.fmt(f1, 1)} Hz Fundamental", metrics = listOf(ToolResultMetric("2nd Harmonic", "${ToolExec.fmt(f1 * 2, 1)} Hz"), ToolResultMetric("3rd Harmonic", "${ToolExec.fmt(f1 * 3, 1)} Hz")))
        },
        // 25
        m("media_video_storage", "SD Card / Recording Time Calc", "Calculate max recording hours from card GB and camera Mbps", listOf("sd card", "camera", "recording", "gb"),
            listOf(
                ToolField.NumberField("gb", "Card Size (GB)", "128", "128"),
                ToolField.NumberField("mbps", "Camera Bitrate (Mbps)", "100", "100")
            )) { p ->
            val gb = ToolExec.num(p, "gb", 128.0) * 0.92
            val mbps = ToolExec.num(p, "mbps", 100.0).coerceAtLeast(1.0)
            val sec = (gb * 8192.0) / mbps
            val hrs = sec / 3600.0
            ToolResultOutput("${ToolExec.fmt(hrs, 2)} hours", metrics = listOf(ToolResultMetric("Minutes", "${ToolExec.fmt(sec / 60.0, 0)} min")))
        },
        // 26
        m("media_playlist_dur", "Playlist Total Duration Adder", "Sum MM:SS or HH:MM:SS track lengths cleanly", listOf("playlist", "duration", "sum", "time"),
            listOf(ToolField.TextField("tracks", "Track Times (1 per line)", "03:42\n04:18\n05:09\n02:55", "03:42\n04:18\n05:09\n02:55", false, 4)), "Sum Durations") { p ->
            var total = 0L
            var count = 0
            ToolExec.lines(ToolExec.str(p, "tracks")).forEach { line ->
                val parts = line.trim().split(":").mapNotNull { it.toLongOrNull() }
                when (parts.size) {
                    2 -> { total += parts[0] * 60 + parts[1]; count++ }
                    3 -> { total += parts[0] * 3600 + parts[1] * 60 + parts[2]; count++ }
                }
            }
            ToolResultOutput(ToolExec.formatDurationSeconds(total), metrics = listOf(ToolResultMetric("Tracks", "$count"), ToolResultMetric("Total Sec", "$total")))
        },
        // 27
        m("media_bpm_bars", "Bars & Beats to Song Duration", "Calculate track length from BPM, bars & time signature", listOf("bars", "beats", "bpm", "song"),
            listOf(
                ToolField.NumberField("bpm", "BPM", "120", "120"),
                ToolField.NumberField("bars", "Bars", "64", "64", false),
                ToolField.NumberField("bpb", "Beats / Bar", "4", "4", false)
            )) { p ->
            val bpm = ToolExec.num(p, "bpm", 120.0).coerceAtLeast(1.0)
            val beats = ToolExec.num(p, "bars", 64.0) * ToolExec.num(p, "bpb", 4.0)
            val sec = ((beats / bpm) * 60.0).toLong()
            ToolResultOutput(ToolExec.formatDurationSeconds(sec), metrics = listOf(ToolResultMetric("Total Beats", "${beats.toInt()}")))
        },
        // 28
        m("media_metronome_sub", "Musical Subdivision Ratios Calc", "Compare 8th, triplet, 16th, quintuplet & septuplet ms gaps", listOf("rhythm", "triplet", "subdivision"),
            listOf(ToolField.NumberField("bpm", "Tempo (BPM)", "100", "100"))) { p ->
            val beatMs = 60000.0 / ToolExec.num(p, "bpm", 100.0).coerceAtLeast(1.0)
            val d = "Quarter (1): ${ToolExec.fmt(beatMs, 1)} ms\nEighth (2): ${ToolExec.fmt(beatMs / 2, 1)} ms\nTriplet (3): ${ToolExec.fmt(beatMs / 3, 1)} ms\nSixteenth (4): ${ToolExec.fmt(beatMs / 4, 1)} ms\nQuintuplet (5): ${ToolExec.fmt(beatMs / 5, 1)} ms"
            ToolResultOutput("${ToolExec.fmt(beatMs, 1)} ms/beat", detailText = d, copyText = d)
        },
        // 29
        m("media_screen_diag", "Screen Size, Width & Height (16:9)", "Calculate physical width & height (cm/in) from diagonal inches", listOf("tv", "monitor", "inches", "dimensions"),
            listOf(
                ToolField.NumberField("diag", "Diagonal (inches)", "55", "55"),
                ToolField.ChoiceField("ar", "Aspect", listOf("16:9", "21:9", "16:10", "4:3"), 0)
            )) { p ->
            val (aw, ah) = when (ToolExec.str(p, "ar")) {
                "21:9" -> 21.0 to 9.0
                "16:10" -> 16.0 to 10.0
                "4:3" -> 4.0 to 3.0
                else -> 16.0 to 9.0
            }
            val diag = ToolExec.num(p, "diag", 55.0)
            val hyp = kotlin.math.sqrt(aw * aw + ah * ah)
            val win = diag * (aw / hyp)
            val hin = diag * (ah / hyp)
            ToolResultOutput("${ToolExec.fmt(win, 1)} x ${ToolExec.fmt(hin, 1)} in", metrics = listOf(ToolResultMetric("Metric", "${ToolExec.fmt(win * 2.54, 1)} x ${ToolExec.fmt(hin * 2.54, 1)} cm")))
        },
        // 30
        m("media_key_transposer", "Guitar / Piano Chord Key Transposer", "Transpose chord sheets up or down by +/- semitones", listOf("chords", "transpose", "guitar", "music"),
            listOf(
                ToolField.TextField("chords", "Chords", "C  G  Am  F  Dm7  G7", "C  G  Am  F  Dm7  G7"),
                ToolField.NumberField("semi", "Semitones (+/-)", "2", "2", false)
            ), "Transpose") { p ->
            val scale = listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")
            val flats = mapOf("Db" to "C#", "Eb" to "D#", "Gb" to "F#", "Ab" to "G#", "Bb" to "A#")
            val shift = ToolExec.intVal(p, "semi", 2)
            val regex = Regex("\\b([A-G](?:#|b)?)([^\\s/]*)")
            val out = regex.replace(ToolExec.str(p, "chords")) { mr ->
                val rawNote = flats[mr.groupValues[1]] ?: mr.groupValues[1]
                val idx = scale.indexOf(rawNote)
                if (idx >= 0) {
                    val ni = ((idx + shift) % 12 + 12) % 12
                    scale[ni] + mr.groupValues[2]
                } else mr.value
            }
            ToolResultOutput("Transposed ${if (shift >= 0) "+$shift" else "$shift"}", detailText = out, copyText = out)
        }
    )
}
