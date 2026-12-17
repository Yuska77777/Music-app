package com.yuska.musicapp

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import org.json.JSONArray
import org.json.JSONObject

private val Night = Color(0xFF071522)
private val Panel = Color(0xFF102638)
private val Panel2 = Color(0xFF16364A)
private val Cyan = Color(0xFF75DDF2)
private val Muted = Color(0xFF8CA9B8)

data class Track(val title: String, val artist: String, val uri: String, val album: String = "Imported")

class MainActivity : ComponentActivity() {
    private lateinit var player: ExoPlayer
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        player = ExoPlayer.Builder(this).build()
        setContent {
            AuraApp(player,
                loadTracks = {
                    val raw = getSharedPreferences("aura", MODE_PRIVATE).getString("tracks", "[]") ?: "[]"
                    val arr = JSONArray(raw)
                    List(arr.length()) { i ->
                        val o = arr.getJSONObject(i)
                        Track(o.optString("title"), o.optString("artist"), o.optString("uri"), o.optString("album", "Imported"))
                    }
                },
                saveTracks = { tracks ->
                    val arr = JSONArray()
                    tracks.forEach { t -> arr.put(JSONObject().put("title", t.title).put("artist", t.artist).put("uri", t.uri).put("album", t.album)) }
                    getSharedPreferences("aura", MODE_PRIVATE).edit().putString("tracks", arr.toString()).apply()
                })
        }
    }
    override fun onDestroy() { player.release(); super.onDestroy() }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuraApp(player: ExoPlayer, loadTracks: () -> List<Track>, saveTracks: (List<Track>) -> Unit) {
    var tracks by remember { mutableStateOf(loadTracks()) }
    var selected by remember { mutableStateOf<Track?>(null) }
    var tab by remember { mutableStateOf("Home") }
    var query by remember { mutableStateOf("") }
    var showCreate by remember { mutableStateOf(false) }
    var albumName by remember { mutableStateOf("") }
    var customAlbums by remember { mutableStateOf(listOf<String>()) }
    var coverUri by remember { mutableStateOf<Uri?>(null) }
    var playing by remember { mutableStateOf(false) }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        val added = uris.map { uri ->
            runCatching { player.applicationContext.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            val title = uri.lastPathSegment?.substringAfterLast('/')?.substringBeforeLast('.') ?: "Unknown track"
            Track(title.replace('_', ' '), "Unknown artist", uri.toString())
        }
        tracks = (tracks + added).distinctBy { it.uri }
        saveTracks(tracks)
    }
    val coverLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        coverUri = uri
        if (uri != null) runCatching { player.applicationContext.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
    }

    MaterialTheme(colorScheme = darkColorScheme(background = Night, surface = Panel, primary = Cyan, onPrimary = Night, onBackground = Color.White, onSurface = Color.White, secondary = Muted)) {
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF102E43), Night, Color(0xFF050D16))))) {
            Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
                Spacer(Modifier.height(22.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("A U R A", color = Cyan, fontSize = 12.sp, letterSpacing = 5.sp, fontWeight = FontWeight.Bold)
                        Text(when(tab) { "Library" -> "Your library"; "Search" -> "Discover"; "Artists" -> "Artists"; else -> "Feel the sound." }, fontSize = 29.sp, fontWeight = FontWeight.Bold)
                    }
                    Box(Modifier.size(46.dp).clip(CircleShape).background(Panel2), contentAlignment = Alignment.Center) { Icon(Icons.Default.GraphicEq, null, tint = Cyan) }
                }
                Spacer(Modifier.height(20.dp))
                when (tab) {
                    "Search" -> {
                        OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), placeholder = { Text("Tracks, artists, albums…", color = Muted) },
                            leadingIcon = { Icon(Icons.Default.Search, null) }, singleLine = true, shape = RoundedCornerShape(18.dp),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Cyan, unfocusedBorderColor = Panel2))
                        Spacer(Modifier.height(14.dp))
                        TrackList(tracks.filter { it.title.contains(query, true) || it.artist.contains(query, true) || it.album.contains(query, true) }, selected) { playTrack(it, player) { selected = it; playing = true } }
                    }
                    "Library" -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = true, onClick = {}, label = { Text("All music") })
                            FilterChip(selected = false, onClick = { showCreate = true }, label = { Text("＋ New album") })
                        }
                        Spacer(Modifier.height(12.dp))
                        Text("YOUR ALBUMS", color = Muted, fontSize = 11.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                        customAlbums.forEach { name ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp).clip(RoundedCornerShape(14.dp)).background(Panel).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Album, null, tint = Cyan); Spacer(Modifier.width(12.dp)); Text(name, Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                                Text("${tracks.count { it.album == name }} tracks", color = Muted, fontSize = 12.sp)
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        TrackList(tracks, selected) { playTrack(it, player) { selected = it; playing = true } }
                    }
                    "Artists" -> {
                        val artists = tracks.map { it.artist }.distinct()
                        if (artists.isEmpty()) EmptyState("No artists yet", "Import music and your artists will appear here.")
                        artists.forEach { artist ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 7.dp).clip(RoundedCornerShape(16.dp)).background(Panel).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(44.dp).clip(CircleShape).background(Panel2), contentAlignment = Alignment.Center) { Icon(Icons.Default.Person, null, tint = Cyan) }
                                Spacer(Modifier.width(12.dp)); Column { Text(artist, fontWeight = FontWeight.SemiBold); Text("${tracks.count { it.artist == artist }} tracks", color = Muted, fontSize = 12.sp) }
                            }
                        }
                    }
                    else -> {
                        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(Brush.linearGradient(listOf(Color(0xFF1C526A), Color(0xFF102638), Color(0xFF17233B)))).padding(22.dp)) {
                            Column {
                                Text("YOUR SOUND, YOUR WORLD", color = Cyan, fontSize = 10.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(12.dp)); Text("A personal\nmusic space.", fontSize = 30.sp, lineHeight = 35.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(8.dp)); Text("Import the tracks you love. Build a library that feels like yours.", color = Color(0xFFB5CBD5), fontSize = 13.sp)
                                Spacer(Modifier.height(18.dp))
                                Button(onClick = { importLauncher.launch(arrayOf("audio/*")) }, colors = ButtonDefaults.buttonColors(containerColor = Cyan), shape = RoundedCornerShape(14.dp)) {
                                    Icon(Icons.Default.Add, null); Spacer(Modifier.width(6.dp)); Text("Import music", color = Night, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        Spacer(Modifier.height(22.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) { Text("Recently added", Modifier.weight(1f), fontSize = 20.sp, fontWeight = FontWeight.Bold); Text("${tracks.size} tracks", color = Muted, fontSize = 12.sp) }
                        Spacer(Modifier.height(8.dp))
                        if (tracks.isEmpty()) EmptyState("Your library is waiting", "Tap Import music to add audio files from your device.")
                        else TrackList(tracks.takeLast(12).reversed(), selected) { playTrack(it, player) { selected = it; playing = true } }
                    }
                }
                Spacer(Modifier.weight(1f))
                selected?.let { track ->
                    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(18.dp)).background(Panel2).clickable {
                        if (player.isPlaying) { player.pause(); playing = false } else { player.play(); playing = true }
                    }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(42.dp).clip(RoundedCornerShape(10.dp)).background(Brush.linearGradient(listOf(Cyan, Color(0xFF22516A)))), contentAlignment = Alignment.Center) { Icon(Icons.Default.MusicNote, null, tint = Night) }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) { Text(track.title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold); Text(track.artist, color = Muted, fontSize = 12.sp) }
                        IconButton(onClick = { if (player.isPlaying) { player.pause(); playing = false } else { player.play(); playing = true } }) { Icon(if (playing) Icons.Default.Pause else Icons.Default.PlayArrow, null, tint = Cyan) }
                    }
                }
                NavigationBar(containerColor = Color(0xEE091927), contentColor = Muted, tonalElevation = 0.dp) {
                    listOf("Home" to Icons.Default.Home, "Search" to Icons.Default.Search, "Library" to Icons.Default.LibraryMusic, "Artists" to Icons.Default.Person).forEach { (name, icon) ->
                        NavigationBarItem(selected = tab == name, onClick = { tab = name }, icon = { Icon(icon, null) }, label = { Text(name, fontSize = 10.sp) },
                            colors = NavigationBarItemDefaults.colors(selectedIconColor = Cyan, selectedTextColor = Cyan, indicatorColor = Panel2))
                    }
                }
            }
        }
        if (showCreate) {
            AlertDialog(onDismissRequest = { showCreate = false }, title = { Text("Create an album") },
                text = { Column {
                    OutlinedTextField(albumName, { albumName = it }, label = { Text("Album name") }, singleLine = true)
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = { coverLauncher.launch(arrayOf("image/*")) }) {
                        Icon(Icons.Default.Image, null); Spacer(Modifier.width(8.dp)); Text(if (coverUri == null) "Choose cover" else "Cover selected")
                    }
                    Text("You can add tracks to this album from the library.", color = Muted, fontSize = 12.sp)
                } },
                confirmButton = { TextButton(onClick = { if (albumName.isNotBlank()) customAlbums = customAlbums + albumName.trim(); albumName = ""; coverUri = null; showCreate = false }) { Text("Create", color = Cyan) } },
                dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancel") } })
        }
    }
}

private fun playTrack(track: Track, player: ExoPlayer, onSelected: () -> Unit) {
    onSelected()
    runCatching { player.setMediaItem(MediaItem.fromUri(Uri.parse(track.uri))); player.prepare(); player.play() }
}

@Composable
private fun TrackList(tracks: List<Track>, selected: Track?, onClick: (Track) -> Unit) {
    if (tracks.isEmpty()) { EmptyState("Nothing here yet", "Import audio files to fill this space."); return }
    LazyColumn(contentPadding = PaddingValues(bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        items(tracks, key = { it.uri }) { track ->
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(if (selected?.uri == track.uri) Panel2 else Panel.copy(alpha = .78f)).clickable { onClick(track) }.padding(11.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(43.dp).clip(RoundedCornerShape(11.dp)).background(Brush.linearGradient(listOf(Color(0xFF28627A), Color(0xFF172A44)))), contentAlignment = Alignment.Center) { Icon(Icons.Default.MusicNote, null, tint = Cyan) }
                Spacer(Modifier.width(11.dp))
                Column(Modifier.weight(1f)) {
                    Text(track.title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 14.sp)
                    Text(track.artist + "  ·  " + track.album, color = Muted, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 11.sp)
                }
                Icon(Icons.Default.PlayCircleOutline, null, tint = Cyan)
            }
        }
    }
}
@Composable
private fun EmptyState(title: String, subtitle: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = 32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Default.LibraryMusic, null, tint = Muted, modifier = Modifier.size(34.dp))
        Spacer(Modifier.height(10.dp)); Text(title, fontWeight = FontWeight.SemiBold); Spacer(Modifier.height(4.dp))
        Text(subtitle, color = Muted, fontSize = 12.sp)
    }
}
