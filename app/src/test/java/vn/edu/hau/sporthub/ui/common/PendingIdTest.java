package vn.edu.hau.sporthub.ui.common;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

public class PendingIdTest {
    @Test
    public void retryAfterTimeoutReusesTheSameId() {
        AtomicInteger calls = new AtomicInteger();
        Supplier<String> newId = () -> "id" + calls.incrementAndGet();
        PendingId pending = new PendingId();

        String first = pending.get(newId);
        String retry = pending.get(newId);

        assertEquals("id1", first);
        assertEquals(first, retry); // lần ghi đầu vẫn trong hàng đợi: ghi lại cùng tài liệu, không tạo sân thứ hai
        assertEquals(1, calls.get());
    }
}
