package vn.edu.hau.sporthub.data.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

public class TimeoutCallbackTest {
    private final List<Object> results = new ArrayList<>();
    private final ResultCallback<String> target = ResultCallback.of(results::add, results::add);

    @Test
    public void timeoutFiresWhenNoResult_andLateResultIsIgnored() {
        TimeoutCallback<String> cb = new TimeoutCallback<>(target);
        cb.timeOut();
        cb.onSuccess("late");
        assertEquals(1, results.size());
        assertTrue(results.get(0) instanceof NetworkTimeoutException);
    }

    @Test
    public void resultBeforeTimeoutWins_andTimeoutIsIgnored() {
        TimeoutCallback<String> cb = new TimeoutCallback<>(target);
        cb.onSuccess("ok");
        cb.timeOut();
        assertEquals(1, results.size());
        assertEquals("ok", results.get(0));
    }
}
