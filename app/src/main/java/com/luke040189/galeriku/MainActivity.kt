package com.luke040189.galeriku

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.luke040189.galeriku.data.GalleryMedia
import com.luke040189.galeriku.ui.GalleryViewModel
import com.luke040189.galeriku.ui.ZoomablePhoto
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    private val vm: GalleryViewModel by viewModels()

    @OptIn(ExperimentalFoundationApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                val allMedia by vm.media.collectAsState()
                val ctx = LocalContext.current

                // Navigasi & State
                var selectedTab by remember { mutableIntStateOf(0) } // 0: Semua Foto, 1: Album
                var selectedAlbum by remember { mutableStateOf<String?>(null) }
                var viewerMediaList by remember { mutableStateOf<List<GalleryMedia>>(emptyList()) }
                var viewerStartIndex by remember { mutableStateOf<Int?>(null) }
                var showInfoDialog by remember { mutableStateOf(false) }

                // Multi-Select State
                var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
                val isSelectionMode = selectedIds.isNotEmpty()

                val perm = if (Build.VERSION.SDK_INT >= 33) {
                    Manifest.permission.READ_MEDIA_IMAGES
                } else {
                    Manifest.permission.READ_EXTERNAL_STORAGE
                }

                var hasPerm by remember {
                    mutableStateOf(
                        ContextCompat.checkSelfPermission(ctx, perm) == PackageManager.PERMISSION_GRANTED
                    )
                }

                val permissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { isGranted ->
                    hasPerm = isGranted
                    if (isGranted) vm.load()
                }

                val deleteLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.StartIntentSenderForResult()
                ) { result ->
                    if (result.resultCode == Activity.RESULT_OK) {
                        Toast.makeText(ctx, "Foto berhasil dihapus", Toast.LENGTH_SHORT).show()
                        selectedIds = emptySet()
                        vm.load()
                        if (viewerStartIndex != null) {
                            if (viewerMediaList.size <= 1) {
                                viewerStartIndex = null
                            } else {
                                val updatedList = viewerMediaList.toMutableList().apply {
                                    val idx = viewerStartIndex!!.coerceIn(0, lastIndex)
                                    removeAt(idx)
                                }
                                viewerMediaList = updatedList
                                viewerStartIndex = viewerStartIndex!!.coerceIn(0, updatedList.lastIndex)
                            }
                        }
                    }
                }

                LaunchedEffect(hasPerm) {
                    if (hasPerm) vm.load() else permissionLauncher.launch(perm)
                }

                // TAMPILAN 1: FULLSCREEN VIEWER (SWIPE HORIZONTAL + MENU BAWAH)
                if (viewerStartIndex != null && viewerMediaList.isNotEmpty()) {
                    BackHandler { viewerStartIndex = null }

                    val pagerState = rememberPagerState(
                        initialPage = viewerStartIndex!!.coerceIn(0, viewerMediaList.lastIndex),
                        pageCount = { viewerMediaList.size }
                    )
                    val currentMedia = viewerMediaList[pagerState.currentPage.coerceIn(0, viewerMediaList.lastIndex)]

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black)
                    ) {
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxSize()
                        ) { page ->
                            ZoomablePhoto(media = viewerMediaList[page])
                        }

                        // Info Judul & Nomor Urut Tipis di Atas
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.TopCenter)
                                .background(Color.Black.copy(alpha = 0.45f))
                                .statusBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = currentMedia.name,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "${pagerState.currentPage + 1}/${viewerMediaList.size}",
                                color = Color.LightGray,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }

                        // MENU AKSI LENGKAP DI BAGIAN BAWAH
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.BottomCenter)
                                .background(Color.Black.copy(alpha = 0.75f))
                                .navigationBarsPadding()
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Tombol Kembali
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clickable { viewerStartIndex = null }
                                    .padding(8.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = Color.White)
                                Text("Kembali", color = Color.White, style = MaterialTheme.typography.labelSmall)
                            }

                            // Tombol Bagikan
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clickable {
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = currentMedia.mimeType
                                            putExtra(Intent.EXTRA_STREAM, currentMedia.uri)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        ctx.startActivity(Intent.createChooser(shareIntent, "Bagikan foto"))
                                    }
                                    .padding(8.dp)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = "Bagikan", tint = Color.White)
                                Text("Bagikan", color = Color.White, style = MaterialTheme.typography.labelSmall)
                            }

                            // Tombol Info
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clickable { showInfoDialog = true }
                                    .padding(8.dp)
                            ) {
                                Icon(Icons.Default.Info, contentDescription = "Info", tint = Color.White)
                                Text("Info", color = Color.White, style = MaterialTheme.typography.labelSmall)
                            }

                            // Tombol Hapus
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clickable {
                                        deleteMultipleMedia(ctx, listOf(currentMedia), deleteLauncher) {
                                            vm.load()
                                            viewerStartIndex = null
                                        }
                                    }
                                    .padding(8.dp)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = Color(0xFFFF6B6B))
                                Text("Hapus", color = Color(0xFFFF6B6B), style = MaterialTheme.typography.labelSmall)
                            }
                        }

                        if (showInfoDialog) {
                            val dateStr = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
                                .format(Date(currentMedia.date * 1000L))
                            val sizeKb = currentMedia.size / 1024

                            AlertDialog(
                                onDismissRequest = { showInfoDialog = false },
                                title = { Text("Detail Foto") },
                                text = {
                                    Column {
                                        Text("Nama: ${currentMedia.name}")
                                        Spacer(Modifier.height(4.dp))
                                        Text("Album: ${currentMedia.bucketName}")
                                        Spacer(Modifier.height(4.dp))
                                        Text("Tanggal: $dateStr")
                                        Spacer(Modifier.height(4.dp))
                                        Text("Ukuran: $sizeKb KB")
                                    }
                                },
                                confirmButton = {
                                    TextButton(onClick = { showInfoDialog = false }) {
                                        Text("Tutup")
                                    }
                                }
                            )
                        }
                    }
                } else {
                    // Tangani Back button saat mode pilih banyak atau di dalam folder album
                    BackHandler(enabled = isSelectionMode || selectedAlbum != null) {
                        if (isSelectionMode) {
                            selectedIds = emptySet()
                        } else if (selectedAlbum != null) {
                            selectedAlbum = null
                        }
                    }

                    // TAMPILAN 2: HALAMAN UTAMA (SEMUA FOTO & ALBUM + MULTI-SELECT)
                    Scaffold(
                        topBar = {
                            if (isSelectionMode) {
                                // Bar Aksi Multi-Select
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(MaterialTheme.colorScheme.primaryContainer)
                                        .statusBarsPadding()
                                        .padding(horizontal = 8.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(onClick = { selectedIds = emptySet() }) {
                                        Icon(Icons.Default.Close, contentDescription = "Batal")
                                    }
                                    Text(
                                        text = "${selectedIds.size} dipilih",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    // Bagikan Massal
                                    IconButton(onClick = {
                                        val itemsToShare = allMedia.filter { it.id in selectedIds }
                                        if (itemsToShare.isNotEmpty()) {
                                            val uris = ArrayList(itemsToShare.map { it.uri })
                                            val shareIntent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                                                type = "image/*"
                                                putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            ctx.startActivity(Intent.createChooser(shareIntent, "Bagikan ${uris.size} foto"))
                                        }
                                    }) {
                                        Icon(Icons.Default.Share, contentDescription = "Bagikan Terpilih")
                                    }
                                    // Hapus Massal
                                    IconButton(onClick = {
                                        val itemsToDelete = allMedia.filter { it.id in selectedIds }
                                        if (itemsToDelete.isNotEmpty()) {
                                            deleteMultipleMedia(ctx, itemsToDelete, deleteLauncher) {
                                                selectedIds = emptySet()
                                                vm.load()
                                            }
                                        }
                                    }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Hapus Terpilih", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            } else {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .statusBarsPadding()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (selectedAlbum != null) {
                                            IconButton(onClick = { selectedAlbum = null }) {
                                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali ke Album")
                                            }
                                        }
                                        Text(
                                            text = selectedAlbum ?: "Galeriku",
                                            style = MaterialTheme.typography.headlineSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    // Tab Semua Foto & Album (hanya tampil jika tidak sedang masuk dalam folder album)
                                    if (selectedAlbum == null && hasPerm) {
                                        TabRow(selectedTabIndex = selectedTab) {
                                            Tab(
                                                selected = selectedTab == 0,
                                                onClick = { selectedTab = 0 },
                                                text = { Text("Semua Foto (${allMedia.size})") }
                                            )
                                            Tab(
                                                selected = selectedTab == 1,
                                                onClick = { selectedTab = 1 },
                                                text = { Text("Album") }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            if (!hasPerm) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text("Kasih izin dulu bos biar foto muncul")
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Button(onClick = { permissionLauncher.launch(perm) }) {
                                        Text("Minta Izin Galeri")
                                    }
                                }
                            } else if (allMedia.isEmpty()) {
                                Text("Belum ada foto / loading...", modifier = Modifier.padding(16.dp))
                            } else if (selectedTab == 1 && selectedAlbum == null) {
                                // DAFTAR ALBUM / FOLDER
                                val albums = remember(allMedia) {
                                    allMedia.groupBy { it.bucketName }
                                        .map { (name, items) -> Triple(name, items.first().uri, items.size) }
                                        .sortedByDescending { it.third }
                                }
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(2),
                                    contentPadding = PaddingValues(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(albums, key = { it.first }) { (albumName, coverUri, count) ->
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { selectedAlbum = albumName }
                                        ) {
                                            AsyncImage(
                                                model = ImageRequest.Builder(ctx)
                                                    .data(coverUri)
                                                    .size(300)
                                                    .crossfade(false)
                                                    .build(),
                                                contentDescription = albumName,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .aspectRatio(1f)
                                                    .clip(RoundedCornerShape(12.dp))
                                            )
                                            Spacer(Modifier.height(6.dp))
                                            Text(
                                                text = albumName,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "$count foto",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color.Gray
                                            )
                                        }
                                    }
                                }
                            } else {
                                // GRID FOTO (Semua Foto atau Isi Album Terpilih)
                                val displayedMedia = remember(allMedia, selectedAlbum) {
                                    if (selectedAlbum != null) {
                                        allMedia.filter { it.bucketName == selectedAlbum }
                                    } else {
                                        allMedia
                                    }
                                }

                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(3),
                                    contentPadding = PaddingValues(2.dp)
                                ) {
                                    itemsIndexed(
                                        items = displayedMedia,
                                        key = { _, item -> item.id }
                                    ) { index, item ->
                                        val isSelected = item.id in selectedIds
                                        Box(
                                            modifier = Modifier
                                                .aspectRatio(1f)
                                                .padding(1.dp)
                                                .combinedClickable(
                                                    onClick = {
                                                        if (isSelectionMode) {
                                                            selectedIds = if (isSelected) {
                                                                selectedIds - item.id
                                                            } else {
                                                                selectedIds + item.id
                                                            }
                                                        } else {
                                                            viewerMediaList = displayedMedia
                                                            viewerStartIndex = index
                                                        }
                                                    },
                                                    onLongClick = {
                                                        selectedIds = if (isSelected) {
                                                            selectedIds - item.id
                                                        } else {
                                                            selectedIds + item.id
                                                        }
                                                    }
                                                )
                                        ) {
                                            AsyncImage(
                                                model = ImageRequest.Builder(ctx)
                                                    .data(item.uri)
                                                    .size(250)
                                                    .crossfade(false)
                                                    .build(),
                                                contentDescription = item.name,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            if (isSelected) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .background(Color.Black.copy(alpha = 0.4f))
                                                )
                                                Icon(
                                                    imageVector = Icons.Default.CheckCircle,
                                                    contentDescription = "Terpilih",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(6.dp)
                                                        .size(24.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun deleteMultipleMedia(
    ctx: Context,
    mediaList: List<GalleryMedia>,
    launcher: ActivityResultLauncher<IntentSenderRequest>,
    onLegacyDeleted: () -> Unit
) {
    if (mediaList.isEmpty()) return
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val uris = mediaList.map { it.uri }
        val pendingIntent = MediaStore.createDeleteRequest(ctx.contentResolver, uris)
        launcher.launch(IntentSenderRequest.Builder(pendingIntent.intentSender).build())
    } else {
        try {
            var deletedCount = 0
            for (item in mediaList) {
                deletedCount += ctx.contentResolver.delete(item.uri, null, null)
            }
            Toast.makeText(ctx, "$deletedCount foto dihapus", Toast.LENGTH_SHORT).show()
            onLegacyDeleted()
        } catch (e: Exception) {
            Toast.makeText(ctx, "Gagal menghapus foto", Toast.LENGTH_SHORT).show()
        }
    }
}