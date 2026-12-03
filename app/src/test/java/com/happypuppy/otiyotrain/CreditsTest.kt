package com.happypuppy.otiyotrain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

class CreditsTest {
    @Test
    fun aboutScreenShowsEveryBundledLicense() {
        val bundled = File("src/main/assets/licenses").list().orEmpty().toSet()
        assertEquals(bundled, Credits.LICENSE_FILES.toSet())
    }
}
