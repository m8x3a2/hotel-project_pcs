package ru.mirea.hotel.android.net;

import java.util.List;

import okhttp3.MultipartBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.Multipart;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Part;
import retrofit2.http.Path;
import retrofit2.http.Query;
import ru.mirea.hotel.android.model.ApiModels;

/**
 * Retrofit-контракт текущего Spring REST API Гостиница.
 *
 * <p>Все endpoint-методы собраны в одном интерфейсе, чтобы контракт Android-клиента
 * было проще сверять со Swagger/OpenAPI.</p>
 */
public interface HotelApi {
    @POST("auth/login")
    Call<ApiModels.AuthResponse> login(@Body ApiModels.LoginRequest request);

    @POST("auth/refresh")
    Call<ApiModels.AuthResponse> refresh(@Body ApiModels.RefreshRequest request);

    @POST("auth/logout")
    Call<Void> logout(@Body ApiModels.RefreshRequest request);

    @POST("auth/change-password")
    Call<Void> changePassword(@Body ApiModels.ChangePasswordRequest request);

    @POST("auth/change-initial-password")
    Call<Void> changeInitialPassword(@Body ApiModels.InitialPasswordChangeRequest request);

    @GET("auth/me")
    Call<ApiModels.CurrentUser> me();

    @GET("analytics/summary")
    Call<ApiModels.Analytics> analytics();

    @GET("bookings")
    Call<ApiModels.PageResponse<ApiModels.Booking>> bookings(
            @Query("q") String query,
            @Query("page") int page,
            @Query("size") int size,
            @Query("sort") String sort
    );

    @GET("bookings/{id}")
    Call<ApiModels.Booking> booking(@Path("id") String id);

    @POST("bookings")
    Call<ApiModels.Booking> createBooking(@Body ApiModels.BookingRequest request);

    @PUT("bookings/{id}")
    Call<ApiModels.Booking> updateBooking(@Path("id") String id,
                                          @Body ApiModels.BookingRequest request);

    @DELETE("bookings/{id}")
    Call<ApiModels.Booking> archiveBooking(@Path("id") String id);

    @POST("bookings/{id}/restore")
    Call<ApiModels.Booking> restoreBooking(@Path("id") String id);

    @DELETE("bookings/{id}/permanent")
    Call<Void> permanentDeleteBooking(@Path("id") String id, @Header("X-Confirm-Delete") String code);

    @POST("bookings/bulk")
    Call<ApiModels.BulkResult> bulk(@Body ApiModels.BulkRequest request);

    @GET("bookings/export")
    Call<ResponseBody> exportBookings(@Query("q") String query);

    @Multipart
    @POST("bookings/import/preview")
    Call<ApiModels.ImportPreview> previewImport(
            @Query("mode") ApiModels.ImportMode mode,
            @Part MultipartBody.Part file
    );

    @Multipart
    @POST("bookings/import/apply")
    Call<ApiModels.ImportResult> applyImport(
            @Query("mode") ApiModels.ImportMode mode,
            @Part MultipartBody.Part file
    );

    @GET("bookings/{bookingId}/notes")
    Call<List<ApiModels.Note>> notes(@Path("bookingId") String bookingId);

    @POST("bookings/{bookingId}/notes")
    Call<ApiModels.Note> createNote(@Path("bookingId") String bookingId,
                                    @Body ApiModels.NoteRequest request);

    @PUT("bookings/{bookingId}/notes/{noteId}")
    Call<ApiModels.Note> updateNote(@Path("bookingId") String bookingId,
                                    @Path("noteId") String noteId,
                                    @Body ApiModels.NoteRequest request);

    @DELETE("bookings/{bookingId}/notes/{noteId}")
    Call<Void> deleteNote(@Path("bookingId") String bookingId,
                          @Path("noteId") String noteId);

    @GET("rooms")
    Call<List<ApiModels.Room>> rooms(@Query("activeOnly") boolean activeOnly);

    @POST("rooms")
    Call<ApiModels.Room> createRoom(@Body ApiModels.RoomRequest request);

    @PUT("rooms/{id}")
    Call<ApiModels.Room> updateRoom(@Path("id") String id,
                                      @Body ApiModels.RoomRequest request);

    @PATCH("rooms/{id}/active")
    Call<ApiModels.Room> setRoomActive(@Path("id") String id,
                                         @Query("active") boolean active,
                                         @Query("version") long version);

    @GET("admin/users")
    Call<ApiModels.PageResponse<ApiModels.User>> users(@Query("page") int page,
                                                        @Query("size") int size,
                                                        @Query("sort") String sort);

    @POST("admin/users")
    Call<ApiModels.TemporaryPasswordResponse> createUser(@Body ApiModels.CreateUserRequest request);

    @PUT("admin/users/{id}")
    Call<ApiModels.User> updateUser(@Path("id") String id,
                                    @Body ApiModels.UpdateUserRequest request);

    @POST("admin/users/{id}/reset-password")
    Call<ApiModels.TemporaryPasswordResponse> resetUserPassword(@Path("id") String id);

    @GET("guests")
    Call<ApiModels.PageResponse<ApiModels.Guest>> guests(@Query("page") int page, @Query("size") int size);

    @POST("guests")
    Call<ApiModels.Guest> createGuest(@Body ApiModels.Guest guest);

    @PUT("guests/{id}")
    Call<ApiModels.Guest> updateGuest(@Path("id") String id, @Body ApiModels.Guest guest);

    @GET("admin/audit")
    Call<ApiModels.PageResponse<ApiModels.Audit>> audit(@Query("q") String query,
                                                         @Query("page") int page,
                                                         @Query("size") int size,
                                                         @Query("sort") String sort);
}
