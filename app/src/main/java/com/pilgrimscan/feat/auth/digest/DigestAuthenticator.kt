package com.pilgrimscan.feat.auth.digest

import com.pilgrimscan.feat.auth.vault.CredentialVault
import okhttp3.Authenticator
import okhttp3.Credentials
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import java.security.MessageDigest
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger

class DigestAuthenticator(
    private val vault: CredentialVault,
) : Authenticator {
    private val ncCounter = AtomicInteger(1)

    override fun authenticate(
        route: Route?,
        response: Response,
    ): Request? {
        if (responseCount(response) >= 3) {
            return null
        }

        val authHeaders = response.headers(WWW_AUTHENTICATE)
        if (authHeaders.isEmpty()) {
            return null
        }

        val alreadyAttempted = response.request.header(AUTHORIZATION) != null
        val isStale = authHeaders.any { STALE_REGEX.containsMatchIn(it) }
        if (alreadyAttempted && !isStale) {
            return null
        }

        val host = response.request.url.host
        val credentials = vault.getCredentials(host)
        if (credentials.password.isEmpty() && credentials.username.isEmpty()) {
            return null
        }

        val request = response.request
        val digestChallenge = authHeaders.firstNotNullOfOrNull { DigestChallenge.parse(it) }
        val authorizationHeader =
            if (digestChallenge != null) {
                val digestUri = request.url.encodedPath + (request.url.encodedQuery?.let { "?$it" } ?: "")
                calculateDigestHeader(
                    username = credentials.username,
                    password = credentials.password,
                    method = request.method,
                    digestUri = digestUri,
                    challenge = digestChallenge,
                )
            } else if (authHeaders.any { it.startsWith("Basic", ignoreCase = true) }) {
                Credentials.basic(credentials.username, credentials.password, Charsets.UTF_8)
            } else {
                return null
            }

        return request.newBuilder()
            .header(AUTHORIZATION, authorizationHeader)
            .build()
    }

    fun calculateDigestHeader(
        username: String,
        password: String,
        method: String,
        digestUri: String,
        challenge: DigestChallenge,
    ): String {
        val ha1 = md5("$username:${challenge.realm}:$password")
        val ha2 = md5("$method:$digestUri")

        val qop = challenge.qop
        val (responseHash, cnonce, nc) =
            if (qop != null && qop.contains("auth")) {
                val count = String.format("%08x", ncCounter.getAndIncrement())
                val clientNonce = UUID.randomUUID().toString().replace("-", "").take(16)
                val hash = md5("$ha1:${challenge.nonce}:$count:$clientNonce:auth:$ha2")
                Triple(hash, clientNonce, count)
            } else {
                val hash = md5("$ha1:${challenge.nonce}:$ha2")
                Triple(hash, null, null)
            }

        val builder = StringBuilder("Digest ")
        builder.append("username=\"$username\", ")
        builder.append("realm=\"${challenge.realm}\", ")
        builder.append("nonce=\"${challenge.nonce}\", ")
        builder.append("uri=\"$digestUri\", ")
        builder.append("response=\"$responseHash\"")

        challenge.opaque?.let { builder.append(", opaque=\"$it\"") }
        challenge.algorithm?.let { builder.append(", algorithm=$it") }
        if (qop != null && qop.contains("auth")) {
            builder.append(", qop=auth")
            builder.append(", nc=$nc")
            builder.append(", cnonce=\"$cnonce\"")
        }

        return builder.toString()
    }

    private fun md5(input: String): String {
        val bytes = MessageDigest.getInstance("MD5").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun responseCount(response: Response): Int {
        var result = 1
        var prior = response.priorResponse
        while (prior != null) {
            result++
            prior = prior.priorResponse
        }
        return result
    }

    companion object {
        const val WWW_AUTHENTICATE = "WWW-Authenticate"
        const val AUTHORIZATION = "Authorization"
        private val STALE_REGEX = Regex("\\bstale\\s*=\\s*\"?true\"?", RegexOption.IGNORE_CASE)
    }
}
