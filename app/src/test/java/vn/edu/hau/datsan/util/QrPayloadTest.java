package vn.edu.hau.datsan.util;

import static org.junit.Assert.*;

import org.junit.Test;

public class QrPayloadTest {

    @Test
    public void encodeUsesFixedFormat() {
        assertEquals("DATSAN|COURT|7|ab12", QrPayload.encode(7, "ab12"));
    }

    @Test
    public void parseReadsIdAndToken() {
        QrPayload p = QrPayload.parse("DATSAN|COURT|7|ab12");
        assertNotNull(p);
        assertEquals(7, p.courtId);
        assertEquals("ab12", p.token);
    }

    @Test
    public void parseRejectsGarbage() {
        assertNull(QrPayload.parse("hello"));
        assertNull(QrPayload.parse("DATSAN|COURT|x|ab"));
        assertNull(QrPayload.parse("DATSAN|COURT|7|"));
        assertNull(QrPayload.parse("OTHER|COURT|7|ab"));
        assertNull(QrPayload.parse(null));
    }
}
