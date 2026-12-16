package vn.edu.hau.sporthub.ui.auth;

import static org.junit.Assert.assertEquals;

import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.firestore.FirebaseFirestoreException.Code;

import org.junit.Test;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.data.repository.BookingNotCancellableException;
import vn.edu.hau.sporthub.data.repository.CourtUnavailableException;
import vn.edu.hau.sporthub.data.repository.NetworkTimeoutException;
import vn.edu.hau.sporthub.data.repository.SlotTakenException;

public class AuthErrorsTest {
    @Test
    public void mapsKnownCodes() {
        assertEquals(R.string.err_wrong_credentials, AuthErrors.messageForCode("ERROR_INVALID_CREDENTIAL"));
        assertEquals(R.string.err_wrong_credentials, AuthErrors.messageForCode("ERROR_WRONG_PASSWORD"));
        assertEquals(R.string.err_email_in_use, AuthErrors.messageForCode("ERROR_EMAIL_ALREADY_IN_USE"));
        assertEquals(R.string.err_generic, AuthErrors.messageForCode("SOMETHING_NEW"));
        assertEquals(R.string.err_generic, AuthErrors.messageForCode(null));
    }

    @Test
    public void networkErrorMapsToNoConnection() {
        assertEquals(R.string.err_no_network, AuthErrors.messageFor(new FirebaseNetworkException("offline")));
    }

    @Test
    public void firestoreUnavailableMapsToNoConnection() {
        assertEquals(R.string.err_no_network, AuthErrors.messageForFirestoreCode(Code.UNAVAILABLE));
        assertEquals(R.string.err_generic, AuthErrors.messageForFirestoreCode(Code.PERMISSION_DENIED));
    }

    @Test
    public void writeTimeoutMapsToNoConnection() {
        assertEquals(R.string.err_no_network, AuthErrors.messageFor(new NetworkTimeoutException()));
    }

    @Test
    public void bookingErrorsFoundThroughCauses() {
        assertEquals(R.string.err_slot_taken, AuthErrors.messageFor(new RuntimeException(new SlotTakenException())));
        assertEquals(R.string.err_court_unavailable, AuthErrors.messageFor(new CourtUnavailableException()));
        assertEquals(R.string.err_cannot_cancel, AuthErrors.messageFor(new BookingNotCancellableException()));
    }
}
