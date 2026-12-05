package de.rafaelbeckmann.hvkclient.core.data

import de.rafaelbeckmann.hvkclient.AppInfo
import de.rafaelbeckmann.hvkclient.domain.repository.SettingsRepository
import de.rafaelbeckmann.hvkclient.features.auth.data.NetworkRefreshTokenRequest
import de.rafaelbeckmann.hvkclient.features.auth.data.NetworkRefreshTokenResponse
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.auth.Auth
import io.ktor.client.plugins.auth.providers.BearerTokens
import io.ktor.client.plugins.auth.providers.bearer
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.plugins.logging.DEFAULT
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

object HttpClientFactory {
    private const val BASE_URL = "https://hvk-api.rafaelbeckmann.de/v1/"

    fun create(
        engine: HttpClientEngine,
        settingsRepository: SettingsRepository,
        appInfo: AppInfo,
        httpLogger: Logger = Logger.DEFAULT
    ): HttpClient {
        return HttpClient(engine) {
            defaultRequest {
                url(BASE_URL)
                contentType(ContentType.Application.Json)

                headers {
                    append("Client-Platform", appInfo.platform)
                    append("Client-Version", appInfo.versionName)
                    append("Client-Build", appInfo.versionCode.toString())
                }
            }

            install(Logging) {
                level = LogLevel.ALL
                logger = httpLogger
            }
            install(ContentNegotiation) {
                json(
                    json = Json {
                        ignoreUnknownKeys = true
                    }
                )
            }
            install(Auth) {
                bearer {
                    cacheTokens = false
                    loadTokens {
                        val accessToken = settingsRepository.getAccessToken()
                            ?.takeIf { it.isNotBlank() }
                            ?: return@loadTokens null
                        val refreshToken = settingsRepository.getRefreshToken()
                            ?.takeIf { it.isNotBlank() }

                        BearerTokens(accessToken, refreshToken)
                    }
                    refreshTokens {
                        val refreshToken = settingsRepository.getRefreshToken()?.takeIf { it.isNotBlank() }
                            ?: return@refreshTokens null

                        val response = client.post(
                            "auth/refresh"
                        ) {
                            markAsRefreshTokenRequest()
                            setBody(
                                NetworkRefreshTokenRequest(
                                    refreshToken
                                )
                            )
                        }

                        if (response.status == HttpStatusCode.OK) {
                            val data: NetworkRefreshTokenResponse = response.body()

                            settingsRepository.setAccessToken(data.token)

                            BearerTokens(data.token, refreshToken)
                        } else {
                            null
                        }
                    }
                }
            }
        }
    }
}