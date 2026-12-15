package vn.edu.hau.datsan;

import android.os.Bundle;
import android.util.Log;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import java.time.LocalDate;
import java.time.LocalDateTime;

import vn.edu.hau.datsan.data.model.User;
import vn.edu.hau.datsan.stats.StatsPeriod;
import vn.edu.hau.datsan.util.ServiceLocator;

/** Màn tạm để kiểm tra theme và CSDL; sẽ được thay bằng Splash ở Task 4. */
public class MainActivity extends AppCompatActivity {
    private static final String TAG = "DatSanCheck";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        new Thread(() -> {
            ServiceLocator.warmUp(this);
            User owner = ServiceLocator.users().login("0900000001", "123456");
            LocalDate today = LocalDate.now();
            Log.i(TAG, "courts for player = " + ServiceLocator.courts().listForPlayer().size());
            Log.i(TAG, "owner login = " + (owner == null ? "null" : owner.fullName + " " + owner.role));
            if (owner != null) {
                Log.i(TAG, "revenue month = " + ServiceLocator.stats().revenue(owner.id,
                        StatsPeriod.current(StatsPeriod.Kind.MONTH, today)));
                Log.i(TAG, "occupancy week = " + ServiceLocator.stats().occupancy(owner.id,
                        StatsPeriod.current(StatsPeriod.Kind.WEEK, today)));
                Log.i(TAG, "absence month = " + ServiceLocator.stats().absenceRate(owner.id,
                        StatsPeriod.current(StatsPeriod.Kind.MONTH, today), LocalDateTime.now()));
                Log.i(TAG, "today bookings = " + ServiceLocator.stats().today(owner.id, LocalDateTime.now()).bookingCount);
            }
            Log.i(TAG, "wrong password login = " + ServiceLocator.users().login("0900000001", "000000"));
        }).start();
    }
}
