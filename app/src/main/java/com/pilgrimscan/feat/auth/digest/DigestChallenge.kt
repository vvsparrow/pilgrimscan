package com.pilgrimscan.feat.auth.digest

data class DigestChallenge(
    val realm: String,
    val nonce: String,
    val qop: String? = null,
    val algorithm: String? = null,
    val opaque: String? = null,
    val domain: String? = null,
) {
    companion object {
        private val PARAM_REGEX = "([a-zA-Z0-9_-]+)=\"([^\"]*)\"|([a-zA-Z0-9_-]+)=([^,;\\s]*)".toRegex()

        fun parse(header: String?): DigestChallenge? {
            if (header == null || !header.startsWith("Digest", ignoreCase = true)) {
                return null
            }

            val params = mutableMapOf<String, String>()
            val stripped = header.substringAfter("Digest").trim()

            for (match in PARAM_REGEX.findAll(stripped)) {
                val key = match.groups[1]?.value ?: match.groups[3]?.value
                val value = match.groups[2]?.value ?: match.groups[4]?.value
                if (key != null && value != null) {
                    params[key.lowercase()] = value
                }
            }

            val realm = params["realm"] ?: return null
            val nonce = params["nonce"] ?: return null

            return DigestChallenge(
                realm = realm,
                nonce = nonce,
                qop = params["qop"],
                algorithm = params["algorithm"],
                opaque = params["opaque"],
                domain = params["domain"],
            )
        }
    }
}
