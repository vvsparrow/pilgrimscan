package com.pilgrimscan.feat.provision.coordinator

sealed interface ProvisionResult {
    data class Success(
        val responseCode: Int,
        val rawResponse: String,
    ) : ProvisionResult

    data class Failure(
        val errorMessage: String,
        val responseCode: Int? = null,
    ) : ProvisionResult
}
