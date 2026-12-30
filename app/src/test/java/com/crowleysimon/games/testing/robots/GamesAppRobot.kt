package com.crowleysimon.games.testing.robots

import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.crowleysimon.games.MainActivity
import com.crowleysimon.games.testing.FlowTestDriver
import com.crowleysimon.games.testing.MainComposeRule
import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runners.model.Statement

/** Activity owner: same v2 rule and the existing timestamp-preserving FlowTestDriver. */
class GamesAppRobot(
    internal val composeRule: MainComposeRule = createAndroidComposeRule<MainActivity>(),
    keyReleaseDelayMillis: Long = 10L,
) : TestRule {
    val driver = FlowTestDriver(composeRule, keyReleaseDelayMillis)

    override fun apply(base: Statement, description: Description): Statement =
        composeRule.apply(base, description)

    val activity: MainActivity get() = driver.activity

    fun recreateActivity() {
        composeRule.activityRule.scenario.recreate()
    }

    fun waitForIdle() = composeRule.waitForIdle()

    fun onActivity(action: (MainActivity) -> Unit) {
        composeRule.activityRule.scenario.onActivity(action)
    }


    inline fun <reified T : ViewModel> viewModel(): T {
        val host = activity
        return ViewModelProvider(host, host.defaultViewModelProviderFactory)[T::class.java]
    }
}
