package net.lifeupapp.lifeup.api.content.data

import android.content.Context
import android.net.Uri
import android.os.Bundle
import net.lifeupapp.lifeup.api.LifeUpApi
import net.lifeupapp.lifeup.api.content.CommonApi
import net.lifeupapp.lifeup.api.content.info.InfoApi
import net.lifeupapp.lifeup.api.content.ContentProviderApi

class DataApi(private val context: Context) : ContentProviderApi {

    fun exportBackup(withMedia: Boolean = true): Result<Bundle?> = exportBackupWithOptions(withMedia, null, null)

    fun exportBackupWithOptions(
        withMedia: Boolean,
        includeAccountSensitiveInfo: Boolean?,
        includeEmojiImages: Boolean?,
    ): Result<Bundle?> {
        try {
            val explicitOptions = includeAccountSensitiveInfo != null || includeEmojiImages != null
            if (explicitOptions) {
                val info = InfoApi(context).getInfo().getOrThrow()
                if ("backup.options" !in info.capabilities) {
                    return Result.failure(IllegalStateException("This version of LifeUp cannot confirm backup options"))
                }
            }
            val uri = Uri.parse(CommonApi.EXPORT_BACKUP).buildUpon()
                .appendQueryParameter("withMedia", withMedia.toString())
                .apply {
                    includeAccountSensitiveInfo?.let { appendQueryParameter("includeAccountSensitiveInfo", it.toString()) }
                    includeEmojiImages?.let { appendQueryParameter("includeEmojiImages", it.toString()) }
                }.build()

            val bundle = LifeUpApi.callApiWithContentProvider(uri.toString())
            if (bundle == null || bundle.getString("backup_file_uri").isNullOrBlank() ||
                !bundle.getBoolean("api_result", true)
            ) return Result.failure(IllegalStateException("Backup file URI not found"))
            return if (!explicitOptions || (
                    bundle.containsKey("withMedia") && bundle.getBoolean("withMedia") == withMedia &&
                    bundle.containsKey("includeAccountSensitiveInfo") &&
                    bundle.getBoolean("includeAccountSensitiveInfo") == (includeAccountSensitiveInfo ?: true) &&
                    bundle.containsKey("includeEmojiImages") &&
                    bundle.getBoolean("includeEmojiImages") == (withMedia && includeEmojiImages == true)
                )
            ) {
                Result.success(bundle)
            } else {
                Result.failure(IllegalStateException("Backup options were not confirmed by LifeUp"))
            }

        } catch (e: java.util.concurrent.CancellationException) {
            throw e
        } catch (e: Exception) {
            return Result.failure(e)
        }
    }
}
