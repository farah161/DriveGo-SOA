package tn.drivego.reservation;
import tn.drivego.contracts.fleet.*;import io.grpc.*;import java.time.LocalDate;import java.util.concurrent.TimeUnit;import org.springframework.stereotype.Component;import org.springframework.beans.factory.annotation.Value;import jakarta.annotation.PreDestroy;
@Component public class FleetClient {
 private final ManagedChannel channel;private final FleetServiceGrpc.FleetServiceBlockingStub base;
 public FleetClient(@Value("${drivego.fleet-target}") String target){channel=ManagedChannelBuilder.forTarget(target).usePlaintext().build();base=FleetServiceGrpc.newBlockingStub(channel);}
 private FleetServiceGrpc.FleetServiceBlockingStub stub(){return base.withDeadlineAfter(2,TimeUnit.SECONDS);}
 private AvailabilityRequest period(String id,LocalDate a,LocalDate b){return AvailabilityRequest.newBuilder().setVehicleId(id).setStartDate(a.toString()).setEndDate(b.toString()).build();}
 public boolean check(String id,LocalDate a,LocalDate b){return stub().checkAvailability(period(id,a,b)).getAvailable();}
 public Vehicle get(String id){return stub().getVehicle(VehicleRequest.newBuilder().setVehicleId(id).build());}
 public java.util.List<Vehicle> list(){return stub().listVehicles(Empty.getDefaultInstance()).getVehiclesList();}
 public boolean hold(String rid,String id,LocalDate a,LocalDate b){return stub().holdVehicle(HoldRequest.newBuilder().setReservationId(rid).setPeriod(period(id,a,b)).build()).getAvailable();}
 public void release(String rid){stub().releaseVehicle(ReleaseRequest.newBuilder().setReservationId(rid).build());}
 public java.util.Iterator<Position> positions(String id){return base.withDeadlineAfter(70,TimeUnit.SECONDS).streamVehiclePosition(VehicleRequest.newBuilder().setVehicleId(id).build());}
 @PreDestroy void stop(){channel.shutdownNow();}
}