package vn.edu.hau.datsan.ui.player;

import android.content.Context;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.ConcatAdapter;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import vn.edu.hau.datsan.R;
import vn.edu.hau.datsan.data.model.Court;
import vn.edu.hau.datsan.data.model.Sport;
import vn.edu.hau.datsan.data.model.User;
import vn.edu.hau.datsan.ui.common.AccountFragment;
import vn.edu.hau.datsan.ui.common.EdgeInsets;
import vn.edu.hau.datsan.ui.common.EmptyStateView;
import vn.edu.hau.datsan.util.ServiceLocator;
import vn.edu.hau.datsan.util.SessionManager;

/** Trang chủ người chơi: lời chào, tìm kiếm, lọc theo môn, bảng lọc, danh sách sân. */
public class HomeFragment extends Fragment implements CourtAdapter.Listener {
    private static final String STATE_FILTER = "filter";

    private final CourtFilter filter = new CourtFilter();
    private final Map<Long, Integer> freeSlots = new HashMap<>();
    private final Set<Long> favoriteIds = new HashSet<>();
    private final Map<Integer, Sport> chipSports = new HashMap<>();
    private List<Court> courts = new ArrayList<>();

    private CourtAdapter adapter;
    private SectionHeaderAdapter header;
    private RecyclerView list;
    private EmptyStateView empty;
    private View filterDot;
    private ChipGroup sportChips;
    private EditText searchInput;
    private long userId;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle state) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle state) {
        if (state != null && state.getBundle(STATE_FILTER) != null) {
            FilterSheet.unpack(state.getBundle(STATE_FILTER), filter);
        }
        userId = new SessionManager(requireContext()).userId();
        EdgeInsets.padSystemBars(v.findViewById(R.id.appBar), true, false);

        list = v.findViewById(R.id.list);
        empty = v.findViewById(R.id.empty);
        filterDot = v.findViewById(R.id.filterDot);
        sportChips = v.findViewById(R.id.sportChips);
        searchInput = v.findViewById(R.id.searchInput);

        adapter = new CourtAdapter(this);
        header = new SectionHeaderAdapter();
        list.setLayoutManager(new LinearLayoutManager(requireContext()));
        list.setAdapter(new ConcatAdapter(header, adapter));

        bindGreeting(v);
        buildSportChips();
        searchInput.setText(filter.query);
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                filter.query = s.toString();
                applyFilter(true);
            }
        });
        searchInput.setOnEditorActionListener((tv, actionId, e) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                hideKeyboard();
                return true;
            }
            return false;
        });
        v.findViewById(R.id.filterButton).setOnClickListener(x -> openFilterSheet());
        getChildFragmentManager().setFragmentResultListener(FilterSheet.REQUEST, getViewLifecycleOwner(),
                (key, result) -> {
                    FilterSheet.unpack(result, filter);
                    applyFilter(true);
                });
        // Lướt danh sách thì ẩn bàn phím.
        list.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrollStateChanged(@NonNull RecyclerView rv, int newState) {
                if (newState == RecyclerView.SCROLL_STATE_DRAGGING) hideKeyboard();
            }
        });
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle out) {
        super.onSaveInstanceState(out);
        out.putBundle(STATE_FILTER, FilterSheet.pack(filter));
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

    private void bindGreeting(View v) {
        int h = LocalDateTime.now().getHour();
        int greet = h < 11 ? R.string.greet_morning
                : h < 13 ? R.string.greet_noon
                : h < 18 ? R.string.greet_afternoon
                : R.string.greet_evening;
        ((TextView) v.findViewById(R.id.greeting)).setText(greet);
        User u = ServiceLocator.users().findById(userId);
        String name = u == null ? "" : u.shortName();
        ((TextView) v.findViewById(R.id.question)).setText(getString(R.string.home_question, name));
        TextView avatar = v.findViewById(R.id.avatar);
        if (u != null) avatar.setText(AccountFragment.initial(u));
        avatar.setContentDescription(getString(R.string.nav_account));
        avatar.setOnClickListener(x -> {
            if (getActivity() instanceof PlayerMainActivity) {
                ((PlayerMainActivity) getActivity()).selectTab(R.id.nav_account);
            }
        });
    }

    private void buildSportChips() {
        Context ctx = requireContext();
        sportChips.removeAllViews();
        chipSports.clear();
        addChip(ctx, getString(R.string.sport_all), 0, null);
        for (Sport s : Sport.values()) addChip(ctx, getString(s.labelRes), s.iconRes, s);
        sportChips.setOnCheckedStateChangeListener((group, ids) -> {
            if (ids.isEmpty()) return;
            filter.sport = chipSports.get(ids.get(0));
            applyFilter(true);
        });
    }

    private void addChip(Context ctx, String label, int iconRes, Sport sport) {
        Chip chip = new Chip(ctx);
        chip.setId(View.generateViewId());
        chip.setText(label);
        chip.setCheckable(true);
        chip.setSaveEnabled(false);
        if (iconRes != 0) {
            chip.setChipIconResource(iconRes);
            chip.setChipIconVisible(true);
            chip.setChipIconSize(getResources().getDisplayMetrics().density * 18);
        }
        chipSports.put(chip.getId(), sport);
        sportChips.addView(chip);
        if (sport == filter.sport) chip.setChecked(true);
    }

    /** Đọc lại danh sách sân, số khung trống hôm nay và sân yêu thích. */
    private void reload() {
        courts = ServiceLocator.courts().listForPlayer();
        LocalDateTime now = LocalDateTime.now();
        freeSlots.clear();
        for (Court c : courts) freeSlots.put(c.id, ServiceLocator.bookings().freeSlotsToday(c.id, now));
        favoriteIds.clear();
        for (Court c : ServiceLocator.favorites().list(userId)) favoriteIds.add(c.id);
        applyFilter(false);
    }

    private void applyFilter(boolean scrollTop) {
        if (adapter == null) return;
        List<Court> shown = filter.apply(courts, freeSlots);
        List<CourtAdapter.Item> items = new ArrayList<>();
        for (Court c : shown) {
            Integer free = freeSlots.get(c.id);
            items.add(new CourtAdapter.Item(c, free == null ? 0 : free, favoriteIds.contains(c.id)));
        }
        adapter.submitList(items, () -> {
            if (scrollTop && list != null) list.scrollToPosition(0);
        });
        header.setCount(shown.size());
        filterDot.setVisibility(filter.hasSheetFilters() ? View.VISIBLE : View.GONE);

        if (courts.isEmpty()) {
            empty.set(R.drawable.ic_store, R.string.empty_courts_title, R.string.empty_courts_msg);
            empty.setAction(0, null);
        } else {
            empty.set(R.drawable.ic_search, R.string.empty_search_title, R.string.empty_search_msg);
            empty.setAction(R.string.empty_search_action, x -> clearAll());
        }
        empty.reveal(shown.isEmpty());
    }

    private void clearAll() {
        filter.clearSheetFilters();
        filter.sport = null;
        sportChips.check(sportChips.getChildAt(0).getId());
        searchInput.setText("");
        applyFilter(true);
    }

    private void openFilterSheet() {
        hideKeyboard();
        if (getChildFragmentManager().findFragmentByTag("filter") != null) return;
        int lo = Integer.MAX_VALUE;
        int hi = 0;
        for (Court c : courts) {
            lo = Math.min(lo, c.priceNormal);
            hi = Math.max(hi, c.priceNormal);
        }
        if (courts.isEmpty()) {
            lo = 0;
            hi = 500_000;
        }
        int step = FilterSheet.PRICE_STEP;
        lo = (lo / step) * step;
        hi = ((hi + step - 1) / step) * step;
        if (hi - lo < step) hi = lo + step;
        FilterSheet.newInstance(filter, lo, hi).show(getChildFragmentManager(), "filter");
    }

    private void hideKeyboard() {
        if (searchInput == null) return;
        searchInput.clearFocus();
        InputMethodManager imm = (InputMethodManager) requireContext()
                .getSystemService(Context.INPUT_METHOD_SERVICE);
        imm.hideSoftInputFromWindow(searchInput.getWindowToken(), 0);
    }

    // --- CourtAdapter.Listener ---

    @Override
    public void onOpen(Court court, View card) {
        hideKeyboard();
        CourtDetailActivity.start(requireActivity(), court.id, card);
    }

    @Override
    public void onToggleFavorite(CourtAdapter.Item item) {
        boolean now = ServiceLocator.favorites().toggle(userId, item.court.id);
        if (now) favoriteIds.add(item.court.id);
        else favoriteIds.remove(item.court.id);
        adapter.setFavorite(item.court.id, now);
    }

    /** Dòng "Sân cho bạn · N sân" đứng đầu danh sách (cuộn cùng danh sách). */
    static class SectionHeaderAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
        private int count = -1;

        void setCount(int c) {
            if (c == count) return;
            count = c;
            notifyItemChanged(0);
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_section_header, parent, false);
            return new RecyclerView.ViewHolder(v) {
            };
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder h, int position) {
            Context ctx = h.itemView.getContext();
            ((TextView) h.itemView.findViewById(R.id.sectionTitle)).setText(R.string.home_section);
            ((TextView) h.itemView.findViewById(R.id.sectionCount)).setText(count < 0 ? ""
                    : ctx.getResources().getQuantityString(R.plurals.court_count, count, count));
        }

        @Override
        public int getItemCount() {
            return 1;
        }
    }
}
