package ru.mirea.hotel.android.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;
import java.util.Locale;
import java.util.stream.Collectors;

import ru.mirea.hotel.android.model.ApiModels;

/**
 * Единая локализация технических enum-кодов backend для Android UI.
 *
 * <p>JSON enum-коды остаются без изменений, а русские названия задаются только
 * на уровне интерфейса.</p>
 */
public final class UiText {
    private UiText() {
    }

    public static String role(ApiModels.Role role) {
        if (role == null) return "—";
        return switch (role) {
            case ADMIN -> "Администратор";
            case MANAGER -> "Менеджер";
            case VIEWER -> "Наблюдатель";
        };
    }

    public static String roles(Collection<ApiModels.Role> roles) {
        if (roles == null || roles.isEmpty()) return "—";
        return roles.stream().map(UiText::role).collect(Collectors.joining(", "));
    }

    public static String status(ApiModels.BookingStatus status) {
        if (status == null) return "—";
        return switch (status) {
            case CREATED -> "Создана";
            case CONFIRMED -> "Подтверждена";
            case COMPLETED -> "Завершена";
            case CANCELLED -> "Отменена";
        };
    }

    public static String risk(ApiModels.RiskLevel risk) {
        if (risk == null) return "—";
        return switch (risk) {
            case NOT_APPLICABLE -> "Не применяется";
            case LOW -> "Низкий";
            case MEDIUM -> "Средний";
            case HIGH -> "Высокий";
            case CRITICAL -> "Критический";
        };
    }

    /** Форматирует сумму без лишних нулей после целого значения. */
    public static String amount(BigDecimal value) {
        if (value == null) return "—";
        BigDecimal normalized = value.setScale(2, RoundingMode.HALF_UP).stripTrailingZeros();
        return normalized.toPlainString();
    }

    public static String yesNo(boolean value) {
        return value ? "Да" : "Нет";
    }

    public static String type(ApiModels.RoomType type) {
        return switch (type) {
            case STANDARD -> "Стандарт";
            case DELUXE -> "Делюкс";
            case SUITE -> "Люкс";
        };
    }

    public static String room(ApiModels.Room room) {
        return "№ " + room.roomNumber + " · " + type(room.roomType)
                + " · до " + room.capacity + " чел. · " + amount(room.pricePerNight) + " ₽/ночь";
    }

    public static String auditEvent(String eventType) {
        if (eventType == null) return "—";
        return switch (eventType) {
            case "LOGIN_SUCCESS" -> "Успешный вход";
            case "LOGIN_FAILED" -> "Неудачный вход";
            case "LOGOUT" -> "Выход";
            case "PASSWORD_CHANGED" -> "Смена пароля";
            case "INITIAL_PASSWORD_CHANGED" -> "Установка постоянного пароля";
            case "BOOKING_CREATED" -> "Создание брони";
            case "BOOKING_UPDATED" -> "Изменение брони";
            case "BOOKING_ARCHIVED" -> "Архивирование брони";
            case "BOOKING_RESTORED" -> "Восстановление брони";
            case "USER_CREATED" -> "Создание пользователя";
            case "USER_UPDATED" -> "Изменение пользователя";
            case "USER_PASSWORD_RESET" -> "Сброс пароля пользователя";
            default -> eventType.toLowerCase(Locale.ROOT).replace('_', ' ');
        };
    }
}
