package com.example.myapplication.fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.CalendarView
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RadioGroup
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import com.example.myapplication.R
import com.example.myapplication.activity.MainActivity
import com.example.myapplication.classes.DataB.ViewModelData
import com.example.myapplication.classes.User
import com.example.myapplication.classes.UserDao
import com.example.myapplication.classes.DataBase
import com.example.myapplication.classes.UserDB
import kotlinx.coroutines.launch
import org.koin.androidx.viewmodel.ext.android.viewModel
import kotlin.getValue

class Registration : Fragment() {
    val gameViewModel: ViewModelData by viewModel()
    private var selectedDay = 0
    private var selectedMonth = 0
    private var selectedYear = 0

    private lateinit var dao: UserDao

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.registration, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val baton = view.findViewById<Button>(R.id.buttonRegistration)
        baton.setOnClickListener {
            pressButton(view)
        }

        val db = DataBase.getDatabase(requireContext())// коннект с бд
        dao = db.userDao()//возможность обращения к бд

        val calendarViewCv = view.findViewById<CalendarView>(R.id.calendarView)

        val initialCal = java.util.Calendar.getInstance()
        selectedYear = initialCal.get(java.util.Calendar.YEAR)
        selectedMonth = initialCal.get(java.util.Calendar.MONTH) + 1
        selectedDay = initialCal.get(java.util.Calendar.DAY_OF_MONTH)

        calendarViewCv.setOnDateChangeListener { _, year, month, dayOfMonth ->
            selectedYear = year
            selectedMonth = month + 1
            selectedDay = dayOfMonth
        }
    }

    private suspend fun createUser(view: View): User? {
        val nameEt = view.findViewById<EditText>(R.id.InputNickname)
        val genderRg = view.findViewById<RadioGroup>(R.id.inputGender)
        val courseSp = view.findViewById<Spinner>(R.id.inputCourse)
        val seekBarSb = view.findViewById<SeekBar>(R.id.inputDifficulte)

        val nameText = nameEt.text.toString().trim()
        val regex = Regex("^[a-zA-Zа-яА-ЯеЁ]+$")
        var flag = false

        val foundUser = dao.getUserByName(nameText)
        if (foundUser != null) {
            nameEt.error = "Имя пользователя уже занято!"
            flag = true
        }

        if (!regex.matches(nameText)) {
            nameEt.error = "Только буквы, без пробелов и цифр!"
            flag = true
        }

        val genderText = when (genderRg.checkedRadioButtonId) {
            R.id.radioFemale -> "Female"
            R.id.radioMale -> "Male"
            R.id.radioOther -> "Another"
            else -> "Не выбран"
        }

        if (flag) {
            view.findViewById<LinearLayout>(R.id.Linear).visibility = View.INVISIBLE
            return null
        }

        return User(
            name = nameText,
            course = courseSp.selectedItemPosition + 1,
            difficulty = seekBarSb.progress,
            birthDay = selectedDay,
            birthMonth = selectedMonth,
            birthYear = selectedYear,
            gender = genderText,
            zodiac = whos_That_Zodiak(selectedDay, selectedMonth)
        )
    }
    private fun outUser(view: View, user: User) {
        val tvResult = view.findViewById<TextView>(R.id.userInfo)
        val ivZodiac = view.findViewById<ImageView>(R.id.image)

        tvResult.text = "Имя: ${user.name}\n" +
                "Курс: ${user.course}\n" +
                "Сложность: ${user.difficulty}\n" +
                "Дата: ${user.birthDay}.${user.birthMonth}.${user.birthYear}\n" +
                "Пол: ${user.gender}\n" +
                "Зодиак: ${user.zodiac}"

        val imageResId = when (user.zodiac) {
            "Овен" -> R.drawable.oven
            "Телец" -> R.drawable.telec
            "Близнецы" -> R.drawable.blizneci
            "Рак" -> R.drawable.rak
            "Лев" -> R.drawable.lev
            "Дева" -> R.drawable.deva
            "Весы" -> R.drawable.vesi
            "Скорпион" -> R.drawable.scorpion
            "Стрелец" -> R.drawable.strelec
            "Козерог" -> R.drawable.kozerog
            "Водолей" -> R.drawable.vodoley
            "Рыбы" -> R.drawable.ribi
            else -> R.drawable.ic_launcher_foreground
        }
        ivZodiac.setImageResource(imageResId)
    }
    private fun pressButton(view: View) {
        viewLifecycleOwner.lifecycleScope.launch {
            val createdUser = createUser(view)

            if (createdUser != null) {
                outUser(view, createdUser)
                gameViewModel.setUser(createdUser)

                val newUser = UserDB(
                    name = createdUser.name,
                    gender = createdUser.gender,
                    course = createdUser.course,
                    difficulty = createdUser.difficulty,
                    birthYear = createdUser.birthYear,
                    birthMonth = createdUser.birthMonth,
                    birthDay = createdUser.birthDay,
                    zodiac = createdUser.zodiac,
                )
                dao.insertUser(newUser)

                view.findViewById<LinearLayout>(R.id.Linear).visibility = View.VISIBLE
                (requireActivity() as MainActivity).showMenu()
            }
        }
    }

    private fun whos_That_Zodiak(day: Int, month: Int): String {
        return when (month) {
            1 -> if (day < 20) "Козерог" else "Водолей"
            2 -> if (day < 19) "Водолей" else "Рыбы"
            3 -> if (day < 21) "Рыбы" else "Овен"
            4 -> if (day < 20) "Овен" else "Телец"
            5 -> if (day < 21) "Телец" else "Близнецы"
            6 -> if (day < 21) "Близнецы" else "Рак"
            7 -> if (day < 23) "Рак" else "Лев"
            8 -> if (day < 23) "Лев" else "Дева"
            9 -> if (day < 23) "Дева" else "Весы"
            10 -> if (day < 23) "Весы" else "Скорпион"
            11 -> if (day < 22) "Скорпион" else "Стрелец"
            12 -> if (day < 22) "Стрелец" else "Козерог"
            else -> ""
        }
    }
}