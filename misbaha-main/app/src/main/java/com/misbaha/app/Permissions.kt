package com.misbaha.app

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner

internal fun needsNotifRequest(ctx: Context) = Build.VERSION.SDK_INT >= 33 &&
    ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED

/** مفعّلة فعلاً: الإذن ممنوح، وإشعارات التطبيق غير محظورة من الإعدادات. */
internal fun notificationsOn(ctx: Context) =
    !needsNotifRequest(ctx) && NotificationManagerCompat.from(ctx).areNotificationsEnabled()

/** تُستدعى فقط عند ضغط المستخدم على زر. */
internal fun openNotificationSettings(ctx: Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try { ctx.startActivity(intent) } catch (e: Exception) { }
}

/** يزيد عند كل رجوع إلى التطبيق، لإعادة فحص الأذونات بعد الإعدادات. */
@Composable
internal fun rememberResumeTick(): Int {
    val owner = LocalContext.current as? LifecycleOwner
    var tick by remember { mutableIntStateOf(0) }
    DisposableEffect(owner) {
        val obs = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) tick++ }
        owner?.lifecycle?.addObserver(obs)
        onDispose { owner?.lifecycle?.removeObserver(obs) }
    }
    return tick
}
