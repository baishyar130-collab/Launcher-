package com.example.system

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.provider.Settings
import com.example.model.InstalledAppInfo
import com.example.model.SystemStatus
import com.example.model.WorkspaceFileEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SystemMonitorRepository(private val context: Context) {

    private val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
    private val timeSecondsFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
    private val dateFormat = SimpleDateFormat("EEE, MMM d", Locale.getDefault())

    val workspaceRootDir: File
        get() = File(context.filesDir, "devdesk_home").apply {
            if (!exists()) {
                mkdirs()
                File(this, "projects/hello-devdesk").mkdirs()
                File(this, "documents").mkdirs()
                File(this, "downloads").mkdirs()
                val starterFile = File(this, "projects/hello-devdesk/Main.kt")
                if (!starterFile.exists()) {
                    starterFile.writeText(
                        """
                        package devdesk.hello

                        fun main() {
                            val env = "Android Linux Desktop"
                            println("Welcome to DevDesk — ${'$'}env ready.")
                        }
                        """.trimIndent(),
                    )
                }
                val readmeFile = File(this, "projects/hello-devdesk/README.md")
                if (!readmeFile.exists()) {
                    readmeFile.writeText("# Hello DevDesk\nLocal developer workspace initialized.\n")
                }
            }
        }

    fun readSystemStatus(): SystemStatus {
        val batteryIntent = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()

        val batteryLevel = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val batteryScale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryStatus = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = batteryStatus == BatteryManager.BATTERY_STATUS_CHARGING ||
            batteryStatus == BatteryManager.BATTERY_STATUS_FULL

        val batteryPercent = if (batteryLevel >= 0 && batteryScale > 0) {
            ((batteryLevel * 100f) / batteryScale).toInt().coerceIn(0, 100)
        } else {
            val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
            bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?.coerceIn(0, 100) ?: 0
        }

        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val activeNetwork = cm?.activeNetwork
        val capabilities = activeNetwork?.let { cm.getNetworkCapabilities(it) }
        val isWifi = capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        val isCellular = capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true
        val isEthernet = capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true
        val isConnected = isWifi || isCellular || isEthernet

        val networkLabel = when {
            isWifi -> "Wi-Fi"
            isEthernet -> "Ethernet"
            isCellular -> "Mobile"
            else -> "Offline"
        }

        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val totalMb = (memInfo.totalMem / (1024L * 1024L)).coerceAtLeast(1L)
        val availMb = (memInfo.availMem / (1024L * 1024L)).coerceAtLeast(0L)
        val usedMb = (totalMb - availMb).coerceAtLeast(0L)
        val ramPct = ((usedMb * 100f) / totalMb).toInt().coerceIn(0, 100)

        val now = Date()
        val hasAllFiles = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            true
        }

        return SystemStatus(
            batteryPercent = batteryPercent,
            isCharging = isCharging,
            networkLabel = networkLabel,
            isWifiConnected = isWifi,
            isNetworkConnected = isConnected,
            usedRamMb = usedMb,
            totalRamMb = totalMb,
            ramUsagePercent = ramPct,
            cpuCores = Runtime.getRuntime().availableProcessors(),
            timeText = timeFormat.format(now),
            timeWithSeconds = timeSecondsFormat.format(now),
            dateText = dateFormat.format(now),
            hasAllFilesAccess = hasAllFiles,
        )
    }

    suspend fun loadInstalledApps(): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val launcherIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        val resolveInfos = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(
                    launcherIntent,
                    PackageManager.ResolveInfoFlags.of(0L),
                )
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(launcherIntent, 0)
            }
        }.getOrDefault(emptyList())

        val myPkg = context.packageName
        resolveInfos
            .asSequence()
            .filter { it.activityInfo != null && it.activityInfo.packageName != myPkg }
            .distinctBy { it.activityInfo.packageName }
            .mapNotNull { info ->
                val activityInfo = info.activityInfo ?: return@mapNotNull null
                val label = runCatching { info.loadLabel(pm).toString() }
                    .getOrDefault(activityInfo.packageName)
                val icon = runCatching { info.loadIcon(pm) }.getOrNull()
                val isSystem = (activityInfo.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                InstalledAppInfo(
                    label = label,
                    packageName = activityInfo.packageName,
                    componentName = android.content.ComponentName(
                        activityInfo.packageName,
                        activityInfo.name,
                    ),
                    icon = icon,
                    isSystemApp = isSystem,
                )
            }
            .sortedBy { it.label.lowercase(Locale.getDefault()) }
            .toList()
    }

    fun launchAndroidApp(packageName: String): Boolean {
        return runCatching {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launchIntent)
                true
            } else {
                false
            }
        }.getOrDefault(false)
    }

    fun isDefaultHomeLauncher(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(android.app.role.RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(android.app.role.RoleManager.ROLE_HOME)) {
                return roleManager.isRoleHeld(android.app.role.RoleManager.ROLE_HOME)
            }
        }
        return getDefaultHomePackageName() == context.packageName
    }

    fun getDefaultHomePackageName(): String {
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolved = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.resolveActivity(
                    homeIntent,
                    PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()),
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
            }
        }.getOrNull()
        return resolved?.activityInfo?.packageName ?: "Unknown"
    }

    fun openDefaultHomeSettings() {
        runCatching {
            val intent = Intent(Settings.ACTION_HOME_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun openManageAllFilesSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching {
                val intent = Intent(
                    Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                    Uri.parse("package:${context.packageName}"),
                ).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }.onFailure {
                runCatching {
                    context.startActivity(
                        Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        },
                    )
                }
            }
        }
    }

    fun listDirectory(dir: File): List<WorkspaceFileEntry> {
        val target = if (dir.exists() && dir.isDirectory) dir else workspaceRootDir
        return target.listFiles()
            ?.sortedWith(compareByDescending<File> { it.isDirectory }.thenBy { it.name.lowercase(Locale.getDefault()) })
            ?.map { f ->
                WorkspaceFileEntry(
                    name = f.name,
                    path = f.absolutePath,
                    isDirectory = f.isDirectory,
                    sizeBytes = if (f.isDirectory) 0L else f.length(),
                )
            }
            .orEmpty()
    }

    fun createFolder(parent: File, name: String): File? {
        val safeName = name.trim().replace(Regex("[/\\\\:*?\"<>|]"), "_")
        if (safeName.isEmpty()) return null
        val target = File(parent, safeName)
        return if (target.exists() || target.mkdirs()) target else null
    }

    fun createFile(parent: File, name: String): File? {
        val safeName = name.trim().replace(Regex("[/\\\\:*?\"<>|]"), "_")
        if (safeName.isEmpty()) return null
        val target = File(parent, safeName)
        return runCatching {
            if (!target.exists()) {
                target.parentFile?.mkdirs()
                target.createNewFile()
            }
            target
        }.getOrNull()
    }
}
