package io.github.ehabshweiki.repolens.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BarFitTest {
    @Test
    fun aNarrowPhoneLeavesFewerPlacesThanAWideOneAndForwardTakesOne() {
        // 360dp: الرجوع والتبويبات، ثم الرجوع والتقدّم والتبويبات
        assertEquals(4, BarFit.slots(360, fixedButtons = 2))
        assertEquals(3, BarFit.slots(360, fixedButtons = 3))
        assertEquals(5, BarFit.slots(411, fixedButtons = 2))
        // شاشة لوحية: يتسع لكل شيء
        assertEquals(12, BarFit.slots(800, fixedButtons = 3))
        // أضيق ما يكون: يبقى مكان ⋮
        assertEquals(1, BarFit.slots(200, fixedButtons = 3))
    }

    @Test
    fun whatDoesNotFitGoesToTheMenuWhichTakesAPlace() {
        // يتسع: كلها في الشريط ولا ⋮
        assertEquals(3, BarFit.shown(3, slots = 3))
        // لا يتسع: ⋮ يأخذ مكاناً، فيظهر اثنان من خمسة
        assertEquals(2, BarFit.shown(5, slots = 3))
        // مكان واحد: ⋮ وحده
        assertEquals(0, BarFit.shown(4, slots = 1))
        assertEquals(0, BarFit.shown(4, slots = 0))
        // ⋮ موجود على كل حال: يأخذ مكانه ولو اتسع الباقي
        assertEquals(2, BarFit.shown(3, slots = 3, menu = true))
        assertEquals(2, BarFit.shown(2, slots = 4, menu = true))
        assertEquals(0, BarFit.shown(0, slots = 3))
    }

    @Test
    fun theHomeScreenOfANarrowPhoneNeverReachesBack() {
        // الحالة المبلَّغ عنها: الرئيسية بعد الرجوع إليها، الفرز ثم خمسة أزرار، في هاتف 360dp
        val slots = BarFit.slots(360, fixedButtons = 3)
        val reservedForSort = 1
        val shown = BarFit.shown(5, slots - reservedForSort)
        val used = BarFit.EDGES_DP + 3 * BarFit.BUTTON_DP + (reservedForSort + shown + 1) * BarFit.BUTTON_DP
        assertEquals(1, shown)
        assertTrue("the bar takes $used dp", used + BarFit.TITLE_MIN_DP <= 360)
    }
}
