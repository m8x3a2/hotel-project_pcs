package ru.mirea.hotel.android.ui;

import android.content.Intent;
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

import java.util.List;

import ru.mirea.hotel.android.R;
import ru.mirea.hotel.android.model.ApiModels;
import ru.mirea.hotel.android.ui.adapter.NoteAdapter;
import ru.mirea.hotel.android.util.UiText;

/** Карточка брони, архивирование и CRUD заметок о брони. */
public final class BookingDetailActivity extends SecureActivity {
    public static final String EXTRA_BOOKING_ID = "booking_id";

    private String bookingId;
    private ApiModels.Booking booking;
    private TextView details;
    private View edit;
    private TextView archive;
    private View permanentDelete;
    private View addNote;
    private View notesSection;
    private NoteAdapter noteAdapter;

    @Override
    protected void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        if (!requireSession()) return;
        setContentView(R.layout.activity_booking_detail);

        bookingId = getIntent().getStringExtra(EXTRA_BOOKING_ID);
        if (bookingId == null || bookingId.trim().isEmpty()) {
            message("Не указан идентификатор брони");
            finish();
            return;
        }

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());
        details = findViewById(R.id.details);
        edit = findViewById(R.id.edit);
        archive = findViewById(R.id.archive);
        permanentDelete = findViewById(R.id.permanentDelete);
        addNote = findViewById(R.id.addNote);
        notesSection = findViewById(R.id.notesSection);

        noteAdapter = new NoteAdapter(this::editNote);
        RecyclerView notes = findViewById(R.id.notes);
        notes.setLayoutManager(new LinearLayoutManager(this));
        notes.setAdapter(noteAdapter);

        edit.setVisibility(currentUser().canEdit() ? View.VISIBLE : View.GONE);
        archive.setVisibility(currentUser().canEdit() ? View.VISIBLE : View.GONE);
        addNote.setVisibility(currentUser().canEdit() ? View.VISIBLE : View.GONE);
        notesSection.setVisibility(View.VISIBLE);
        permanentDelete.setVisibility(View.GONE);

        edit.setOnClickListener(v -> {
            Intent intent = new Intent(this, BookingEditActivity.class);
            intent.putExtra(BookingEditActivity.EXTRA_BOOKING_ID, bookingId);
            startActivity(intent);
        });
        archive.setOnClickListener(v -> toggleArchive());
        permanentDelete.setOnClickListener(v -> permanentDelete());
        addNote.setOnClickListener(v -> editNote(null));
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (api().session().hasAccessToken()) loadBooking();
    }

    private void loadBooking() {
        enqueue(
                api().secureApi().booking(bookingId),
                result -> {
                    booking = result;
                    if (booking == null) {
                        errorDialog("Бронь", "Карточка не найдена");
                        return;
                    }
                    renderBooking();
                    loadNotes();
                },
                failure -> errorDialog("Не удалось загрузить карточку", failure)
        );
    }

    private void renderBooking() {
        StringBuilder text = new StringBuilder();
        text.append(booking.code).append(" · ").append(booking.guestName).append("\n\n");
        append(text, "Номер", booking.roomNumber + " · " + UiText.type(booking.roomType));
        append(text, "Проживание", booking.checkIn + " — " + booking.checkOut);
        append(text, "Ночей", String.valueOf(booking.nights));
        append(text, "Гостей", String.valueOf(booking.guestsCount));
        append(text, "Статус", UiText.status(booking.status));
        append(text, "Стоимость", UiText.amount(booking.totalPrice) + " ₽");
        append(text, "Предоплата", UiText.yesNo(booking.prepaid));
        append(text, "Риск отмены", UiText.risk(booking.riskLevel));
        append(text, "Email", booking.guestEmail);
        append(text, "Телефон", booking.guestPhone);
        append(text, "Пожелания", booking.specialRequests);
        edit.setVisibility(currentUser().canEdit() && !booking.archived ? View.VISIBLE : View.GONE);
        append(text, "Теги", booking.tags == null || booking.tags.isEmpty() ? "—" : String.join(", ", booking.tags));
        append(text, "Архив", UiText.yesNo(booking.archived));
        append(text, "Обновлено", booking.updatedAt);
        details.setText(text.toString());

        archive.setText(booking.archived ? "Восстановить" : "В архив");
        permanentDelete.setVisibility(currentUser().isAdmin() && booking.archived ? View.VISIBLE : View.GONE);
    }

    private void toggleArchive() {
        if (booking == null) return;
        String title = booking.archived ? "Восстановить карточку?" : "Переместить карточку в архив?";
        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setMessage("Операция будет записана в журнал аудита.")
                .setNegativeButton("Отмена", null)
                .setPositiveButton(booking.archived ? "Восстановить" : "В архив", (d, w) -> {
                    if (booking.archived) {
                        enqueue(api().secureApi().restoreBooking(bookingId), value -> {
                            booking = value;
                            renderBooking();
                            message("Карточка восстановлена");
                        }, failure -> errorDialog("Операция не выполнена", failure));
                    } else {
                        enqueue(api().secureApi().archiveBooking(bookingId), value -> {
                            booking = value;
                            renderBooking();
                            message("Карточка перемещена в архив");
                        }, failure -> errorDialog("Операция не выполнена", failure));
                    }
                })
                .show();
    }

    private void permanentDelete() {
        if (!currentUser().isAdmin() || booking == null || !booking.archived) return;
        new MaterialAlertDialogBuilder(this)
                .setTitle("Удалить навсегда?")
                .setMessage("Это необратимая административная операция. Используйте её только для ошибочно созданных данных.")
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Удалить", (d, w) -> enqueue(
                        api().secureApi().permanentDeleteBooking(bookingId, booking.code),
                        unused -> {
                            message("Карточка удалена");
                            finish();
                        },
                        failure -> errorDialog("Удаление не выполнено", failure)
                ))
                .show();
    }

    private void loadNotes() {
        enqueue(
                api().secureApi().notes(bookingId),
                notes -> noteAdapter.submit(notes),
                failure -> errorDialog("Не удалось загрузить заметки", failure)
        );
    }

    /** Один диалог обслуживает создание, изменение и удаление заметки. */
    private void editNote(@Nullable ApiModels.Note note) {
        if (!currentUser().canEdit() || (note != null && !currentUser().isAdmin()
                && !currentUser().id.equals(note.authorId))) return;
        View view = getLayoutInflater().inflate(R.layout.dialog_note, null, false);
        EditText body = view.findViewById(R.id.noteBody);
        CheckBox pinned = view.findViewById(R.id.notePinned);
        TextView error = view.findViewById(R.id.noteError);

        if (note != null) {
            body.setText(note.body);
            pinned.setChecked(note.pinned);
        }

        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(this)
                .setTitle(note == null ? "Новая заметка" : "Изменение заметки")
                .setView(view)
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Сохранить", null);

        if (note != null) {
            builder.setNeutralButton("Удалить", null);
        }

        androidx.appcompat.app.AlertDialog dialog = builder.create();
        dialog.setOnShowListener(ignored -> {
            dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                String text = body.getText() == null ? "" : body.getText().toString().trim();
                if (text.trim().isEmpty()) {
                    error.setText("Введите текст заметки");
                    error.setVisibility(View.VISIBLE);
                    return;
                }

                ApiModels.NoteRequest request = new ApiModels.NoteRequest(
                        text,
                        pinned.isChecked(),
                        note == null ? null : note.version
                );

                if (note == null) {
                    enqueue(api().secureApi().createNote(bookingId, request), saved -> {
                        dialog.dismiss();
                        loadNotes();
                    }, failure -> showError(error, failure));
                } else {
                    enqueue(api().secureApi().updateNote(bookingId, note.id, request), saved -> {
                        dialog.dismiss();
                        loadNotes();
                    }, failure -> showError(error, failure));
                }
            });

            if (note != null) {
                dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v ->
                        new MaterialAlertDialogBuilder(this)
                                .setTitle("Удалить заметку?")
                                .setNegativeButton("Отмена", null)
                                .setPositiveButton("Удалить", (d, w) -> enqueue(
                                        api().secureApi().deleteNote(bookingId, note.id),
                                        unused -> {
                                            dialog.dismiss();
                                            loadNotes();
                                        },
                                        failure -> showError(error, failure)
                                ))
                                .show());
            }
        });
        dialog.show();
    }

    private static void append(StringBuilder out, String label, @Nullable String value) {
        out.append(label).append(": ").append(value == null || value.trim().isEmpty() ? "—" : value).append('\n');
    }

    private static void showError(TextView view, String text) {
        view.setText(text);
        view.setVisibility(View.VISIBLE);
    }
}
