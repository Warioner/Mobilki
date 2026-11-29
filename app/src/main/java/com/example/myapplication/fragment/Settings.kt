package com.example.myapplication.fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.SeekBar
import android.widget.TextView
import android.widget.EditText
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.example.myapplication.activity.MainActivity
import com.example.myapplication.R
import com.example.myapplication.classes.DataB.ViewModelData
import org.koin.androidx.viewmodel.ext.android.viewModel
import kotlin.getValue


class Settings : Fragment() {
    val gameViewModel: ViewModelData by viewModel()


    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.settings, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val setting = gameViewModel.getSettings()

        super.onViewCreated(view, savedInstanceState)
        val main = requireActivity() as MainActivity
        val seekBar = view.findViewById<SeekBar>(R.id.ScrollSpeedGame)
        val textView = view.findViewById<TextView>(R.id.ShowSpeedGame)
        val countBugs = view.findViewById<EditText>(R.id.EditCountBugs)
        val bonusTime = view.findViewById<EditText>(R.id.EditTimeToBonus)
        val timeRound = view.findViewById<EditText>(R.id.EditTimeRound)
        seekBar.progress = setting.speedGame / 10 - 1
        textView.text = "${setting.speedGame}%"

        seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                textView.text = "${(progress + 1) * 10}%"
                gameViewModel.updateSpeedGame((progress + 1) * 10)

            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        countBugs.setText(setting.countBug.toString())
        bonusTime.setText(setting.bonusTime.toString())
        timeRound.setText(setting.timeRound.toString())

        countBugs.doAfterTextChanged { text ->
            val value = text?.toString()?.toIntOrNull()
            if (value == null) {
                countBugs.error = "Параметры не заданы"
            } else {
                gameViewModel.updateCountBug(value)
            }
        }

        timeRound.doAfterTextChanged { text ->
            val value = text?.toString()?.toIntOrNull()
            if (value == null || value !in 1..999) {
                timeRound.error = "От 1 до 999 секунд"
            } else{
                gameViewModel.updateTimeRound(value)
            }
        }

        bonusTime.doAfterTextChanged { text ->
            val value = text?.toString()?.toIntOrNull()
            if (value == null || value !in 1..999) {
                bonusTime.error = "От 1 до 999 секунд"
            } else {
                gameViewModel.updateBonusTime(value)
            }
        }

    }


}