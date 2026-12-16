package com.example.ui.navigation

import kotlinx.serialization.Serializable

@Serializable data object HomeRoute

@Serializable data object FilesRoute

@Serializable data object ToolsRoute

@Serializable data class AiAssistantRoute(val documentId: Long = -1L, val initialPrompt: String = "")

@Serializable data object SettingsRoute

@Serializable data class SettingsCategoryRoute(val category: String)

@Serializable data class ReaderRoute(val documentId: Long, val initialPage: Int = 0)

@Serializable data object ScannerRoute

@Serializable data class ToolWorkspaceRoute(val toolId: String, val documentId: Long = -1L)

@Serializable data class PageOrganizerRoute(val documentId: Long)

@Serializable data object SignatureLibraryRoute
