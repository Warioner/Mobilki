package com.example.myapplication.classes.DataB

import androidx.lifecycle.ViewModel
import com.example.myapplication.classes.SettingsGame
import com.example.myapplication.classes.User
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class ViewModelData: ViewModel() {



    private var currentUser: User = User("", 1, 1,1,1,1, "", "")
    private var currentSettings: SettingsGame = SettingsGame(countBug = 10, speedGame = 100, timeRound = 30, 15, 1)
    private val _score = MutableStateFlow(0)
    val score: StateFlow<Int> = _score

    private val _time = MutableStateFlow(0)
    val time: StateFlow<Int> = _time

    fun setUser(newUser: User)
    {
        currentUser = newUser
    }

    fun getUser() : User
    {
        return currentUser
    }

    fun addPoints(points: Int) {
        _score.value += points
    }

    fun setTime(time: Int) {
        _time.value = time
    }

    fun updateCountBug(counts: Int)
    {
        currentSettings.countBug = counts
    }

    fun updateSpeedGame(counts: Int)
    {
        currentSettings.speedGame = counts
    }

    fun updateTimeRound(counts: Int)
    {
        currentSettings.timeRound = counts
    }

    fun updateBonusTime(counts: Int)
    {
        currentSettings.bonusTime = counts
    }

    fun updateUserDifficulty(counts: Int)
    {
        currentSettings.userDifficulty= counts
    }

    fun getSettings() : SettingsGame
    {
        return currentSettings
    }
}