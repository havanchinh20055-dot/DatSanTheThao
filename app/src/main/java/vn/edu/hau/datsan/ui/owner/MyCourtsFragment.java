package vn.edu.hau.datsan.ui.owner;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.android.material.snackbar.Snackbar;

import java.util.List;

import vn.edu.hau.datsan.R;
import vn.edu.hau.datsan.data.model.Court;
import vn.edu.hau.datsan.ui.common.EdgeInsets;
import vn.edu.hau.datsan.ui.common.EmptyStateView;
import vn.edu.hau.datsan.util.ServiceLocator;
import vn.edu.hau.datsan.util.SessionManager;

/** Sân của tôi: danh sách sân, công tắc tạm đóng/mở (có Hoàn tác), thêm/sửa sân, mã QR. */
public class MyCourtsFragment extends Fragment implements OwnerCourtAdapter.Listener {
    private OwnerCourtAdapter adapter;
    private EmptyStateView empty;
    private TextView subtitle;
    private ExtendedFloatingActionButton addButton;
    private long ownerId;

    /** Mở màn thêm/sửa sân; khi lưu/xoá xong thì hiện Snackbar báo kết quả. */
    private final ActivityResultLauncher<Intent> editor = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), r -> {
                if (r.getResultCode() != Activity.RESULT_OK || r.getData() == null || getView() == null) return;
                String msg = r.getData().getStringExtra(CourtEditActivity.EXTRA_MESSAGE);
                if (msg != null) Snackbar.make(requireView(), msg, Snackbar.LENGTH_LONG).setAnchorView(addButton).show();
            });

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle state) {
        return inflater.inflate(R.layout.fragment_my_courts, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle state) {
        ownerId = new SessionManager(requireContext()).userId();
        EdgeInsets.padSystemBars(v.findViewById(R.id.header), true, false);
        subtitle = v.findViewById(R.id.subtitle);
        addButton = v.findViewById(R.id.addButton);
        addButton.setOnClickListener(x -> editor.launch(CourtEditActivity.intentNew(requireContext())));
        empty = v.findViewById(R.id.empty);
        empty.set(R.drawable.ic_store, R.string.owner_empty_title, R.string.owner_empty_msg);
        empty.setAction(R.string.court_add, x -> editor.launch(CourtEditActivity.intentNew(requireContext())));

        RecyclerView list = v.findViewById(R.id.list);
        adapter = new OwnerCourtAdapter(this);
        list.setLayoutManager(new LinearLayoutManager(requireContext()));
        list.setAdapter(adapter);
        list.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView rv, int dx, int dy) {
                if (dy > 8) addButton.shrink();
                else if (dy < -8) addButton.extend();
            }
        });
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
        List<Court> courts = ServiceLocator.courts().listByOwner(ownerId);
        adapter.submitList(courts);
        int open = 0;
        for (Court c : courts) if (c.open) open++;
        subtitle.setText(courts.isEmpty() ? getString(R.string.my_courts_subtitle_empty)
                : getString(R.string.my_courts_subtitle, courts.size(), open));
        empty.reveal(courts.isEmpty());
        addButton.setVisibility(courts.isEmpty() ? View.GONE : View.VISIBLE);
    }

    @Override
    public void onToggleOpen(Court c, boolean open) {
        ServiceLocator.courts().setOpen(c.id, open);
        reload();
        Snackbar s = Snackbar.make(requireView(), open ? R.string.court_opened : R.string.court_closed_msg,
                Snackbar.LENGTH_LONG).setAnchorView(addButton);
        s.setAction(R.string.undo, x -> {
            ServiceLocator.courts().setOpen(c.id, !open);
            reload();
        });
        s.show();
    }

    @Override
    public void onQr(Court c) {
        CourtQrActivity.start(requireContext(), c.id);
    }

    @Override
    public void onEdit(Court c) {
        editor.launch(CourtEditActivity.intentEdit(requireContext(), c.id));
    }
}
