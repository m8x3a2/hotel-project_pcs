package ru.mirea.hotel.android.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.Window;
import android.view.WindowManager;
import ru.mirea.hotel.android.BuildConfig;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.function.Consumer;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import ru.mirea.hotel.android.HotelApp;
import ru.mirea.hotel.android.model.ApiModels;
import ru.mirea.hotel.android.net.ApiErrorUtil;
import ru.mirea.hotel.android.net.ApiProvider;

/**
 * Базовая Activity экранов Гостиница.
 *
 * <p>В release FLAG_SECURE блокирует снимки и предпросмотр экранов с
 * персональными данными. Здесь же обрабатываются ошибки Retrofit
 * ошибок, чтобы Activity не показывали пользователю сырые HTTP/Java детали.</p>
 */
public abstract class SecureActivity extends AppCompatActivity {

    @Override
    protected void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        protectWindow(getWindow());
    }

    protected static void protectWindow(Window window) {
        if (!BuildConfig.DEBUG) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        }
    }

    @Override public void setContentView(int layout) {
        super.setContentView(layout);
        android.view.View root = findViewById(android.R.id.content);
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            androidx.core.graphics.Insets bars = insets.getInsets(
                    androidx.core.view.WindowInsetsCompat.Type.systemBars()
                    | androidx.core.view.WindowInsetsCompat.Type.displayCutout());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
    }

    protected final ApiProvider api() {
        return ((HotelApp) getApplication()).api();
    }

    protected final ApiModels.CurrentUser currentUser() {
        return api().session().user();
    }

    /** Переводит пользователя на login, если access-сессия отсутствует. */
    protected final boolean requireSession() {
        if (api().session().hasAccessToken() && currentUser() != null) return true;

        Intent intent = new Intent(this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
        return false;
    }

    protected final void message(String text) {
        Toast.makeText(this, text, Toast.LENGTH_LONG).show();
    }

    protected final void errorDialog(String title, String text) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setMessage(text)
                .setPositiveButton("Понятно", null)
                .show();
    }

    /**
     * Унифицированный async вызов. Retrofit на Android возвращает callback на main thread.
     * При окончательном 401 локальная сессия очищается и открывается экран входа.
     */
    protected final <T> void enqueue(Call<T> call,
                                     Consumer<T> success,
                                     Consumer<String> failure) {
        call.enqueue(new Callback<>() {
            @Override
            public void onResponse(Call<T> source, Response<T> response) {
                if (isFinishing() || isDestroyed()) return;
                if (response.isSuccessful()) {
                    success.accept(response.body());
                    return;
                }

                String text = ApiErrorUtil.message(response);
                if (response.code() == 401) {
                    api().session().clear();

                    /*
                     * Для защищённого экрана окончательный 401 означает, что refresh
                     * уже не помог. Стек Activity очищается, после чего открывается
                     * экран входа, чтобы не оставлять устаревшие данные на экране.
                     */
                    if (!(SecureActivity.this instanceof LoginActivity)) {
                        Intent intent = new Intent(SecureActivity.this, LoginActivity.class);
                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(intent);
                        finish();
                    }
                }
                failure.accept(text);
            }

            @Override
            public void onFailure(Call<T> source, Throwable throwable) {
                if (isFinishing() || isDestroyed()) return;
                failure.accept(ApiErrorUtil.throwable(throwable));
            }
        });
    }
}
