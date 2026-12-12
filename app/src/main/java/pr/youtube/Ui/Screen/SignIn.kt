package pr.youtube.Ui.Screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pr.youtube.Net.Auth

private val BG = Color(0xFF0F0F0F)
private val GREY = Color(0xFFAAAAAA)

/**
 * Sign in with a YouTube session cookie. YouTube blocks playback with
 * "Sign in to confirm you're not a bot" when no session is sent.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SignInScreen(onBack: () -> Unit, onWeb: () -> Unit, onDone: () -> Unit) {
    val context = LocalContext.current
    var text by remember { mutableStateOf("") }
    var saved by remember { mutableStateOf(Auth.signedIn()) }
    var message by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().background(BG)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 6.dp, top = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Back",
                color = Color.White,
                fontSize = 15.sp,
                modifier = Modifier.clickable { onBack() }.padding(8.dp)
            )
            Text(
                text = "Sign in",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 4.dp)
            )
        }

        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Text(
                text = if (saved) "You are signed in." else "You are not signed in.",
                color = if (saved) Color(0xFF62D98B) else GREY,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "YouTube shows \"Sign in to confirm you're not a bot\" and the video does " +
                    "not play. Sign in on the YouTube page, and the app sends your session with " +
                    "every video request.",
                color = GREY,
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = { onWeb() },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(50.dp)
            ) {
                Text("Sign in on YouTube page")
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "The page is youtube.com. Type your own Google password there. The app " +
                    "only copies the session cookie after the login.",
                color = GREY,
                fontSize = 12.sp
            )
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = "Or paste a cookie from a computer",
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(text = "How to get the cookie from a computer", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "1. On a computer, open youtube.com and sign in.\n" +
                    "2. Press F12, open the Network tab.\n" +
                    "3. Reload the page and open the first www.youtube.com request.\n" +
                    "4. Copy the whole value of the Cookie request header.\n" +
                    "5. Paste it below and press Save.",
                color = GREY,
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(14.dp))
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier.fillMaxWidth().height(140.dp),
                placeholder = { Text("SID=...; HSID=...; SSID=...", color = GREY, fontSize = 12.sp) },
                singleLine = false
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Button(
                    onClick = {
                        val value = text.trim()
                        if (value.length < 20) {
                            message = "That text is too short. Copy the whole Cookie value."
                        } else {
                            Auth.save(context, value)
                            saved = true
                            message = "Cookie saved. Open the video again."
                            onDone()
                        }
                    },
                    shape = RoundedCornerShape(50.dp)
                ) {
                    Text("Save")
                }
                Spacer(modifier = Modifier.padding(horizontal = 6.dp))
                if (saved) {
                    Text(
                        text = "Sign out",
                        color = Color.White,
                        fontSize = 13.sp,
                        modifier = Modifier
                            .clickable {
                                Auth.clear(context)
                                saved = false
                                message = "Signed out."
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
            if (message.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = message, color = Color(0xFFFFAAAA), fontSize = 12.sp)
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Warning: this cookie is a key to your Google account. Keep it private. " +
                    "Do not use it on a phone that other people use. Signing out here deletes it from this phone.",
                color = Color(0xFFFFAAAA),
                fontSize = 12.sp
            )
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
