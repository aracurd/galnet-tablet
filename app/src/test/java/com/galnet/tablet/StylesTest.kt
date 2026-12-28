package com.galnet.tablet

import org.junit.Assert.assertEquals
import org.junit.Test

class StylesTest {
    @Test fun replacesOnlyTheUnit() = assertEquals(
        "#dvh{height:100vh;width:max(20rem,(100vh - 20rem)*1.12);font-size:8.5vh;margin:1vh 2dvw}",
        withoutDvh("#dvh{height:100dvh;width:max(20rem,(100dvh - 20rem)*1.12);font-size:8.5dvh;margin:1vh 2dvw}"))
}
