package vn.edu.hau.sporthub.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class CourtQrTest {
    @Test
    public void encodeUsesPlanFormat() {
        assertEquals("SPORTHUB:COURT:abc", CourtQr.encode("abc"));
    }

    @Test
    public void parseReadsBackEncodedId() {
        assertEquals("abc", CourtQr.parse(CourtQr.encode("abc")));
        assertEquals("abc", CourtQr.parse("  SPORTHUB:COURT:abc\n"));
    }

    @Test
    public void parseRejectsForeignOrBrokenCodes() {
        assertNull(CourtQr.parse(null));
        assertNull(CourtQr.parse(""));
        assertNull(CourtQr.parse("SPORTHUB:COURT:"));
        assertNull(CourtQr.parse("DATSAN|COURT|1|x"));
        assertNull(CourtQr.parse("https://example.com"));
        assertNull(CourtQr.parse("SPORTHUB:COURT:a b"));
        assertNull(CourtQr.parse("SPORTHUB:COURT:a/b"));
    }
}
