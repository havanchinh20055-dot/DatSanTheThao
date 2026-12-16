package vn.edu.hau.sporthub.data.repository;

/** Máy chủ không trả lời trong thời gian chờ (thường do mất mạng). */
public class NetworkTimeoutException extends Exception {
    public NetworkTimeoutException() {
        super("Firebase did not answer in time");
    }
}
