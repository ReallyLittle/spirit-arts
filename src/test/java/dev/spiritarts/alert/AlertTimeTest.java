package dev.spiritarts.alert;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AlertTimeTest {
    @Test
    void dawnIsSixAm() { assertEquals("6:00 A.M.", AlertTime.format(0)); }

    @Test
    void noonIsTwelvePm() { assertEquals("12:00 P.M.", AlertTime.format(6000)); }

    @Test
    void midnightIsTwelveAm() { assertEquals("12:00 A.M.", AlertTime.format(18000)); }

    @Test
    void eveningMinutes() { assertEquals("8:31 P.M.", AlertTime.format(14517)); }

    @Test
    void laterDaysWrap() { assertEquals("6:00 A.M.", AlertTime.format(24000 * 5)); }
}
