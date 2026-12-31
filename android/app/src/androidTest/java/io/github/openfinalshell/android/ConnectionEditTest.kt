package io.github.openfinalshell.android

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ConnectionEditTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun waitForTag(tag: String) {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun scrollToText(text: String) {
        composeRule.onNodeWithTag("connections-list").performScrollToNode(hasText(text))
        composeRule.waitForIdle()
    }

    private fun scrollToTag(tag: String) {
        composeRule.onNodeWithTag("connections-list").performScrollToNode(hasTestTag(tag))
        composeRule.waitForIdle()
    }

    private fun scrollToDescription(description: String) {
        composeRule.onNodeWithTag("connections-list").performScrollToNode(hasContentDescription(description))
        composeRule.waitForIdle()
    }

    private fun waitForScrollableText(text: String) {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            runCatching { scrollToText(text) }.isSuccess
        }
    }

    @Test
    fun editsExistingSshConnectionInPlaceAndAllowsCancel() {
        val activity = composeRule.activity
        val editLabel = activity.getString(R.string.action_edit)
        val suffix = System.currentTimeMillis().toString()
        val originalName = "ssh-edit-$suffix"
        val updatedName = "ssh-updated-$suffix"

        if (runCatching { scrollToTag("connection-name") }.isFailure) {
            scrollToText(activity.getString(R.string.action_add_connection))
            composeRule.onAllNodesWithText(activity.getString(R.string.action_add_connection)).onFirst().performClick()
        }
        waitForTag("connection-name")
        scrollToTag("connection-name")
        composeRule.onNodeWithTag("connection-name").performTextInput(originalName)
        scrollToTag("connection-host")
        composeRule.onNodeWithTag("connection-host").performTextInput("before.example")
        scrollToTag("connection-username")
        composeRule.onNodeWithTag("connection-username").performTextInput("alice")
        scrollToTag("connection-password")
        composeRule.onNodeWithTag("connection-password").performTextInput("secret")
        scrollToTag("connection-save")
        composeRule.onNodeWithTag("connection-save").performClick()
        waitForScrollableText(originalName)

        scrollToDescription("$editLabel $originalName")
        composeRule.onNodeWithContentDescription("$editLabel $originalName").performClick()
        waitForTag("connection-name")
        scrollToText(activity.getString(R.string.edit_connection_title))
        composeRule.onNodeWithText(activity.getString(R.string.edit_connection_title)).assertIsDisplayed()
        scrollToTag("connection-name")
        composeRule.onNodeWithTag("connection-name").assertTextContains(originalName)
        scrollToTag("connection-host")
        composeRule.onNodeWithTag("connection-host").assertTextContains("before.example")
        scrollToTag("connection-port")
        composeRule.onNodeWithTag("connection-port").assertTextContains("22")
        scrollToTag("connection-username")
        composeRule.onNodeWithTag("connection-username").assertTextContains("alice")
        scrollToTag("connection-password")
        val editPassword = composeRule.onNodeWithTag("connection-password")
            .fetchSemanticsNode().config[SemanticsProperties.EditableText].text
        assertEquals("", editPassword)

        scrollToTag("connection-name")
        composeRule.onNodeWithTag("connection-name").performTextClearance()
        composeRule.onNodeWithTag("connection-name").performTextInput(updatedName)
        scrollToTag("connection-host")
        composeRule.onNodeWithTag("connection-host").performTextClearance()
        composeRule.onNodeWithTag("connection-host").performTextInput("after.example")
        scrollToTag("connection-save")
        composeRule.onNodeWithTag("connection-save").performClick()
        waitForScrollableText("alice@after.example:22")
        scrollToDescription("$editLabel $updatedName")
        composeRule.onNodeWithContentDescription("$editLabel $updatedName").assertIsDisplayed()

        composeRule.onNodeWithContentDescription("$editLabel $updatedName").performClick()
        waitForTag("connection-host")
        scrollToTag("connection-host")
        composeRule.onNodeWithTag("connection-host").performTextClearance()
        composeRule.onNodeWithTag("connection-host").performTextInput("cancelled.example")
        scrollToTag("connection-edit-cancel")
        composeRule.onNodeWithTag("connection-edit-cancel").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("connection-host").fetchSemanticsNodes().isEmpty()
        }
        scrollToText("alice@after.example:22")
        composeRule.onNodeWithText("alice@after.example:22").assertIsDisplayed()
    }

    @Test
    fun editsExistingLocalSessionInPlace() {
        val activity = composeRule.activity
        val editLabel = activity.getString(R.string.action_edit)
        val suffix = System.currentTimeMillis().toString()
        val originalName = "local-edit-$suffix"
        val updatedName = "local-updated-$suffix"
        val addLocalLabel = activity.getString(R.string.action_add_local_session)

        scrollToText(addLocalLabel)
        composeRule.onAllNodesWithText(addLocalLabel).onFirst().performClick()
        waitForTag("local-name")
        scrollToTag("local-name")
        composeRule.onNodeWithTag("local-name").performTextInput(originalName)
        scrollToTag("local-start-directory")
        composeRule.onNodeWithTag("local-start-directory").performTextInput("/sdcard/Download")
        scrollToTag("local-save")
        composeRule.onNodeWithTag("local-save").performClick()
        waitForScrollableText(originalName)

        scrollToDescription("$editLabel $originalName")
        composeRule.onNodeWithContentDescription("$editLabel $originalName").performClick()
        waitForTag("local-name")
        scrollToText(activity.getString(R.string.edit_local_session_title))
        composeRule.onNodeWithText(activity.getString(R.string.edit_local_session_title)).assertIsDisplayed()
        scrollToTag("local-name")
        composeRule.onNodeWithTag("local-name").assertTextContains(originalName)
        scrollToTag("local-start-directory")
        composeRule.onNodeWithTag("local-start-directory").assertTextContains("/sdcard/Download")
        scrollToTag("local-name")
        composeRule.onNodeWithTag("local-name").performTextClearance()
        composeRule.onNodeWithTag("local-name").performTextInput(updatedName)
        scrollToTag("local-start-directory")
        composeRule.onNodeWithTag("local-start-directory").performTextClearance()
        composeRule.onNodeWithTag("local-start-directory").performTextInput("/sdcard/Documents")
        scrollToTag("local-save")
        composeRule.onNodeWithTag("local-save").performClick()
        waitForScrollableText(updatedName)

        scrollToDescription("$editLabel $updatedName")
        composeRule.onNodeWithContentDescription("$editLabel $updatedName").performClick()
        waitForTag("local-start-directory")
        scrollToTag("local-start-directory")
        composeRule.onNodeWithTag("local-start-directory").assertTextContains("/sdcard/Documents")
        scrollToTag("local-edit-cancel")
        composeRule.onNodeWithTag("local-edit-cancel").performClick()
    }
}
