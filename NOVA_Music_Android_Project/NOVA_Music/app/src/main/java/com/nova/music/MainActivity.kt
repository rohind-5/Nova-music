package com.nova.music

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import java.util.concurrent.Executor

private val Night = Color(0xFF080B14)
private val Panel = Color(0xFF141B2B)
private val Cyan = Color(0xFF69E6F2)
private data class Track(val id: Long, val title: String, val artist: String, val album: String, val uri: Uri)

class MainActivity : ComponentActivity() {
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller by mutableStateOf<MediaController?>(null)
    private var tracks by mutableStateOf<List<Track>>(emptyList())
    private val permissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) loadTracks()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        connectController()
        val permission = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE
        if (ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED) loadTracks()
        else permissionLauncher.launch(permission)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Cyan, background = Night, surface = Panel)) {
                NovaScreen(tracks, controller, this)
            }
        }
    }

    private fun connectController() {
        val token = SessionToken(this, android.content.ComponentName(this, MusicPlaybackService::class.java))
        controllerFuture = MediaController.Builder(this, token).buildAsync().also { future ->
            future.addListener({ try { controller = future.get() } catch (_: Exception) { } }, ContextCompat.getMainExecutor(this))
        }
    }

    private fun loadTracks() {
        val list = mutableListOf<Track>()
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(MediaStore.Audio.Media._ID, MediaStore.Audio.Media.TITLE, MediaStore.Audio.Media.ARTIST, MediaStore.Audio.Media.ALBUM)
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
        contentResolver.query(collection, projection, selection, null, "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC")?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                list += Track(id, cursor.getString(titleCol) ?: "Unknown title", cursor.getString(artistCol) ?: "Unknown artist", cursor.getString(albumCol) ?: "Unknown album", ContentUris.withAppendedId(collection, id))
            }
        }
        tracks = list
    }

    override fun onDestroy() {
        controllerFuture?.let { MediaController.releaseFuture(it) }
        super.onDestroy()
    }
}

@Composable
private fun NovaScreen(tracks: List<Track>, controller: MediaController?, context: Context) {
    var query by remember { mutableStateOf("") }
    var current by remember { mutableStateOf<Track?>(null) }
    var playing by remember { mutableStateOf(false) }
    var favourites by remember { mutableStateOf(setOf<Long>()) }
    var onlyFavourites by remember { mutableStateOf(false) }
    val filtered = tracks.filter { (it.title + it.artist + it.album).contains(query, true) && (!onlyFavourites || it.id in favourites) }

    Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF111B31), Night, Night))).padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(24.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("N O V A", color = Cyan, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 4.sp)
                Text("Your sound. Your space.", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
            }
            Text("OFFLINE", color = Cyan, fontSize = 10.sp, letterSpacing = 2.sp, modifier = Modifier.background(Color(0x223CE3E8), RoundedCornerShape(20.dp)).padding(horizontal = 12.dp, vertical = 8.dp))
        }
        Spacer(Modifier.height(20.dp))
        OutlinedTextField(value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(), placeholder = { Text("Search your library") }, leadingIcon = { Icon(Icons.Default.Search, null) }, singleLine = true, shape = RoundedCornerShape(18.dp), colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = Color(0x334B647E), focusedBorderColor = Cyan, focusedTextColor = Color.White, unfocusedTextColor = Color.White))
        Row(Modifier.fillMaxWidth().padding(vertical = 14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(if (onlyFavourites) "FAVOURITES" else "YOUR LIBRARY", color = Color.White, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
            TextButton(onClick = { onlyFavourites = !onlyFavourites }) { Text(if (onlyFavourites) "ALL SONGS" else "♥ FAVOURITES", color = Cyan) }
        }
        if (tracks.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { Text("Your music will appear here once audio access is allowed.", color = Color.LightGray) }
        } else {
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 12.dp)) {
                items(filtered, key = { it.id }) { track ->
                    Row(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(16.dp)).clickable {
                        current = track
                        val c = controller
                        if (c != null) {
                            c.setMediaItems(tracks.map { MediaItem.fromUri(it.uri) }, tracks.indexOf(track), 0L)
                            c.prepare(); c.play(); playing = true
                        }
                    }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(46.dp).background(Brush.linearGradient(listOf(Color(0xFF24415A), Color(0xFF172234))), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) { Text("♫", color = Cyan, fontSize = 24.sp) }
                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                            Text(track.title, color = Color.White, maxLines = 1, fontWeight = FontWeight.SemiBold)
                            Text(track.artist, color = Color(0xFF9BA9BD), fontSize = 12.sp, maxLines = 1)
                        }
                        IconButton(onClick = { favourites = if (track.id in favourites) favourites - track.id else favourites + track.id }) {
                            Icon(if (track.id in favourites) Icons.Default.Favorite else Icons.Default.FavoriteBorder, null, tint = if (track.id in favourites) Cyan else Color(0xFF8794A8))
                        }
                    }
                }
            }
        }
        current?.let { track ->
            Row(Modifier.fillMaxWidth().background(Color(0xFF1A2940), RoundedCornerShape(20.dp)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("NOW PLAYING", color = Cyan, fontSize = 9.sp, letterSpacing = 2.sp)
                    Text(track.title, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1)
                    Text(track.artist, color = Color(0xFF9BA9BD), fontSize = 12.sp, maxLines = 1)
                }
                IconButton(onClick = { controller?.seekToPreviousMediaItem() }) { Icon(Icons.Default.SkipPrevious, null, tint = Color.White) }
                IconButton(onClick = { controller?.let { if (it.isPlaying) it.pause() else it.play(); playing = it.isPlaying } }) { Icon(if (playing) Icons.Default.Pause else Icons.Default.PlayArrow, null, tint = Cyan) }
                IconButton(onClick = { controller?.seekToNextMediaItem() }) { Icon(Icons.Default.SkipNext, null, tint = Color.White) }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}
