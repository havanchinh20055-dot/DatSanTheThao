package vn.edu.hau.sporthub.ui.owner;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.material.snackbar.Snackbar;

import java.io.File;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.data.model.Court;
import vn.edu.hau.sporthub.data.model.Sport;
import vn.edu.hau.sporthub.databinding.FragmentCourtQrBinding;
import vn.edu.hau.sporthub.ui.common.SystemBarInsets;
import vn.edu.hau.sporthub.ui.common.UiState;

/** Mã QR của một sân (Kế hoạch màn 9): chủ sân in ra dán tại sân, hoặc chia sẻ ảnh. */
public class CourtQrFragment extends Fragment {
    static final String ARG_COURT_ID = "courtId";

    private FragmentCourtQrBinding binding;
    private CourtQrViewModel viewModel;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentCourtQrBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        SystemBarInsets.padBottom(binding.getRoot());
        viewModel = new ViewModelProvider(this).get(CourtQrViewModel.class);
        viewModel.start(requireArguments().getString(ARG_COURT_ID, ""));
        binding.backButton.setOnClickListener(v -> NavHostFragment.findNavController(this).navigateUp());
        binding.shareButton.setOnClickListener(v -> viewModel.prepareShare(requireContext().getCacheDir()));
        viewModel.court().observe(getViewLifecycleOwner(), this::render);
        viewModel.share().observe(getViewLifecycleOwner(), this::onShare);
    }

    private void render(UiState<Court> state) {
        binding.loading.setVisibility(state.status == UiState.Status.LOADING ? View.VISIBLE : View.GONE);
        binding.content.setVisibility(state.status == UiState.Status.SUCCESS ? View.VISIBLE : View.GONE);
        binding.empty.setVisibility(state.status == UiState.Status.ERROR ? View.VISIBLE : View.GONE);
        if (state.status == UiState.Status.ERROR) {
            if (state.messageRes == R.string.court_qr_gone) {
                binding.empty.set(R.drawable.ic_event_busy, R.string.court_qr_gone, R.string.court_qr_gone_body);
                binding.empty.setAction(0, null);
            } else {
                binding.empty.set(R.drawable.ic_error_outline, R.string.list_error_title, state.messageRes);
                binding.empty.setAction(R.string.action_retry, v -> viewModel.retry());
            }
            return;
        }
        if (state.status != UiState.Status.SUCCESS || state.data == null) {
            return;
        }
        Court c = state.data;
        binding.courtName.setText(c.name);
        Sport sport = c.sportEnum();
        String sportLabel = sport == null ? "" : getString(sport.labelRes);
        binding.meta.setText(getString(R.string.court_meta, sportLabel, c.address));
        binding.qr.setImageBitmap(viewModel.qr());
        binding.content2.setText(viewModel.content());
    }

    /**
     * App khác không đọc được thư mục riêng của app, nên đưa ảnh qua FileProvider (đường dẫn content://)
     * và cấp quyền đọc tạm cho app nhận.
     */
    private void onShare(UiState<File> state) {
        if (state == null || state.status == UiState.Status.LOADING) {
            return;
        }
        viewModel.shareHandled();
        if (state.status == UiState.Status.ERROR || state.data == null) {
            Snackbar.make(binding.getRoot(), R.string.err_share_failed, Snackbar.LENGTH_LONG).show();
            return;
        }
        Uri uri = FileProvider.getUriForFile(requireContext(),
                requireContext().getPackageName() + ".fileprovider", state.data);
        Intent send = new Intent(Intent.ACTION_SEND)
                .setType("image/png")
                .putExtra(Intent.EXTRA_STREAM, uri)
                .putExtra(Intent.EXTRA_TEXT, binding.courtName.getText().toString())
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        startActivity(Intent.createChooser(send, getString(R.string.court_qr_share_title)));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
