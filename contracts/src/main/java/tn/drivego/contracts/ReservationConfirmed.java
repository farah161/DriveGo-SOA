package tn.drivego.contracts;
public record ReservationConfirmed(String eventId, String reservationId, String clientEmail, String vehicleId, long amountCents, String confirmedAt) {
 public static final String EXCHANGE="drivego.events", ROUTING_KEY="reservation.confirmed", QUEUE="drivego.notification.confirmed";
}