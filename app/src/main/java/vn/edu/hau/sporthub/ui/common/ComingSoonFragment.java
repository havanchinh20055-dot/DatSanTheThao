package vn.edu.hau.sporthub.ui.common;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.databinding.FragmentComingSoonBinding;

/**
 * Màn tạm cho các tab chưa làm. Mỗi đích trong nav graph truyền tiêu đề qua đối số
 * {@link #ARG_TITLE}; các giai đoạn sau thay từng đích bằng Fragment thật.
 */
public class ComingSoonFragment extends Fragment {

    /** Đối số kiểu {@code reference}: id chuỗi của tiêu đề. */
    public static final String ARG_TITLE = "title";

    private FragmentComingSoonBinding binding;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentComingSoonBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        int title = getArguments() == null ? 0 : getArguments().getInt(ARG_TITLE);
        binding.empty.set(R.drawable.ic_run, title, R.string.coming_soon_body);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null; // tránh giữ view cũ khi Fragment còn nằm trong back stack
    }
}
