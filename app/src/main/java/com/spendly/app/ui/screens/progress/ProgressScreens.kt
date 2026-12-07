package com.spendly.app.ui.screens.progress

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.spendly.app.R
import com.spendly.app.domain.ledger.*
import com.spendly.app.ui.components.*
import com.spendly.app.ui.screens.entry.EntryHeading
import com.spendly.app.ui.screens.ledger.categoryLabel
import com.spendly.app.ui.screens.ledger.dateLabel
import com.spendly.app.ui.screens.onboarding.PreferenceSwitch
import com.spendly.app.ui.screens.planning.PlanningTab
import com.spendly.app.ui.screens.planning.PlanningTabs
import com.spendly.app.ui.screens.profile.ProfileAction
import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@Composable
private fun number(value: Int): String =
    NumberFormat.getIntegerInstance(LocalConfiguration.current.locales[0]).apply {
        isGroupingUsed = false
    }.format(value)

private val GardenStage.label: Int
    get() = when (this) {
        GardenStage.Starting -> R.string.grow_starting
        GardenStage.Resting -> R.string.grow_resting
        GardenStage.HalfGrown -> R.string.grow_half
        GardenStage.FullyGrown -> R.string.grow_full
        GardenStage.Blooming -> R.string.grow_bloom
    }

@Composable
internal fun GardenPlant(stage: GardenStage, modifier: Modifier = Modifier) {
    val image = when (stage) {
        GardenStage.Starting, GardenStage.Resting -> R.drawable.progress_seed
        GardenStage.HalfGrown -> R.drawable.progress_half
        GardenStage.FullyGrown -> R.drawable.progress_grown
        GardenStage.Blooming -> R.drawable.progress_bloom
    }
    Image(painterResource(image), null, modifier, colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onSurface))
}

@Composable
internal fun StreakArtwork(current: Int, modifier: Modifier = Modifier) {
    Image(painterResource(if (current > 0) R.drawable.progress_fire else R.drawable.progress_rest), null, modifier)
}

@Composable
internal fun StreaksScreen(
    tracking: TrackingProgress,
    day: LocalDate,
    loaded: Boolean,
    readError: Boolean,
    canCheckIn: Boolean,
    back: () -> Unit,
    openBudget: () -> Unit,
    openSavings: () -> Unit,
    openGarden: () -> Unit,
    onCheckIn: (Boolean) -> Unit
) {
    SpendlyScreen(horizontalPadding = 20.dp) {
        EntryHeading(stringResource(R.string.grow_streaks_badges), back, serif = true)
        PlanningTabs(PlanningTab.Streak, openBudget, openSavings, {})
        if (readError) Text(stringResource(R.string.ledger_read_error))
        else if (!loaded) SpendlyLoading()
        else {
            SpendlyCard {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StreakArtwork(tracking.streak.current, Modifier.size(84.dp))
                    Text(number(tracking.streak.current), style = MaterialTheme.typography.headlineLarge)
                    Text(stringResource(R.string.grow_current_streak), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(if (tracking.streak.longest == 1) R.string.grow_best_one else R.string.grow_best,
                        number(tracking.streak.longest)))
                    Text(stringResource(when {
                        tracking.streak.current == 0 -> R.string.grow_start_gently
                        tracking.streak.current == 7 -> R.string.grow_week_milestone
                        else -> R.string.grow_keep_gently
                    }), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium)
                }
            }
            SectionHeading(stringResource(R.string.grow_this_week))
            SpendlyCard { WeekStrip(day, tracking) }
            val today = day.toEpochDay()
            val checked = today in tracking.noSpendDays
            if (canCheckIn && today !in tracking.expenseDays) {
                SpendlyPrimaryButton(stringResource(if (checked) R.string.grow_undo_check_in else R.string.grow_check_in),
                    { onCheckIn(!checked) }, Modifier.fillMaxWidth(), minHeight = 52.dp)
                Text(stringResource(R.string.grow_check_in_help), style = MaterialTheme.typography.bodySmall)
            }
            SpendlyCard { ProfileAction(stringResource(R.string.grow_open_garden), openGarden) }
            SectionHeading(stringResource(R.string.grow_badges))
            val columns = if (LocalDensity.current.fontScale > 1.25f) 1 else 2
            Achievement.entries.chunked(columns).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { badge ->
                        AchievementCard(badge, badge in tracking.achievements, Modifier.weight(1f))
                    }
                    if (row.size < columns) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WeekStrip(today: LocalDate, tracking: TrackingProgress) {
    val monday = ReportPeriod.Weekly.start(today)
    val locale = LocalConfiguration.current.locales[0]
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(8.dp), maxItemsInEachRow = 7) {
        (0L..6L).forEach { offset ->
            val date = monday.plusDays(offset)
            val day = date.toEpochDay()
            val logged = day in tracking.expenseDays
            val checked = day in tracking.noSpendDays
            val status = stringResource(when {
                logged -> R.string.grow_day_recorded
                checked -> R.string.grow_day_checked
                date > today -> R.string.grow_day_upcoming
                else -> R.string.grow_day_blank
            })
            val description = stringResource(R.string.grow_day_status, dateLabel(day, today), status)
            Column(Modifier.widthIn(min = 33.dp).clearAndSetSemantics { contentDescription = description },
                horizontalAlignment = Alignment.CenterHorizontally) {
                Text(date.dayOfWeek.getDisplayName(TextStyle.NARROW, locale),
                    style = MaterialTheme.typography.labelMedium)
                Surface(shape = CircleShape, color = if (logged) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceVariant) {
                    Text(if (logged) "✓" else if (checked) "○" else "–",
                        Modifier.widthIn(min = 29.dp).padding(3.dp), textAlign = TextAlign.Center)
                }
            }
        }
    }
}

private val Achievement.copy: Pair<Int, Int>
    get() = when (this) {
        Achievement.FirstExpense -> R.string.grow_first to R.string.grow_first_detail
        Achievement.ThreeDays -> R.string.grow_three to R.string.grow_three_detail
        Achievement.SevenDays -> R.string.grow_seven to R.string.grow_seven_detail
        Achievement.ThirtyDays -> R.string.grow_thirty to R.string.grow_thirty_detail
        Achievement.BudgetSet -> R.string.grow_budget_badge to R.string.grow_budget_badge_detail
        Achievement.SavingsHalf -> R.string.grow_half_badge to R.string.grow_half_badge_detail
        Achievement.SavingsComplete -> R.string.grow_goal_badge to R.string.grow_goal_badge_detail
    }

@Composable
private fun AchievementCard(badge: Achievement, earned: Boolean, modifier: Modifier) {
    val (title, detail) = badge.copy
    Surface(modifier.heightIn(min = 142.dp), shape = MaterialTheme.shapes.large,
        color = if (earned) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface) {
        Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)) {
            Icon(painterResource(R.drawable.ic_goals), null, Modifier.size(28.dp))
            Text(stringResource(title), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium)
            Text(stringResource(if (earned) R.string.grow_earned else R.string.grow_unearned),
                style = MaterialTheme.typography.labelMedium)
            Text(stringResource(detail), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
internal fun GardenScreen(
    tracking: TrackingProgress, today: LocalDate, loaded: Boolean, readError: Boolean,
    back: () -> Unit, openBudget: () -> Unit
) {
    var year by rememberSaveable { mutableIntStateOf(today.year) }
    var monthDetails by rememberSaveable { mutableStateOf<Int?>(null) }
    val years = (tracking.months.keys.map { it.year }.filter { it <= today.year } + today.year).distinct().sorted()
    val selected = if (year in years) year else today.year
    val months = (1..12).map { tracking.month(YearMonth.of(selected, it)) }
    val tracked = months.sumOf { it.tracked }
    val onPlan = months.sumOf { it.onPlan }
    val unknown = months.sumOf { it.unknown }
    val percent = if (tracked == 0) 0 else onPlan * 100 / tracked
    val locale = LocalConfiguration.current.locales[0]
    SpendlyScreen(horizontalPadding = 20.dp) {
        EntryHeading(stringResource(R.string.grow_garden), back, serif = true)
        if (readError) Text(stringResource(R.string.ledger_read_error))
        else if (!loaded) SpendlyLoading()
        else {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (years.size > 1) {
                    TextButton({ year = years[years.indexOf(selected) - 1] }, enabled = selected != years.first()) {
                        Text(stringResource(R.string.grow_previous_year), color = MaterialTheme.colorScheme.onSurface)
                    }
                }
                Text(number(selected), Modifier.weight(1f), textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.titleMedium)
                if (years.size > 1) {
                    TextButton({ year = years[years.indexOf(selected) + 1] }, enabled = selected != years.last()) {
                        Text(stringResource(R.string.grow_next_year), color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
            SpendlyCard {
                when {
                    tracked == 0 && !tracking.hasOverallBudget -> {
                        Text(stringResource(R.string.grow_needs_budget))
                        ProfileAction(stringResource(R.string.report_budget), openBudget)
                    }
                    tracked == 0 -> Text(stringResource(R.string.grow_empty_garden))
                    else -> {
                        Text(stringResource(R.string.plan_percent, number(percent)),
                            style = MaterialTheme.typography.headlineLarge)
                        Text(stringResource(R.string.grow_days_on_plan, number(onPlan), number(tracked)))
                        LinearProgressIndicator(progress = { onPlan.toFloat() / tracked },
                            modifier = Modifier.fillMaxWidth().height(8.dp))
                    }
                }
                if (unknown > 0) Text(stringResource(R.string.grow_history_unavailable))
            }
            val columns = if (LocalDensity.current.fontScale > 1.35f) 2 else 3
            months.chunked(columns).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { month ->
                        val title = monthName(month.month, locale)
                        val stage = stringResource(month.stage.label)
                        Surface({ monthDetails = month.month.monthValue },
                            Modifier.weight(1f).heightIn(min = 98.dp), shape = MaterialTheme.shapes.large) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                GardenPlant(month.stage, Modifier.size(when (month.stage) {
                                    GardenStage.Starting, GardenStage.Resting -> 24.dp
                                    GardenStage.HalfGrown -> 40.dp
                                    GardenStage.FullyGrown -> 48.dp
                                    GardenStage.Blooming -> 54.dp
                                }))
                                Text(title, style = MaterialTheme.typography.labelLarge)
                                Text(stage, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
            SpendlyCard {
                SectionHeading(stringResource(R.string.grow_growth_stages))
                GardenStage.entries.forEach { stage ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        GardenPlant(stage, Modifier.size(24.dp))
                        Text(stringResource(when (stage) {
                            GardenStage.Starting -> R.string.grow_starting_rule
                            GardenStage.Resting -> R.string.grow_resting_rule
                            GardenStage.HalfGrown -> R.string.grow_half_rule
                            GardenStage.FullyGrown -> R.string.grow_full_rule
                            GardenStage.Blooming -> R.string.grow_bloom_rule
                        }))
                    }
                }
            }
        }
    }
    monthDetails?.let { monthNumber ->
        val month = months[monthNumber - 1]
        AlertDialog(
            onDismissRequest = { monthDetails = null },
            title = { Text(monthName(month.month, locale)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(month.stage.label))
                    if (month.tracked > 0) Text(stringResource(R.string.grow_days_on_plan, number(month.onPlan), number(month.tracked)))
                    else if (month.unknown == 0) Text(stringResource(R.string.grow_empty_garden))
                    if (month.unknown > 0) Text(stringResource(R.string.grow_history_unavailable))
                }
            },
            confirmButton = {
                TextButton({ monthDetails = null }) {
                    Text(stringResource(R.string.confirm_action), color = MaterialTheme.colorScheme.onSurface)
                }
            }
        )
    }
}

private fun monthName(month: YearMonth, locale: Locale): String =
    month.format(DateTimeFormatter.ofPattern("LLLL", locale))

private enum class PennyTopic { Budget, Savings, Tracking }

@Composable
internal fun PennyScreen(
    tracking: TrackingProgress, plans: PlanningContent, categories: List<LedgerCategory>,
    ready: Boolean, readError: Boolean,
    back: () -> Unit, openBudget: (BudgetPeriod) -> Unit, openSavings: () -> Unit,
    openStreaks: () -> Unit, showOnHome: Boolean, showOnHomeChange: (Boolean) -> Unit,
    hideAmounts: Boolean, enableAssistant: (() -> Unit)?
) {
    var topic by rememberSaveable { mutableStateOf<PennyTopic?>(null) }
    SpendlyScreen(horizontalPadding = 20.dp) {
        EntryHeading(stringResource(R.string.grow_penny), back, serif = true)
        Image(painterResource(R.drawable.penny_welcome), null,
            Modifier.align(Alignment.CenterHorizontally).widthIn(max = 220.dp).height(145.dp))
        SpendlyCard {
            Text(stringResource(R.string.grow_penny_intro))
            Text(stringResource(R.string.grow_penny_local), style = MaterialTheme.typography.bodySmall)
        }
        if (enableAssistant != null) ProfileAction(stringResource(R.string.penny_enable_action), enableAssistant)
        if (hideAmounts) Text(stringResource(R.string.penny_hidden))
        else SpendlyCard {
            ProfileAction(stringResource(R.string.grow_penny_budget)) { topic = PennyTopic.Budget }
            ProfileAction(stringResource(R.string.grow_penny_savings)) { topic = PennyTopic.Savings }
            ProfileAction(stringResource(R.string.grow_penny_tracking)) { topic = PennyTopic.Tracking }
        }
        val selectedTopic = topic
        if (!hideAmounts && selectedTopic != null) SpendlyCard {
            if (readError) Text(stringResource(R.string.ledger_read_error))
            else if (!ready) SpendlyLoading()
            else when (selectedTopic) {
                PennyTopic.Budget -> {
                    val mostRelevant = plans.budgets.maxByOrNull { it.status }
                    if (mostRelevant == null) Text(stringResource(R.string.grow_penny_no_budget))
                    else {
                        val name = mostRelevant.budget.categoryId?.let { categoryLabel(it, categories) }
                            ?: stringResource(R.string.plan_overall)
                        Text(when (mostRelevant.status) {
                            BudgetStatus.OnTrack -> stringResource(R.string.grow_penny_on_track)
                            BudgetStatus.NearLimit -> stringResource(R.string.grow_penny_near, name)
                            BudgetStatus.OverLimit -> stringResource(R.string.grow_penny_over, name)
                        })
                    }
                    ProfileAction(stringResource(R.string.report_budget)) {
                        openBudget(mostRelevant?.budget?.period ?: BudgetPeriod.Monthly)
                    }
                }
                PennyTopic.Savings -> {
                    val goal = plans.goals.firstOrNull { !it.complete } ?: plans.goals.firstOrNull()
                    Text(when {
                        goal == null -> stringResource(R.string.grow_penny_no_goal)
                        goal.complete -> stringResource(R.string.grow_penny_goal_done, goal.goal.name)
                        else -> stringResource(R.string.grow_penny_goal, goal.goal.name, goal.percent.toString())
                    })
                    ProfileAction(stringResource(R.string.report_savings), openSavings)
                }
                PennyTopic.Tracking -> {
                    Text(stringResource(if (tracking.streak.current == 0) R.string.grow_start_gently
                        else R.string.grow_keep_gently))
                    ProfileAction(stringResource(R.string.grow_streaks_badges), openStreaks)
                }
            }
        }
        SpendlyCard {
            PreferenceSwitch(stringResource(R.string.grow_show_penny), showOnHome, showOnHomeChange)
        }
    }
}
