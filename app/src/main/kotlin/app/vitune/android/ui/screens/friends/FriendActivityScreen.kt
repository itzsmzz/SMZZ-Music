package app.vitune.android.ui.screens.friends

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.vitune.android.LocalPlayerServiceBinder
import app.vitune.android.utils.semiBold
import app.vitune.core.ui.LocalAppearance
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import kotlinx.coroutines.delay

private const val FRIENDS_DATABASE_URL = "https://musizzz-e7d9d-default-rtdb.asia-southeast1.firebasedatabase.app/"
private const val FRIEND_CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

@Composable
fun FriendActivityScreen() {
    val (palette, typography) = LocalAppearance.current
    val db = remember { FirebaseDatabase.getInstance(FRIENDS_DATABASE_URL).reference }
    val binder = LocalPlayerServiceBinder.current
    val player = binder?.player
    var uid by remember { mutableStateOf<String?>(FirebaseAuth.getInstance().currentUser?.uid) }
    var friendCode by remember { mutableStateOf("") }
    var codeInput by remember { mutableStateOf("") }
    var sharing by remember { mutableStateOf(false) }
    var friends by remember { mutableStateOf(listOf<Pair<String, String>>()) }
    var activity by remember { mutableStateOf<Map<String, Map<String, String>>>(emptyMap()) }
    var status by remember { mutableStateOf("Connecting…") }
    var busy by remember { mutableStateOf(false) }
    var clock by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) { delay(5000); clock = System.currentTimeMillis() }
    }

    LaunchedEffect(Unit) {
        val auth = FirebaseAuth.getInstance()
        if (auth.currentUser == null) {
            auth.signInAnonymously().addOnCompleteListener { task ->
                if (task.isSuccessful) uid = task.result?.user?.uid
                else status = task.exception?.localizedMessage ?: "Sign-in failed"
            }
        } else uid = auth.currentUser?.uid
    }

    DisposableEffect(uid) {
        val user = uid
        if (user == null) {
            onDispose { }
        } else {
            val profileRef = db.child("users").child(user).child("profile")
            profileRef.child("friendCode").get().addOnSuccessListener {
                friendCode = it.getValue(String::class.java).orEmpty()
            }
            db.child("users").child(user).child("sharingEnabled").get().addOnSuccessListener {
                sharing = it.getValue(Boolean::class.java) ?: false
            }
            val friendsRef = db.child("users").child(user).child("friends")
            val friendsListener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    friends = snapshot.children.mapNotNull { child ->
                        val id = child.key ?: return@mapNotNull null
                        val name = child.child("displayName").getValue(String::class.java) ?: "MUSIZZZ listener"
                        id to name
                    }
                    status = if (friends.isEmpty()) "Your friend list is ready for its first addition." else "${friends.size} friend(s) connected"
                }
                override fun onCancelled(error: DatabaseError) { status = error.message }
            }
            friendsRef.addValueEventListener(friendsListener)
            onDispose { friendsRef.removeEventListener(friendsListener) }
        }
    }

    // Presence is published only while this screen is active and sharing is enabled.
    // A background-service publisher can keep this fresh when the user leaves this screen.
    LaunchedEffect(uid, sharing, player) {
        val user = uid
        val activePlayer = player
        if (user != null && sharing && activePlayer != null) {
            val activityRef = db.child("activity").child(user)
            while (true) {
                val item = activePlayer.currentMediaItem
                if (item != null) {
                    val metadata = item.mediaMetadata
                    activityRef.setValue(
                        mapOf(
                            "isPlaying" to activePlayer.isPlaying,
                            "title" to metadata.title?.toString().orEmpty(),
                            "artist" to metadata.artist?.toString().orEmpty(),
                            "updatedAt" to ServerValue.TIMESTAMP
                        )
                    )
                } else {
                    activityRef.removeValue()
                }
                delay(4000)
            }
        } else if (user != null && !sharing) {
            db.child("activity").child(user).removeValue()
        }
    }

    LaunchedEffect(friends) {
        val listeners = mutableListOf<Pair<DatabaseReference, ValueEventListener>>()
        friends.forEach { (friendUid, _) ->
            val ref = db.child("activity").child(friendUid)
            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val value = if (snapshot.exists()) {
                        mapOf(
                            "title" to (snapshot.child("title").getValue(String::class.java) ?: ""),
                            "artist" to (snapshot.child("artist").getValue(String::class.java) ?: ""),
                            "isPlaying" to (snapshot.child("isPlaying").getValue(Boolean::class.java)?.toString() ?: "false"),
                            "updatedAt" to (snapshot.child("updatedAt").getValue(Long::class.java)?.toString() ?: "")
                        )
                    } else null
                    activity = if (value == null) activity - friendUid else activity + (friendUid to value)
                }
                override fun onCancelled(error: DatabaseError) {}
            }
            ref.addValueEventListener(listener)
            listeners += ref to listener
        }
        try { kotlinx.coroutines.awaitCancellation() } finally {
            listeners.forEach { (ref, listener) -> ref.removeEventListener(listener) }
        }
    }

    fun createCode() {
        val user = uid ?: return
        busy = true
        fun attempt(remaining: Int) {
            if (remaining <= 0) {
                busy = false
                status = "Couldn't reserve a friend code. Try again."
                return
            }
            val candidate = (1..8).map { FRIEND_CODE_CHARS.random() }.joinToString("")
            db.child("friendCodes").child(candidate).get().addOnSuccessListener { existing ->
                if (existing.exists()) attempt(remaining - 1)
                else {
                    val updates = mapOf(
                        "users/$user/profile/friendCode" to candidate,
                        "users/$user/profile/displayName" to "MUSIZZZ listener",
                        "friendCodes/$candidate" to user
                    )
                    db.updateChildren(updates).addOnSuccessListener {
                        friendCode = candidate
                        busy = false
                        status = "Your friend code is ready to share."
                    }.addOnFailureListener {
                        busy = false
                        status = it.localizedMessage ?: "Couldn't save your code. Check Firebase rules."
                    }
                }
            }.addOnFailureListener {
                busy = false
                status = it.localizedMessage ?: "Couldn't check code availability."
            }
        }
        if (friendCode.isNotBlank()) { busy = false; return }
        attempt(8)
    }

    fun addFriend() {
        val user = uid ?: return
        val code = codeInput.trim().uppercase()
        if (code.length != 8 || busy) return
        busy = true
        db.child("friendCodes").child(code).get().addOnSuccessListener { result ->
            val friendUid = result.getValue(String::class.java)
            if (friendUid.isNullOrBlank()) {
                busy = false
                status = "That friend code wasn't found."
            } else if (friendUid == user) {
                busy = false
                status = "That's your own friend code."
            } else {
                db.child("users").child(friendUid).child("profile").child("displayName").get()
                    .addOnSuccessListener { name ->
                        db.child("users").child(user).child("friends").child(friendUid)
                            .setValue(mapOf("displayName" to (name.getValue(String::class.java) ?: "MUSIZZZ listener"), "addedAt" to ServerValue.TIMESTAMP))
                            .addOnSuccessListener {
                                codeInput = ""
                                busy = false
                                status = "Friend added. Their activity appears only if they share it."
                            }.addOnFailureListener {
                                busy = false
                                status = it.localizedMessage ?: "Couldn't add friend. Check Firebase rules."
                            }
                    }
            }
        }.addOnFailureListener {
            busy = false
            status = it.localizedMessage ?: "Couldn't look up that code."
        }
    }

    Column(
        Modifier.fillMaxSize().background(palette.background0).padding(18.dp).verticalScroll(androidx.compose.foundation.rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            BasicText("Friend Activity", style = typography.m.semiBold.copy(color = palette.text))
            BasicText("See what your friends are listening to, when they choose to share.", style = typography.xs.copy(color = palette.textSecondary))
        }
        FriendPanel(palette.background2, palette.background1) {
            BasicText("Your friend code", style = typography.s.semiBold.copy(color = palette.text))
            if (friendCode.isBlank()) {
                BasicText("Create a private code to let friends find you.", style = typography.xs.copy(color = palette.textSecondary))
                FriendAction("Generate my code", !busy, palette.accent, typography.s.semiBold.copy(color = palette.accent)) { createCode() }
            } else {
                BasicText(friendCode.chunked(4).joinToString(" "), style = typography.xxl.semiBold.copy(color = palette.accent, letterSpacing = 5.sp))
                BasicText("Share this code with people you know.", style = typography.xs.copy(color = palette.textSecondary))
            }
        }
        FriendPanel(palette.background2, palette.background1) {
            BasicText("Add a friend", style = typography.s.semiBold.copy(color = palette.text))
            BasicTextField(
                value = codeInput,
                onValueChange = { codeInput = it.uppercase().filter(Char::isLetterOrDigit).take(8) },
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(palette.background0).border(1.dp, Color.White.copy(alpha = .12f), RoundedCornerShape(16.dp)).padding(15.dp),
                textStyle = TextStyle(color = palette.text, fontSize = 18.sp, letterSpacing = 3.sp),
                singleLine = true,
                decorationBox = { inner -> if (codeInput.isEmpty()) BasicText("ENTER 8-CHARACTER CODE", style = typography.xs.copy(color = palette.textSecondary)); inner() }
            )
            FriendAction("Add friend", !busy && codeInput.length == 8, palette.accent, typography.s.semiBold.copy(color = palette.accent)) { addFriend() }
        }
        FriendPanel(palette.background2, palette.background1) {
            BasicText("Your privacy", style = typography.s.semiBold.copy(color = palette.text))
            BasicText("Share my listening activity", style = typography.s.copy(color = palette.text))
            BasicText("Off by default. When off, your current track is not shown to friends.", style = typography.xs.copy(color = palette.textSecondary))
            BasicText(
                if (sharing) "Sharing is ON  ·  Tap to turn off" else "Sharing is OFF  ·  Tap to turn on",
                style = typography.xs.semiBold.copy(color = if (sharing) palette.accent else palette.textSecondary),
                modifier = Modifier.clip(RoundedCornerShape(14.dp)).clickable {
                    val user = uid ?: return@clickable
                    val next = !sharing
                    db.child("users").child(user).child("sharingEnabled").setValue(next)
                        .addOnSuccessListener { sharing = next }
                        .addOnFailureListener { status = it.localizedMessage ?: "Couldn't update privacy setting." }
                }.padding(vertical = 8.dp)
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            BasicText("Friends", style = typography.m.semiBold.copy(color = palette.text))
            if (friends.isEmpty()) {
                BasicText("No friends added yet. Share your code or add someone else's.", style = typography.xs.copy(color = palette.textSecondary))
            } else friends.forEach { (friendUid, name) ->
                val nowPlaying = activity[friendUid]
                FriendPanel(palette.background2, palette.background1) {
                    BasicText(name, style = typography.s.semiBold.copy(color = palette.text))
                    val updatedAt = nowPlaying?.get("updatedAt")?.toLongOrNull() ?: 0L
                    val isFresh = updatedAt > 0L && clock - updatedAt < 18000L
                    if (nowPlaying == null || nowPlaying["title"].isNullOrBlank() || !isFresh) {
                        BasicText("Not sharing activity right now", style = typography.xs.copy(color = palette.textSecondary))
                    } else {
                        BasicText(if (nowPlaying["isPlaying"] == "true") "♫ Listening now" else "Paused", style = typography.xs.semiBold.copy(color = palette.accent))
                        BasicText(nowPlaying["title"].orEmpty(), style = typography.s.copy(color = palette.text))
                        BasicText(nowPlaying["artist"].orEmpty(), style = typography.xs.copy(color = palette.textSecondary))
                    }
                    BasicText("Remove friend", style = typography.xs.copy(color = palette.textSecondary), modifier = Modifier.clickable {
                        uid?.let { db.child("users").child(it).child("friends").child(friendUid).removeValue() }
                    }.padding(top = 4.dp))
                }
            }
        }
        BasicText(status, style = typography.xs.copy(color = palette.textSecondary))
        BasicText("Friend activity updates while this screen is open. Background playback sharing needs a service-level integration.", style = typography.xs.copy(color = palette.textSecondary))
    }
}

@Composable
private fun FriendPanel(top: Color, bottom: Color, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(25.dp))
            .background(Brush.verticalGradient(listOf(top, bottom)))
            .border(1.dp, Color.White.copy(alpha = .11f), RoundedCornerShape(25.dp)).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content
    )
}

@Composable
private fun FriendAction(label: String, enabled: Boolean, accent: Color, textStyle: TextStyle, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp))
            .background(accent.copy(alpha = if (enabled) .18f else .08f))
            .clickable(enabled = enabled, onClick = onClick).padding(14.dp),
        contentAlignment = Alignment.Center
    ) { BasicText(label, style = textStyle) }
}
