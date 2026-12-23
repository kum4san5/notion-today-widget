package com.notionwidget.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WebUrlTest {
    @Test
    fun keepsWebLinks() {
        assertEquals("https://example.com/a", webUrlOrNull(" https://example.com/a "))
        assertEquals("http://example.com", webUrlOrNull("http://example.com"))
    }

    @Test
    fun dropsEverythingElse() {
        assertNull(webUrlOrNull(null))
        assertNull(webUrlOrNull(""))
        assertNull(webUrlOrNull("intent://example.com#Intent;end"))
        assertNull(webUrlOrNull("example.com"))
    }
}
