package com.example.domain

import com.example.data.BcbRatesRepository
import com.example.data.SimulatorStorage
import com.simulajuros.shared.BcbRatesSnapshot

sealed interface BcbSyncOutcome {
    data class Success(val snapshot: BcbRatesSnapshot) : BcbSyncOutcome
    data class Failure(
        val message: String,
        val cachedSnapshot: BcbRatesSnapshot?
    ) : BcbSyncOutcome
}

class BcbRatesSyncUseCase(
    private val repository: BcbRatesRepository,
    private val storage: SimulatorStorage
) {
    suspend fun syncLatestRates(cachedSnapshot: BcbRatesSnapshot?): BcbSyncOutcome {
        return repository.fetchLatestRates().fold(
            onSuccess = { snapshot ->
                storage.saveBcbRatesCache(snapshot)
                BcbSyncOutcome.Success(snapshot)
            },
            onFailure = { error ->
                BcbSyncOutcome.Failure(
                    message = error.localizedMessage ?: "Falha ao consultar Banco Central",
                    cachedSnapshot = cachedSnapshot
                )
            }
        )
    }
}
