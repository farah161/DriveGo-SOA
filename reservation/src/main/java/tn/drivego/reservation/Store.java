
package tn.drivego.reservation;

import static tn.drivego.reservation.Models.*;

import java.util.*;
import java.time.LocalDate;

import org.springframework.jdbc.core.*;
import org.springframework.stereotype.Repository;
import org.springframework.http.HttpStatus;

@Repository
public class Store {

    final JdbcTemplate db;

    public Store(JdbcTemplate db) {
        this.db = db;
    }

    public record OutboxItem(String id, String body) {}

    final RowMapper<Client> client = (r, n) ->
        new Client(
            r.getString("id"),
            r.getString("name"),
            r.getString("email"),
            r.getString("phone")
        );

    final RowMapper<Booking> booking = (r, n) ->
        new Booking(
            r.getString("id"),
            r.getString("client_id"),
            r.getString("vehicle_id"),
            r.getObject("start_date", LocalDate.class),
            r.getObject("end_date", LocalDate.class),
            r.getLong("amount_cents"),
            Status.valueOf(r.getString("status")),
            r.getString("payment_id"),
            r.getString("message"),
            r.getString("note")
        );

    private <T> T first(List<T> list) {
        if (list.isEmpty())
            throw new ApiException(HttpStatus.NOT_FOUND, "Ressource introuvable");
        return list.get(0);
    }

    public List<Client> clients() {
        return db.query("select * from client order by name", client);
    }

    public Client client(String id) {
        return first(db.query("select * from client where id=?", client, id));
    }

    public Client create(ClientInput q) {
        String id = UUID.randomUUID().toString();
        db.update("insert into client values(?,?,?,?)",
            id, q.name(), q.email(), q.phone());
        return client(id);
    }

    public Client update(String id, ClientInput q) {
        client(id);
        db.update("update client set name=?,email=?,phone=? where id=?",
            q.name(), q.email(), q.phone(), id);
        return client(id);
    }

    public void delete(String id) {
        client(id);
        db.update("delete from client where id=?", id);
    }

    public List<Booking> bookings() {
        return db.query("select * from reservation order by created_at desc", booking);
    }

    public Booking booking(String id) {
        return first(db.query("select * from reservation where id=?", booking, id));
    }

    public void insert(String id, BookingInput q, long amount) {
        db.update(
            "insert into reservation(id,client_id,vehicle_id,start_date,end_date,amount_cents,status,note) values(?,?,?,?,?,?,'PENDING',?)",
            id, q.clientId(), q.vehicleId(), q.startDate(), q.endDate(), amount, q.note()
        );
    }

    public void status(String id, Status state, String payment, String msg) {
        db.update(
            "update reservation set status=?,payment_id=coalesce(?,payment_id),message=? where id=?",
            state.name(), payment, msg, id
        );
    }

    public void note(String id, String note) {
        db.update("update reservation set note=? where id=?", note, id);
    }

    // Outbox operations: database access stays inside the repository proxy
    public List<OutboxItem> pendingOutbox() {
        return db.query(
            "select event_id,payload from outbox where published=false order by created_at limit 20",
            (r, n) -> new OutboxItem(r.getString(1), r.getString(2))
        );
    }

    public void markOutboxPublished(String id) {
        db.update("update outbox set published=true where event_id=?", id);
    }
}
