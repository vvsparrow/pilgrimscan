package com.pilgrimscan.feat.auth

import com.pilgrimscan.feat.auth.digest.DigestAuthenticator
import com.pilgrimscan.feat.auth.digest.DigestChallenge
import com.pilgrimscan.feat.auth.vault.CredentialVault
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DigestAuthenticatorTest {
    @Test
    fun testParseDigestChallengeHeader() {
        val header = """Digest realm="IP Camera(12345)", nonce="4f8a9b1c2d3e", qop="auth", algorithm=MD5"""
        val challenge = DigestChallenge.parse(header)

        assertNotNull(challenge)
        assertEquals("IP Camera(12345)", challenge?.realm)
        assertEquals("4f8a9b1c2d3e", challenge?.nonce)
        assertEquals("auth", challenge?.qop)
        assertEquals("MD5", challenge?.algorithm)
    }

    @Test
    fun testParseInvalidHeaderReturnsNull() {
        assertNull(DigestChallenge.parse("Basic realm=\"Access\""))
        assertNull(DigestChallenge.parse(null))
    }

    @Test
    fun testCalculateDigestHeaderContainsMandatoryFields() {
        val vault = CredentialVault()
        val authenticator = DigestAuthenticator(vault)
        val challenge =
            DigestChallenge(
                realm = "Hikvision",
                nonce = "c0a8013200000001",
                qop = "auth",
            )

        val header =
            authenticator.calculateDigestHeader(
                username = "admin",
                password = "password123",
                method = "GET",
                digestUri = "/ISAPI/Streaming/channels/1/picture",
                challenge = challenge,
            )

        assertTrue(header.startsWith("Digest "))
        assertTrue(header.contains("username=\"admin\""))
        assertTrue(header.contains("realm=\"Hikvision\""))
        assertTrue(header.contains("nonce=\"c0a8013200000001\""))
        assertTrue(header.contains("uri=\"/ISAPI/Streaming/channels/1/picture\""))
        assertTrue(header.contains("response="))
        assertTrue(header.contains("qop=auth"))
        assertTrue(header.contains("nc=00000001"))
        assertTrue(header.contains("cnonce="))
    }
}
