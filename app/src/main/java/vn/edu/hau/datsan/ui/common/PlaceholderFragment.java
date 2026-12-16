package vn.edu.hau.datsan.ui.common;

import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import vn.edu.hau.datsan.R;

/** Tab tạm cho phần chưa làm. */
public class PlaceholderFragment extends Fragment {
    private static final String ARG_TITLE = "title";

    public static PlaceholderFragment of(String title) {
        PlaceholderFragment f = new PlaceholderFragment();
        Bundle b = new Bundle();
        b.putString(ARG_TITLE, title);
        f.setArguments(b);
        return f;
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle state) {
        TextView tv = new TextView(requireContext());
        tv.setGravity(Gravity.CENTER);
        tv.setTextAppearance(R.style.TextAppearance_DatSan_TitleMedium);
        tv.setTextColor(requireContext().getColor(R.color.ds_text_secondary));
        tv.setText(requireArguments().getString(ARG_TITLE) + "\n" + getString(R.string.coming_soon));
        return tv;
    }
}
