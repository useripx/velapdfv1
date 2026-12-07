package com.njagakneai.velapdf.ui.navigation

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.njagakneai.velapdf.ui.components.AnalysisProgressOverlay
import com.njagakneai.velapdf.ui.screen.DashboardScreen
import com.njagakneai.velapdf.ui.screen.MergePdfScreen
import com.njagakneai.velapdf.ui.screen.PermissionsScreen
import com.njagakneai.velapdf.ui.screen.SplashScreen
import com.njagakneai.velapdf.ui.screen.HistoryScreen
import com.njagakneai.velapdf.ui.screen.LoginScreen
import com.njagakneai.velapdf.ui.viewmodel.AnalysisTaskState
import com.njagakneai.velapdf.ui.viewmodel.DocumentAnalysisViewModel
import com.njagakneai.velapdf.utils.IncomingShareStore
import com.njagakneai.velapdf.utils.ShareKind
import com.google.firebase.auth.FirebaseAuth
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import com.njagakneai.velapdf.ui.screen.SettingsScreen

@Composable
fun AppNavigation(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    sharedAnalysisViewModel: DocumentAnalysisViewModel = hiltViewModel()
) {
    val pendingShare by IncomingShareStore.pendingShare.collectAsState()
    val sharedTaskState by sharedAnalysisViewModel.taskState.collectAsState()

    LaunchedEffect(sharedTaskState) {
        when (sharedTaskState) {
            is AnalysisTaskState.ReadyForOcrPreview -> {
                sharedAnalysisViewModel.consumeTaskState()
                navController.navigate(Screen.OcrPreview.route)
            }
            is AnalysisTaskState.SuccessSummary -> {
                sharedAnalysisViewModel.consumeTaskState()
                navController.navigate(Screen.DocumentSummary.route)
            }
            else -> Unit
        }
    }

    NavHost(
        navController = navController,
        startDestination = Screen.Splash.route,
        modifier = modifier
    ) {
        composable(
            route = Screen.Splash.route,
            enterTransition = { fadeIn(animationSpec = tween(500)) },
            exitTransition = { fadeOut(animationSpec = tween(500)) }
        ) {
            SplashScreen(
                onNavigateNext = { route ->
                    navController.navigate(route) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                }
            )
        }

        composable(
            route = Screen.Permissions.route,
            enterTransition = { fadeIn(animationSpec = tween(300)) },
            exitTransition = { fadeOut(animationSpec = tween(300)) }
        ) {
            PermissionsScreen(
                onPermissionsGranted = {
                    val isLoggedIn = FirebaseAuth.getInstance().currentUser != null
                    val destination = if (isLoggedIn) Screen.Dashboard.route else Screen.Login.route
                    navController.navigate(destination) {
                        popUpTo(Screen.Permissions.route) { inclusive = true }
                    }
                }
            )
        }

        composable(
            route = Screen.Login.route,
            enterTransition = { fadeIn(animationSpec = tween(300)) },
            exitTransition = { fadeOut(animationSpec = tween(300)) }
        ) {
            LoginScreen(
                onNavigateToDashboard = {
                    navController.navigate(Screen.Dashboard.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                }
            )
        }

        composable(
            route = Screen.Dashboard.route,
            enterTransition = {
                when (initialState.destination.route) {
                    Screen.History.route, Screen.Settings.route -> slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Down, animationSpec = tween(300))
                    Screen.ImageToPdf.route, Screen.MergePdf.route, Screen.PdfToImage.route -> slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Right, animationSpec = tween(300))
                    else -> fadeIn(animationSpec = tween(300))
                }
            },
            exitTransition = {
                when (targetState.destination.route) {
                    Screen.History.route, Screen.Settings.route -> slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Up, animationSpec = tween(300))
                    Screen.ImageToPdf.route, Screen.MergePdf.route, Screen.PdfToImage.route -> slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Left, animationSpec = tween(300))
                    else -> fadeOut(animationSpec = tween(300))
                }
            }
        ) {
            DashboardScreen(
                onNavigateToImageToPdf = {
                    navController.navigate(Screen.ImageToPdf.route)
                },
                onNavigateToMergePdf = {
                    navController.navigate(Screen.MergePdf.route)
                },
                onNavigateToPdfToImage = {
                    navController.navigate(Screen.PdfToImage.route)
                },
                onNavigateToHistory = {
                    navController.navigate(Screen.History.route)
                },
                onNavigateToSettings = {
                    navController.navigate(Screen.Settings.route)
                },
                onNavigateToEditImage = { imageUri ->
                    navController.navigate(Screen.EditImage.createRoute(Uri.encode(imageUri.toString())))
                },
                onNavigateToAnalysisResult = {
                    navController.navigate(Screen.DocumentSummary.route)
                },
                onNavigateToAskVela = {
                    navController.navigate(Screen.AskVela.route)
                },
                onNavigateToArchiveSearch = {
                    navController.navigate(Screen.ArchiveSearch.route)
                },
                onNavigateToOcrPreview = {
                    navController.navigate(Screen.OcrPreview.route)
                },
                onNavigateToSuccess = { pdfUri ->
                    navController.navigate(Screen.Success.createRoute(Uri.encode(pdfUri.toString())))
                },
                onNavigateToPdfViewer = { pdfUri, edit ->
                    navController.navigate(Screen.PdfViewerEditor.createRoute(pdfUri.toString(), edit))
                }
            )
        }

        composable(
            route = Screen.ImageToPdf.route,
            enterTransition = { slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Left, animationSpec = tween(300)) },
            exitTransition = { fadeOut(animationSpec = tween(300)) },
            popEnterTransition = { fadeIn(animationSpec = tween(300)) },
            popExitTransition = { slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Right, animationSpec = tween(300)) }
        ) { backStackEntry ->
            val updatedOriginalUriStr = backStackEntry.savedStateHandle.get<String>("updated_uri_original")
            val updatedNewUriStr = backStackEntry.savedStateHandle.get<String>("updated_uri_new")
            val updatedImage = if (updatedOriginalUriStr != null && updatedNewUriStr != null) {
                Pair(Uri.parse(updatedOriginalUriStr), Uri.parse(updatedNewUriStr))
            } else null

            // Clear the saved state after reading it to avoid stale updates
            if (updatedImage != null) {
                backStackEntry.savedStateHandle.remove<String>("updated_uri_original")
                backStackEntry.savedStateHandle.remove<String>("updated_uri_new")
            }

            com.njagakneai.velapdf.ui.screen.ImageToPdfScreen(
                onNavigateBack = {
                    navController.popBackStack()
                },
                onConversionSuccess = { encodedUri ->
                    navController.navigate(Screen.Success.createRoute(encodedUri)) {
                        popUpTo(Screen.ImageToPdf.route) { inclusive = true }
                    }
                },
                onNavigateToEdit = { imageUri ->
                    navController.navigate(Screen.EditImage.createRoute(Uri.encode(imageUri.toString())))
                },
                onNavigateToSummary = {
                    navController.navigate(Screen.DocumentSummary.route)
                },
                onNavigateToOcrPreview = {
                    navController.navigate(Screen.OcrPreview.route)
                },
                onNavigateToHistory = {
                    navController.navigate(Screen.History.route)
                },
                updatedImage = updatedImage
            )
        }

        composable(
            route = Screen.MergePdf.route,
            enterTransition = { slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Left, animationSpec = tween(300)) },
            exitTransition = { fadeOut(animationSpec = tween(300)) },
            popEnterTransition = { fadeIn(animationSpec = tween(300)) },
            popExitTransition = { slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Right, animationSpec = tween(300)) }
        ) {
            MergePdfScreen(
                onNavigateBack = {
                    navController.popBackStack()
                },
                onMergeSuccess = { encodedUri ->
                    navController.navigate(Screen.Success.createRoute(encodedUri)) {
                        popUpTo(Screen.MergePdf.route) { inclusive = true }
                    }
                },
                onNavigateToHistory = {
                    navController.navigate(Screen.History.route)
                }
            )
        }

        composable(
            route = Screen.PdfToImage.route,
            enterTransition = { slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Left, animationSpec = tween(300)) },
            exitTransition = { fadeOut(animationSpec = tween(300)) },
            popEnterTransition = { fadeIn(animationSpec = tween(300)) },
            popExitTransition = { slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Right, animationSpec = tween(300)) }
        ) {
            com.njagakneai.velapdf.ui.screen.PdfToImageScreen(
                onNavigateBack = {
                    navController.popBackStack()
                },
                onConvertSuccess = { encodedUri ->
                    navController.navigate(Screen.Success.createRoute(encodedUri)) {
                        popUpTo(Screen.PdfToImage.route) { inclusive = true }
                    }
                },
                onNavigateToHistory = {
                    navController.navigate(Screen.History.route)
                }
            )
        }

        composable(
            route = Screen.History.route,
            enterTransition = { slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Up, animationSpec = tween(300)) },
            exitTransition = { fadeOut(animationSpec = tween(300)) },
            popEnterTransition = { fadeIn(animationSpec = tween(300)) },
            popExitTransition = { slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Down, animationSpec = tween(300)) }
        ) {
            HistoryScreen(
                onBackClick = {
                    if (!navController.popBackStack(Screen.Dashboard.route, inclusive = false)) {
                        navController.popBackStack()
                    }
                },
                onOpenPdfViewer = { targetUriStr, editMode ->
                    navController.navigate(Screen.PdfViewerEditor.createRoute(targetUriStr, editMode))
                },
                onSendToMergePdf = { pdfUri ->
                    IncomingShareStore.queueForMergePdf(listOf(pdfUri))
                    navController.navigate(Screen.MergePdf.route)
                },
                onSendToPdfToImage = { pdfUri ->
                    IncomingShareStore.queueForPdfToImage(pdfUri)
                    navController.navigate(Screen.PdfToImage.route)
                },
                onSendToAskVela = { pdfUri ->
                    IncomingShareStore.queueForAskVelaPdf(pdfUri)
                    navController.navigate(Screen.AskVela.route)
                }
            )
        }

        composable(
            route = Screen.Settings.route,
            enterTransition = { slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Up, animationSpec = tween(300)) },
            exitTransition = { fadeOut(animationSpec = tween(300)) },
            popEnterTransition = { fadeIn(animationSpec = tween(300)) },
            popExitTransition = { slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Down, animationSpec = tween(300)) }
        ) {
            SettingsScreen(
                onNavigateBack = {
                    val isLoggedIn = FirebaseAuth.getInstance().currentUser != null
                    if (!isLoggedIn) {
                        navController.navigate(Screen.Login.route) {
                            popUpTo(0) { inclusive = true }
                        }
                    } else {
                        navController.popBackStack()
                    }
                }
            )
        }

        composable(
            route = Screen.AskVela.route,
            enterTransition = { slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Left, animationSpec = tween(300)) },
            exitTransition = { fadeOut(animationSpec = tween(300)) },
            popEnterTransition = { fadeIn(animationSpec = tween(300)) },
            popExitTransition = { slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Right, animationSpec = tween(300)) }
        ) {
            com.njagakneai.velapdf.ui.screen.AskVelaScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToSummary = { navController.navigate(Screen.DocumentSummary.route) },
                onNavigateToOcrPreview = { navController.navigate(Screen.OcrPreview.route) },
                onOpenPdfViewer = { pdfUri ->
                    navController.navigate(Screen.PdfViewerEditor.createRoute(pdfUri, false))
                }
            )
        }

        composable(
            route = Screen.ArchiveSearch.route,
            enterTransition = { slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Left, animationSpec = tween(300)) },
            exitTransition = { fadeOut(animationSpec = tween(300)) },
            popEnterTransition = { fadeIn(animationSpec = tween(300)) },
            popExitTransition = { slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Right, animationSpec = tween(300)) }
        ) {
            com.njagakneai.velapdf.ui.screen.ArchiveSearchScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToSummary = { navController.navigate(Screen.DocumentSummary.route) },
                onNavigateToAskVela = { navController.navigate(Screen.AskVela.route) },
                onOpenPdfViewer = { pdfUri ->
                    navController.navigate(Screen.PdfViewerEditor.createRoute(pdfUri, false))
                }
            )
        }

        composable(
            route = Screen.OcrPreview.route,
            enterTransition = { slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Left, animationSpec = tween(300)) },
            exitTransition = { fadeOut(animationSpec = tween(300)) },
            popEnterTransition = { fadeIn(animationSpec = tween(300)) },
            popExitTransition = { slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Right, animationSpec = tween(300)) }
        ) {
            com.njagakneai.velapdf.ui.screen.OcrPreviewScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToSummary = { navController.navigate(Screen.DocumentSummary.route) }
            )
        }

        composable(
            route = Screen.DocumentSummary.route,
            enterTransition = { slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Left, animationSpec = tween(300)) },
            exitTransition = { fadeOut(animationSpec = tween(300)) },
            popEnterTransition = { fadeIn(animationSpec = tween(300)) },
            popExitTransition = { slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Right, animationSpec = tween(300)) }
        ) {
            com.njagakneai.velapdf.ui.screen.DocumentSummaryScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Screen.EditImage.route,
            arguments = listOf(androidx.navigation.navArgument("imageUri") { type = androidx.navigation.NavType.StringType }),
            enterTransition = { slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Up, animationSpec = tween(300)) },
            exitTransition = { fadeOut(animationSpec = tween(300)) },
            popEnterTransition = { fadeIn(animationSpec = tween(300)) },
            popExitTransition = { slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Down, animationSpec = tween(300)) }
        ) { backStackEntry ->
            val imageUriStr = backStackEntry.arguments?.getString("imageUri") ?: ""
            val imageUri = Uri.parse(Uri.decode(imageUriStr))
            com.njagakneai.velapdf.ui.screen.EditImageScreen(
                imageUri = imageUri,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToSummary = { navController.navigate(Screen.DocumentSummary.route) },
                onNavigateToOcrPreview = { navController.navigate(Screen.OcrPreview.route) },
                onSaveSuccess = { originalUri, newUri ->
                    navController.previousBackStackEntry?.savedStateHandle?.set("updated_uri_original", originalUri.toString())
                    navController.previousBackStackEntry?.savedStateHandle?.set("updated_uri_new", newUri.toString())
                    navController.popBackStack()
                }
            )
        }

        composable(
            route = Screen.Success.route,
            arguments = listOf(androidx.navigation.navArgument("uri") { type = androidx.navigation.NavType.StringType }),
            enterTransition = { fadeIn(animationSpec = tween(400)) },
            exitTransition = { fadeOut(animationSpec = tween(400)) }
        ) { backStackEntry ->
            val uri = backStackEntry.arguments?.getString("uri") ?: ""
            com.njagakneai.velapdf.ui.screen.SuccessScreen(
                pdfUriString = uri,
                onBackToDashboard = {
                    navController.navigate(Screen.Dashboard.route) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onOpenBuiltInPdfViewer = { targetUri ->
                    navController.navigate(Screen.PdfViewerEditor.createRoute(targetUri, false))
                }
            )
        }

        composable(
            route = Screen.PdfViewerEditor.route,
            arguments = listOf(
                androidx.navigation.navArgument("uri") { type = androidx.navigation.NavType.StringType },
                androidx.navigation.navArgument("edit") { type = androidx.navigation.NavType.BoolType }
            ),
            enterTransition = { slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Left, animationSpec = tween(300)) },
            exitTransition = { fadeOut(animationSpec = tween(300)) },
            popEnterTransition = { fadeIn(animationSpec = tween(300)) },
            popExitTransition = { slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Right, animationSpec = tween(300)) }
        ) { backStackEntry ->
            val encodedUri = backStackEntry.arguments?.getString("uri") ?: ""
            val decodedUri = Uri.decode(encodedUri)
            val initialEdit = backStackEntry.arguments?.getBoolean("edit") ?: false
            val editedPageId = backStackEntry.savedStateHandle.get<Long>("edited_page_id")
            val updatedImageStr = backStackEntry.savedStateHandle.get<String>("updated_uri_new")
            val updatedImageUri = updatedImageStr?.let { runCatching { Uri.parse(it) }.getOrNull() }

            com.njagakneai.velapdf.ui.screen.PdfViewerEditorScreen(
                pdfUriString = decodedUri,
                initialEditMode = initialEdit,
                editedPageId = editedPageId,
                editedImageUri = updatedImageUri,
                onConsumeImageEditResult = {
                    backStackEntry.savedStateHandle.remove<Long>("edited_page_id")
                    backStackEntry.savedStateHandle.remove<String>("updated_uri_new")
                },
                onNavigateBack = { navController.popBackStack() },
                onNavigateToEditImage = { pageId, tempImageUri ->
                    backStackEntry.savedStateHandle["edited_page_id"] = pageId
                    navController.navigate(Screen.EditImage.createRoute(Uri.encode(tempImageUri.toString())))
                },
                onSavedSuccess = { savedPdfUri ->
                    navController.navigate(Screen.Success.createRoute(Uri.encode(savedPdfUri.toString())))
                }
            )
        }
    }

    pendingShare?.let { payload ->
        AlertDialog(
            onDismissRequest = { IncomingShareStore.dismissPendingShare() },
            title = {
                Text(
                    text = "Bagikan ke VelaPDF",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (payload.kind == ShareKind.PDF) {
                            "Pilih tindakan untuk ${payload.uris.size} berkas PDF:"
                        } else {
                            "Pilih tindakan untuk ${payload.uris.size} gambar:"
                        }
                    )
                    if (payload.kind == ShareKind.IMAGE) {
                        Button(
                            onClick = {
                                IncomingShareStore.queueForImageToPdf(payload.uris)
                                navController.navigate(Screen.ImageToPdf.route)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Gambar ke PDF (VelaPDF)")
                        }
                        Button(
                            onClick = {
                                IncomingShareStore.dismissPendingShare()
                                sharedAnalysisViewModel.analyzeImages(
                                    imageUris = payload.uris,
                                    documentTitle = "Gambar_Dibagikan_${payload.uris.size}_Hal",
                                    previewOcrBeforeSummary = true
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Ekstrak Teks OCR (VelaPDF)")
                        }
                        OutlinedButton(
                            onClick = {
                                IncomingShareStore.dismissPendingShare()
                                if (payload.uris.size == 1) {
                                    navController.navigate(
                                        Screen.EditImage.createRoute(Uri.encode(payload.uris.first().toString()))
                                    )
                                } else {
                                    IncomingShareStore.queueForImageToPdf(payload.uris)
                                    navController.navigate(Screen.ImageToPdf.route)
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Buka di VelaPDF")
                        }
                    } else {
                        Button(
                            onClick = {
                                IncomingShareStore.queueForMergePdf(payload.uris)
                                navController.navigate(Screen.MergePdf.route)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Merge PDF (VelaPDF)")
                        }
                        Button(
                            onClick = {
                                IncomingShareStore.queueForPdfToImage(payload.uris.first())
                                navController.navigate(Screen.PdfToImage.route)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("PDF to Image (VelaPDF)")
                        }
                        OutlinedButton(
                            onClick = {
                                IncomingShareStore.dismissPendingShare()
                                navController.navigate(
                                    Screen.PdfViewerEditor.createRoute(payload.uris.first().toString(), false)
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Buka di VelaPDF")
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { IncomingShareStore.dismissPendingShare() }) {
                    Text("Batal")
                }
            }
        )
    }

    AnalysisProgressOverlay(
        taskState = sharedTaskState,
        onRetry = { sharedAnalysisViewModel.retryLastAnalysis() },
        onDismissError = { sharedAnalysisViewModel.consumeTaskState() }
    )
}

sealed class Screen(val route: String) {
    object Splash : Screen("splash")
    object Permissions : Screen("permissions")
    object Login : Screen("login")
    object Dashboard : Screen("dashboard")
    object ImageToPdf : Screen("image_to_pdf")
    object MergePdf : Screen("merge_pdf")
    object PdfToImage : Screen("pdf_to_image")
    object History : Screen("history")
    object Settings : Screen("settings")
    object AskVela : Screen("ask_vela")
    object ArchiveSearch : Screen("archive_search")
    object OcrPreview : Screen("ocr_preview")
    object DocumentSummary : Screen("document_summary")
    object EditImage : Screen("edit_image/{imageUri}") {
        fun createRoute(imageUri: String) = "edit_image/$imageUri"
    }
    object Success : Screen("success/{uri}") {
        fun createRoute(uri: String) = "success/$uri"
    }
    object PdfViewerEditor : Screen("pdf_viewer_editor/{uri}/{edit}") {
        fun createRoute(uri: String, edit: Boolean = false) = "pdf_viewer_editor/${Uri.encode(uri)}/$edit"
    }
}
