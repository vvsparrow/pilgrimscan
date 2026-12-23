package com.pilgrimscan.feat.auth.verifier

import com.pilgrimscan.feat.auth.model.CameraCredentials
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import java.net.ServerSocket

class RtspCredentialProberTest {
    private val prober = RtspCredentialProber(timeoutMs = 1500)

    @Test
    fun givenDigestRtspServer_whenValidCredentials_thenReturnsVerified() =
        runBlocking {
            MockRtspServer(expectedUser = "tapo_admin", expectedPass = "Secret123!").use { server ->
                val outcome =
                    prober.probe(
                        ip = "127.0.0.1",
                        port = server.port,
                        paths = listOf("/stream2", "/stream1"),
                        credentials = CameraCredentials("tapo_admin", "Secret123!"),
                    )
                assertEquals(AuthVerificationOutcome.VERIFIED, outcome)
            }
        }

    @Test
    fun givenDigestRtspServer_whenWrongUsernameOrPassword_thenReturnsRejected() =
        runBlocking {
            MockRtspServer(expectedUser = "tapo_admin", expectedPass = "Secret123!").use { server ->
                val wrongUserOutcome =
                    prober.probe(
                        ip = "127.0.0.1",
                        port = server.port,
                        paths = listOf("/stream2"),
                        credentials = CameraCredentials("admin", "Secret123!"),
                    )
                assertEquals(AuthVerificationOutcome.REJECTED, wrongUserOutcome)

                val wrongPassOutcome =
                    prober.probe(
                        ip = "127.0.0.1",
                        port = server.port,
                        paths = listOf("/stream2"),
                        credentials = CameraCredentials("tapo_admin", "wrong"),
                    )
                assertEquals(AuthVerificationOutcome.REJECTED, wrongPassOutcome)
            }
        }

    @Test
    fun givenBasicRtspServer_whenValidCredentials_thenReturnsVerified() =
        runBlocking {
            MockRtspServer(expectedUser = "admin", expectedPass = "StrongPass#9", useBasic = true).use { server ->
                val outcome =
                    prober.probe(
                        ip = "127.0.0.1",
                        port = server.port,
                        paths = listOf("/stream2"),
                        credentials = CameraCredentials("admin", "StrongPass#9"),
                    )
                assertEquals(AuthVerificationOutcome.VERIFIED, outcome)
            }
        }

    @Test
    fun givenServerClosingConnectionAfter401_whenProbe_thenReconnectsAndVerifies() =
        runBlocking {
            MockRtspServer(expectedUser = "admin", expectedPass = "StrongPass#9", closeAfter401 = true).use { server ->
                val outcome =
                    prober.probe(
                        ip = "127.0.0.1",
                        port = server.port,
                        paths = listOf("/stream2"),
                        credentials = CameraCredentials("admin", "StrongPass#9"),
                    )
                assertEquals(AuthVerificationOutcome.VERIFIED, outcome)
            }
        }

    @Test
    fun givenClosedPort_whenProbe_thenReturnsUnreachable() =
        runBlocking {
            val closedPort = ServerSocket(0).use { it.localPort }
            val outcome =
                prober.probe(
                    ip = "127.0.0.1",
                    port = closedPort,
                    paths = listOf("/stream2"),
                    credentials = CameraCredentials("admin", "StrongPass#9"),
                )
            assertEquals(AuthVerificationOutcome.UNREACHABLE, outcome)
        }
}
