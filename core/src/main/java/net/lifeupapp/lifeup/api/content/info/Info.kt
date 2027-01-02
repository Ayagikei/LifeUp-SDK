package net.lifeupapp.lifeup.api.content.info

import kotlinx.serialization.Serializable

@Serializable
data class Info(
    val appVersion: Int,
    val appVersionName: String,
    val apiVersion: Int,
    val cloudVersion: Int = 0,
    val cloudVersionName: String = "",
    val capabilities: List<String> = emptyList(),
) {
    // Keep the original JVM constructor, copy and copy$default for precompiled clients.
    constructor(
        appVersion: Int, appVersionName: String, apiVersion: Int, cloudVersion: Int = 0,
        cloudVersionName: String = "",
    ) : this(
        appVersion, appVersionName, apiVersion, cloudVersion, cloudVersionName, capabilities = emptyList(),
    )

    @JvmName("copy")
    fun copyLegacy(
        appVersion: Int = this.appVersion, appVersionName: String = this.appVersionName,
        apiVersion: Int = this.apiVersion, cloudVersion: Int = this.cloudVersion,
        cloudVersionName: String = this.cloudVersionName,
    ): Info = copy(
        appVersion, appVersionName, apiVersion, cloudVersion, cloudVersionName,
    )

    class Builder {
        private var appVersion: Int = 0
        private var appVersionName: String = ""
        private var apiVersion: Int = 0
        private var cloudVersion: Int = 0
        private var cloudVersionName: String = ""

        fun setAppVersion(appVersion: Int) = apply { this.appVersion = appVersion }
        fun setAppVersionName(appVersionName: String) =
            apply { this.appVersionName = appVersionName }

        fun setApiVersion(apiVersion: Int) = apply { this.apiVersion = apiVersion }
        fun setCloudVersion(cloudVersion: Int) = apply { this.cloudVersion = cloudVersion }
        fun setCloudVersionName(cloudVersionName: String) =
            apply { this.cloudVersionName = cloudVersionName }

        fun build(): Info {
            return Info(
                appVersion = appVersion,
                appVersionName = appVersionName,
                apiVersion = apiVersion,
                cloudVersion = cloudVersion,
                cloudVersionName = cloudVersionName,
            )
        }
    }

    companion object {
        fun builder(block: Builder.() -> Unit): Info {
            return Builder().apply(block).build()
        }
    }
}
