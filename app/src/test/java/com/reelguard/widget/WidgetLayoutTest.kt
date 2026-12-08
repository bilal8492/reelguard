package com.reelguard.widget

import io.kotest.matchers.ints.shouldBeInRange
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class WidgetLayoutTest {
    @Test
    fun `the ring shrinks so four apps fit in a Samsung 2x2 widget`() {
        val ring = WidgetLayout.tallRing(height = 233f, apps = 4, fontScale = 0.8f)

        ring shouldBeInRange 56..80
        (ring + WidgetLayout.listHeight(4, 0.8f) <= 233f) shouldBe true
    }

    @Test
    fun `with two apps the ring stays full size`() {
        WidgetLayout.tallRing(height = 233f, apps = 2, fontScale = 1f) shouldBe 104
    }

    @Test
    fun `the ring never gets smaller than readable`() {
        WidgetLayout.tallRing(height = 200f, apps = 4, fontScale = 1.5f) shouldBe 56
    }
}
