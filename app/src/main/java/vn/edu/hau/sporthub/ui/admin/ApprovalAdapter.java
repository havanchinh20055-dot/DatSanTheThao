package vn.edu.hau.sporthub.ui.admin;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import java.util.Objects;
import java.util.function.Consumer;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.data.model.OwnerStatus;
import vn.edu.hau.sporthub.data.model.User;
import vn.edu.hau.sporthub.databinding.ItemAdminOwnerBinding;
import vn.edu.hau.sporthub.ui.common.Pill;

/** Thẻ hồ sơ chủ sân ở tab Duyệt. Hồ sơ chờ duyệt có nút Từ chối / Duyệt; bị từ chối thì hiện lý do. */
public class ApprovalAdapter extends ListAdapter<User, ApprovalAdapter.Holder> {
    private final Consumer<User> onOpen;
    private final Consumer<User> onApprove;
    private final Consumer<User> onReject;

    public ApprovalAdapter(Consumer<User> onOpen, Consumer<User> onApprove, Consumer<User> onReject) {
        super(UserAdapter.DIFF);
        this.onOpen = onOpen;
        this.onApprove = onApprove;
        this.onReject = onReject;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemAdminOwnerBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        User u = getItem(position);
        Context ctx = h.b.getRoot().getContext();
        OwnerStatus s = u.ownerStatusEnum();
        h.b.name.setText(AdminUi.text(u.fullName));
        Pill.ownerStatus(h.b.status, s);
        h.b.contact.setText(ctx.getString(R.string.admin_contact_line, AdminUi.text(u.email), AdminUi.text(u.phone)));
        h.b.venue.setText(u.venueName());
        h.b.address.setText(ctx.getString(R.string.admin_address_line, AdminUi.venueAddress(u),
                AdminUi.dayMonth(u.submittedOrCreated())));
        boolean rejected = s == OwnerStatus.REJECTED && u.rejectReason != null;
        h.b.reason.setVisibility(rejected ? View.VISIBLE : View.GONE);
        if (rejected) {
            h.b.reason.setText(ctx.getString(R.string.reject_reason_line, u.rejectReason));
        }
        h.b.actions.setVisibility(s == OwnerStatus.PENDING ? View.VISIBLE : View.GONE);
        h.b.card.setOnClickListener(v -> onOpen.accept(u));
        h.b.approveButton.setOnClickListener(v -> onApprove.accept(u));
        h.b.rejectButton.setOnClickListener(v -> onReject.accept(u));
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ItemAdminOwnerBinding b;

        Holder(ItemAdminOwnerBinding b) {
            super(b.getRoot());
            this.b = b;
        }
    }

    /** Dùng chung với UserAdapter: so các trường hiện trên thẻ. */
    static boolean sameContent(User a, User b) {
        return Objects.equals(a.fullName, b.fullName) && Objects.equals(a.email, b.email)
                && Objects.equals(a.phone, b.phone) && Objects.equals(a.role, b.role)
                && Objects.equals(a.accountStatus, b.accountStatus) && Objects.equals(a.ownerStatus, b.ownerStatus)
                && Objects.equals(a.venueName(), b.venueName())
                && Objects.equals(AdminUi.venueAddress(a), AdminUi.venueAddress(b))
                && Objects.equals(a.rejectReason, b.rejectReason)
                && Objects.equals(a.submittedOrCreated(), b.submittedOrCreated());
    }
}
