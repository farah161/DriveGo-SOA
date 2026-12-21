package tn.drivego.reservation;
import static tn.drivego.reservation.Models.*;import org.springframework.web.bind.annotation.*;import org.springframework.http.*;import org.springframework.format.annotation.DateTimeFormat;import jakarta.validation.Valid;import java.time.LocalDate;import java.util.*;import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;import java.util.concurrent.*;import jakarta.annotation.PreDestroy;
@RestController @RequestMapping("/api/v1") public class ApiController {
 private final Store store;private final BookingService bookings;private final FleetClient fleet;private final ExecutorService streams=Executors.newFixedThreadPool(8);
 public ApiController(Store store,BookingService bookings,FleetClient fleet){this.store=store;this.bookings=bookings;this.fleet=fleet;}
 @GetMapping("/clients") public List<Client> clients(){return store.clients();}
 @GetMapping("/clients/{id}") public Client client(@PathVariable String id){return store.client(id);}
 @PostMapping("/clients") @ResponseStatus(HttpStatus.CREATED) public Client create(@Valid @RequestBody ClientInput q){return store.create(q);}
 @PutMapping("/clients/{id}") public Client update(@PathVariable String id,@Valid @RequestBody ClientInput q){return store.update(id,q);}
 @DeleteMapping("/clients/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void delete(@PathVariable String id){store.delete(id);}
 @GetMapping("/reservations") public List<Booking> reservations(){return store.bookings();}
 @GetMapping("/reservations/{id}") public Booking reservation(@PathVariable String id){return store.booking(id);}
 @PostMapping("/reservations") @ResponseStatus(HttpStatus.CREATED) public Booking reserve(@Valid @RequestBody BookingInput q){return bookings.create(q);}
 @PutMapping("/reservations/{id}") public Booking change(@PathVariable String id,@Valid @RequestBody BookingUpdate q){return bookings.update(id,q);}
 @DeleteMapping("/reservations/{id}") public Booking cancel(@PathVariable String id){return bookings.cancel(id);}
 @GetMapping("/vehicles") public List<VehicleView> vehicles(@RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate startDate,@RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate endDate){return bookings.vehicles(startDate,endDate);}
 @GetMapping(value="/vehicles/{id}/position",produces=MediaType.TEXT_EVENT_STREAM_VALUE) public SseEmitter gps(@PathVariable String id){fleet.get(id);var emitter=new SseEmitter(75000L);var task=streams.submit(()->{try{var it=fleet.positions(id);while(!Thread.currentThread().isInterrupted()&&it.hasNext()){var p=it.next();emitter.send(SseEmitter.event().name("position").data(Map.of("vehicleId",p.getVehicleId(),"latitude",p.getLatitude(),"longitude",p.getLongitude(),"timestamp",p.getTimestamp())));}emitter.complete();}catch(Exception e){emitter.completeWithError(e);}});emitter.onCompletion(()->task.cancel(true));emitter.onTimeout(()->task.cancel(true));emitter.onError(e->task.cancel(true));return emitter;}
 @PreDestroy void stop(){streams.shutdownNow();}
}