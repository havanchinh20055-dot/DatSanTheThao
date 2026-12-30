package vn.edu.hau.sporthub.ui.admin;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import java.util.Objects;
import java.util.function.Consumer;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.data.model.OwnerStatus;
import vn.edu.hau.sporthub.data.model.Role;
import vn.edu.hau.sporthub.data.model.User;
import vn.edu.hau.sporthub.databinding.ItemAdminUserBinding;
import vn.edu.hau.sporthub.ui.common.Pill;

/** Dòng người dùng ở tab Người dùng: chữ cái đầu, tên, email, chip vai trò và (nếu có) Bị khoá / Chờ duyệt / Từ chối. */
public class UserAdapter extends ListAdapter<User, UserAdapter.Holder> {
    private final Consumer<User> onOpen;

    public UserAdapter(Consumer<User> onOpen) {
        super(DIFF);
        this.onOpen = onOpen;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemAdminUserBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        User u = getItem(position);
        h.b.avatar.setText(AdminUi.initial(u.fullName));
        h.b.name.setText(AdminUi.text(u.fullName));
        h.b.email.setText(AdminUi.text(u.email));
        Pill.role(h.b.rolePill, u);
        // Chỉ thêm chip thứ hai khi có điều cần chú ý
        if (u.isLocked()) {
            Pill.account(h.b.statusPill, u);
        } else if (u.roleEnum() == Role.OWNER && u.ownerStatusEnum() != OwnerStatus.APPROVED) {
            Pill.ownerStatus(h.b.statusPill, u.ownerStatusEnum());
        } else {
            h.b.statusPill.setVisibility(View.GONE);
        }
        h.b.card.setOnClickListener(v -> onOpen.accept(u));
        h.b.card.setContentDescription(h.b.getRoot().getContext().getString(R.string.admin_open_user, u.fullName));
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ItemAdminUserBinding b;

        Holder(ItemAdminUserBinding b) {
            super(b.getRoot());
            this.b = b;
        }
    }

    static final DiffUtil.ItemCallback<User> DIFF = new DiffUtil.ItemCallback<User>() {
        @Override
        public boolean areItemsTheSame(@NonNull User a, @NonNull User b) {
            return Objects.equals(a.uid, b.uid);
        }

        @Override
        public boolean areContentsTheSame(@NonNull User a, @NonNull User b) {
            return ApprovalAdapter.sameContent(a, b);
        }
    };
}
