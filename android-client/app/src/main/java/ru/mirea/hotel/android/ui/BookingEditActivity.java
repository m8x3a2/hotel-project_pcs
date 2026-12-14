package ru.mirea.hotel.android.ui;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.*;
import com.google.android.material.appbar.MaterialToolbar;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;
import ru.mirea.hotel.android.R;
import ru.mirea.hotel.android.model.ApiModels.*;
import ru.mirea.hotel.android.util.UiText;

public final class BookingEditActivity extends SecureActivity {
    public static final String EXTRA_BOOKING_ID = "booking_id";
    private final List<Guest> guests = new ArrayList<>();
    private final List<Room> rooms = new ArrayList<>();
    private final List<BookingStatus> statuses = new ArrayList<>();
    private Booking original;
    private Spinner guest, room, status;
    private EditText code, count, tags, requests, checkIn, checkOut;
    private CheckBox prepaid;
    private View save;
    private LocalDate arrival, departure;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (!requireSession()) return;
        if (!currentUser().canEdit()) { finish(); return; }
        setContentView(R.layout.activity_booking_edit);
        String id = getIntent().getStringExtra(EXTRA_BOOKING_ID);
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle(id == null ? "Новая бронь" : "Изменение брони");
        toolbar.setNavigationOnClickListener(v -> finish());
        guest = findViewById(R.id.guest);
        room = findViewById(R.id.room);
        status = findViewById(R.id.status);
        code = findViewById(R.id.code);
        count = findViewById(R.id.count);
        tags = findViewById(R.id.tags);
        requests = findViewById(R.id.requests);
        checkIn = findViewById(R.id.checkIn);
        checkOut = findViewById(R.id.checkOut);
        prepaid = findViewById(R.id.prepaid);
        save = findViewById(R.id.save);
        save.setEnabled(false);
        save.setOnClickListener(v -> submit());
        if (id == null) prepare(null);
        else enqueue(api().secureApi().booking(id), this::prepare, this::error);
    }

    private void prepare(Booking b) {
        original = b;
        arrival = b == null ? LocalDate.now() : LocalDate.parse(b.checkIn);
        departure = b == null ? arrival.plusDays(1) : LocalDate.parse(b.checkOut);
        count.setText(b == null ? "1" : String.valueOf(b.guestsCount));
        if (b != null) {
            code.setText(b.code);
            tags.setText(b.tags == null ? "" : String.join(", ", b.tags));
            requests.setText(b.specialRequests);
            prepaid.setChecked(b.prepaid);
        }
        BookingStatus current = b == null ? BookingStatus.CREATED : b.status;
        statuses.add(current);
        if (current == BookingStatus.CREATED) statuses.add(BookingStatus.CONFIRMED);
        if (current == BookingStatus.CONFIRMED) statuses.add(BookingStatus.COMPLETED);
        boolean editable = current == BookingStatus.CREATED || current == BookingStatus.CONFIRMED;
        if (b != null && editable) statuses.add(BookingStatus.CANCELLED);
        bind(status, statuses.stream().map(UiText::status).collect(Collectors.toList()));
        for (View field : new View[]{guest, room, checkIn, checkOut, count}) field.setEnabled(editable);
        checkIn.setFocusable(false);
        checkOut.setFocusable(false);
        checkIn.setOnClickListener(v -> pick(true));
        checkOut.setOnClickListener(v -> pick(false));
        refreshDates();
        enqueue(api().secureApi().rooms(false), values -> {
            for (Room r : values) {
                if (r.active || (b != null && r.id.equals(b.roomId))) rooms.add(r);
            }
            bind(room, rooms.stream().map(UiText::room).collect(Collectors.toList()));
            if (b != null) for (int i = 0; i < rooms.size(); i++) {
                if (rooms.get(i).id.equals(b.roomId)) room.setSelection(i);
            }
            room.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                public void onItemSelected(AdapterView<?> v, View row, int i, long id) { refreshDates(); }
                public void onNothingSelected(AdapterView<?> v) { }
            });
            loadGuests(0);
        }, this::error);
    }

    private void loadGuests(int page) {
        enqueue(api().secureApi().guests(page, 100), data -> {
            guests.addAll(data.content);
            if (!data.last) { loadGuests(page + 1); return; }
            if (guests.isEmpty() || rooms.isEmpty()) {
                error("Добавьте гостя и активный номер в справочниках главного меню");
                return;
            }
            bind(guest, guests);
            if (original != null) for (int i = 0; i < guests.size(); i++) {
                if (guests.get(i).id.equals(original.guestId)) guest.setSelection(i);
            }
            save.setEnabled(true);
        }, this::error);
    }

    static <T> void bind(Spinner view, List<T> values) {
        ArrayAdapter<T> adapter = new ArrayAdapter<>(view.getContext(),
                android.R.layout.simple_spinner_item, values);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        view.setAdapter(adapter);
    }

    private void pick(boolean start) {
        LocalDate date = start ? arrival : departure;
        new DatePickerDialog(this, (v, y, m, d) -> {
            LocalDate choice = LocalDate.of(y, m + 1, d);
            if (start) {
                arrival = choice;
                if (!departure.isAfter(arrival)) departure = arrival.plusDays(1);
            } else departure = choice;
            refreshDates();
        }, date.getYear(), date.getMonthValue() - 1, date.getDayOfMonth()).show();
    }

    private void refreshDates() {
        checkIn.setText(arrival.toString());
        checkOut.setText(departure.toString());
        long nights = ChronoUnit.DAYS.between(arrival, departure);
        int index = room.getSelectedItemPosition();
        if (index < 0) return;
        Room r = rooms.get(index);
        TextView total = findViewById(R.id.total);
        total.setText(nights < 1 || nights > 60 ? "Выберите от 1 до 60 ночей"
                : "Ночей " + nights + " · По тарифу " + UiText.amount(
                        r.pricePerNight.multiply(java.math.BigDecimal.valueOf(nights))) + " ₽");
    }

    private void submit() {
        BookingRequest request = new BookingRequest();
        Room selected = rooms.get(room.getSelectedItemPosition());
        request.roomId = selected.id;
        request.guestId = guests.get(guest.getSelectedItemPosition()).id;
        request.checkIn = arrival.toString();
        request.checkOut = departure.toString();
        if (original == null && arrival.isBefore(LocalDate.now())) {
            error("Дата заезда уже прошла"); return;
        }
        long days = ChronoUnit.DAYS.between(arrival, departure);
        if (days < 1 || days > 60) { error("Выберите от 1 до 60 ночей"); return; }
        try { request.guestsCount = Integer.parseInt(count.getText().toString()); }
        catch (NumberFormatException ignored) { request.guestsCount = 0; }
        if (request.guestsCount < 1 || request.guestsCount > selected.capacity) {
            error("Допустимое число гостей от 1 до " + selected.capacity); return;
        }
        String value = code.getText().toString().trim();
        if (!value.isEmpty() && !value.matches("[a-zA-Z0-9-]{3,20}")) {
            error("Код должен содержать 3–20 латинских букв, цифр или дефисов"); return;
        }
        request.code = value.isEmpty() ? null : value;
        request.status = statuses.get(status.getSelectedItemPosition());
        request.prepaid = prepaid.isChecked();
        request.specialRequests = requests.getText().toString().trim();
        request.tags = Arrays.stream(tags.getText().toString().split(",")).map(String::trim)
                .filter(t -> !t.isEmpty()).collect(Collectors.toCollection(LinkedHashSet::new));
        if (original != null) request.version = original.version;
        save.setEnabled(false);
        enqueue(original == null ? api().secureApi().createBooking(request)
                        : api().secureApi().updateBooking(original.id, request),
                saved -> { message("Бронь " + saved.code + " сохранена"); finish(); },
                failure -> { save.setEnabled(true); error(failure); });
    }

    private void error(String reason) { errorDialog("Бронирование", reason); }
}
