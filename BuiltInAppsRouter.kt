package com.novaxr.os.apps

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.novaxr.os.core.window.AppType
import com.novaxr.os.core.window.WindowManagerViewModel

@Composable
fun BuiltInAppContent(appType: AppType, viewModel: WindowManagerViewModel) {
    val sys by viewModel.systemSettings.collectAsState()
    when (appType) {
        AppType.YOUTUBE -> YouTubeAppView()
        AppType.BROWSER -> BrowserAppView()
        AppType.MUSIC -> MusicPlayerAppView()
        AppType.NOTES -> NotesAppView(viewModel.storage)
        AppType.CALCULATOR -> CalculatorAppView()
        AppType.CLOCK -> ClockAppView()
        AppType.CALENDAR -> CalendarAppView(viewModel.storage)
        AppType.WEATHER -> WeatherAppView()
        AppType.STOCKS -> StockMarketAppView(sys.stockApiKey)
        AppType.THREE_D_VIEWER -> ThreeDStudioAppView(viewModel, isDrawingMode = false)
        AppType.DRAWING_STUDIO -> ThreeDStudioAppView(viewModel, isDrawingMode = true)
        AppType.FILE_MANAGER -> FileManagerAppView(viewModel.storage)
        AppType.PHOTO_GALLERY -> PhotoGalleryAppView()
        AppType.VIDEO_PLAYER -> VideoPlayerAppView()
        AppType.AI_ASSISTANT -> AiAssistantAppView(viewModel)
        AppType.SETTINGS -> SystemSettingsAppView(viewModel)
        AppType.WORKSPACE_MANAGER -> WorkspaceManagerAppView(viewModel)
        AppType.WORLD_CLOCK -> WorldClockAppView()
        AppType.PDF_READER -> PdfReaderAppView(viewModel.storage)
        AppType.TEXT_EDITOR -> TextEditorAppView(viewModel.storage)
    }
}
