package ru.mirea.hotel.android.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import ru.mirea.hotel.android.R;
import ru.mirea.hotel.android.model.ApiModels.Guest;
import ru.mirea.hotel.android.ui.adapter.SimpleListAdapter;

public final class GuestsActivity extends SecureActivity {
    private final List<Guest> guests = new ArrayList<>();
    private SimpleListAdapter<Guest> adapter;
    private EditText search;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (!requireSession()) return;
        setContentView(R.layout.activity_simple_list);
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle("Гости");
        toolbar.setNavigationOnClickListener(v -> finish());
        search = findViewById(R.id.search);
        search.setHint("Имя, почта, телефон");
        findViewById(R.id.searchButton).setOnClickListener(v -> render());
        findViewById(R.id.add).setVisibility(currentUser().canEdit() ? View.VISIBLE : View.GONE);
        findViewById(R.id.add).setOnClickListener(v -> edit(null));
        adapter = new SimpleListAdapter<>(this::edit);
        RecyclerView list = findViewById(R.id.list);
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);
        load(0);
    }

    private void load(int page) {
        View progress = findViewById(R.id.progress);
        progress.setVisibility(View.VISIBLE);
        enqueue(api().secureApi().guests(page, 100), data -> {
            if (page == 0) guests.clear();
            guests.addAll(data.content);
            if (!data.last) load(page + 1);
            else { progress.setVisibility(View.GONE); render(); }
        }, error -> {
            progress.setVisibility(View.GONE);
            errorDialog("Не удалось загрузить гостей", error);
        });
    }

    private void render() {
        String q = search.getText().toString().trim().toLowerCase(Locale.ROOT);
        adapter.submit(guests.stream()
                .filter(g -> (g + " " + g.phone).toLowerCase(Locale.ROOT).contains(q))
                .map(g -> new SimpleListAdapter.Item<>(g.fullName, g.email + "\n" + g.phone, g))
                .collect(Collectors.toList()));
    }

    private void edit(Guest existing) {
        if (!currentUser().canEdit()) return;
        View view = getLayoutInflater().inflate(R.layout.dialog_guest, null);
        EditText name = view.findViewById(R.id.fullName);
        EditText email = view.findViewById(R.id.email);
        EditText phone = view.findViewById(R.id.phone);
        TextView error = view.findViewById(R.id.error);
        if (existing != null) {
            name.setText(existing.fullName);
            email.setText(existing.email);
            phone.setText(existing.phone);
        }
        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(existing == null ? "Новый гость" : "Изменение данных гостя")
                .setView(view).setNegativeButton("Отмена", null)
                .setPositiveButton("Сохранить", null).show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(button -> {
            Guest request = new Guest();
            request.fullName = name.getText().toString().trim();
            request.email = email.getText().toString().trim();
            request.phone = phone.getText().toString().trim();
            if (request.fullName.length() < 3 || !request.phone.matches("\\+?[0-9 ()-]{7,20}")
                    || !android.util.Patterns.EMAIL_ADDRESS.matcher(request.email).matches()) {
                error.setText("Проверьте ФИО, телефон и электронную почту");
                error.setVisibility(View.VISIBLE);
                return;
            }
            if (existing != null) request.version = existing.version;
            button.setEnabled(false);
            enqueue(existing == null ? api().secureApi().createGuest(request)
                    : api().secureApi().updateGuest(existing.id, request), result -> {
                dialog.dismiss();
                load(0);
            }, failure -> {
                button.setEnabled(true);
                error.setText(failure);
                error.setVisibility(View.VISIBLE);
            });
        });
    }
}
