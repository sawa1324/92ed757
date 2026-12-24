package ru.yukischool.app.integration

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build

/**
 * Reads only package metadata exposed by Android's PackageManager.
 * It does not open the target app's private files, process memory, traffic,
 * cookies, tokens or credentials.
 */
object MySchoolInspector {
    const val PACKAGE_NAME = "tech.palm.id"

    fun buildReport(context: Context): String {
        val pm = context.packageManager
        val flags = PackageManager.GET_ACTIVITIES or
            PackageManager.GET_SERVICES or
            PackageManager.GET_RECEIVERS or
            PackageManager.GET_PROVIDERS

        val info = try {
            if (Build.VERSION.SDK_INT >= 33) {
                pm.getPackageInfo(PACKAGE_NAME, PackageManager.PackageInfoFlags.of(flags.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(PACKAGE_NAME, flags)
            }
        } catch (_: PackageManager.NameNotFoundException) {
            return "Приложение «Моя школа» не найдено под package ID $PACKAGE_NAME.\n\nПроверь, что оно установлено. Никакие данные аккаунта не запрашивались."
        } catch (e: Exception) {
            return "Не удалось прочитать публичные сведения о приложении: ${e.javaClass.simpleName}: ${e.message ?: "ошибка"}"
        }

        val out = StringBuilder()
        out.appendLine("YUKI SCHOOL · ДИАГНОСТИКА")
        out.appendLine("Пакет: ${info.packageName}")
        out.appendLine("Версия: ${info.versionName ?: "не указана"}")
        @Suppress("DEPRECATION")\n        val versionCode = if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else info.versionCode.toLong()\n        out.appendLine("versionCode: $versionCode")
        out.appendLine()
        out.appendLine("ЭКСПОРТИРУЕМЫЕ КОМПОНЕНТЫ")
        out.appendLine("Это компоненты, которые Android объявляет доступными другим приложениям.")
        out.appendLine()

        val activities = info.activities.orEmpty().filter { it.exported }
        val services = info.services.orEmpty().filter { it.exported }
        val receivers = info.receivers.orEmpty().filter { it.exported }
        val providers = info.providers.orEmpty().filter { it.exported }

        out.appendLine("Activities (${activities.size}):")
        activities.forEach { out.appendLine("• ${it.name} · permission=${it.permission ?: "нет"}") }
        out.appendLine()
        out.appendLine("Services (${services.size}):")
        services.forEach { out.appendLine("• ${it.name} · permission=${it.permission ?: "нет"}") }
        out.appendLine()
        out.appendLine("Receivers (${receivers.size}):")
        receivers.forEach { out.appendLine("• ${it.name} · permission=${it.permission ?: "нет"}") }
        out.appendLine()
        out.appendLine("Content Providers (${providers.size}):")
        providers.forEach {
            out.appendLine("• ${it.name} · authority=${it.authority ?: "не указана"} · read=${it.readPermission ?: "нет"} · write=${it.writePermission ?: "нет"}")
        }
        out.appendLine()
        out.appendLine("ВАЖНО")
        out.appendLine("Отчёт содержит только метаданные Android PackageManager. Он не подтверждает наличие API и не читает закрытые данные приложения.")
        return out.toString()
    }
}
