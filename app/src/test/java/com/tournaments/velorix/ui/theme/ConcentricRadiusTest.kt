package com.tournaments.velorix.ui.theme

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class ConcentricRadiusTest {

    @Test
    fun piecewiseCurve_matchesReferenceValuesForR12() {
        val outer = 12.dp
        val desired = 12.dp

        assertEquals(12f, concentricRadius(outer, padding = 0.dp, desiredRadius = desired).value, 0.001f)
        assertEquals(8f, concentricRadius(outer, padding = 4.dp, desiredRadius = desired).value, 0.001f)
        assertEquals(7f, concentricRadius(outer, padding = 5.dp, desiredRadius = desired).value, 0.001f)
        assertEquals(6f, concentricRadius(outer, padding = 6.dp, desiredRadius = desired).value, 0.001f)
        assertEquals(6f, concentricRadius(outer, padding = 12.dp, desiredRadius = desired).value, 0.001f)
        assertEquals(9f, concentricRadius(outer, padding = 18.dp, desiredRadius = desired).value, 0.001f)
        assertEquals(11.5f, concentricRadius(outer, padding = 23.dp, desiredRadius = desired).value, 0.001f)
        assertEquals(12f, concentricRadius(outer, padding = 24.dp, desiredRadius = desired).value, 0.001f)
    }

    @Test
    fun borderWidthPlusPadding_isAdditive() {
        val withBorder = concentricRadius(outerRadius = 12.dp, padding = 3.dp, borderWidth = 1.dp, desiredRadius = 12.dp)
        val withoutBorder = concentricRadius(outerRadius = 12.dp, padding = 4.dp, borderWidth = 0.dp, desiredRadius = 12.dp)
        assertEquals(withoutBorder.value, withBorder.value, 0.001f)
        assertEquals(8f, withBorder.value, 0.001f)
    }

    @Test
    fun modalContainer_andEdgeCases_staySafe() {
        val modal = ConcentricContainer(outerRadius = 28.dp, borderWidth = 1.dp)
        // d = 19dp sits in floor zone (14 < 19 <= 28) -> 14dp
        assertEquals(14f, modal.radius(padding = 18.dp, desiredRadius = 16.dp).value, 0.001f)

        // Zero and negative inputs stay clamped cleanly
        assertEquals(0f, concentricRadius(outerRadius = 0.dp, padding = 10.dp).value, 0.001f)
        assertEquals(0f, concentricRadius(outerRadius = (-5).dp, padding = 4.dp).value, 0.001f)
        assertEquals(12f, concentricRadius(outerRadius = 12.dp, padding = (-3).dp, borderWidth = 0.dp).value, 0.001f)

        // Recovery zone interpolates back toward desiredRadius (distinct from outerRadius)
        assertEquals(
            8f,
            concentricRadius(outerRadius = 12.dp, padding = 18.dp, desiredRadius = 10.dp).value,
            0.001f
        )
        assertEquals(
            10f,
            concentricRadius(outerRadius = 12.dp, padding = 24.dp, desiredRadius = 10.dp).value,
            0.001f
        )
    }
}
