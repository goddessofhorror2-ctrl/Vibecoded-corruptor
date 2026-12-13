package com.example.engine

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import com.example.model.ApkPackageMetadata
import com.example.model.DeviceApkItem
import java.io.File

object ApkPackageLoader {

    fun queryLaunchableDeviceApks(context: Context): List<DeviceApkItem> {
        val pm = context.packageManager
        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(
                launcherIntent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(launcherIntent, 0)
        }

        val seenPackages = HashSet<String>()
        val items = mutableListOf<DeviceApkItem>()

        for (ri in resolveInfos) {
            val appInfo = ri.activityInfo?.applicationInfo ?: continue
            val pkg = appInfo.packageName ?: continue
            if (!seenPackages.add(pkg)) continue

            val apkPath = appInfo.sourceDir ?: continue
            val apkFile = File(apkPath)
            if (!apkFile.exists() || !apkFile.canRead()) continue

            val label = runCatching { ri.loadLabel(pm).toString() }.getOrDefault(pkg)
            val versionName = runCatching {
                val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(pkg, 0)
                }
                pkgInfo.versionName ?: "1.0"
            }.getOrDefault("1.0")

            val iconBmp = runCatching {
                drawableToBitmap(ri.loadIcon(pm), 96)
            }.getOrNull()

            items.add(
                DeviceApkItem(
                    appLabel = label,
                    packageName = pkg,
                    versionName = versionName,
                    apkPath = apkPath,
                    apkSizeBytes = apkFile.length(),
                    iconBitmap = iconBmp
                )
            )
        }

        return items.sortedWith(
            compareByDescending<DeviceApkItem> { it.packageName == context.packageName }
                .thenBy { it.appLabel.lowercase() }
        )
    }

    fun extractApkMetadata(context: Context, apkFile: File): ApkPackageMetadata? {
        if (!ApkBinaryEngine.isValidApkZip(apkFile)) return null
        val pm = context.packageManager
        val flags = PackageManager.GET_ACTIVITIES or PackageManager.GET_PERMISSIONS
        val pkgInfo = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageArchiveInfo(apkFile.absolutePath, PackageManager.PackageInfoFlags.of(flags.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageArchiveInfo(apkFile.absolutePath, flags)
            }
        }.getOrNull() ?: return null

        val appInfo = pkgInfo.applicationInfo
        if (appInfo != null) {
            appInfo.sourceDir = apkFile.absolutePath
            appInfo.publicSourceDir = apkFile.absolutePath
        }

        val label = runCatching {
            appInfo?.loadLabel(pm)?.toString()
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: pkgInfo.packageName ?: apkFile.name

        val iconBmp = runCatching {
            appInfo?.loadIcon(pm)?.let { drawableToBitmap(it, 112) }
        }.getOrNull()

        val activities = pkgInfo.activities?.mapNotNull { it.name?.substringAfterLast('.') }?.take(12).orEmpty()
        val permissions = pkgInfo.requestedPermissions?.map { it.substringAfterLast('.') }?.take(12).orEmpty()

        return ApkPackageMetadata(
            appLabel = label,
            packageName = pkgInfo.packageName ?: "unknown.package",
            versionName = pkgInfo.versionName ?: "1.0",
            minSdk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) appInfo?.minSdkVersion ?: 24 else 24,
            targetSdk = appInfo?.targetSdkVersion ?: 36,
            activityNames = activities,
            permissionNames = permissions,
            iconBitmap = iconBmp
        )
    }

    private fun drawableToBitmap(drawable: Drawable, sizePx: Int): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return Bitmap.createScaledBitmap(drawable.bitmap, sizePx, sizePx, true)
        }
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }
}
