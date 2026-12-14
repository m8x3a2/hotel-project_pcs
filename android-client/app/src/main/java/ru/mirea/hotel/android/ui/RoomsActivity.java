package ru.mirea.hotel.android.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import android.widget.Spinner;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

import ru.mirea.hotel.android.R;
import ru.mirea.hotel.android.model.ApiModels;
import ru.mirea.hotel.android.ui.adapter.SimpleListAdapter;
import ru.mirea.hotel.android.util.UiText;

/** Справочник номеров. Изменение доступно только ADMIN. */
public final class RoomsActivity extends SecureActivity {
    private final List<ApiModels.Room> rooms = new ArrayList<>();
    private SimpleListAdapter<ApiModels.Room> adapter;
    private EditText search;
    private View progress;
    private View add;

    @Override
    protected void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        if (!requireSession()) return;
        setContentView(R.layout.activity_simple_list);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle("Номера");
        toolbar.setNavigationOnClickListener(v -> finish());

        search = findViewById(R.id.search);
        progress = findViewById(R.id.progress);
        add = findViewById(R.id.add);
        findViewById(R.id.searchButton).setOnClickListener(v -> renderFilter());
        search.setHint("Номер или категория");

        adapter = new SimpleListAdapter<>(room -> {
            if (currentUser().isAdmin()) editRoom(room);
        });
        RecyclerView list = findViewById(R.id.list);
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);

        add.setVisibility(currentUser().isAdmin() ? View.VISIBLE : View.GONE);
        add.setOnClickListener(v -> editRoom(null));
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (adapter != null && api().session().hasAccessToken()) load();
    }

    private void load() {
        progress.setVisibility(View.VISIBLE);
        enqueue(
                api().secureApi().rooms(false),
                result -> {
                    progress.setVisibility(View.GONE);
                    rooms.clear();
                    if (result != null) rooms.addAll(result);
                    renderFilter();
                },
                failure -> {
                    progress.setVisibility(View.GONE);
                    errorDialog("Не удалось загрузить номера", failure);
                }
        );
    }

    private void renderFilter() {
        String q = text(search).trim().toLowerCase(Locale.ROOT);
        List<SimpleListAdapter.Item<ApiModels.Room>> rows = rooms.stream()
                .filter(room -> UiText.room(room).toLowerCase(Locale.ROOT).contains(q))
                .map(room -> new SimpleListAdapter.Item<>(UiText.room(room),
                        room.active ? "Доступен для бронирования" : "Отключён", room))
                .collect(Collectors.toList());
        adapter.submit(rows);
    }

    private void editRoom(@Nullable ApiModels.Room existing) {
        View view = getLayoutInflater().inflate(R.layout.dialog_room, null, false);
        EditText number = view.findViewById(R.id.roomNumber);
        EditText capacity = view.findViewById(R.id.capacity);
        EditText price = view.findViewById(R.id.price);
        Spinner type = view.findViewById(R.id.roomType);
        CheckBox active = view.findViewById(R.id.active);
        TextView error = view.findViewById(R.id.error);
        BookingEditActivity.bind(type, java.util.Arrays.stream(ApiModels.RoomType.values())
                .map(UiText::type).collect(Collectors.toList()));
        active.setChecked(existing == null || existing.active);
        if (existing != null) {
            number.setText(String.valueOf(existing.roomNumber));
            capacity.setText(String.valueOf(existing.capacity));
            price.setText(existing.pricePerNight.toPlainString());
            type.setSelection(existing.roomType.ordinal());
        }
        androidx.appcompat.app.AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(existing == null ? "Новый номер" : "Изменение номера")
                .setView(view)
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Сохранить", null)
                .create();

        dialog.setOnShowListener(ignored -> dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    ApiModels.RoomRequest request = new ApiModels.RoomRequest();
                    try {
                        request.roomNumber = Integer.parseInt(text(number));
                        request.capacity = Integer.parseInt(text(capacity));
                        request.pricePerNight = new BigDecimal(text(price).replace(',', '.'));
                        if (request.roomNumber < 1 || request.roomNumber > 9999
                                || request.capacity < 1 || request.capacity > 6
                                || request.pricePerNight.compareTo(BigDecimal.ONE) < 0
                                || request.pricePerNight.compareTo(BigDecimal.valueOf(1000000)) > 0
                                || request.pricePerNight.scale() > 2) throw new NumberFormatException();
                    } catch (NumberFormatException invalid) {
                        showError(error, "Номер 1–9999, вместимость 1–6, цена 1–1 000 000 ₽ с точностью до копеек");
                        return;
                    }
                    request.roomType = ApiModels.RoomType.values()[type.getSelectedItemPosition()];
                    request.active = active.isChecked();
                    request.version = existing == null ? null : existing.version;

                    dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setEnabled(false);
                    if (existing == null) {
                        enqueue(api().secureApi().createRoom(request), saved -> {
                            dialog.dismiss();
                            load();
                        }, failure -> {
                            dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setEnabled(true);
                            showError(error, failure);
                        });
                    } else {
                        enqueue(api().secureApi().updateRoom(existing.id, request), saved -> {
                            dialog.dismiss();
                            load();
                        }, failure -> {
                            dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setEnabled(true);
                            showError(error, failure);
                        });
                    }
                }));
        dialog.show();
    }

    private static void showError(TextView view, String text) {
        view.setText(text);
        view.setVisibility(View.VISIBLE);
    }

    private static String text(TextView view) {
        return view.getText() == null ? "" : view.getText().toString();
    }

}
