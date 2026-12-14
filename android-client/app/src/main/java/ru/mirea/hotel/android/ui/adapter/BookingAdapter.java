package ru.mirea.hotel.android.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

import ru.mirea.hotel.android.R;
import ru.mirea.hotel.android.model.ApiModels;
import ru.mirea.hotel.android.util.UiText;

/** RecyclerView adapter карточек бронирований с безопасным множественным выбором. */
public final class BookingAdapter extends RecyclerView.Adapter<BookingAdapter.Holder> {
    private final List<ApiModels.Booking> items = new ArrayList<>();
    private final Set<String> selectedIds = new HashSet<>();
    private final Consumer<ApiModels.Booking> openBooking;
    private final Consumer<Set<String>> selectionChanged;
    private boolean selectionEnabled;

    public BookingAdapter(boolean selectionEnabled,
                          Consumer<ApiModels.Booking> openBooking,
                          Consumer<Set<String>> selectionChanged) {
        this.selectionEnabled = selectionEnabled;
        this.openBooking = openBooking;
        this.selectionChanged = selectionChanged;
    }

    public void submit(List<ApiModels.Booking> values) {
        items.clear();
        if (values != null) items.addAll(values);
        Set<String> currentIds = new HashSet<>();
        for (ApiModels.Booking item : items) currentIds.add(item.id);
        selectedIds.retainAll(currentIds);
        notifyDataSetChanged();
        notifySelection();
    }

    public void setSelectionEnabled(boolean enabled) {
        selectionEnabled = enabled;
        if (!enabled) selectedIds.clear();
        notifyDataSetChanged();
        notifySelection();
    }

    public Set<String> selectedIds() {
        return Collections.unmodifiableSet(new HashSet<>(selectedIds));
    }

    public void clearSelection() {
        selectedIds.clear();
        notifyDataSetChanged();
        notifySelection();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_booking, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        ApiModels.Booking booking = items.get(position);
        holder.name.setText(booking.code + " · " + booking.guestName);
        String meta = "№ " + booking.roomNumber + " · " + booking.checkIn + " — " + booking.checkOut
                + "\n" + UiText.status(booking.status) + " · " + UiText.amount(booking.totalPrice) + " ₽"
                + (booking.prepaid ? " · предоплата" : "") + (booking.archived ? " · архив" : "");
        holder.meta.setText(meta);
        holder.risk.setText("Риск: " + UiText.risk(booking.riskLevel));

        holder.selected.setVisibility(selectionEnabled ? View.VISIBLE : View.GONE);
        holder.selected.setOnCheckedChangeListener(null);
        holder.selected.setChecked(selectedIds.contains(booking.id));
        holder.selected.setOnCheckedChangeListener((button, checked) -> {
            if (checked) selectedIds.add(booking.id); else selectedIds.remove(booking.id);
            notifySelection();
        });

        holder.itemView.setOnClickListener(v -> openBooking.accept(booking));
        holder.itemView.setOnLongClickListener(v -> {
            if (!selectionEnabled) return false;
            holder.selected.setChecked(!holder.selected.isChecked());
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    private void notifySelection() {
        selectionChanged.accept(selectedIds());
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final CheckBox selected;
        final TextView name;
        final TextView meta;
        final TextView risk;

        Holder(@NonNull View itemView) {
            super(itemView);
            selected = itemView.findViewById(R.id.selected);
            name = itemView.findViewById(R.id.name);
            meta = itemView.findViewById(R.id.meta);
            risk = itemView.findViewById(R.id.risk);
        }
    }
}
