package app.dzen.focus

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.AlarmClock
import android.provider.Settings
import android.telecom.TelecomManager
import android.view.accessibility.AccessibilityManager
import android.view.inputmethod.InputMethodManager
import java.text.Collator
import java.util.Locale

data class InstalledApp(val pkg: String, val label: String)

/**
 * Какие приложения закрываются во время фокуса. Отключить чужое приложение обычное приложение не может,
 * поэтому [FocusLockService] замечает, что оно открылось, и показывает поверх [FocusLockActivity].
 */
object FocusLock {
    /** Экстренные сведения. Константа TelephonyManager скрыта от обычных приложений. */
    private const val ACTION_EMERGENCY = "android.telephony.action.EMERGENCY_ASSISTANCE"

    /** Служба включена в специальных возможностях. Прошивка может выключить её и сама. */
    fun isEnabled(context: Context): Boolean =
        context.getSystemService(AccessibilityManager::class.java)
            .getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            .any { it.resolveInfo.serviceInfo.packageName == context.packageName }

    /**
     * Закрываются только приложения со значком. Системные окна — шторка, запросы разрешений, экран звонка —
     * значка не имеют, поэтому телефон остаётся управляемым на любой прошивке.
     */
    fun hasIcon(context: Context, pkg: String): Boolean = context.packageManager.getLaunchIntentForPackage(pkg) != null

    /** Доступно всегда: звонки, экстренная помощь, будильник, домашний экран, настройки, клавиатура. */
    fun alwaysOpen(context: Context): Set<String> {
        val pm = context.packageManager
        fun handlers(intent: Intent) = pm.queryIntentActivities(intent, 0).map { it.activityInfo.packageName }
        val telecom = context.getSystemService(TelecomManager::class.java)
        return buildSet {
            add(context.packageName)
            addAll(handlers(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)))
            addAll(handlers(Intent(Settings.ACTION_SETTINGS)))
            addAll(handlers(Intent(ACTION_EMERGENCY)))
            telecom?.defaultDialerPackage?.let(::add)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) telecom?.systemDialerPackage?.let(::add)
            // Второй источник — на случай стороннего будильника, который не объявляет ACTION_SHOW_ALARMS.
            addAll(handlers(Intent(AlarmClock.ACTION_SHOW_ALARMS)))
            context.getSystemService(AlarmManager::class.java).nextAlarmClock?.showIntent?.creatorPackage?.let(::add)
            context.getSystemService(InputMethodManager::class.java).enabledInputMethodList.forEach { add(it.packageName) }
            // Окно сохранения файла: через него идёт экспорт самого «Дзена».
            addAll(handlers(Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*")))
        }
    }

    /** Приложения, которые можно сделать исключением. Долго: вызывать не с главного потока. */
    fun choices(context: Context): List<InstalledApp> {
        val pm = context.packageManager
        val always = alwaysOpen(context)
        val byName = Collator.getInstance(Locale.forLanguageTag("ru"))
        return pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
            .map { it.activityInfo.applicationInfo }
            .distinctBy { it.packageName }
            .filter { it.packageName !in always }
            .map { InstalledApp(it.packageName, it.loadLabel(pm).toString()) }
            .sortedWith { a, b -> byName.compare(a.label, b.label) }
    }

    fun label(context: Context, pkg: String): String? = try {
        val pm = context.packageManager
        pm.getApplicationInfo(pkg, 0).loadLabel(pm).toString()
    } catch (_: PackageManager.NameNotFoundException) {
        null
    }
}
