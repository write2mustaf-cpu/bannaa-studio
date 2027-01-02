package ai.m3ecanvas

import ai.m3ecanvas.core.Kind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The sign-in block is a real part: it is named, it round-trips through its key, and it is in the list. */
class SignInPartTest {

    @Test
    fun theSignInKeyResolvesToTheSignInKind() {
        assertEquals(Kind.SignIn, Kind.fromKey("signIn"))
    }

    @Test
    fun thePartAppearsOnceInTheDesignerList() {
        val specNames = Kind.entries.map { it.specName }
        assertEquals("signIn appears more than once: $specNames", 1, specNames.count { it == "signIn" })
        assertTrue("the designer has no sign-in part at all", specNames.contains("signIn"))
    }

    @Test
    fun theKnownPartsAreStillThere() {
        listOf("button", "chip", "card", "tabs", "textField", "text").forEach { key ->
            assertTrue("$key disappeared from the parts list", Kind.fromKey(key) != null)
        }
    }
}
