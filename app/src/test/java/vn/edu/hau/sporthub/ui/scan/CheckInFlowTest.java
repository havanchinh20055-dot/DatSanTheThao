package vn.edu.hau.sporthub.ui.scan;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static vn.edu.hau.sporthub.TestBookings.D;
import static vn.edu.hau.sporthub.TestBookings.NOW;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.junit.Test;

import vn.edu.hau.sporthub.TestBookings;
import vn.edu.hau.sporthub.data.model.Booking;
import vn.edu.hau.sporthub.data.repository.NetworkTimeoutException;
import vn.edu.hau.sporthub.data.repository.ResultCallback;
import vn.edu.hau.sporthub.data.repository.TimeoutCallback;
import vn.edu.hau.sporthub.util.CheckInCode;

public class CheckInFlowTest {
    /** Các bước giả: giữ callback lại để test tự quyết định lúc nào trả lời. */
    private static final class FakeSteps implements CheckInFlow.Steps {
        ResultCallback<Boolean> court;
        ResultCallback<List<Booking>> all;
        final List<String> checkedIn = new ArrayList<>();

        @Override
        public void courtExists(String courtId, ResultCallback<Boolean> cb) {
            court = cb;
        }

        @Override
        public void allMine(ResultCallback<List<Booking>> cb) {
            all = cb;
        }

        @Override
        public void checkIn(String bookingId, ResultCallback<Void> cb) {
            checkedIn.add(bookingId);
            cb.onSuccess(null);
        }
    }

    private final List<Object> out = new ArrayList<>();
    private final TimeoutCallback<CheckInResolver.Result> done =
            new TimeoutCallback<>(ResultCallback.of(out::add, out::add));

    private static List<Booking> validAtC1() {
        Booking b = TestBookings.booking(D, 1020, 1080, "BOOKED");
        b.courtId = "c1";
        return Collections.singletonList(b);
    }

    @Test
    public void successWritesCheckInOnce() {
        FakeSteps steps = new FakeSteps();
        CheckInFlow.run("SPORTHUB:COURT:c1", steps, () -> NOW, done);
        steps.court.onSuccess(true);
        steps.all.onSuccess(validAtC1());
        assertEquals(Collections.singletonList(validAtC1().get(0).id), steps.checkedIn);
        assertEquals(CheckInResolver.Kind.SUCCESS, ((CheckInResolver.Result) out.get(0)).kind);
    }

    @Test
    public void foreignCodeIsInvalidWithoutReading() {
        FakeSteps steps = new FakeSteps();
        CheckInFlow.run("https://example.com", steps, () -> NOW, done);
        assertEquals(null, steps.court);
        assertEquals(CheckInResolver.Kind.INVALID, ((CheckInResolver.Result) out.get(0)).kind);
    }

    @Test
    public void oneDeadlineCoversReadsAndNoWriteAfterIt() {
        FakeSteps steps = new FakeSteps();
        CheckInFlow.run("SPORTHUB:COURT:c1", steps, () -> NOW, done);
        steps.court.onSuccess(true);
        done.timeOut(); // đọc lượt đặt còn treo khi hết 15 giây của cả luồng
        steps.all.onSuccess(validAtC1());
        assertEquals(1, out.size());
        assertTrue(out.get(0) instanceof NetworkTimeoutException);
        assertTrue(steps.checkedIn.isEmpty());
    }

    @Test
    public void codeChecksInTheMatchingBooking() {
        FakeSteps steps = new FakeSteps();
        Booking b = validAtC1().get(0);
        CheckInFlow.runCode(CheckInCode.display(b.id), steps, () -> NOW, done);
        steps.all.onSuccess(validAtC1());
        assertEquals(Collections.singletonList(b.id), steps.checkedIn);
        assertEquals(CheckInResolver.Kind.SUCCESS, ((CheckInResolver.Result) out.get(0)).kind);
    }

    @Test
    public void malformedCodeIsRejectedWithoutReading() {
        FakeSteps steps = new FakeSteps();
        CheckInFlow.runCode("12", steps, () -> NOW, done);
        assertEquals(null, steps.all);
        assertEquals(CheckInResolver.Kind.WRONG_CODE, ((CheckInResolver.Result) out.get(0)).kind);
    }

    @Test
    public void codeOfAnotherDayIsTooEarlyAndWritesNothing() {
        FakeSteps steps = new FakeSteps();
        Booking later = TestBookings.booking(D.plusDays(3), 1020, 1080, "BOOKED");
        CheckInFlow.runCode(CheckInCode.of(later.id), steps, () -> NOW, done);
        steps.all.onSuccess(Collections.singletonList(later));
        assertTrue(steps.checkedIn.isEmpty());
        assertEquals(CheckInResolver.Kind.TOO_EARLY, ((CheckInResolver.Result) out.get(0)).kind);
    }
}
