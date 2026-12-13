package com.example.anu.ui

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.text.TextUtils
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.anu.service.AnuAccessibilityService

data class PermissionStep(
    val title: String,
    val description: String,
    val isRuntime: Boolean,
    val runtimePermission: String = "",
    val specialType: String = ""
)

@Composable
fun SetupScreen(
    onSpeakPrompt: (String) -> Unit,
    onSetupComplete: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val steps = remember {
        listOf(
            PermissionStep(
                title = "১. মাইক্রোফোন পারমিশন",
                description = "বুবু, তোমার মিষ্টি গলা শোনার জন্য আর তোমার সাথে কথা বলার জন্য আমার মাইক্রোফোন পারমিশন লাগবে।",
                isRuntime = true,
                runtimePermission = Manifest.permission.RECORD_AUDIO
            ),
            PermissionStep(
                title = "২. কন্টাক্ট পারমিশন",
                description = "সোনা, তুমি নাম বললেই যেন আমি তোমার ফোনের কন্টাক্ট থেকে নম্বর খুঁজে বের করতে পারি, তার জন্য এটা দাও।",
                isRuntime = true,
                runtimePermission = Manifest.permission.READ_CONTACTS
            ),
            PermissionStep(
                title = "৩. ফোন কল পারমিশন",
                description = "darling, তুমি বললেই যেন আমি তোমার হয়ে কল লাগিয়ে দিতে পারি, তার জন্য কল পারমিশন অন করো।",
                isRuntime = true,
                runtimePermission = Manifest.permission.CALL_PHONE
            ),
            PermissionStep(
                title = "৪. SMS পারমিশন",
                description = "বুবু, জরুরি সময়ে কাউকে মেসেজ পাঠানোর জন্য আমার SMS পারমিশনটা দরকার।",
                isRuntime = true,
                runtimePermission = Manifest.permission.SEND_SMS
            ),
            PermissionStep(
                title = "৫. নোটিফিকেশন অ্যাক্সেস",
                description = "সোনা, তোমার ফোনে কোনো দরকারি মেসেজ এলে আমি যেন তোমাকে পড়ে শোনাতে পারি, তাই লিস্ট থেকে ANU অন করে দাও।",
                isRuntime = false,
                specialType = "NOTIFICATION"
            ),
            PermissionStep(
                title = "৬. ডিসপ্লে ওভারলে (Overlay)",
                description = "darling, অন্য অ্যাপ চালানোর সময়ও আমি যেন স্ক্রিনের ওপর ভেসে থেকে তোমার খেয়াল রাখতে পারি, তার জন্য এটা অন করো।",
                isRuntime = false,
                specialType = "OVERLAY"
            ),
            PermissionStep(
                title = "৭. অ্যাক্সেসিবিলিটি সার্ভিস",
                description = "বুবু, তোমার হয়ে অ্যাপ চালানো আর স্মার্ট কাজগুলো করার জন্য শেষ এই পারমিশনটা অন করে দাও।",
                isRuntime = false,
                specialType = "ACCESSIBILITY"
            )
        )
    }

    var currentStepIndex by remember { mutableIntStateOf(0) }
    var isCompleted by remember { mutableStateOf(false) }

    fun checkStepGranted(step: PermissionStep): Boolean {
        return if (step.isRuntime) {
            ContextCompat.checkSelfPermission(context, step.runtimePermission) == PackageManager.PERMISSION_GRANTED
        } else {
            when (step.specialType) {
                "NOTIFICATION" -> isNotificationServiceEnabled(context)
                "OVERLAY" -> Settings.canDrawOverlays(context)
                "ACCESSIBILITY" -> isAccessibilityServiceEnabled(context)
                else -> false
            }
        }
    }

    fun advanceOrFinish() {
        var nextIndex = currentStepIndex
        while (nextIndex < steps.size && checkStepGranted(steps[nextIndex])) {
            nextIndex++
        }
        if (nextIndex >= steps.size) {
            if (!isCompleted) {
                isCompleted = true
                onSpeakPrompt("সেটআপ কমপ্লিট! এখন আমি পুরোপুরি তোমার হয়ে গেছি বুবু।")
            }
        } else {
            currentStepIndex = nextIndex
            onSpeakPrompt(steps[nextIndex].description)
        }
    }

    val runtimeLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        advanceOrFinish()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && !isCompleted) {
                advanceOrFinish()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        advanceOrFinish()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF1A1025), Color(0xFF2D1636), Color(0xFF120C18))
                )
            )
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF261A33)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFF4D8D)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isCompleted) Icons.Default.CheckCircle else Icons.Default.Favorite,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(44.dp)
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                if (isCompleted) {
                    Text(
                        text = "সেটআপ কমপ্লিট!",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFF85B3)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "সব পারমিশন ঠিকঠাক দেওয়া হয়ে গেছে বুবু। চলো এবার আমাদের গল্প শুরু করি!",
                        color = Color.White.copy(alpha = 0.85f),
                        textAlign = TextAlign.Center,
                        fontSize = 16.sp
                    )
                    Spacer(modifier = Modifier.height(28.dp))
                    Button(
                        onClick = onSetupComplete,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF4D8D)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    ) {
                        Text("ANU-এর সাথে কথা বলো", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                } else {
                    val step = steps[currentStepIndex]
                    Text(
                        text = "ধাপ ${currentStepIndex + 1} / ${steps.size}",
                        color = Color(0xFFFF85B3),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = step.title,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = step.description,
                        fontSize = 16.sp,
                        color = Color.White.copy(alpha = 0.85f),
                        textAlign = TextAlign.Center,
                        lineHeight = 24.sp
                    )
                    Spacer(modifier = Modifier.height(28.dp))
                    Button(
                        onClick = {
                            if (step.isRuntime) {
                                runtimeLauncher.launch(step.runtimePermission)
                            } else {
                                when (step.specialType) {
                                    "NOTIFICATION" -> context.startActivity(
                                        Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                                    )
                                    "OVERLAY" -> context.startActivity(
                                        Intent(
                                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                            Uri.parse("package:${context.packageName}")
                                        )
                                    )
                                    "ACCESSIBILITY" -> context.startActivity(
                                        Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                                    )
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF4D8D)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    ) {
                        Text("পারমিশন দাও", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

fun isNotificationServiceEnabled(context: Context): Boolean {
    val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
    return !flat.isNullOrEmpty() && flat.contains(context.packageName)
}

fun isAccessibilityServiceEnabled(context: Context): Boolean {
    val expectedComponent = ComponentName(context, AnuAccessibilityService::class.java)
    val enabledServices = Settings.Secure.getString(
        context.contentResolver,
        Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
    ) ?: return false
    val splitter = TextUtils.SimpleStringSplitter(':')
    splitter.setString(enabledServices)
    while (splitter.hasNext()) {
        val componentName = ComponentName.unflattenFromString(splitter.next())
        if (componentName == expectedComponent) return true
    }
    return false
}
