package com.example.myapplication.classes.DataB

import androidx.lifecycle.ViewModel
import com.example.myapplication.classes.Bonus.BonusData
import com.example.myapplication.classes.Bugs.BugData
import com.example.myapplication.classes.SettingsGame
import com.example.myapplication.classes.User
import com.example.myapplication.widget.GoldRateRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class ViewModelData( private val goldRateRepository: GoldRateRepository) : ViewModel() {
    var currentGoldPoints: Int = 0

    suspend fun loadGoldRateToGame() {
        if (currentGoldPoints > 0) return

        val rate = goldRateRepository.loadRate().toInt()
        if (rate > 0) {
            currentGoldPoints = rate
        }
    }
    private val _bonusTimeLeft = MutableStateFlow(0)
    val bonusTimeLeft: StateFlow<Int> = _bonusTimeLeft
    private var currentUser: User = User("", 1, 1, 1, 1, 1, "", "")
    private var currentSettings: SettingsGame =
        SettingsGame(countBug = 10, speedGame = 100, timeRound = 30, 15, 1)

    private val _score = MutableStateFlow(0)
    val score: StateFlow<Int> = _score

    private val _time = MutableStateFlow(0)
    val time: StateFlow<Int> = _time

    private var gameRun = false

    private val _bugsState = MutableStateFlow<List<BugData>>(emptyList())
    val bugsState: StateFlow<List<BugData>> = _bugsState

    private val _specialBugsState = MutableStateFlow<List<BugData>>(emptyList())
    val specialBugsState: StateFlow<List<BugData>> = _specialBugsState

    private val _bonusesState = MutableStateFlow<List<BonusData>>(emptyList())
    val bonusesState: StateFlow<List<BonusData>> = _bonusesState

    var spawned = 0

    fun getGameRun(): Boolean = gameRun

    fun setGameRun(run: Boolean) { gameRun = run }

    fun saveGameState(
        bugs: List<BugData>,
        specialBugs: List<BugData>,
        bonuses: List<BonusData>,
        spawned: Int,
        bonusTimeLeft: Int
    ) {
        _bugsState.value = bugs
        _specialBugsState.value = specialBugs
        _bonusesState.value = bonuses
        this.spawned = spawned
        _bonusTimeLeft.value = bonusTimeLeft
    }

    fun clearGameState() {
        _bugsState.value = emptyList()
        _specialBugsState.value = emptyList()
        _bonusesState.value = emptyList()
        spawned = 0
        _score.value = 0
        _time.value = 0
        _bonusTimeLeft.value = 0
    }

    fun setUser(newUser: User) { currentUser = newUser }

    fun getUser(): User = currentUser

    fun addPoints(points: Int) { _score.value += points }

    fun setTime(time: Int) { _time.value = time }

    fun updateCountBug(counts: Int) { currentSettings.countBug = counts }

    fun updateSpeedGame(counts: Int) { currentSettings.speedGame = counts }

    fun updateTimeRound(counts: Int) { currentSettings.timeRound = counts }

    fun updateBonusTime(counts: Int) { currentSettings.bonusTime = counts }

    fun updateUserDifficulty(counts: Int) { currentSettings.userDifficulty = counts }

    fun getSettings(): SettingsGame = currentSettings
    fun getBonusTimeLeft(): Int = _bonusTimeLeft.value
}