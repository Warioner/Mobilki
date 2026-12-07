package com.example.myapplication.classes

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.AttributeSet
import android.view.MotionEvent
import android.widget.FrameLayout
import com.example.myapplication.R
import com.example.myapplication.classes.Bonus.Bonus
import com.example.myapplication.classes.Bonus.BonusData
import com.example.myapplication.classes.Bonus.TiltController
import com.example.myapplication.classes.Bugs.Bug
import com.example.myapplication.classes.Bugs.BugData
import com.example.myapplication.classes.Bugs.EasyBug
import com.example.myapplication.classes.Bugs.HardBug
import com.example.myapplication.classes.Bugs.NormalBug
import com.example.myapplication.classes.DataB.ViewModelData
import com.example.myapplication.widget.GoldRateRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.random.Random
import com.example.myapplication.classes.Quest.DailyQuests
import com.example.myapplication.classes.Quest.BugKind

class GameBoard @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr) {

    var gameViewModel: ViewModelData? = null
    var onScoreChanged: ((Int) -> Unit)? = null
    var onTimeChanged: ((Int) -> Unit)? = null
    var onGameFinished: (() -> Unit)? = null

    val bugs = mutableListOf<Bug>()
    val specialBugs = mutableListOf<Bug>()
    val spawnedBonuses = mutableListOf<Bonus>()
    val activeBonuses = BooleanArray(1) { false }

    var points = 0
        private set

    var countBugs = 0
        private set

    private lateinit var settings: SettingsGame

    private val viewScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val handler = Handler(Looper.getMainLooper())
    init { DailyQuests.init(context) }
    private var running = false
    private var spawned = 0
    private var timeLeft = 0
    private var bonusEndTime: Long = 0

    private val initialDelayMs = 1500L
    private var currentGoldPoints: Int = 1000

    private data class BugConfig(
        val sizeDp: Int,
        val weight: Int,
        val speed: Float,
        val points: Int,
        val imageRes: Int,
        val screamRes: Int,
        val create: (BugData) -> Bug
    )

    private fun makeBugData(cfg: BugConfig, x: Float, y: Float, sizePx: Int): BugData =
        BugData(
            name = "",
            photoResId = cfg.imageRes,
            screamResId = cfg.screamRes,
            x = x,
            y = y,
            size = sizePx,
            speed = cfg.speed,
            points = cfg.points
        )

    private val bugConfigs = listOf(
        BugConfig(128, 100, 15f, 15*-10000, R.drawable.booooss_gleb, R.raw.scream) {
            EasyBug(context, it)
        },
        BugConfig(128, 100, 10f, 15*-10000, R.drawable.misha_bug, R.raw.scream) {
            EasyBug(context, it)
        },
        BugConfig(128, 100, 50f, 30*-100, R.drawable.dimas_ladybug, R.raw.scream) {
            NormalBug(context, it)
        },
        BugConfig(128, 100, 100f, 50*-100, R.drawable.anton_pchelka, R.raw.scream) {
            HardBug(context, it)
        },
        BugConfig(128, 100, 100f, 50*-10, R.drawable.katya_gus, R.raw.scream) {
            HardBug(context, it)
        },
        BugConfig(128, 100, 100f, 50*-10, R.drawable.bog, R.raw.scream) {
            HardBug(context, it)
        }
    )

    private val goldBugConfig = BugConfig(128, 0, 10f, 0, R.drawable.gold, R.raw.scream) {
        HardBug(context, it.copy(points = currentGoldPoints*-1000000))
    }

    private fun randomBugConfig(): BugConfig {
        val totalWeight = bugConfigs.sumOf { it.weight }
        if (totalWeight <= 0) return bugConfigs.last()

        var random = Random.nextInt(totalWeight)
        for (cfg in bugConfigs) {
            random -= cfg.weight
            if (random < 0) return cfg
        }
        return bugConfigs.last()
    }

    private data class BonusConfig(
        val sizeDp: Int,
        val weight: Int,
        val duration: Int,
        val imageRes: Int,
        val create: (BonusData) -> Bonus
    )

    private val bonusConfigs = listOf(
        BonusConfig(16, 100, 15, R.drawable.anton) {
            Bonus(context, it, { dur -> activateTiltBonus(dur) })
        }
    )

    private fun randomBonusFactory(): BonusConfig {
        val totalWeight = bonusConfigs.sumOf { it.weight }
        if (totalWeight <= 0) return bonusConfigs.last()

        var random = Random.nextInt(totalWeight)
        for (bonus in bonusConfigs) {
            random -= bonus.weight
            if (random < 0) return bonus
        }
        return bonusConfigs.last()
    }

    private fun getRandomPosition(sizePx: Int): Pair<Float, Float>? {
        val maxX = (width - sizePx).toFloat()
        val maxY = (height - sizePx).toFloat()
        if (maxX <= 0f || maxY <= 0f) return null
        return Random.nextFloat() * maxX to Random.nextFloat() * maxY
    }

    private val tiltEndRunnable = Runnable { endTiltBonus() }

    private fun activateTiltBonus(duration: Int) {
        activeBonuses[0] = true
        bonusEndTime = System.currentTimeMillis() + duration * 1000L  // <-- добавь
        TiltController.start(context)
        handler.removeCallbacks(tiltEndRunnable)
        handler.postDelayed(tiltEndRunnable, duration * 1000L)
    }

    private fun endTiltBonus() {
        activeBonuses[0] = false
        TiltController.stop()
        bugs.forEach { it.restoreNormalSpeed() }
        specialBugs.forEach { it.restoreNormalSpeed() }
    }

    private val startGameRunnable = object : Runnable {
        override fun run() {
            if (!::settings.isInitialized) return
            running = true

            viewScope.launch {
                gameViewModel?.loadGoldRateToGame()

                currentGoldPoints = gameViewModel?.currentGoldPoints ?: 1000
            }

            handler.post(frameRunnable)
            handler.post(spawnRunnable)
            handler.post(spawnBonusRunnable)
            handler.postDelayed(spawnGoldBugRunnable, 10_000L)
            handler.postDelayed(timerRunnable, 1000L)
        }
    }

    private val frameRunnable = object : Runnable {
        override fun run() {
            if (!running || !::settings.isInitialized) return

            val speedMultiplier = settings.speedGame.toFloat() / 100f

            for (bug in bugs) {
                bug.move(width, height, speedMultiplier, activeBonuses)
            }
            for (bug in specialBugs) {
                bug.move(width, height, speedMultiplier, activeBonuses)
            }

            handler.postDelayed(this, 10L)
        }
    }

    private val spawnRunnable = object : Runnable {
        override fun run() {
            if (!running) return
            if (spawned < countBugs) {
                spawnBug()
                spawned++
            }
            val delayMs = Random.nextLong(500L, 3000L)
            handler.postDelayed(this, delayMs)
        }
    }

    private val spawnGoldBugRunnable = object : Runnable {
        override fun run() {
            if (!running) return
            spawnGoldBug()
            handler.postDelayed(this, 20_000L)
        }
    }

    private val spawnBonusRunnable = object : Runnable {
        override fun run() {
            if (!running || !::settings.isInitialized) return
            spawnBonus()
            val delayMs = settings.bonusTime.toLong() * 1000L
            handler.postDelayed(this, delayMs)
        }
    }

    private val timerRunnable = object : Runnable {
        override fun run() {
            if (!running) return
            timeLeft--
            onTimeChanged?.invoke(timeLeft)
            if (timeLeft <= 0) {
                stop()
                DailyQuests.onGameFinished(points)
                onGameFinished?.invoke()
                return
            }
            gameViewModel?.setTime(timeLeft)
            handler.postDelayed(this, 1000L)
        }
    }

    fun setSettings(settings: SettingsGame) {
        this.settings = settings
    }

    fun start(settings: SettingsGame) {
        if (gameViewModel?.getGameRun() == true) {

            setSettings(settings)
            points = gameViewModel?.score?.value ?: 0
            timeLeft = gameViewModel?.time?.value ?: 0
            spawned = gameViewModel?.spawned ?: 0
            countBugs = settings.countBug.coerceAtLeast(0)

            restoreFromViewModel()

            onScoreChanged?.invoke(points)
            onTimeChanged?.invoke(timeLeft)

            handler.post(startGameRunnable)
        } else {
            setSettings(settings)
            stop()
            removeAllViews()
            bugs.clear()
            DailyQuests.onGameStarted()
            specialBugs.clear()
            spawnedBonuses.clear()

            for (i in activeBonuses.indices) {
                activeBonuses[i] = false
            }

            points = 0
            gameViewModel?.addPoints(points)
            countBugs = settings.countBug.coerceAtLeast(0)
            spawned = 0
            timeLeft = settings.timeRound.coerceAtLeast(1)
            running = false

            gameViewModel?.clearGameState()
            gameViewModel?.setGameRun(true)
            gameViewModel?.setTime(timeLeft)

            onScoreChanged?.invoke(points)
            onTimeChanged?.invoke(timeLeft)
            handler.postDelayed(startGameRunnable, initialDelayMs)
        }
    }

    private fun restoreFromViewModel() {
        val vm = gameViewModel ?: return

        bugs.clear()
        specialBugs.clear()
        spawnedBonuses.clear()
        removeAllViews()

        vm.bugsState.value.forEach { data ->
            val bug = createBugFromData(data)
            bugs.add(bug)
            addView(bug.view)
        }

        vm.specialBugsState.value.forEach { data ->
            val bug = createBugFromData(data)
            specialBugs.add(bug)
            addView(bug.view)
        }

        vm.bonusesState.value.forEach { data ->
            val bonus = Bonus(context, data, { dur -> activateTiltBonus(dur) })
            spawnedBonuses.add(bonus)
            addView(bonus.view)
        }

        val bonusTimeLeft = vm.getBonusTimeLeft()
        if (bonusTimeLeft > 0) {
            activateTiltBonus(bonusTimeLeft)
        }
    }

    private fun createBugFromData(data: BugData): Bug {
        return when (data.photoResId) {
            R.drawable.booooss_gleb, R.drawable.misha_bug -> EasyBug(context, data)
            R.drawable.dimas_ladybug -> NormalBug(context, data)
            else -> HardBug(context, data)
        }
    }

    fun stop() {
        running = false
        handler.removeCallbacksAndMessages(null)
        activeBonuses[0] = false
        TiltController.stop()
    }

    private fun spawnBug() {
        val cfg = randomBugConfig()
        val density = resources.displayMetrics.density
        val sizePx = (cfg.sizeDp * density).toInt()

        val pos = getRandomPosition(sizePx) ?: return
        val data = makeBugData(cfg, pos.first, pos.second, sizePx)
        val bug = cfg.create(data)

        bugs.add(bug)
        addView(bug.view)
    }

    private fun spawnGoldBug() {
        val density = resources.displayMetrics.density
        val sizePx = (goldBugConfig.sizeDp * density).toInt()

        val pos = getRandomPosition(sizePx) ?: return
        val data = makeBugData(goldBugConfig, pos.first, pos.second, sizePx)
        val bug = goldBugConfig.create(data)

        specialBugs.add(bug)
        addView(bug.view)
    }

    private fun spawnBonus() {
        val factoryB = randomBonusFactory()
        val density = resources.displayMetrics.density
        val sizePx = (64 * density).toInt()

        val pos = getRandomPosition(sizePx) ?: return
        val data = BonusData(
            x = pos.first,
            y = pos.second,
            size = sizePx,
            duration = factoryB.duration,
            imageRes = factoryB.imageRes
        )
        val bonus = factoryB.create(data)

        spawnedBonuses.add(bonus)
        addView(bonus.view)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!running) return super.onTouchEvent(event)

        if (event.action == MotionEvent.ACTION_DOWN) {
            var hit = false

            for (i in specialBugs.indices.reversed()) {
                val bug = specialBugs[i]
                if (!bug.data.dead && bug.contains(event.x, event.y)) {
                    points += bug.data.points
                    DailyQuests.onBugKilled(BugKind.GOLD_GLEB)
                    gameViewModel?.addPoints(bug.data.points)
                    bug.markAsDead()
                    specialBugs.removeAt(i)
                    removeView(bug.view)
                    onScoreChanged?.invoke(points)
                    hit = true
                    break
                }
            }

            if (!hit) {
                for (i in bugs.indices.reversed()) {
                    val bug = bugs[i]
                    if (!bug.data.dead && bug.contains(event.x, event.y)) {
                        points += bug.data.points
                        gameViewModel?.addPoints(bug.data.points)
                        DailyQuests.onBugKilled(BugKind.fromRes(bug.data.photoResId))
                        bug.markAsDead()
                        spawned--
                        bugs.removeAt(i)
                        removeView(bug.view)
                        onScoreChanged?.invoke(points)
                        hit = true
                        break
                    }
                }
            }

            if (!hit) {
                for (i in spawnedBonuses.indices.reversed()) {
                    val bonus = spawnedBonuses[i]
                    val w = bonus.view.width.toFloat()
                    val h = bonus.view.height.toFloat()
                    if (w <= 0f || h <= 0f) continue

                    if (event.x in bonus.data.x..(bonus.data.x + w) &&
                        event.y in bonus.data.y..(bonus.data.y + h)
                    ) {
                        spawnedBonuses.removeAt(i)
                        removeView(bonus.view)
                        DailyQuests.onBonusUsed()
                        bonus.activate()
                        hit = true
                        break
                    }
                }
            }

            if (!hit) {
                DailyQuests.onMiss()
                points -= 10000000 * (settings.userDifficulty + 1)
                gameViewModel?.addPoints(-1 * 10000000  * (settings.userDifficulty + 1))
                onScoreChanged?.invoke(points)

            }
            return true
        }
        return super.onTouchEvent(event)
    }

    override fun performClick(): Boolean {
        return super.performClick()
    }

    override fun onDetachedFromWindow() {
        if (running) {
            val remainingBonusTime = if (activeBonuses[0]) {
                max(0, (bonusEndTime - System.currentTimeMillis()) / 1000).toInt()
            } else {
                0
            }

            gameViewModel?.saveGameState(
                bugs = bugs.map { it.data },
                specialBugs = specialBugs.map { it.data },
                bonuses = spawnedBonuses.map { it.data },
                spawned = spawned,
                bonusTimeLeft = remainingBonusTime
            )
        }
        viewScope.cancel()
        stop()
        super.onDetachedFromWindow()
    }
}