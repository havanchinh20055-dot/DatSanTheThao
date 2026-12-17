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
        assertNull(CourtQr.parse("OTHERAPP|COURT|1|x"));
        assertNull(CourtQr.parse("https://example.com"));
        assertNull(CourtQr.parse("SPORTHUB:COURT:a b"));
        assertNull(CourtQr.parse("SPORTHUB:COURT:a/b"));
    }

    @Test
    public void parseRejectsIdsFirestoreCannotStore() {
        assertNull(CourtQr.parse("SPORTHUB:COURT:."));
        assertNull(CourtQr.parse("SPORTHUB:COURT:.."));
        assertNull(CourtQr.parse("SPORTHUB:COURT:__x__"));
        StringBuilder longId = new StringBuilder();
        for (int i = 0; i < 1501; i++) {
            longId.append('a');
        }
        assertNull(CourtQr.parse("SPORTHUB:COURT:" + longId));
        assertEquals("_a_", CourtQr.parse("SPORTHUB:COURT:_a_"));
    }
}
