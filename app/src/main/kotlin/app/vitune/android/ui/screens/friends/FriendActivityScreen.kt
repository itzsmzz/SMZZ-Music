package app.vitune.android.ui.screens.friends

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
