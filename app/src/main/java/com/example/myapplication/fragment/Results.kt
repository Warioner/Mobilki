package com.example.myapplication.fragment
import android.os.Bundle
import androidx.core.os.bundleOf
import android.view.LayoutInflater
import android.view.View
import android.widget.ListView
import android.widget.Button
import android.widget.TextView
import android.content.Intent
import androidx.fragment.app.Fragment
import com.example.myapplication.R
import com.example.myapplication.activity.MainActivity
import androidx.activity.addCallback
import android.graphics.Color
import com.example.myapplication.classes.Quest.DailyQuests
class Results : Fragment(R.layout.results) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val nickname = arguments?.getString(ARG_NICKNAME).orEmpty()
        val score = arguments?.getInt(ARG_SCORE) ?: 0
        val difficulty = arguments?.getString(ARG_DIFFICULTY).orEmpty()

        view.findViewById<TextView>(R.id.tvPlayer).text = "Игрок: $nickname"
        view.findViewById<TextView>(R.id.tvDifficulty).text = "Сложность: $difficulty"
        view.findViewById<TextView>(R.id.tvScore).text = "Счёт: $score"

        DailyQuests.init(requireContext())
        val st = DailyQuests.status()
        android.util.Log.d("Quest", DailyQuests.debugDump())

        val tvQuest = view.findViewById<TextView>(R.id.tvQuest)
        when {
            st.completed -> {
                tvQuest.text = "Задание на сегодняшний день выполнено!"
                tvQuest.setTextColor(Color.rgb(46, 125, 50))
            }
            st.failed -> {
                tvQuest.text = "Задание провалено: ${st.quest.title}"
                tvQuest.setTextColor(Color.rgb(211, 47, 47))
            }
            else -> {
                tvQuest.text = "Цель: ${st.quest.title}"
                tvQuest.setTextColor(Color.rgb(211, 47, 47))
            }
        }

        val earned = DailyQuests.coinsEarnedThisGame()
        val rewardLine = when {
            earned > 0 -> "Награда за задание: +$earned коинов"
            st.completed -> "Награда за задание уже получена"
            else -> "Награда за задание: ${st.quest.reward} коинов"
        }
        view.findViewById<TextView>(R.id.tvCoins).text =
            "$rewardLine\nВсего коинов: ${DailyQuests.coins()}"
        view.findViewById<Button>(R.id.btnExit).setOnClickListener {
            (requireActivity() as MainActivity).showMenu()
        }
        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner) {
            view.findViewById<Button>(R.id.btnExit).performClick()
        }
        view.findViewById<Button>(R.id.btnRecords).setOnClickListener {
            (requireActivity() as MainActivity).showRecords()
        }
    }

    companion object {
        private const val ARG_NICKNAME = "nickname"
        private const val ARG_SCORE = "score"
        private const val ARG_DIFFICULTY = "difficulty"

        fun newInstance(nickname: String, score: Int, difficulty: String) = Results().apply {
            arguments = bundleOf(
                ARG_NICKNAME to nickname,
                ARG_SCORE to score,
                ARG_DIFFICULTY to difficulty
            )
        }
    }
}