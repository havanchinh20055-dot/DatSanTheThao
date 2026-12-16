package vn.edu.hau.datsan.ui.player;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.snackbar.Snackbar;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import vn.edu.hau.datsan.R;
import vn.edu.hau.datsan.data.model.Court;
import vn.edu.hau.datsan.ui.common.EdgeInsets;
import vn.edu.hau.datsan.ui.common.EmptyStateView;
import vn.edu.hau.datsan.util.ServiceLocator;
import vn.edu.hau.datsan.util.SessionManager;

/** Sân yêu thích: cả sân tạm đóng (thẻ mờ + nhãn), bỏ thích có Hoàn tác. */
public class FavoritesFragment extends Fragment implements CourtAdapter.Listener {
    private static final int UNDO_MS = 5000;

    private CourtAdapter adapter;
    private EmptyStateView empty;
    private TextView subtitle;
    private long userId;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle state) {
        return inflater.inflate(R.layout.fragment_favorites, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle state) {
        userId = new SessionManager(requireContext()).userId();
        EdgeInsets.padSystemBars(v.findViewById(R.id.header), true, false);
        subtitle = v.findViewById(R.id.subtitle);
        empty = v.findViewById(R.id.empty);
        empty.set(R.drawable.ic_favorite_border, R.string.empty_fav_title, R.string.empty_fav_msg);
        empty.setAction(R.string.empty_fav_action, x -> {
            if (getActivity() instanceof PlayerMainActivity) {
                ((PlayerMainActivity) getActivity()).selectTab(R.id.nav_home);
            }
        });
        RecyclerView list = v.findViewById(R.id.list);
        adapter = new CourtAdapter(this);
        list.setLayoutManager(new LinearLayoutManager(requireContext()));
        list.setAdapter(adapter);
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
        List<Court> courts = ServiceLocator.favorites().list(userId);
        LocalDateTime now = LocalDateTime.now();
        List<CourtAdapter.Item> items = new ArrayList<>();
        for (Court c : courts) {
            int free = c.open ? ServiceLocator.bookings().freeSlotsToday(c.id, now) : 0;
            items.add(new CourtAdapter.Item(c, free, true));
        }
        adapter.submitList(items);
        subtitle.setText(items.isEmpty() ? getString(R.string.fav_subtitle)
                : getResources().getQuantityString(R.plurals.fav_count, items.size(), items.size()));
        empty.reveal(items.isEmpty());
    }

    @Override
    public void onOpen(Court court, View card) {
        CourtDetailActivity.start(requireActivity(), court.id, card);
    }

    @Override
    public void onToggleFavorite(CourtAdapter.Item item) {
        long courtId = item.court.id;
        ServiceLocator.favorites().toggle(userId, courtId);
        reload();
        Snackbar.make(requireView(), R.string.fav_removed, UNDO_MS)
                .setAnchorView(requireActivity().findViewById(R.id.scanFab))
                .setAction(R.string.undo, x -> {
                    if (!ServiceLocator.favorites().isFavorite(userId, courtId)) {
                        ServiceLocator.favorites().toggle(userId, courtId);
                    }
                    if (isAdded()) reload();
                })
                .show();
    }
}
