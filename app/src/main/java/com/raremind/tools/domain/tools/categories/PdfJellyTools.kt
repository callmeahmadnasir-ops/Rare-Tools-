package com.raremind.tools.domain.tools.categories

import com.raremind.tools.domain.tools.ToolCategory
import com.raremind.tools.domain.tools.ToolExec
import com.raremind.tools.domain.tools.ToolField
import com.raremind.tools.domain.tools.ToolKind
import com.raremind.tools.domain.tools.ToolResultMetric
import com.raremind.tools.domain.tools.ToolResultOutput
import com.raremind.tools.domain.tools.UtilityToolDef

object PdfJellyTools {
    private fun nativePdf(id: String, title: String, subtitle: String, op: String, kw: List<String>, fields: List<ToolField> = emptyList()) =
        UtilityToolDef(id, title, subtitle, ToolCategory.PDF, kw, kind = ToolKind.NATIVE_PDF_OP, nativeOp = op, fields = fields)

    private fun pdfSpec(id: String, title: String, subtitle: String, kw: List<String>, fields: List<ToolField> = emptyList(), action: String = "Run", exec: (Map<String, String>) -> ToolResultOutput) =
        UtilityToolDef(id, title, subtitle, ToolCategory.PDF, kw, fields = fields, actionLabel = action, execute = exec)

    private fun pdfDocTemplate(id: String, title: String, subtitle: String, defaultHeading: String, defaultBody: String) =
        nativePdf(
            id, title, subtitle, "text_to_pdf", listOf("pdf", "create", "document", "export"),
            listOf(
                ToolField.TextField("a", "Document Title", defaultHeading, defaultHeading),
                ToolField.TextField("b", "Document Content", defaultBody, defaultBody, false, 6)
            )
        )

    val all: List<UtilityToolDef> = listOf(
        // 1..11 Real Local Android PdfRenderer & PdfDocument Studio Operations
        nativePdf("pdf_merge", "Merge PDFs", "Combine multiple local PDF documents into one PDF", "merge_pdfs", listOf("merge", "combine", "join")),
        nativePdf("pdf_split", "Split / Extract PDF Pages", "Save a specific page range (From -> To) into a new PDF", "split_range", listOf("split", "extract", "pages"),
            listOf(ToolField.NumberField("a", "Start Page", "1", "1", false), ToolField.NumberField("b", "End Page", "2", "2", false))),
        nativePdf("pdf_compress", "Compress PDF", "Re-render PDF pages cleanly to reduce file size", "compress_pdf", listOf("compress", "shrink", "optimize")),
        nativePdf("pdf_rotate_90", "Rotate PDF 90° Clockwise", "Rotate all PDF pages 90 degrees right", "rotate_90", listOf("rotate", "90")),
        nativePdf("pdf_rotate_180", "Rotate PDF 180°", "Flip all PDF pages upside down cleanly", "rotate_180", listOf("rotate", "180")),
        nativePdf("pdf_rotate_270", "Rotate PDF 270° (Left)", "Rotate all PDF pages 90 degrees left", "rotate_270", listOf("rotate", "270")),
        nativePdf("pdf_watermark", "Watermark PDF", "Stamp diagonal text watermark across every PDF page", "watermark_pdf", listOf("watermark", "stamp", "confidential"),
            listOf(ToolField.TextField("a", "Watermark Text", "CONFIDENTIAL", "CONFIDENTIAL"))),
        nativePdf("pdf_page_numbers", "Add PDF Page Numbers", "Render 'Page X of Y' footer on every page", "page_numbers", listOf("page numbers", "footer")),
        nativePdf("pdf_delete_page", "Delete Page from PDF", "Remove an unwanted page number and save clean PDF", "delete_page", listOf("delete", "remove", "page"),
            listOf(ToolField.NumberField("a", "Page Number to Delete", "1", "1", false))),
        nativePdf("pdf_reverse_pages", "Reverse PDF Page Order", "Flip PDF page order from last page to first", "reverse_pages", listOf("reverse", "reorder")),
        nativePdf("pdf_to_png", "PDF Page to PNG Image", "Render any PDF page into a crisp high-res PNG", "pdf_to_png", listOf("pdf to png", "render", "image"),
            listOf(ToolField.NumberField("a", "Page Number", "1", "1", false))),
        nativePdf("pdf_images_to_pdf", "Images to PDF Converter", "Combine selected photos into a clean multi-page PDF", "images_to_pdf", listOf("jpg to pdf", "images to pdf", "photos")),
        nativePdf("pdf_inspector", "PDF Metadata & Page Inspector", "Inspect page count, page pt dimensions & file size", "inspect_pdf", listOf("inspect", "metadata", "pages")),

        // 14..26 Real Vector PDF Document Generators (PdfDocument -> Save/Share PDF)
        pdfDocTemplate("pdf_text_to_pdf", "Text to PDF Maker", "Convert notes or essays into clean paginated A4 PDF", "Study Notes", "Write or paste any text here to export a clean local A4 PDF document."),
        pdfDocTemplate("pdf_letter_gen", "Formal Letter PDF Builder", "Create printable formal letter PDF", "Formal Letter", "Dear Hiring Manager,\n\nI am writing to express my interest in joining your engineering team.\n\nSincerely,\nYour Name"),
        pdfDocTemplate("pdf_meeting_notes", "Meeting Minutes PDF Builder", "Export structured meeting notes as local PDF", "Meeting Minutes", "Date: 2026-12-06\nAttendees: Team\n\nAgenda:\n1. Roadmap review\n2. Release checklist\n\nAction Items:\n- Finalize QA"),
        pdfDocTemplate("pdf_resume_pdf", "Clean Resume / CV PDF Maker", "Export minimalist text CV straight to A4 PDF", "Muhammad Ali — Android Engineer", "SUMMARY\nExperienced mobile engineer building fast Compose apps.\n\nEXPERIENCE\n• Mobile Developer (2023-Present)\n\nSKILLS\nKotlin, Jetpack Compose, Room, Material 3"),
        pdfDocTemplate("pdf_cover_letter", "Cover Letter PDF Generator", "Generate job application cover letter PDF", "Cover Letter", "Dear Recruiter,\n\nThank you for reviewing my application. I bring hands-on Kotlin and product delivery experience.\n\nBest regards,\nApplicant"),
        pdfDocTemplate("pdf_contract_tmpl", "Freelance Agreement PDF", "Export simple freelance service agreement to PDF", "Service Agreement", "Client: Client Name\nContractor: Your Name\nScope: Design & Development\nPayment Terms: 50% upfront, 50% upon delivery."),
        pdfDocTemplate("pdf_receipt_doc", "Payment Receipt PDF Maker", "Create printable payment confirmation PDF", "Payment Receipt #104", "Received From: Customer\nAmount Paid: $250.00\nDate: 2026-12-06\nStatus: PAID IN FULL"),
        pdfDocTemplate("pdf_certificate_doc", "Certificate of Completion PDF", "Generate clean award or course completion PDF", "Certificate of Completion", "This certifies that\n\n[Recipient Name]\n\nhas successfully completed all requirements on 2026-12-06."),
        pdfDocTemplate("pdf_study_sheet", "Exam Revision Sheet PDF", "Save formulas and key bullet points as printable PDF", "Exam Cheat Sheet", "Key Formulas:\n1. Quadratic: (-b ± sqrt(b^2 - 4ac)) / 2a\n2. Interest: A = P(1 + r/n)^(nt)"),
        pdfDocTemplate("pdf_checklist_doc", "Printable Checklist PDF", "Turn tasks or packing items into a printable PDF", "Trip & Launch Checklist", "[ ] Verify release build\n[ ] Check screenshots\n[ ] Update version notes"),
        pdfDocTemplate("pdf_syllabus_doc", "Course Syllabus PDF Maker", "Export weekly study or class schedule into PDF", "Course Syllabus", "Week 1: Foundations\nWeek 2: Core Practice\nWeek 3: Midterm Review\nWeek 4: Final Project"),
        pdfDocTemplate("pdf_nda_doc", "Mutual NDA Draft PDF", "Generate standard non-disclosure starter PDF", "Mutual Non-Disclosure Agreement", "Parties agree to keep shared technical specifications, pricing, and source concepts strictly confidential."),
        pdfDocTemplate("pdf_memo_doc", "Internal Team Memo PDF", "Create crisp executive memo PDF", "Internal Memo", "TO: Engineering Team\nFROM: Lead\nSUBJECT: Weekly Milestone\n\nAll core deliverables are on schedule."),

        // 27..44 PDF Print, Booklet, Paper, Margin & DPI Calculators (18 tools -> total 44)
        pdfSpec("pdf_pt_to_mm", "PDF Points (pt) ↔ mm / Inches", "Convert PostScript 72-DPI PDF points to mm, cm & inches", listOf("points", "mm", "inch"),
            listOf(ToolField.NumberField("pt", "PDF Points (pt)", "595", "595"))) { m ->
            val pt = ToolExec.num(m, "pt", 595.0)
            ToolResultOutput("${ToolExec.fmt(pt / 72.0, 2)} in (${ToolExec.fmt((pt / 72.0) * 25.4, 1)} mm)")
        },
        pdfSpec("pdf_paper_sizes", "PDF Standard Page Sizes Lookup", "Exact pt, mm & inches for A4, A3, A5, Letter & Legal", listOf("a4", "letter", "legal", "size"),
            listOf(ToolField.ChoiceField("p", "Size", listOf("A4", "US Letter", "US Legal", "A3", "A5"), 0))) { m ->
            val d = when (ToolExec.str(m, "p")) {
                "US Letter" -> "612 x 792 pt | 215.9 x 279.4 mm | 8.5 x 11 in"
                "US Legal" -> "612 x 1008 pt | 215.9 x 355.6 mm | 8.5 x 14 in"
                "A3" -> "842 x 1191 pt | 297 x 420 mm | 11.7 x 16.5 in"
                "A5" -> "420 x 595 pt | 148 x 210 mm | 5.8 x 8.3 in"
                else -> "595 x 842 pt | 210 x 297 mm | 8.27 x 11.69 in"
            }
            ToolResultOutput(d.substringBefore(" |"), detailText = d, copyText = d)
        },
        pdfSpec("pdf_booklet_sheets", "Booklet Saddle-Stitch Sheet Calc", "Compute physical sheets & blank padding for N pages", listOf("booklet", "print", "sheets"),
            listOf(ToolField.NumberField("p", "Content Pages", "18", "18", false))) { m ->
            val p = ToolExec.intVal(m, "p", 18).coerceAtLeast(1)
            val padded = ((p + 3) / 4) * 4
            ToolResultOutput("${padded / 4} physical sheets", metrics = listOf(ToolResultMetric("Blank Padding", "${padded - p} pg")))
        },
        pdfSpec("pdf_nup_pages", "N-Up Printing Sheet Calculator", "Calculate paper saved printing 2, 4, or 6 pages per sheet", listOf("nup", "duplex", "print"),
            listOf(ToolField.NumberField("p", "Total Pages", "40", "40", false), ToolField.ChoiceField("n", "Pages/Sheet", listOf("2-up", "4-up", "6-up"), 0), ToolField.ChoiceField("d", "Duplex", listOf("Double-Sided", "Single-Sided"), 0))) { m ->
            val p = ToolExec.intVal(m, "p", 40).coerceAtLeast(1)
            val n = when { "4" in ToolExec.str(m, "n") -> 4; "6" in ToolExec.str(m, "n") -> 6; else -> 2 }
            val mult = if ("Double" in ToolExec.str(m, "d", "Double")) 2 else 1
            val sheets = (p + (n * mult) - 1) / (n * mult)
            ToolResultOutput("$sheets sheets required")
        },
        pdfSpec("pdf_bleed_trim", "Print Bleed & Trim Box Calc", "Add 3mm / 0.125in print bleed to final trim size", listOf("bleed", "trim", "print"),
            listOf(ToolField.NumberField("w", "Trim Width (mm)", "210", "210"), ToolField.NumberField("h", "Trim Height (mm)", "297", "297"), ToolField.NumberField("b", "Bleed (mm)", "3", "3"))) { m ->
            val b = ToolExec.num(m, "b", 3.0) * 2
            ToolResultOutput("With Bleed: ${ToolExec.fmt(ToolExec.num(m, "w", 210.0) + b, 1)} x ${ToolExec.fmt(ToolExec.num(m, "h", 297.0) + b, 1)} mm")
        },
        pdfSpec("pdf_spine_width", "Book Spine Width Calculator", "Estimate paperback spine thickness from page count & GSM", listOf("book", "spine", "print"),
            listOf(ToolField.NumberField("p", "Total Pages", "240", "240", false), ToolField.NumberField("cal", "Paper Thickness (mm/sheet)", "0.10", "0.10"))) { m ->
            val spine = (ToolExec.intVal(m, "p", 240) / 2.0) * ToolExec.num(m, "cal", 0.10)
            ToolResultOutput("${ToolExec.fmt(spine, 2)} mm spine")
        },
        pdfSpec("pdf_size_budget", "Email Attachment PDF Budget Calc", "Find max target KB per page to stay under 10/25MB limit", listOf("email", "size", "compress"),
            listOf(ToolField.NumberField("pages", "Page Count", "25", "25", false), ToolField.NumberField("mb", "Max Total MB", "10", "10"))) { m ->
            val kbPerPage = (ToolExec.num(m, "mb", 10.0) * 1024.0 * 0.72) / ToolExec.intVal(m, "pages", 25).coerceAtLeast(1)
            ToolResultOutput("Max ${ToolExec.fmt(kbPerPage, 0)} KB / page")
        },
        pdfSpec("pdf_dpi_render_px", "PDF Page to Pixel Size (DPI)", "Compute exact PNG pixel dimensions when rendering a PDF", listOf("dpi", "render", "pixels"),
            listOf(ToolField.NumberField("ptW", "Page Width (pt)", "595", "595"), ToolField.NumberField("ptH", "Page Height (pt)", "842", "842"), ToolField.NumberField("dpi", "Render DPI", "150", "150"))) { m ->
            val scale = ToolExec.num(m, "dpi", 150.0) / 72.0
            ToolResultOutput("${(ToolExec.num(m, "ptW", 595.0) * scale).toInt()} x ${(ToolExec.num(m, "ptH", 842.0) * scale).toInt()} px")
        },
        pdfSpec("pdf_page_range_parser", "PDF Page Range Expander", "Expand ranges like 1-3, 5, 8-10 into exact page list", listOf("pages", "range", "split"),
            listOf(ToolField.TextField("r", "Page Range", "1-3, 5, 8-10", "1-3, 5, 8-10"))) { m ->
            val pages = mutableListOf<Int>()
            ToolExec.str(m, "r").split(",").map { it.trim() }.forEach { part ->
                if ("-" in part) {
                    val a = part.substringBefore("-").trim().toIntOrNull()
                    val b = part.substringAfter("-").trim().toIntOrNull()
                    if (a != null && b != null && b >= a) (a..minOf(b, a + 200)).forEach { pages.add(it) }
                } else part.toIntOrNull()?.let { pages.add(it) }
            }
            ToolResultOutput("${pages.size} pages", detailText = pages.joinToString(", "), copyText = pages.joinToString(", "))
        },
        pdfSpec("pdf_duplex_odd_even", "Manual Duplex Odd / Even Splitter", "Generate Odd then Even page strings for 1-sided printers", listOf("duplex", "odd", "even"),
            listOf(ToolField.NumberField("n", "Total Pages", "10", "10", false))) { m ->
            val n = ToolExec.intVal(m, "n", 10).coerceIn(1, 200)
            val odds = (1..n step 2).joinToString(",")
            val evens = (2..n step 2).toList().reversed().joinToString(",")
            ToolResultOutput("Odd: $odds", detailText = "Pass 1 (Odd): $odds\nPass 2 (Even reversed): $evens", copyText = "Odd: $odds | Even: $evens")
        },
        pdfSpec("pdf_ocr_word_est", "Scanned Document Reading Time", "Estimate time to proofread or scan N PDF pages", listOf("reading", "pages", "scan"),
            listOf(ToolField.NumberField("p", "Pages", "24", "24", false), ToolField.NumberField("wpp", "Words / Page", "320", "320", false))) { m ->
            val words = ToolExec.intVal(m, "p", 24) * ToolExec.intVal(m, "wpp", 320)
            val secs = ((words / 200.0) * 60.0).toLong()
            ToolResultOutput("${ToolExec.formatDurationSeconds(secs)} (~$words words)")
        },
        pdfSpec("pdf_margin_safe", "PDF Safe Margin Calculator", "Compute printable content box after top/bottom/side margins", listOf("margin", "layout"),
            listOf(ToolField.NumberField("w", "Page W (pt)", "595", "595"), ToolField.NumberField("h", "Page H (pt)", "842", "842"), ToolField.NumberField("mar", "Margin (pt)", "54", "54"))) { m ->
            val mar = ToolExec.num(m, "mar", 54.0) * 2
            ToolResultOutput("Content: ${ToolExec.fmt(ToolExec.num(m, "w", 595.0) - mar, 0)} x ${ToolExec.fmt(ToolExec.num(m, "h", 842.0) - mar, 0)} pt")
        },
        pdfSpec("pdf_grid_cards_per_page", "Business Cards / Flashcards per Sheet", "Calculate how many cards fit on A4 or Letter sheet", listOf("cards", "grid", "print"),
            listOf(ToolField.NumberField("cw", "Card W (mm)", "85", "85"), ToolField.NumberField("ch", "Card H (mm)", "55", "55"))) { m ->
            val cw = ToolExec.num(m, "cw", 85.0).coerceAtLeast(1.0)
            val ch = ToolExec.num(m, "ch", 55.0).coerceAtLeast(1.0)
            val fit = (200.0 / cw).toInt() * (287.0 / ch).toInt()
            ToolResultOutput("$fit cards per A4 sheet")
        },
        pdfSpec("pdf_bates_prefix", "Bates Numbering Sequence Gen", "Generate legal Bates page IDs (e.g. CASE-0001..0010)", listOf("bates", "legal", "numbering"),
            listOf(ToolField.TextField("pfx", "Prefix", "DOC-", "DOC-"), ToolField.NumberField("start", "Start #", "1", "1", false), ToolField.NumberField("cnt", "Count", "10", "10", false)), "Generate") { m ->
            val pfx = ToolExec.str(m, "pfx", "DOC-")
            val s = ToolExec.intVal(m, "start", 1)
            val c = ToolExec.intVal(m, "cnt", 10).coerceIn(1, 50)
            val list = (0 until c).map { "$pfx${(s + it).toString().padStart(4, '0')}" }
            ToolResultOutput("${list.first()} .. ${list.last()}", detailText = list.joinToString("\n"), copyText = list.joinToString("\n"))
        },
        pdfSpec("pdf_toc_formatter", "Table of Contents Dot-Leader Builder", "Format aligned Chapter ..... Page lines for reports", listOf("toc", "contents", "report"),
            listOf(ToolField.TextField("items", "Chapters (Title:Page)", "Introduction:1\nMethodology:4\nFindings:12\nConclusion:20", "Introduction:1\nMethodology:4\nFindings:12\nConclusion:20", false, 4)), "Format") { m ->
            val out = ToolExec.lines(ToolExec.str(m, "items")).filter { ":" in it }.joinToString("\n") { line ->
                val t = line.substringBeforeLast(":").trim()
                val p = line.substringAfterLast(":").trim()
                val dots = ".".repeat((36 - t.length - p.length).coerceAtLeast(3))
                "$t $dots $p"
            }
            ToolResultOutput("Formatted TOC", detailText = out, copyText = out)
        },
        pdfSpec("pdf_latex_bib", "BibTeX Citation Generator", "Build BibTeX @article/@misc block for academic PDFs", listOf("bibtex", "citation", "academic"),
            listOf(ToolField.TextField("key", "Cite Key", "rare2026", "rare2026"), ToolField.TextField("author", "Author", "Khan, A.", "Khan, A."), ToolField.TextField("title", "Title", "Local Mobile Utilities", "Local Mobile Utilities"), ToolField.NumberField("yr", "Year", "2026", "2026", false)), "Build BibTeX") { m ->
            val out = "@misc{${ToolExec.str(m, "key")},\n  author = {${ToolExec.str(m, "author")}},\n  title = {${ToolExec.str(m, "title")}},\n  year = {${ToolExec.intVal(m, "yr", 2026)}}\n}"
            ToolResultOutput("BibTeX Ready", detailText = out, copyText = out)
        },
        pdfSpec("pdf_apa_cite", "APA 7th Edition Citation Builder", "Format book or web reference in clean APA 7 style", listOf("apa", "citation", "reference"),
            listOf(ToolField.TextField("a", "Author (Last, F.)", "Ali, M.", "Ali, M."), ToolField.NumberField("y", "Year", "2026", "2026", false), ToolField.TextField("t", "Title", "Modern Android Utilities", "Modern Android Utilities"), ToolField.TextField("u", "URL", "https://example.com", "https://example.com")), "Format APA") { m ->
            val cite = "${ToolExec.str(m, "a")} (${ToolExec.intVal(m, "y", 2026)}). ${ToolExec.str(m, "t")}. ${ToolExec.str(m, "u")}"
            ToolResultOutput("APA 7th Citation", detailText = cite, copyText = cite)
        },
        pdfSpec("pdf_mla_cite", "MLA 9th Edition Citation Builder", "Format article or website citation in MLA 9 format", listOf("mla", "citation", "essay"),
            listOf(ToolField.TextField("a", "Author", "Ali, Muhammad", "Ali, Muhammad"), ToolField.TextField("t", "Title", "Privacy-First Mobile Tools", "Privacy-First Mobile Tools"), ToolField.TextField("s", "Site / Publisher", "RareMind", "RareMind"), ToolField.NumberField("y", "Year", "2026", "2026", false)), "Format MLA") { m ->
            val cite = "${ToolExec.str(m, "a")}. \"${ToolExec.str(m, "t")}.\" ${ToolExec.str(m, "s")}, ${ToolExec.intVal(m, "y", 2026)}."
            ToolResultOutput("MLA 9th Citation", detailText = cite, copyText = cite)
        }
    )
}
