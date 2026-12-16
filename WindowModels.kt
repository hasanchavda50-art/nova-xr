package com.novaxr.os.core.window

import androidx.compose.ui.graphics.Color

enum class OperatingMode {
    BOOT,
    MODE_SELECT,
    NORMAL,
    VR
}

enum class AppType(
    val displayName: String,
    val category: String,
    val accentHex: Long,
    val defaultWidthDp: Float,
    val defaultHeightDp: Float
) {
    YOUTUBE("YouTube", "Media", 0xFFEF4444, 380f, 300f),
    BROWSER("Browser", "Internet", 0xFF38BDF8, 380f, 320f),
    MUSIC("Music Player", "Media", 0xFFEC4899, 320f, 280f),
    NOTES("Notes", "Productivity", 0xFFFBBF24, 320f, 290f),
    CALCULATOR("Calculator", "Utilities", 0xFF34D399, 280f, 360f),
    CLOCK("Clock & Timer", "Utilities", 0xFF818CF8, 300f, 270f),
    CALENDAR("Calendar", "Productivity", 0xFF60A5FA, 340f, 320f),
    WEATHER("Weather", "Info", 0xFF38BDF8, 310f, 270f),
    STOCKS("Stock Market", "Info", 0xFF10B981, 340f, 300f),
    THREE_D_VIEWER("3D Object Viewer", "3D Studio", 0xFFA78BFA, 380f, 340f),
    DRAWING_STUDIO("3D Drawing Studio", "3D Studio", 0xFFF472B6, 400f, 350f),
    FILE_MANAGER("File Manager", "System", 0xFFF59E0B, 350f, 310f),
    PHOTO_GALLERY("Photo Gallery", "Media", 0xFF2DD4BF, 360f, 310f),
    VIDEO_PLAYER("Video Player", "Media", 0xFFFB7185, 370f, 300f),
    AI_ASSISTANT("AI Assistant", "AI", 0xFF38BDF8, 350f, 360f),
    SETTINGS("System Settings", "System", 0xFF94A3B8, 370f, 360f),
    WORKSPACE_MANAGER("Workspace Manager", "System", 0xFF818CF8, 360f, 320f),
    WORLD_CLOCK("World Clock", "Info", 0xFF34D399, 310f, 270f),
    PDF_READER("PDF Reader", "Productivity", 0xFFF87171, 350f, 340f),
    TEXT_EDITOR("Text Editor", "Productivity", 0xFFCBD5E1, 350f, 320f)
}

enum class EnvironmentPreset(val label: String, val primaryBg: Color, val secondaryBg: Color) {
    BLACK_SPACE("Black Space", Color(0xFF03050B), Color(0xFF0B1120)),
    MODERN_OFFICE("Modern Office", Color(0xFF111827), Color(0xFF1E293B)),
    FUTURISTIC_LAB("Futuristic Lab", Color(0xFF04141D), Color(0xFF0B2938)),
    GALAXY("Galaxy Environment", Color(0xFF0B051D), Color(0xFF1E103C)),
    MINIMAL_DARK("Minimal Dark", Color(0xFF09090B), Color(0xFF18181B)),
    TRANSPARENT_GLASS("Transparent Glass", Color(0xFF080E1A), Color(0xFF172554))
}

enum class WorkspacePreset(val label: String, val description: String) {
    CINEMA("Cinema Mode", "Large center YouTube/Video theater with ambient controls"),
    PRODUCTIVITY("Productivity Mode", "Browser, Notes, Calendar & AI Assistant"),
    MULTI_SCREEN("Multi-Screen Desktop", "YouTube, Browser, Music, Notes & Calculator"),
    GAMING("Gaming Mode", "3D Studio, Clock & Performance Monitor"),
    MINIMAL("Minimal Workspace", "Clean Browser & Clock only"),
    IMMERSIVE("Immersive Space Mode", "3D Studio, AI Assistant, Weather & Gallery")
}

enum class GraphicsQuality(val label: String, val maxWindowsRecommended: Int, val renderScale: Float) {
    LOW("Power Saver (Low)", 4, 0.75f),
    MEDIUM("Balanced (Medium)", 6, 0.90f),
    HIGH("Ultra Spatial (High)", 10, 1.0f)
}

enum class SnapPosition {
    LEFT, RIGHT, CENTER, TOP_LEFT, TOP_RIGHT
}

data class WindowInstance(
    val id: String,
    val appType: AppType,
    val title: String = appType.displayName,
    val xDp: Float = 24f,
    val yDp: Float = 48f,
    val widthDp: Float = appType.defaultWidthDp,
    val heightDp: Float = appType.defaultHeightDp,
    val zIndex: Int = 1,
    val alpha: Float = 0.92f,
    val isMinimized: Boolean = false,
    val isMaximized: Boolean = false,
    val desktopIndex: Int = 0,
    // VR 360-degree spherical coordinates (relative to head-center 3DoF origin)
    val vrAzimuthDeg: Float = 0f,
    val vrElevationDeg: Float = 0f,
    val vrDistanceMeters: Float = 2.2f,
    val vrScale: Float = 1.0f
)

data class NotificationItem(
    val id: String,
    val title: String,
    val message: String,
    val timestamp: String,
    val isRead: Boolean = false
)

data class HardwareCapabilities(
    val hasGyroscope: Boolean = false,
    val hasAccelerometer: Boolean = false,
    val hasRotationVector: Boolean = false,
    val hasRearCamera: Boolean = false,
    val hasMicrophone: Boolean = false
)

data class VrSettings(
    val ipdOffsetDp: Float = 0f,
    val lensScale: Float = 0.94f,
    val barrelDistortion: Float = 0.12f,
    val headTrackingEnabled: Boolean = true,
    val headSensitivity: Float = 1.0f,
    val motionSmoothing: Float = 0.22f,
    val gazeDwellSeconds: Float = 1.4f,
    val cameraPassthroughEnabled: Boolean = false,
    val cameraResolutionLabel: String = "720p"
)

data class SystemSettingsState(
    val environment: EnvironmentPreset = EnvironmentPreset.GALAXY,
    val graphicsQuality: GraphicsQuality = GraphicsQuality.MEDIUM,
    val reducedAnimations: Boolean = false,
    val globalWindowAlpha: Float = 0.92f,
    val cameraPermissionGranted: Boolean = false,
    val micPermissionGranted: Boolean = false,
    val cameraActive: Boolean = false,
    val micActive: Boolean = false,
    val normalCameraPreview: Boolean = false,
    val geminiApiKey: String = "",
    val stockApiKey: String = ""
)
