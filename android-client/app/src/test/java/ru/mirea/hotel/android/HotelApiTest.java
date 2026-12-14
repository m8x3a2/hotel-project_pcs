package ru.mirea.hotel.android;

import com.google.gson.Gson;
import org.junit.Test;
import java.util.EnumSet;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;
import ru.mirea.hotel.android.model.ApiModels.*;
import ru.mirea.hotel.android.net.HotelApi;
import static org.junit.Assert.*;

public class HotelApiTest {
    private final HotelApi api = new Retrofit.Builder().baseUrl("https://example.invalid/api/")
            .addConverterFactory(GsonConverterFactory.create()).validateEagerly(true)
            .build().create(HotelApi.class);

    @Test public void permanentDeleteConfirmsBookingCode() {
        var request = api.permanentDeleteBooking("abc", "BK-000011").request();
        assertEquals("DELETE", request.method());
        assertEquals("/api/bookings/abc/permanent", request.url().encodedPath());
        assertEquals("BK-000011", request.header("X-Confirm-Delete"));
    }

    @Test public void listUsesServerFiltersAndPage() {
        var url = api.bookings("архив:да", 1, 10, "checkIn,desc").request().url();
        assertEquals("архив:да", url.queryParameter("q"));
        assertEquals("1", url.queryParameter("page"));
        assertEquals("10", url.queryParameter("size"));
    }

    @Test public void bookingIncludesVersionAndComputedRisk() {
        var b = new Gson().fromJson("{\"version\":3,\"riskLevel\":\"HIGH\",\"status\":\"CREATED\"}", Booking.class);
        assertEquals(Long.valueOf(3), b.version);
        assertEquals(RiskLevel.HIGH, b.riskLevel);
        assertEquals(BookingStatus.CREATED, b.status);
    }

    @Test public void rolePermissions() {
        CurrentUser user = new CurrentUser();
        user.roles = EnumSet.of(Role.VIEWER);
        assertFalse(user.canEdit());
        user.roles = EnumSet.of(Role.MANAGER);
        assertTrue(user.canEdit());
        assertFalse(user.isAdmin());
        user.roles = EnumSet.of(Role.ADMIN);
        assertTrue(user.isAdmin());
        assertTrue(user.canEdit());
    }
}
