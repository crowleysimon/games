package com.crowleysimon.games.testing.robots.activity

import android.view.View
import android.view.ViewGroup
import androidx.compose.ui.node.RootForTest
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import com.crowleysimon.games.testing.FlowTestDriver
import com.crowleysimon.games.testing.robots.GamesAppRobot
import org.robolectric.shadows.ShadowDialog

/** Non-hardware activity interactions shared internally by the per-screen robots. */
abstract class ActivityScreenRobot(
    protected val app: GamesAppRobot,
) {
    protected val driver: FlowTestDriver get() = app.driver

    protected fun clickActivityText(text: String, substring: Boolean = false) {
        app.onActivity { activity ->
            clickText(activity.findViewById(android.R.id.content), text, substring)
        }
        driver.pump()
    }

    protected fun clickDialogText(text: String, substring: Boolean = false) {
        app.onActivity {
            val dialog = checkNotNull(ShadowDialog.getLatestDialog()) { "Expected a visible dialog for \"$text\"" }
            clickText(checkNotNull(dialog.window).decorView, text, substring)
        }
        driver.pump()
    }

    private fun clickText(rootView: View, text: String, substring: Boolean) {
        val roots = rootView.composeRoots()
        check(roots.isNotEmpty()) { "No Compose root found for \"$text\"" }
        val matches = roots
            .flatMap { it.semanticsOwner.rootSemanticsNode.withDescendants() }
            .filter { node ->
                node.config.getOrNull(SemanticsProperties.Text).orEmpty().any { value ->
                    if (substring) text in value.text else text == value.text
                }
            }
        check(matches.isNotEmpty()) { "No semantic text \"$text\" (substring=$substring)" }

        val clickActions = matches.mapNotNull { match ->
            generateSequence(match) { it.parent }
                .mapNotNull { it.config.getOrNull(SemanticsActions.OnClick)?.action }
                .firstOrNull()
        }
        check(clickActions.size == 1) {
            "Expected one clickable \"$text\" (substring=$substring), found ${clickActions.size}"
        }
        clickActions.single().invoke()
    }

    private fun View.composeRoots(): List<RootForTest> {
        val roots = mutableListOf<RootForTest>()
        fun visit(view: View) {
            if (view is ViewRootForTest) roots += view
            if (view is ViewGroup) {
                for (index in 0 until view.childCount) visit(view.getChildAt(index))
            }
        }
        visit(this)
        return roots
    }

    private fun SemanticsNode.withDescendants(): List<SemanticsNode> =
        listOf(this) + children.flatMap { it.withDescendants() }
}
