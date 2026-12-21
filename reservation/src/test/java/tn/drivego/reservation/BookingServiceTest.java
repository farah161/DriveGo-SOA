
package tn.drivego.reservation;

import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;
import static tn.drivego.reservation.Models.*;

import java.time.LocalDate;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import tn.drivego.contracts.fleet.Vehicle;
import org.springframework.ws.client.WebServiceIOException;

class BookingServiceTest {

    @Test
    void fallback() {
        var store = mock(Store.class);
        var fleet = mock(FleetClient.class);
        var pay = mock(PaymentClient.class);
        var db = mock(JdbcTemplate.class);

        var svc = new BookingService(
            store, fleet, pay,
            mock(TransactionTemplate.class),
            new ObjectMapper(),
            db
        );

        var d = LocalDate.now().plusDays(1);
        var b = new Booking(
            "r", "c", "V001", d, d.plusDays(2),
            7800, Status.PENDING_PAYMENT, null, null, null
        );

        when(store.booking("r")).thenReturn(b);
        when(fleet.hold("r", "V001", d, d.plusDays(2))).thenReturn(true);
        when(pay.pay("r", 7800, "TEST_OK"))
            .thenThrow(new WebServiceIOException("offline"));

        assertEquals(
            Status.PENDING_PAYMENT,
            svc.update("r", new BookingUpdate(null, "TEST_OK")).status()
        );

        verify(store).status(
            eq("r"),
            eq(Status.PENDING_PAYMENT),
            isNull(),
            contains("indisponible")
        );
    }

    @Test
    void unavailable() {
        var store = mock(Store.class);
        var fleet = mock(FleetClient.class);
        var pay = mock(PaymentClient.class);
        var db = mock(JdbcTemplate.class);

        var svc = new BookingService(
            store, fleet, pay,
            mock(TransactionTemplate.class),
            new ObjectMapper(),
            db
        );

        var d = LocalDate.now().plusDays(1);

        when(fleet.check("V001", d, d.plusDays(1))).thenReturn(false);

        assertThrows(
            ApiException.class,
            () -> svc.create(
                new BookingInput("c", "V001", d, d.plusDays(1), "TEST_OK", null)
            )
        );

        verifyNoInteractions(pay);
    }
}
