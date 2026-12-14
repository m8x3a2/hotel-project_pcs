package ru.mirea.hotel.android.util;

import org.junit.Test;

import java.math.BigDecimal;
import java.util.EnumSet;

import ru.mirea.hotel.android.model.ApiModels;

import static org.junit.Assert.assertEquals;

/** Проверяет локализацию текущего backend-контракта. */
public class UiTextTest {
    @Test public void bookingStatus() {
        assertEquals("Подтверждена", UiText.status(ApiModels.BookingStatus.CONFIRMED));
    }

    @Test
    public void localizesRoles() {
        assertEquals("Администратор", UiText.role(ApiModels.Role.ADMIN));
        assertEquals("Менеджер", UiText.role(ApiModels.Role.MANAGER));
        assertEquals("Наблюдатель", UiText.role(ApiModels.Role.VIEWER));
        assertEquals("Менеджер, Администратор",
                UiText.roles(EnumSet.of(ApiModels.Role.ADMIN, ApiModels.Role.MANAGER)));
    }

    @Test
    public void localizesNotApplicableRisk() {
        assertEquals("Не применяется", UiText.risk(ApiModels.RiskLevel.NOT_APPLICABLE));
    }

    @Test
    public void formatsRoomPrice() {
        assertEquals("68.5", UiText.amount(new BigDecimal("68.50")));
        assertEquals("100", UiText.amount(new BigDecimal("100.00")));
    }
}
