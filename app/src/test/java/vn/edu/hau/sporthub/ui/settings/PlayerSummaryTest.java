package vn.edu.hau.sporthub.ui.settings;

import static org.junit.Assert.assertEquals;
import static vn.edu.hau.sporthub.TestBookings.D;
import static vn.edu.hau.sporthub.TestBookings.NOW;

import java.util.Arrays;
import java.util.Collections;

import org.junit.Test;

import vn.edu.hau.sporthub.TestBookings;

public class PlayerSummaryTest {
    @Test
    public void countsUpcomingAndPlayedHours() {
        PlayerSummary s = PlayerSummary.of(Arrays.asList(
                TestBookings.booking(D.plusDays(1), 420, 480, "BOOKED"),       // sắp tới
                TestBookings.booking(D, 1080, 1140, "BOOKED"),                 // sắp tới (chưa bắt đầu)
                TestBookings.booking(D.minusDays(1), 420, 540, "CHECKED_IN"),  // 2 giờ
                TestBookings.booking(D.minusDays(2), 420, 480, "CHECKED_IN"),  // 1 giờ
                TestBookings.booking(D.minusDays(3), 420, 480, "BOOKED"),      // bỏ lỡ: không tính
                TestBookings.booking(D.plusDays(2), 420, 480, "CANCELLED")), NOW);
        assertEquals(2, s.upcoming);
        assertEquals(2, s.checkedIn);
        assertEquals(180, s.playedMinutes);
        assertEquals("3", s.hoursText(','));
    }

    @Test
    public void hoursTextShowsOneDecimal() {
        PlayerSummary s = PlayerSummary.of(Collections.singletonList(
                TestBookings.booking(D.minusDays(1), 420, 510, "CHECKED_IN")), NOW);
        assertEquals("1,5", s.hoursText(','));
        assertEquals("1.5", s.hoursText('.'));
    }

    @Test
    public void emptyListIsAllZero() {
        PlayerSummary s = PlayerSummary.of(Collections.emptyList(), NOW);
        assertEquals(0, s.upcoming);
        assertEquals("0", s.hoursText(','));
    }
}
