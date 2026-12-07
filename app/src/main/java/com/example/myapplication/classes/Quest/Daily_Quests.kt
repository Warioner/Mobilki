package com.example.myapplication.classes.Quest

import android.app.AlertDialog
import android.content.Context
import android.content.SharedPreferences
import com.example.myapplication.R
import java.util.Calendar
import java.util.TimeZone

/** Виды жуков, по которым считаем задания. */
enum class BugKind(val title: String) {
    GLEB("Глеб"),
    MISHA("Миша"),
    DIMA1("Дима1"),
    DIMA2("Дима2"),
    ANTON("Антон"),
    KATYA("Катя"),
    GOLD_GLEB("Золотой Глеб");

    companion object {
        // Проверь соответствие картинок именам!
        fun fromRes(res: Int): BugKind? = when (res) {
            R.drawable.booooss_gleb -> GLEB
            R.drawable.misha_bug -> MISHA
            R.drawable.dimas_ladybug -> DIMA1
            R.drawable.bog -> DIMA2
            R.drawable.anton_pchelka -> ANTON
            R.drawable.katya_gus -> KATYA
            R.drawable.gold -> GOLD_GLEB
            else -> null
        }
    }
}

/** Срез всех счётчиков за текущие игровые сутки. */
class Snapshot(
    private val killsByKind: Map<BugKind, Int>,
    val totalKills: Int,
    val misses: Int,
    val bonuses: Int,
    val bestGameBonuses: Int,
    val games: Int,
    val noMissGames: Int,
    val nonNegativeGames: Int,
    val bestScore: Int,
    val bestStreak: Int
) {
    fun kills(kind: BugKind) = killsByKind[kind] ?: 0
    fun kindsKilled() = BugKind.values().count { it != BugKind.GOLD_GLEB && kills(it) > 0 }
}

/**
 * title   - текст задания
 * target  - сколько нужно набрать
 * reward  - награда в коинах
 * current - текущий прогресс
 * failed  - задание провалено на сегодня (для заданий "не делай X")
 */
class Quest(
    val title: String,
    val target: Int,
    val reward: Int,
    val failed: (Snapshot) -> Boolean = { false },
    val current: (Snapshot) -> Int
)

private fun kill(k: BugKind, n: Int, reward: Int = 150) =
    Quest("Убейте $n жуков «${k.title}»", n, reward) { it.kills(k) }

private fun avoid(k: BugKind) =
    Quest(
        "Сыграйте игру, не убив ни одного жука «${k.title}»", 1, 200,
        failed = { it.kills(k) > 0 }
    ) { minOf(it.games, 1) }

private fun score(n: Int, reward: Int) =
    Quest("Наберите $n очков за одну игру", n, reward) { it.bestScore }

/** Задание для числа месяца d лежит в QUESTS[d - 1]. */
private val QUESTS: List<Quest> = listOf(
    /* 1 */ Quest("Пройдите одну игру без промахов", 1, 250) { it.noMissGames },
    /* 2 */ kill(BugKind.DIMA1, 15),
    /* 3 */ avoid(BugKind.DIMA1),
    /* 4 */ kill(BugKind.GLEB, 10),
    /* 5 */ avoid(BugKind.GLEB),
    /* 6 */ kill(BugKind.KATYA, 12),
    /* 7 */ avoid(BugKind.KATYA),
    /* 8 */ kill(BugKind.MISHA, 13),
    /* 9 */ avoid(BugKind.MISHA),
    /* 10 */ kill(BugKind.DIMA2, 16),
    /* 11 */ avoid(BugKind.DIMA2),
    /* 12 */ kill(BugKind.ANTON, 17),
    /* 13 */ avoid(BugKind.ANTON),
    /* 14 */ Quest("Используйте бонус 6 раз за день", 6, 150) { it.bonuses },
    /* 15 */ kill(BugKind.GOLD_GLEB, 5, reward = 300),
    /* 16 */ score(1000, 100),
    /* 17 */ score(3000, 200),
    /* 18 */ score(10000, 350),
    /* 19 */ score(30000, 600),
    /* 20 */ Quest(
        "Сыграйте 3 раза и ни разу не уйдите в минус", 3, 250,
        failed = { it.games > it.nonNegativeGames }
    ) { it.nonNegativeGames },
    // --- новые ---
    /* 21 */ Quest("Убейте 30 жуков любого вида", 30, 150) { it.totalKills },
    /* 22 */ Quest("Убейте 50 жуков любого вида", 50, 250) { it.totalKills },
    /* 23 */ Quest("Убейте 10 жуков подряд без промахов", 10, 200) { it.bestStreak },
    /* 24 */ Quest(
        "Сыграйте игру, сделав за день не больше 5 промахов", 1, 200,
        failed = { it.misses > 5 }
    ) { minOf(it.games, 1) },
    /* 25 */ Quest("Используйте бонус 3 раза за одну игру", 3, 150) { it.bestGameBonuses },
    /* 26 */ Quest("Сыграйте 5 игр", 5, 150) { it.games },
    /* 27 */ Quest("Пройдите две игры без промахов", 2, 350) { it.noMissGames },
    /* 28 */ kill(BugKind.GOLD_GLEB, 3, reward = 200),
    /* 29 */ Quest(
        "Сыграйте игру, не используя ни одного бонуса", 1, 150,
        failed = { it.bonuses > 0 }
    ) { minOf(it.games, 1) },
    /* 30 */ Quest("Убейте хотя бы по одному жуку каждого вида", 6, 300) { it.kindsKilled() },
    /* 31 */ score(5000, 250)
)

class QuestStatus(
    val quest: Quest,
    val current: Int,
    val failed: Boolean,
    val completed: Boolean
)

object DailyQuests {

    private const val PREFS = "daily_quests"
    private const val WALLET_PREFS = "quest_wallet"
    private const val K_COINS = "coins"
    private const val RESET_HOUR = 10               // смена задания в 10:00 по Москве
    private const val HOUR_MS = 3_600_000L
    private val MSK: TimeZone = TimeZone.getTimeZone("Europe/Moscow")

    private const val K_DAY = "day_key"
    private const val K_DONE = "done"
    private const val K_TOTAL = "total_kills"
    private const val K_MISSES = "misses"
    private const val K_BONUSES = "bonuses"
    private const val K_BEST_GAME_BONUSES = "best_game_bonuses"
    private const val K_GAMES = "games"
    private const val K_NO_MISS_GAMES = "no_miss_games"
    private const val K_NONNEG_GAMES = "nonneg_games"
    private const val K_BEST_SCORE = "best_score"
    private const val K_STREAK = "streak"
    private const val K_BEST_STREAK = "best_streak"
    private const val K_G_MISSES = "g_misses"
    private const val K_G_BONUSES = "g_bonuses"
    private const val K_G_COINS = "g_coins"

    // дневные счётчики (сбрасываются каждые сутки)
    private lateinit var prefs: SharedPreferences
    // кошелёк с коинами (НЕ сбрасывается)
    private lateinit var wallet: SharedPreferences

    /** Вызывается, когда задание выполнено (можно показать Toast). */
    var onQuestCompleted: ((Quest) -> Unit)? = null

    fun init(context: Context) {
        if (!::prefs.isInitialized) {
            val app = context.applicationContext
            prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            wallet = app.getSharedPreferences(WALLET_PREFS, Context.MODE_PRIVATE)
        }
    }

    // ---------- время ----------

    /** Сдвигаем время на 10 часов назад: до 10:00 МСК ещё "вчерашние" сутки. */
    private fun questCalendar(now: Long = System.currentTimeMillis()): Calendar =
        Calendar.getInstance(MSK).apply { timeInMillis = now - RESET_HOUR * HOUR_MS }

    private fun dayKey(): String {
        val c = questCalendar()
        return "${c.get(Calendar.YEAR)}-${c.get(Calendar.MONTH)}-${c.get(Calendar.DAY_OF_MONTH)}"
    }

    fun todayQuest(): Quest = QUESTS[questCalendar().get(Calendar.DAY_OF_MONTH) - 1]

    fun millisUntilReset(): Long {
        val now = System.currentTimeMillis()
        val c = questCalendar(now)
        c.set(Calendar.HOUR_OF_DAY, 0)
        c.set(Calendar.MINUTE, 0)
        c.set(Calendar.SECOND, 0)
        c.set(Calendar.MILLISECOND, 0)
        c.add(Calendar.DAY_OF_MONTH, 1)
        return c.timeInMillis + RESET_HOUR * HOUR_MS - now
    }

    // ---------- хранилище ----------

    /** Если наступили новые игровые сутки - обнуляем все дневные счётчики. */
    private fun ensureToday() {
        val key = dayKey()
        if (prefs.getString(K_DAY, null) != key) {
            prefs.edit().clear().putString(K_DAY, key).apply()
        }
    }

    private fun get(key: String) = prefs.getInt(key, 0)
    private fun put(key: String, v: Int) = prefs.edit().putInt(key, v).apply()
    private fun inc(key: String) = put(key, get(key) + 1)
    private fun putMax(key: String, v: Int) { if (v > get(key)) put(key, v) }

    private fun snapshot(): Snapshot = Snapshot(
        killsByKind = BugKind.values().associateWith { get("kills_${it.name}") },
        totalKills = get(K_TOTAL),
        misses = get(K_MISSES),
        bonuses = get(K_BONUSES),
        bestGameBonuses = get(K_BEST_GAME_BONUSES),
        games = get(K_GAMES),
        noMissGames = get(K_NO_MISS_GAMES),
        nonNegativeGames = get(K_NONNEG_GAMES),
        bestScore = get(K_BEST_SCORE),
        bestStreak = get(K_BEST_STREAK)
    )

    // ---------- коины ----------

    /** Всего коинов на счету игрока. */
    fun coins(): Int = wallet.getInt(K_COINS, 0)

    /** Сколько коинов за задание начислено в ТЕКУЩЕЙ игре (0, если не начислялось). */
    fun coinsEarnedThisGame(): Int {
        ensureToday()
        return get(K_G_COINS)
    }

    /**
     * Единственное место, где коины зачисляются.
     * Если у тебя уже есть своя система коинов (например, поле в User/Room) -
     * замени тело этой функции на вызов своей.
     */
    private fun addCoins(amount: Int) {
        wallet.edit().putInt(K_COINS, coins() + amount).apply()
    }

    private fun checkCompletion() {
        if (prefs.getBoolean(K_DONE, false)) return
        val q = todayQuest()
        val s = snapshot()
        if (!q.failed(s) && q.current(s) >= q.target) {
            prefs.edit().putBoolean(K_DONE, true).apply()   // награда выдаётся один раз в сутки
            put(K_G_COINS, get(K_G_COINS) + q.reward)
            addCoins(q.reward)
            onQuestCompleted?.invoke(q)
        }
    }

    // ---------- события из игры ----------

    fun onGameStarted() {
        ensureToday()
        put(K_G_MISSES, 0)
        put(K_G_BONUSES, 0)
        put(K_G_COINS, 0)
    }

    fun onBugKilled(kind: BugKind?) {
        ensureToday()
        inc(K_TOTAL)
        kind?.let { inc("kills_${it.name}") }
        inc(K_STREAK)
        putMax(K_BEST_STREAK, get(K_STREAK))
        checkCompletion()
    }

    fun onMiss() {
        ensureToday()
        inc(K_MISSES)
        inc(K_G_MISSES)
        put(K_STREAK, 0)
        checkCompletion()
    }

    fun onBonusUsed() {
        ensureToday()
        inc(K_BONUSES)
        inc(K_G_BONUSES)
        putMax(K_BEST_GAME_BONUSES, get(K_G_BONUSES))
        checkCompletion()
    }

    fun onGameFinished(score: Int) {
        ensureToday()
        inc(K_GAMES)
        if (get(K_G_MISSES) == 0) inc(K_NO_MISS_GAMES)
        if (score >= 0) inc(K_NONNEG_GAMES)
        putMax(K_BEST_SCORE, score)
        checkCompletion()
    }

    fun debugDump(): String = prefs.all.toString()

    // ---------- для интерфейса ----------

    fun status(): QuestStatus {
        ensureToday()
        val q = todayQuest()
        val s = snapshot()
        val done = prefs.getBoolean(K_DONE, false)
        return QuestStatus(
            quest = q,
            current = q.current(s).coerceIn(0, q.target),
            failed = !done && q.failed(s),
            completed = done
        )
    }
}

/** Показать окно с заданием дня (context должен быть Activity). */
fun showDailyQuestDialog(context: Context) {
    val st = DailyQuests.status()
    val state = when {
        st.completed -> "✅ Выполнено!"
        st.failed -> "❌ Не удалось, попробуйте завтра"
        else -> "Прогресс: ${st.current} / ${st.quest.target}"
    }
    val ms = DailyQuests.millisUntilReset()
    val h = ms / 3_600_000
    val m = (ms / 60_000) % 60
    AlertDialog.Builder(context)
        .setTitle("Задание дня")
        .setMessage(
            "${st.quest.title}\n\n$state\nНаграда: ${st.quest.reward} коинов\n\n" +
                    "Новое задание через $h ч $m мин"
        )
        .setPositiveButton("OK", null)
        .show()
}
