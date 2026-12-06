package com.raremind.tools.ui.screens

import com.raremind.tools.domain.tools.ToolCatalog

enum class SettingsSheetType {
    APP_GUIDE,
    PRIVACY_POLICY,
    TERMS_CONDITIONS,
    DISCLAIMER
}

data class DocSection(
    val heading: String,
    val body: String
)

object SettingsLegalDocs {

    fun sectionsFor(type: SettingsSheetType): List<DocSection> = when (type) {
        SettingsSheetType.APP_GUIDE -> appGuideSections()
        SettingsSheetType.PRIVACY_POLICY -> privacyPolicySections()
        SettingsSheetType.TERMS_CONDITIONS -> termsConditionsSections()
        SettingsSheetType.DISCLAIMER -> disclaimerSections()
    }

    private fun appGuideSections(): List<DocSection> {
        val categoryBreakdown = ToolCatalog.categories.joinToString(separator = "\n") { cat ->
            val count = ToolCatalog.toolsFor(cat).size
            "• ${cat.title} ($count tools) — ${cat.description}"
        }
        return listOf(
            DocSection(
                heading = "What Is Rare Tools?",
                body = "Rare Tools is a comprehensive mobile utility suite bringing ${ToolCatalog.allTools.size} everyday and professional tools into one clean, fast Android application. Instead of installing dozens of separate single-purpose apps, you can compress photos, generate QR codes, edit PDFs, format JSON/code, convert units, encrypt files, inspect media, and run financial or health calculators from a single workspace."
            ),
            DocSection(
                heading = "All ${ToolCatalog.categories.size} Included Categories (${ToolCatalog.allTools.size} Tools)",
                body = categoryBreakdown
            ),
            DocSection(
                heading = "On-Device File Processing & Temp Cache",
                body = "Your files (images, PDFs, audio clips, and QR codes) are processed locally on your phone inside a private temporary cache directory. You can preview, share, or export permanent copies anytime using 'Save to Photos' or Android's document picker, and wipe temporary files anytime via 'Clear Cache'."
            ),
            DocSection(
                heading = "Online Connection Check",
                body = "Rare Tools verifies an active internet connection before launching tools. No login, account registration, or user tracking profile is required."
            )
        )
    }

    private fun privacyPolicySections(): List<DocSection> = listOf(
        DocSection(
            heading = "Effective Date & Scope",
            body = "Last Updated: December 2026. This Privacy Policy explains how Rare Tools (package: com.raremind.tools) handles information, device files, and permissions when you use the app."
        ),
        DocSection(
            heading = "1. No Personal Data Collection",
            body = "Rare Tools does not require account creation or sign-in and does not collect, store, sell, or share your name, email address, phone number, location, contacts, or personal usage profiles on external servers."
        ),
        DocSection(
            heading = "2. Local Processing of Photos, PDFs & Inputs",
            body = "Photos chosen in Image Compressor & Image Tools, PDFs opened in PDF Studio, files processed in Security/File utilities, and payloads entered into QR Code Generator are processed directly on your device's CPU and memory. None of your selected files or text inputs are uploaded to third-party servers."
        ),
        DocSection(
            heading = "3. Zero Broad Storage Permissions",
            body = "Rare Tools follows Android privacy best practices by using the system Android Photo Picker and Storage Access Framework (SAF). The app never requests broad gallery or file-system read permissions (such as READ_MEDIA_IMAGES or READ_EXTERNAL_STORAGE) and only accesses the specific file you explicitly pick."
        ),
        DocSection(
            heading = "4. Temporary Local Cache & History",
            body = "Outputs saved during a session are stored inside the app's private cache folder so you can preview, share, or export them to your gallery/downloads. You have complete control to delete individual history items or clear the entire temporary cache anytime from Menu & Settings or History."
        ),
        DocSection(
            heading = "5. Network Connectivity Verification",
            body = "Rare Tools uses Android's ConnectivityManager to verify whether your device has an active internet connection (ACCESS_NETWORK_STATE). This status check occurs locally on the device and does not transmit personal identifiers."
        ),
        DocSection(
            heading = "6. Sharing & Export Actions",
            body = "When you tap 'Share' or 'Save to Photos', Android opens your chosen target app or folder using secure FileProvider URIs or SAF. Once exported, the destination app handles that file under its own privacy terms."
        )
    )

    private fun termsConditionsSections(): List<DocSection> = listOf(
        DocSection(
            heading = "1. Acceptance of Terms",
            body = "By installing or using Rare Tools, you agree to be bound by these Terms & Conditions. If you do not agree with any part of these terms, please discontinue use of the application."
        ),
        DocSection(
            heading = "2. Online Access Requirement",
            body = "Rare Tools operates as an online-gated utility application and requires an active Wi-Fi or mobile data connection. Tool access pauses automatically when the device loses network connectivity and resumes once connectivity is restored."
        ),
        DocSection(
            heading = "3. Permitted & Responsible Use",
            body = "You agree to use Rare Tools solely for lawful personal, educational, or professional productivity purposes. You are responsible for ensuring you hold rights to any photos, PDFs, media, or documents you edit, convert, compress, or share using the app."
        ),
        DocSection(
            heading = "4. Temporary Cache & Data Backup",
            body = "Files created in Rare Tools are stored in a private temporary cache unless you explicitly export them using 'Save to Photos' or 'Save As'. The Android operating system or manual cache clearing may remove cached files at any time; always keep backups of important originals."
        ),
        DocSection(
            heading = "5. Intellectual Property",
            body = "All user-generated outputs (compressed photos, QR codes, PDFs, converted data) remain 100% yours. The Rare Tools interface, icon design, and compiled application assets remain the intellectual property of Rare Tools."
        ),
        DocSection(
            heading = "6. Service Modifications & Updates",
            body = "We may update tools, refine design, adjust supported formats, or modify these Terms & Conditions from time to time to improve stability, security, and platform compliance."
        )
    )

    private fun disclaimerSections(): List<DocSection> = listOf(
        DocSection(
            heading = "General Informational & Utility Purpose",
            body = "All ${ToolCatalog.allTools.size} utilities in Rare Tools — including math/finance calculators, health/BMI/calorie estimators, unit converters, developer encoders, hashes, and text/business generators — are provided strictly for convenience and general informational use."
        ),
        DocSection(
            heading = "No Professional, Financial, Legal, or Medical Advice",
            body = "Outputs from financial calculators (EMI, ROI, tax, compound interest, margin) or health utilities (BMI, BMR, water intake, pace) are mathematical estimates only and do not constitute certified financial, tax, legal, or medical advice. Always verify critical calculations independently before making decisions."
        ),
        DocSection(
            heading = "Security & Encryption Utilities",
            body = "Password generators, hash tools, and local file utilities use standard algorithms for everyday protection, but no software guarantee can replace dedicated enterprise key-management or backup procedures. Never delete original encrypted/compressed files until you verify the exported copy opens properly."
        ),
        DocSection(
            heading = "As-Is Warranty Limitation",
            body = "Rare Tools is provided on an 'AS IS' and 'AS AVAILABLE' basis without warranties of uninterrupted availability or error-free output across every file encoding or third-party format."
        )
    )
}
