package app.vitune.android.ui.screens.listentogether

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.vitune.android.utils.semiBold
import app.vitune.android.LocalPlayerServiceBinder
import androidx.media3.common.Player
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import app.vitune.core.ui.LocalAppearance
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*

private const val DATABASE_URL = "https://musizzz-e7d9d-default-rtdb.asia-southeast1.firebasedatabase.app/"

@Composable
fun ListenTogetherScreen() {
    val (palette, typography) = LocalAppearance.current
    val db = remember { FirebaseDatabase.getInstance(DATABASE_URL).reference }
    var codeInput by remember { mutableStateOf("") }
    var roomCode by remember { mutableStateOf<String?>(null) }
    var uid by remember { mutableStateOf<String?>(null) }
    var members by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Ready to connect") }
    var chatInput by remember { mutableStateOf("") }
    var songInput by remember { mutableStateOf("") }
    var chatMessages by remember { mutableStateOf(listOf<Pair<String, String>>()) }
    var suggestions by remember { mutableStateOf(listOf<Pair<String, String>>()) }
    var approvedQueue by remember { mutableStateOf(listOf<String>()) }
    var latestReaction by remember { mutableStateOf("") }
    var isHost by remember { mutableStateOf(false) }
    var lastRequestedTrack by remember { mutableStateOf("") }
    val binder = LocalPlayerServiceBinder.current
    val player = binder?.player
    val scope = rememberCoroutineScope()

    fun withGuest(action: (String) -> Unit) {
        val auth = FirebaseAuth.getInstance()
        auth.currentUser?.uid?.let { uid = it; action(it); return }
        auth.signInAnonymously().addOnCompleteListener { task ->
            val id = if (task.isSuccessful) task.result?.user?.uid else null
            if (id == null) {
                busy = false
                status = task.exception?.localizedMessage ?: "Guest sign-in failed. Check Anonymous Authentication."
            } else {
                uid = id
                action(id)
            }
        }
    }

    DisposableEffect(roomCode, uid) {
        val code = roomCode
        val user = uid
        if (code == null || user == null) {
            onDispose { }
        } else {
            val ref = db.child("rooms").child(code)
            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    if (!snapshot.exists()) {
                        roomCode = null
                        status = "Room not found or closed."
                    } else {
                        members = snapshot.child("members").childrenCount.toInt()
                        isHost = snapshot.child("hostUid").getValue(String::class.java) == user
                        status = if (isHost) "You're hosting this private room." else "Connected to the listening room."
                        chatMessages = snapshot.child("chat").children.mapNotNull { item ->
                            val message = item.child("text").getValue(String::class.java) ?: return@mapNotNull null
                            (item.child("name").getValue(String::class.java) ?: "Guest") to message
                        }.takeLast(30)
                        suggestions = snapshot.child("suggestions").children.mapNotNull { item ->
                            val title = item.child("title").getValue(String::class.java) ?: return@mapNotNull null
                            item.key.orEmpty() to title
                        }
                        approvedQueue = snapshot.child("queue").children.mapNotNull {
                            it.child("title").getValue(String::class.java)
                        }
                        latestReaction = snapshot.child("latestReaction").child("emoji").getValue(String::class.java).orEmpty()
                    }
                }
                override fun onCancelled(error: DatabaseError) { status = error.message }
            }
            ref.addValueEventListener(listener)
            ref.child("members").child(user).child("online").onDisconnect().setValue(false)
            ref.child("members").child(user).child("online").setValue(true)
            onDispose { ref.removeEventListener(listener) }
        }
    }

    // The host is the single source of truth for room playback.
    LaunchedEffect(roomCode, uid, isHost, player) {
        val code = roomCode
        val user = uid
        val activePlayer = player
        if (code != null && user != null && isHost && activePlayer != null) {
            val playbackRef = db.child("rooms").child(code).child("playback")
            while (true) {
                val item = activePlayer.currentMediaItem
                if (item != null) {
                    val metadata = item.mediaMetadata
                    playbackRef.updateChildren(
                        mapOf(
                            "trackId" to item.mediaId,
                            "title" to metadata.title?.toString().orEmpty(),
                            "artist" to metadata.artist?.toString().orEmpty(),
                            "isPlaying" to activePlayer.isPlaying,
                            "positionMs" to activePlayer.currentPosition.coerceAtLeast(0L),
                            "updatedAt" to ServerValue.TIMESTAMP
                        )
                    )
                }
                delay(1500)
            }
        }
    }

    // Joiners resolve the host's track through MUSIZZZ's existing YouTube search/player
    // pipeline, then follow the host's play state and position without publishing feedback.
    DisposableEffect(roomCode, uid, isHost, player) {
        val code = roomCode
        val user = uid
        val activePlayer = player
        if (code == null || user == null || isHost || activePlayer == null) {
            onDispose { }
        } else {
            val playbackRef = db.child("rooms").child(code).child("playback")
            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val title = snapshot.child("title").getValue(String::class.java).orEmpty()
                    val artist = snapshot.child("artist").getValue(String::class.java).orEmpty()
                    val trackId = snapshot.child("trackId").getValue(String::class.java).orEmpty()
                    if (title.isBlank() || trackId.isBlank()) return
                    val playing = snapshot.child("isPlaying").getValue(Boolean::class.java) ?: false
                    val position = snapshot.child("positionMs").getValue(Long::class.java) ?: 0L
                    val query = listOf(title, artist).filter { it.isNotBlank() }.joinToString(" ")
                    scope.launch {
                        if (lastRequestedTrack != trackId) {
                            lastRequestedTrack = trackId
                            binder?.playFromSearch(query)
                            delay(4500)
                        }
                        if (activePlayer.currentMediaItem != null) {
                            val drift = kotlin.math.abs(activePlayer.currentPosition - position)
                            if (drift > 1800L) activePlayer.seekTo(position)
                            if (playing && !activePlayer.isPlaying) activePlayer.play()
                            if (!playing && activePlayer.isPlaying) activePlayer.pause()
                        }
                    }
                }
                override fun onCancelled(error: DatabaseError) {
                    status = "Playback sync: ${error.message}"
                }
            }
            playbackRef.addValueEventListener(listener)
            onDispose { playbackRef.removeEventListener(listener) }
        }
    }

    Column(
        Modifier.fillMaxSize().background(palette.background0).verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            BasicText("Listen Together", style = typography.m.semiBold.copy(color = palette.text))
            BasicText("Private rooms for sharing a listening session.", style = typography.xs.copy(color = palette.textSecondary))
        }
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
                .background(Brush.verticalGradient(listOf(palette.background2, palette.background1)))
                .border(1.dp, Color.White.copy(alpha = .14f), RoundedCornerShape(28.dp)).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            if (roomCode == null) {
                BasicText("Create a room", style = typography.m.semiBold.copy(color = palette.text))
                BasicText("Start a private room and share its six-character code.", style = typography.xs.copy(color = palette.textSecondary))
                RoomAction("Create room", !busy) {
                    busy = true
                    status = "Signing in securely…"
                    withGuest { user ->
                        val code = (1..6).map { "ABCDEFGHJKLMNPQRSTUVWXYZ23456789".random() }.joinToString("")
                        val now = System.currentTimeMillis()
                        val initial = mapOf(
                            "hostUid" to user,
                            "createdAt" to now,
                            "members" to mapOf(user to mapOf("joinedAt" to now, "online" to true, "name" to "Guest")),
                            "playback" to mapOf("isPlaying" to false, "positionMs" to 0L, "updatedAt" to now),
                            "queue" to emptyMap<String, Any>()
                        )
                        db.child("rooms").child(code).setValue(initial)
                            .addOnSuccessListener { roomCode = code; busy = false; status = "Room created. Share the code." }
                            .addOnFailureListener { busy = false; status = it.localizedMessage ?: "Database write denied. Check your security rules." }
                    }
                }
                BasicText("Join with a code", style = typography.s.semiBold.copy(color = palette.text))
                BasicTextField(
                    value = codeInput,
                    onValueChange = { codeInput = it.uppercase().filter(Char::isLetterOrDigit).take(6) },
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp))
                        .background(palette.background0).border(1.dp, Color.White.copy(alpha = .12f), RoundedCornerShape(17.dp)).padding(16.dp),
                    textStyle = TextStyle(color = palette.text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 3.sp),
                    singleLine = true,
                    decorationBox = { inner -> if (codeInput.isEmpty()) BasicText("ENTER ROOM CODE", style = typography.xs.copy(color = palette.textSecondary)); inner() }
                )
                RoomAction("Join room", !busy && codeInput.length == 6) {
                    busy = true
                    withGuest { user ->
                        val ref = db.child("rooms").child(codeInput)
                        ref.child("members").child(user).setValue(mapOf("joinedAt" to System.currentTimeMillis(), "online" to true, "name" to "Guest"))
                            .addOnSuccessListener { roomCode = codeInput; busy = false; status = "Joined room." }
                            .addOnFailureListener { busy = false; status = it.localizedMessage ?: "Couldn't join. Check code and database rules." }
                    }
                }
            } else {
                BasicText("Room code", style = typography.xs.copy(color = palette.textSecondary))
                BasicText(roomCode ?: "", style = typography.xxl.semiBold.copy(color = palette.accent, letterSpacing = 5.sp))
                BasicText("$members people connected", style = typography.s.copy(color = palette.textSecondary))
                if (latestReaction.isNotBlank()) BasicText("Latest reaction  $latestReaction", style = typography.s.semiBold.copy(color = palette.accent))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("🔥", "❤️", "😂", "👏", "🎶").forEach { emoji ->
                        Box(Modifier.clip(RoundedCornerShape(14.dp)).background(palette.background0).clickable {
                            db.child("rooms").child(roomCode!!).child("latestReaction").setValue(
                                mapOf("emoji" to emoji, "uid" to uid, "at" to System.currentTimeMillis())
                            )
                        }.padding(10.dp)) { BasicText(emoji) }
                    }
                }
                BasicText("Collaborative queue", style = typography.s.semiBold.copy(color = palette.text))
                BasicTextField(value = songInput, onValueChange = { songInput = it.take(100) },
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(palette.background0).padding(13.dp),
                    textStyle = TextStyle(color = palette.text, fontSize = 14.sp), singleLine = true,
                    decorationBox = { inner -> if (songInput.isEmpty()) BasicText("Suggest a song title", style = typography.xs.copy(color = palette.textSecondary)); inner() })
                RoomAction("Suggest song", songInput.isNotBlank()) {
                    db.child("rooms").child(roomCode!!).child("suggestions").push().setValue(
                        mapOf("title" to songInput.trim(), "by" to uid, "at" to System.currentTimeMillis())
                    ).addOnSuccessListener { songInput = "" }
                }
                suggestions.forEach { (key, title) ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        BasicText(title, style = typography.xs.copy(color = palette.text))
                        if (isHost) BasicText("Approve", style = typography.xs.semiBold.copy(color = palette.accent), modifier = Modifier.clickable {
                            val room = db.child("rooms").child(roomCode!!)
                            room.child("queue").push().setValue(mapOf("title" to title, "approvedAt" to System.currentTimeMillis()))
                            room.child("suggestions").child(key).removeValue()
                        }.padding(8.dp))
                    }
                }
                if (approvedQueue.isNotEmpty()) {
                    BasicText("Approved queue", style = typography.xs.semiBold.copy(color = palette.textSecondary))
                    approvedQueue.forEach { BasicText("♫  $it", style = typography.xs.copy(color = palette.text)) }
                }
                BasicText("Room chat", style = typography.s.semiBold.copy(color = palette.text))
                chatMessages.takeLast(8).forEach { (name, message) ->
                    BasicText("$name  $message", style = typography.xs.copy(color = palette.text))
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BasicTextField(value = chatInput, onValueChange = { chatInput = it.take(240) },
                        modifier = Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(palette.background0).padding(13.dp),
                        textStyle = TextStyle(color = palette.text, fontSize = 14.sp), singleLine = true,
                        decorationBox = { inner -> if (chatInput.isEmpty()) BasicText("Write a message…", style = typography.xs.copy(color = palette.textSecondary)); inner() })
                    BasicText("Send", style = typography.xs.semiBold.copy(color = palette.accent), modifier = Modifier.clickable {
                        val message = chatInput.trim()
                        if (message.isNotEmpty()) db.child("rooms").child(roomCode!!).child("chat").push().setValue(
                            mapOf("text" to message, "name" to "Guest", "uid" to uid, "at" to System.currentTimeMillis())
                        ).addOnSuccessListener { chatInput = "" }
                    }.padding(8.dp))
                }
                RoomAction("Leave room", true) {
                    val code = roomCode
                    val user = uid
                    if (code != null && user != null) db.child("rooms").child(code).child("members").child(user).removeValue()
                        .addOnCompleteListener { roomCode = null; members = 0; status = "You left the room." }
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(palette.background1).padding(14.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(palette.accent))
            BasicText(status, style = typography.xs.copy(color = palette.textSecondary))
        }
        BasicText("Guest identity • Private room codes • Live room presence", style = typography.xs.copy(color = palette.textSecondary))
    }
}

@Composable
private fun RoomAction(label: String, enabled: Boolean, onClick: () -> Unit) {
    val (palette, typography) = LocalAppearance.current
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(19.dp))
            .background(Brush.verticalGradient(listOf(palette.accent.copy(alpha = if (enabled) .25f else .08f), palette.accent.copy(alpha = .10f))))
            .border(1.dp, Color.White.copy(alpha = .12f), RoundedCornerShape(19.dp))
            .clickable(enabled = enabled, onClick = onClick).padding(15.dp),
        contentAlignment = Alignment.Center
    ) { BasicText(label, style = typography.s.semiBold.copy(color = palette.text)) }
}
