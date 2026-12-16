package vn.edu.hau.sporthub.ui.player;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.data.model.Court;
import vn.edu.hau.sporthub.data.model.Sport;
import vn.edu.hau.sporthub.databinding.FragmentCourtDetailBinding;
import vn.edu.hau.sporthub.ui.common.SystemBarInsets;
import vn.edu.hau.sporthub.ui.common.UiState;
import vn.edu.hau.sporthub.util.MoneyFormat;
import vn.edu.hau.sporthub.util.TimeUtils;

/** Chi tiết sân cho người chơi. Giai đoạn 3 thêm phần chọn ngày, khung giờ và đặt sân. */
public class CourtDetailFragment extends Fragment {
    /** Trùng tên argument trong player_nav_graph.xml. */
    static final String ARG_COURT_ID = "courtId";

    private FragmentCourtDetailBinding binding;
    private CourtDetailViewModel viewModel;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentCourtDetailBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        SystemBarInsets.padBottom(binding.content);
        binding.backButton.setOnClickListener(v -> goBack());
        viewModel = new ViewModelProvider(this).get(CourtDetailViewModel.class);
        viewModel.start(requireArguments().getString(ARG_COURT_ID, ""));
        viewModel.court().observe(getViewLifecycleOwner(), this::render);
    }

    private void render(UiState<Court> state) {
        binding.loading.setVisibility(state.status == UiState.Status.LOADING ? View.VISIBLE : View.GONE);
        Court c = state.status == UiState.Status.SUCCESS ? state.data : null;
        binding.content.setVisibility(c != null ? View.VISIBLE : View.GONE);
        if (state.status == UiState.Status.ERROR) {
            binding.empty.setVisibility(View.VISIBLE);
            binding.empty.set(R.drawable.ic_error_outline, R.string.list_error_title, state.messageRes);
            binding.empty.setAction(R.string.action_retry, v -> viewModel.retry());
            return;
        }
        if (state.status == UiState.Status.SUCCESS && c == null) { // sân đã bị xóa mềm hoặc không tồn tại
            binding.empty.setVisibility(View.VISIBLE);
            binding.empty.set(R.drawable.ic_event_busy, R.string.court_gone_title, R.string.court_gone_body);
            binding.empty.setAction(R.string.action_back, v -> goBack());
            return;
        }
        binding.empty.setVisibility(View.GONE);
        if (c != null) {
            show(c);
        }
    }

    private void show(Court c) {
        Sport sport = c.sportEnum();
        binding.cover.setSport(sport);
        binding.cover.setImageUrl(c.imageUrl);
        binding.sport.setVisibility(sport == null ? View.GONE : View.VISIBLE);
        if (sport != null) {
            binding.sport.setText(sport.labelRes);
        }
        binding.name.setText(c.name);
        binding.address.setText(c.address);
        binding.price.setText(getString(R.string.court_price_per_hour, MoneyFormat.full(c.pricePerHour)));
        binding.hours.setText(getString(R.string.court_open_hours,
                TimeUtils.formatMinute(c.openMinute), TimeUtils.formatMinute(c.closeMinute)));
    }

    private void goBack() {
        NavHostFragment.findNavController(this).navigateUp();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
