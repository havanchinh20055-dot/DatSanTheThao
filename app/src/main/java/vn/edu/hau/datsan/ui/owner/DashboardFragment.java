package vn.edu.hau.datsan.ui.owner;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.snackbar.Snackbar;

import java.time.LocalDateTime;

import vn.edu.hau.datsan.R;
import vn.edu.hau.datsan.data.model.Booking;
import vn.edu.hau.datsan.data.model.BookingDetails;
import vn.edu.hau.datsan.data.model.TodaySummary;
import vn.edu.hau.datsan.data.model.User;
import vn.edu.hau.datsan.stats.StatsFormat;
import vn.edu.hau.datsan.stats.StatsPeriod;
import vn.edu.hau.datsan.ui.common.AccountFragment;
import vn.edu.hau.datsan.ui.common.EdgeInsets;
import vn.edu.hau.datsan.util.DateText;
import vn.edu.hau.datsan.util.MoneyFormat;
import vn.edu.hau.datsan.util.ServiceLocator;
import vn.edu.hau.datsan.util.SessionManager;

/** Tổng quan của chủ sân: doanh thu hôm nay (so với cùng thứ tuần trước), số lượt, các lượt sắp diễn ra. */
public class DashboardFragment extends Fragment {
    private long ownerId;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle state) {
        return inflater.inflate(R.layout.fragment_dashboard, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle state) {
        ownerId = new SessionManager(requireContext()).userId();
        // Đệm ở chính view cuộn để nội dung bị cắt dưới thanh trạng thái, không chạy đè lên đồng hồ.
        EdgeInsets.padSystemBars(v, true, false);
        v.findViewById(R.id.seeSchedule).setOnClickListener(x -> openTab(R.id.nav_schedule));
        TextView avatar = v.findViewById(R.id.avatar);
        avatar.setContentDescription(getString(R.string.nav_account));
        avatar.setOnClickListener(x -> openTab(R.id.nav_account));
        getChildFragmentManager().setFragmentResultListener(BookingDetailSheet.REQUEST, getViewLifecycleOwner(),
                (key, result) -> {
                    reload();
                    String msg = result.getString(BookingDetailSheet.KEY_MESSAGE);
                    if (msg != null) {
                        Snackbar.make(requireView(), msg, Snackbar.LENGTH_LONG)
                                .setAnchorView(requireActivity().findViewById(R.id.bottomNav)).show();
                    }
                });
    }

    private void openTab(int id) {
        if (getActivity() instanceof OwnerMainActivity) ((OwnerMainActivity) getActivity()).selectTab(id);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (!isHidden()) reload();
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        if (!hidden && getView() != null) reload();
    }

    private void reload() {
        View v = requireView();
        LocalDateTime now = LocalDateTime.now();
        bindGreeting(v, now);

        TodaySummary s = ServiceLocator.stats().today(ownerId, now);
        String money = MoneyFormat.full(s.revenue);
        String pct = StatsFormat.percent(StatsPeriod.percentChange(s.revenue, s.revenueLastWeekSameDay));
        String caption = StatsFormat.vsLastWeekDay(now.toLocalDate());
        ((TextView) v.findViewById(R.id.revenue)).setText(money);
        ((TextView) v.findViewById(R.id.delta)).setText(pct);
        ((TextView) v.findViewById(R.id.deltaCaption)).setText(caption);
        v.findViewById(R.id.revenueBox).setContentDescription(getString(R.string.dash_revenue_desc, money, pct, caption));

        ((TextView) v.findViewById(R.id.count)).setText(String.valueOf(s.bookingCount));
        v.findViewById(R.id.countBox).setContentDescription(getString(R.string.dash_count_desc, s.bookingCount));
        ((TextView) v.findViewById(R.id.arrived)).setText(s.checkedIn + "/" + s.dueCount);
        LinearProgressIndicator bar = v.findViewById(R.id.arrivedBar);
        bar.setMax(Math.max(1, s.dueCount));
        bar.setProgressCompat(s.checkedIn, true);
        v.findViewById(R.id.arrivedBox).setContentDescription(
                getString(R.string.dash_arrived_desc, s.checkedIn, s.dueCount));

        bindUpcoming(v.findViewById(R.id.upcoming), s, now);
    }

    private void bindGreeting(View v, LocalDateTime now) {
        ((TextView) v.findViewById(R.id.date)).setText(DateText.full(now.toLocalDate()));
        User u = ServiceLocator.users().findById(ownerId);
        String name = u == null ? "" : u.shortName();
        int h = now.getHour();
        int greet = h < 11 ? R.string.dash_greet_morning
                : h < 13 ? R.string.dash_greet_noon
                : h < 18 ? R.string.dash_greet_afternoon
                : R.string.dash_greet_evening;
        ((TextView) v.findViewById(R.id.greeting)).setText(getString(greet, name));
        if (u != null) ((TextView) v.findViewById(R.id.avatar)).setText(AccountFragment.initial(u));
    }

    private void bindUpcoming(LinearLayout box, TodaySummary s, LocalDateTime now) {
        box.removeAllViews();
        LayoutInflater inf = LayoutInflater.from(requireContext());
        if (s.upcoming == null || s.upcoming.isEmpty()) {
            TextView t = new TextView(requireContext());
            t.setTextAppearance(R.style.TextAppearance_DatSan_BodyMedium);
            t.setTextColor(ContextCompat.getColor(requireContext(), R.color.ds_text_secondary));
            t.setText(R.string.dash_no_upcoming);
            int p = Math.round(16 * getResources().getDisplayMetrics().density);
            t.setPadding(p, p, p, p);
            box.addView(t);
            return;
        }
        for (BookingDetails d : s.upcoming) {
            Booking b = d.booking;
            View row = inf.inflate(R.layout.item_upcoming, box, false);
            ((TextView) row.findViewById(R.id.time)).setText(DateText.hour(b.startHour));
            ((TextView) row.findViewById(R.id.hours)).setText(getString(R.string.dash_hours, b.hours()));
            ((TextView) row.findViewById(R.id.who)).setText(d.user.fullName);
            ((TextView) row.findViewById(R.id.where)).setText(d.court.name);
            ((TextView) row.findViewById(R.id.amount)).setText(MoneyFormat.compact(b.totalPrice));
            TextView pill = row.findViewById(R.id.status);
            boolean arrived = ScheduleGrid.status(b, now) == ScheduleGrid.CellStatus.ARRIVED;
            pill.setText(arrived ? R.string.sched_arrived : R.string.sched_waiting);
            pill.setBackgroundTintList(ContextCompat.getColorStateList(requireContext(),
                    arrived ? R.color.ds_ok_bg : R.color.ds_wait_bg));
            pill.setTextColor(ContextCompat.getColor(requireContext(), arrived ? R.color.ds_ok_fg : R.color.ds_wait_fg));
            row.setContentDescription(getString(R.string.sched_cell_desc, d.court.name,
                    DateText.hourRange(b.startHour, b.endHour), d.user.fullName, pill.getText()));
            row.setOnClickListener(x -> {
                if (getChildFragmentManager().findFragmentByTag(BookingDetailSheet.TAG) == null) {
                    BookingDetailSheet.newInstance(b.id).show(getChildFragmentManager(), BookingDetailSheet.TAG);
                }
            });
            box.addView(row);
        }
    }
}
