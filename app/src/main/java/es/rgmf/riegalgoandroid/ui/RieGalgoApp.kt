package es.rgmf.riegalgoandroid.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import es.rgmf.riegalgoandroid.R
import es.rgmf.riegalgoandroid.ui.albums.AlbumDetailScreen
import es.rgmf.riegalgoandroid.ui.albums.AlbumsScreen
import es.rgmf.riegalgoandroid.ui.ephemeris.EphemerisScreen
import es.rgmf.riegalgoandroid.ui.user.UserScreen

@Composable
fun RieGalgoApp(navController: NavHostController = rememberNavController()) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val routeName = backStackEntry?.destination?.route
        ?.substringBefore("/")
        ?: RieGalgoScreens.Start.name
    val currentScreen = RieGalgoScreens.entries.firstOrNull { it.name == routeName }
        ?: RieGalgoScreens.Start

    val currentAlbumId = remember(backStackEntry) {
        if (currentScreen == RieGalgoScreens.AlbumDetail) {
            backStackEntry?.arguments?.getInt("albumId")?.takeIf { it != -1 }
        } else {
            null
        }
    }

    var onUploadUrisSelected by remember { mutableStateOf<((List<Uri>) -> Unit)?>(null) }

    val pickMediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            onUploadUrisSelected?.invoke(uris)
        }
    }

    Scaffold(
        topBar = {
            RieGalgoTopBar(
                currentScreen = currentScreen,
                canNavigateBack = navController.previousBackStackEntry != null,
                navigateUp = { navController.navigateUp() },
                menuItemClicked = { action ->
                    handleMenuItemClicked(
                        action = action,
                        navController = navController,
                        canUploadToAlbum = currentAlbumId != null,
                        onLaunchMediaPicker = {
                            pickMediaLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                            )
                        })
                }
            )
        }
    ) { innerPadding ->

        NavHost(
            navController = navController,
            startDestination = RieGalgoScreens.Start.name,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(route = RieGalgoScreens.Start.name) { EphemerisScreen() }
            composable(route = RieGalgoScreens.Albums.name) {
                AlbumsScreen(onAlbumClicked = { id ->
                    navController.navigate("${RieGalgoScreens.AlbumDetail.name}/${id}")
                })
            }
            composable(
                route = "${RieGalgoScreens.AlbumDetail.name}/{albumId}",
                arguments = listOf(navArgument("albumId") { type = NavType.IntType })
            ) { backStackEntry ->
                val albumId = backStackEntry.arguments?.getInt("albumId") ?: -1
                if (albumId != -1) {
                    AlbumDetailScreen(
                        albumId = albumId,
                        onRegisterUploadCallback = { callback ->
                            onUploadUrisSelected = callback
                        }
                    )
                }
            }
            composable(route = RieGalgoScreens.User.name) { UserScreen() }
        }
    }
}

private fun handleMenuItemClicked(
    action: RieGalgoMenuActions,
    navController: NavHostController,
    canUploadToAlbum: Boolean,
    onLaunchMediaPicker: () -> Unit
) {
    when (action) {
        RieGalgoMenuActions.Home -> {
            navController.popBackStack()
            navController.navigate(RieGalgoScreens.Start.name)
        }
        RieGalgoMenuActions.Albums -> {
            navController.popBackStack()
            navController.navigate(RieGalgoScreens.Albums.name)
        }
        RieGalgoMenuActions.UploadMediasToAlbum -> {
            if (canUploadToAlbum) {
                onLaunchMediaPicker()
            }
        }
        RieGalgoMenuActions.UserAccount -> {
            navController.popBackStack()
            navController.navigate(RieGalgoScreens.User.name)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RieGalgoTopBar(
    currentScreen: RieGalgoScreens,
    canNavigateBack: Boolean,
    navigateUp: () -> Unit,
    menuItemClicked: (RieGalgoMenuActions) -> Unit,
    modifier: Modifier = Modifier
) {
    TopAppBar(
        title = { Text(stringResource(id = currentScreen.title)) },
        colors = TopAppBarDefaults.mediumTopAppBarColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        ),
        modifier = modifier,
        navigationIcon = {
            if (canNavigateBack) {
                IconButton(onClick = navigateUp) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(id = R.string.back_button)
                    )
                }
            }
        },
        actions = {
            if (currentScreen == RieGalgoScreens.AlbumDetail) {
                IconButton(onClick = { menuItemClicked(RieGalgoMenuActions.UploadMediasToAlbum) }) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = stringResource(id = R.string.album_add_media)
                    )
                }
            } else {
                IconButton(onClick = { menuItemClicked(RieGalgoMenuActions.Home) }) {
                    Icon(
                        imageVector = Icons.Default.Home,
                        contentDescription = stringResource(id = R.string.home_button)
                    )
                }
                IconButton(onClick = { menuItemClicked(RieGalgoMenuActions.Albums) }) {
                    Icon(
                        imageVector = Icons.Default.List,
                        contentDescription = stringResource(id = R.string.albums_button)
                    )
                }
                IconButton(onClick = { menuItemClicked(RieGalgoMenuActions.UserAccount) }) {
                    Icon(
                        imageVector = Icons.Default.AccountCircle,
                        contentDescription = stringResource(id = R.string.user)
                    )
                }
            }
        }
    )
}