package net.lifeupapp.lifeup.http.service

import android.content.Context
import android.content.pm.PackageManager
import io.ktor.http.HttpHeaders
import io.ktor.server.application.call
import io.ktor.server.response.header
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import net.lifeupapp.lifeup.api.LifeUpApi
import net.lifeupapp.lifeup.api.Val
import net.lifeupapp.lifeup.api.content.info.InfoApi
import net.lifeupapp.lifeup.api.exception.NullCursorException
import net.lifeupapp.lifeup.http.vo.wrapAsResponse
import java.util.concurrent.CancellationException

internal enum class LifeUpStatus(val wire: String) {
    READY("ready"),
    CHECK_AUTHORIZATION("check_authorization"),
    NOT_RUNNING("not_running"),
    NOT_INSTALLED("not_installed"),
    UNKNOWN("unknown"),
}

// An acquired provider may also return a null cursor while preferences are unavailable.
// This is a reason to check the grant, not confirmation that the user refused it.
internal fun classifyInfo(version: Result<Int>): LifeUpStatus {
    val value = version.getOrElse {
        if (it is CancellationException) throw it
        return if (it is NullCursorException) LifeUpStatus.CHECK_AUTHORIZATION else LifeUpStatus.UNKNOWN
    }
    return if (value > 0) LifeUpStatus.READY else LifeUpStatus.UNKNOWN
}

// Called on IO both by the foreground permission panel and the HTTP provider executor.
internal fun Context.checkLifeUpStatus(): LifeUpStatus {
    try {
        packageManager.getPackageInfo(Val.LIFEUP_PACKAGE_NAME, 0)
        val client = contentResolver.acquireUnstableContentProviderClient("net.sarasarasa.lifeup.provider.api")
            ?: return LifeUpStatus.NOT_RUNNING
        try {
            return classifyInfo(LifeUpApi.getContentProviderApi<InfoApi>().getInfo().map { it.appVersion })
        } finally {
            @Suppress("DEPRECATION") // close() requires API 24.
            client.release()
        }
    } catch (_: PackageManager.NameNotFoundException) {
        return LifeUpStatus.NOT_INSTALLED
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        return LifeUpStatus.UNKNOWN
    }
}

internal fun Route.registerLifeUpStatusRoute(check: () -> LifeUpStatus) {
    get("/lifeup_status") {
        call.response.header(HttpHeaders.CacheControl, "no-store")
        call.respondProviderResult("GET /lifeup_status", { Result.success(check()) }) { status ->
            call.respond(mapOf("status" to status.wire).wrapAsResponse())
        }
    }
}
