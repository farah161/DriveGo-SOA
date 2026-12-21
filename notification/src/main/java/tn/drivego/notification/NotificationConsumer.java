package tn.drivego.notification;
import com.fasterxml.jackson.databind.ObjectMapper;import org.springframework.amqp.rabbit.annotation.RabbitListener;import org.springframework.jdbc.core.JdbcTemplate;import org.springframework.stereotype.Component;import tn.drivego.contracts.ReservationConfirmed;import org.slf4j.*;
@Component public class NotificationConsumer {
 private static final Logger LOG=LoggerFactory.getLogger(NotificationConsumer.class);private final JdbcTemplate db;private final ObjectMapper json;
 public NotificationConsumer(JdbcTemplate db,ObjectMapper json){this.db=db;this.json=json;}
 @RabbitListener(queues=ReservationConfirmed.QUEUE) public void receiveMessage(org.springframework.amqp.core.Message message)throws Exception{receive(new String(message.getBody(),java.nio.charset.StandardCharsets.UTF_8));}
 public void receive(String body)throws Exception{var event=json.readValue(body,ReservationConfirmed.class);int inserted=db.update("insert into notification(event_id,reservation_id,recipient) values(?,?,?) on conflict do nothing",event.eventId(),event.reservationId(),event.clientEmail());if(inserted==1)LOG.info("EMAIL SIMULÉ : confirmation {} envoyée à {}",event.reservationId(),event.clientEmail());else LOG.info("Événement déjà traité : {}",event.eventId());}
}