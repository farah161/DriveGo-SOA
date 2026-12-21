package tn.drivego.reservation;
import jakarta.validation.constraints.*;import java.time.LocalDate;
public final class Models {
 private Models(){}
 public enum Status {PENDING,CONFIRMED,PENDING_PAYMENT,CANCELLED}
 public record Client(String id,String name,String email,String phone){}
 public record ClientInput(@NotBlank @Size(max=120) String name,@NotBlank @Email @Size(max=254) String email,@Size(max=40) String phone){}
 public record Booking(String id,String clientId,String vehicleId,LocalDate startDate,LocalDate endDate,long amountCents,Status status,String paymentId,String message,String note){}
 public record BookingInput(@NotBlank String clientId,@NotBlank String vehicleId,@NotNull LocalDate startDate,@NotNull LocalDate endDate,@NotBlank @Size(max=40) String cardToken,@Size(max=500) String note){}
 public record BookingUpdate(@Size(max=500) String note,@Size(max=40) String cardToken){}
 public record VehicleView(String id,String name,String category,long dailyPriceCents,String transmission,int seats,Boolean available){}
}