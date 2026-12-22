// SPDX-License-Identifier: Apache-2.0

package io.github.endfw.bridgefortic.protocol

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class PhoneActionsTest {

    private var captured: Triple<Long, String, String?>? = null
    private var findActive: Boolean? = null
    private var callAction: String? = null
    private var musicCmd: String? = null

    // PhoneActions is a process-wide singleton — install/reset handlers around each test.
    @Before fun setup() {
        captured = null
        findActive = null
        callAction = null
        musicCmd = null
        PhoneActions.handler = { id, action, reply -> captured = Triple(id, action, reply) }
        PhoneActions.findPhoneHandler = { active -> findActive = active }
        PhoneActions.callHandler = { action -> callAction = action }
        PhoneActions.musicHandler = { cmd -> musicCmd = cmd }
    }

    @After fun teardown() {
        PhoneActions.handler = null
        PhoneActions.findPhoneHandler = null
        PhoneActions.callHandler = null
        PhoneActions.musicHandler = null
    }

    @Test
    fun dismissAllCapturesDismissAllWithZeroId() {
        PhoneActions.dismissAll()
        assertEquals(Triple(0L, "DISMISS_ALL", null), captured)
    }

    @Test
    fun replyCapturesReplyActionWithText() {
        PhoneActions.reply(9L, "hi")
        assertEquals(Triple(9L, "REPLY", "hi"), captured)
    }

    @Test
    fun findPhoneDefaultsToActive() {
        PhoneActions.findPhone()
        assertEquals(true, findActive)
    }

    @Test
    fun findPhoneForwardsInactive() {
        PhoneActions.findPhone(false)
        assertEquals(false, findActive)
    }

    @Test
    fun callForwardsAction() {
        PhoneActions.call(PhoneActions.ACTION_ACCEPT)
        assertEquals("ACCEPT", callAction)
    }

    @Test
    fun musicForwardsCommand() {
        PhoneActions.music(PhoneActions.MUSIC_NEXT)
        assertEquals("next", musicCmd)
    }
}
