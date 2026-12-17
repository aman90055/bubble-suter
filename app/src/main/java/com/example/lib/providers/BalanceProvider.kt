package com.example.lib.providers

import com.example.data.GameRepository
import com.example.data.UserState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class BalanceProvider private constructor(
    private val repository: GameRepository,
    private val scope: CoroutineScope
) {
    private val _coins = MutableStateFlow(1000)
    val coins: StateFlow<Int> = _coins.asStateFlow()

    private val _gems = MutableStateFlow(100)
    val gems: StateFlow<Int> = _gems.asStateFlow()

    init {
        scope.launch {
            repository.userState.collect { userState ->
                if (userState != null) {
                    _coins.value = userState.coins
                    _gems.value = userState.gems
                }
            }
        }
    }

    fun creditCoins(amount: Int) {
        scope.launch {
            val state = repository.getUserStateDirect() ?: return@launch
            repository.saveUserState(state.copy(coins = state.coins + amount))
        }
    }

    fun spendCoins(amount: Int): Boolean {
        if (_coins.value >= amount) {
            scope.launch {
                val dbState = repository.getUserStateDirect()
                if (dbState != null && dbState.coins >= amount) {
                    repository.saveUserState(dbState.copy(coins = dbState.coins - amount))
                }
            }
            return true
        }
        return false
    }

    fun creditGems(amount: Int) {
        scope.launch {
            val state = repository.getUserStateDirect() ?: return@launch
            repository.saveUserState(state.copy(gems = state.gems + amount))
        }
    }

    fun spendGems(amount: Int): Boolean {
        if (_gems.value >= amount) {
            scope.launch {
                val dbState = repository.getUserStateDirect()
                if (dbState != null && dbState.gems >= amount) {
                    repository.saveUserState(dbState.copy(gems = dbState.gems - amount))
                }
            }
            return true
        }
        return false
    }

    companion object {
        @Volatile
        private var INSTANCE: BalanceProvider? = null

        fun getInstance(repository: GameRepository, scope: CoroutineScope): BalanceProvider {
            return INSTANCE ?: synchronized(this) {
                val instance = BalanceProvider(repository, scope)
                INSTANCE = instance
                instance
            }
        }
    }
}
