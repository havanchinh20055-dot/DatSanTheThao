package vn.edu.hau.sporthub.ui.owner;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import java.util.List;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.data.model.Court;
import vn.edu.hau.sporthub.databinding.FragmentMyCourtsBinding;
import vn.edu.hau.sporthub.ui.common.SafeNav;
import vn.edu.hau.sporthub.ui.common.UiState;

/** Tab "Sân của tôi". */
public class MyCourtsFragment extends Fragment {
    private FragmentMyCourtsBinding binding;
    private MyCourtsViewModel viewModel;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentMyCourtsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(MyCourtsViewModel.class);
        OwnerCourtAdapter adapter = new OwnerCourtAdapter(c -> openEditor(c.id), c -> openQr(c.id));
        binding.list.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.list.setAdapter(adapter);
        binding.addButton.setOnClickListener(v -> openEditor(""));
        viewModel.courts().observe(getViewLifecycleOwner(), state -> render(state, adapter));
    }

    private void render(UiState<List<Court>> state, OwnerCourtAdapter adapter) {
        binding.loading.setVisibility(state.status == UiState.Status.LOADING ? View.VISIBLE : View.GONE);
        if (state.status == UiState.Status.ERROR) {
            adapter.submitList(null);
            binding.empty.setVisibility(View.VISIBLE);
            binding.empty.set(R.drawable.ic_error_outline, R.string.list_error_title, state.messageRes);
            binding.empty.setAction(R.string.action_retry, v -> viewModel.retry());
            return;
        }
        List<Court> list = state.data;
        adapter.submitList(list);
        boolean empty = state.status == UiState.Status.SUCCESS && (list == null || list.isEmpty());
        binding.empty.setVisibility(empty ? View.VISIBLE : View.GONE);
        if (empty) {
            binding.empty.set(R.drawable.ic_place, R.string.my_courts_empty_title, R.string.my_courts_empty_body);
            binding.empty.setAction(R.string.court_add, v -> openEditor(""));
        }
    }

    /** courtId rỗng = thêm sân mới. */
    private void openEditor(String courtId) {
        Bundle args = new Bundle();
        args.putString(CourtEditFragment.ARG_COURT_ID, courtId);
        SafeNav.navigate(this, R.id.myCourtsFragment, R.id.toCourtEdit, args);
    }

    private void openQr(String courtId) {
        Bundle args = new Bundle();
        args.putString(CourtQrFragment.ARG_COURT_ID, courtId);
        SafeNav.navigate(this, R.id.myCourtsFragment, R.id.toCourtQr, args);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
