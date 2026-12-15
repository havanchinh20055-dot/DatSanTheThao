package vn.edu.hau.datsan.ui.player;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.tabs.TabLayout;

import java.time.LocalDateTime;
import java.util.List;

import vn.edu.hau.datsan.R;
import vn.edu.hau.datsan.data.model.BookingDetails;
import vn.edu.hau.datsan.data.model.Role;
import vn.edu.hau.datsan.ui.common.EdgeInsets;
import vn.edu.hau.datsan.ui.common.EmptyStateView;
import vn.edu.hau.datsan.util.DateText;
import vn.edu.hau.datsan.util.ServiceLocator;
import vn.edu.hau.datsan.util.SessionManager;

/** Lịch đặt của tôi: 3 tab Sắp tới / Đã qua / Đã hủy, hiển thị dạng vé. */
public class MyBookingsFragment extends Fragment implements TicketAdapter.Listener {
    private static final long REFRESH_MS = 60_000;
    private static final String STATE_TAB = "tab";

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            reload();
            handler.postDelayed(this, REFRESH_MS);
        }
    };

    private TabLayout tabs;
    private TicketAdapter adapter;
    private EmptyStateView empty;
    private RecyclerView list;
    private long userId;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle state) {
        return inflater.inflate(R.layout.fragment_my_bookings, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle state) {
        userId = new SessionManager(requireContext()).userId();
        EdgeInsets.padSystemBars(v.findViewById(R.id.header), true, false);
        tabs = v.findViewById(R.id.tabs);
        empty = v.findViewById(R.id.empty);
        list = v.findViewById(R.id.list);
        adapter = new TicketAdapter(this);
        list.setLayoutManager(new LinearLayoutManager(requireContext()));
        list.setAdapter(adapter);
        if (state != null) tabs.selectTab(tabs.getTabAt(state.getInt(STATE_TAB)));
        tabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                reload();
                list.scrollToPosition(0);
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
                list.smoothScrollToPosition(0);
            }
        });
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle out) {
        super.onSaveInstanceState(out);
        if (tabs != null) out.putInt(STATE_TAB, tabs.getSelectedTabPosition());
    }

    @Override
    public void onResume() {
        super.onResume();
        if (!isHidden()) startTicking();
    }

    @Override
    public void onPause() {
        super.onPause();
        handler.removeCallbacks(tick);
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        if (hidden) handler.removeCallbacks(tick);
        else if (getView() != null) startTicking();
    }

    private void startTicking() {
        handler.removeCallbacks(tick);
        tick.run();
    }

    /** Chuyển về tab Sắp tới (sau khi đặt sân xong). */
    public void showUpcoming() {
        if (tabs != null && tabs.getSelectedTabPosition() != 0) tabs.selectTab(tabs.getTabAt(0));
        else if (getView() != null) reload();
    }

    private void reload() {
        if (adapter == null) return;
        LocalDateTime now = LocalDateTime.now();
        BookingTabs t = BookingTabs.split(ServiceLocator.bookings().forUser(userId), now);
        int pos = tabs.getSelectedTabPosition();
        List<BookingDetails> shown = pos == 1 ? t.past : pos == 2 ? t.cancelled : t.upcoming;
        adapter.submit(shown, now);
        if (pos == 1) {
            empty.set(R.drawable.ic_check_circle, R.string.empty_past_title, R.string.empty_past_msg);
            empty.setAction(0, null);
        } else if (pos == 2) {
            empty.set(R.drawable.ic_close, R.string.empty_cancelled_title, R.string.empty_cancelled_msg);
            empty.setAction(0, null);
        } else {
            empty.set(R.drawable.ic_calendar, R.string.empty_upcoming_title, R.string.empty_upcoming_msg);
            empty.setAction(R.string.empty_upcoming_action, x -> {
                if (getActivity() instanceof PlayerMainActivity) {
                    ((PlayerMainActivity) getActivity()).selectTab(R.id.nav_home);
                }
            });
        }
        empty.reveal(shown.isEmpty());
    }

    // --- TicketAdapter.Listener ---

    @Override
    public void onOpenCourt(BookingDetails d) {
        CourtDetailActivity.start(requireContext(), d.booking.courtId);
    }

    @Override
    public void onCancel(BookingDetails d) {
        String courtName = d.court == null ? "" : d.court.name;
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.cancel_title)
                .setMessage(getString(R.string.cancel_msg, courtName,
                        DateText.full(d.booking.date), DateText.hourRange(d.booking.startHour, d.booking.endHour)))
                .setNegativeButton(R.string.keep, null)
                .setPositiveButton(R.string.cancel_confirm, (dlg, which) -> {
                    boolean ok = ServiceLocator.bookings().cancel(d.booking.id, Role.PLAYER, LocalDateTime.now());
                    reload();
                    snack(ok ? R.string.cancel_done : R.string.cancel_too_late);
                })
                .show();
    }

    @Override
    public void onScan(BookingDetails d) {
        if (getActivity() instanceof PlayerMainActivity) ((PlayerMainActivity) getActivity()).openScanner();
    }

    private void snack(int res) {
        Snackbar.make(requireView(), res, Snackbar.LENGTH_LONG)
                .setAnchorView(requireActivity().findViewById(R.id.scanFab)).show();
    }
}
