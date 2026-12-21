
package tn.drivego.reservation;

import org.springframework.stereotype.Component;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import tn.drivego.contracts.ReservationConfirmed;
import org.slf4j.*;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

@Component
public class OutboxPublisher {

    private static final Logger LOG = LoggerFactory.getLogger(OutboxPublisher.class);

    private final JdbcTemplate db;
    private final RabbitTemplate rabbit;

    public OutboxPublisher(JdbcTemplate db, RabbitTemplate rabbit) {
        this.db = db;
        this.rabbit = rabbit;

        LOG.info("DIAGNOSTIC OUTBOX: JdbcTemplate null = {}", db == null);
    }

    record Item(String id, String body) {}

    @Scheduled(fixedDelay = 3000)
    public void publish() {
        for (var item : db.query(
                "select event_id,payload from outbox where published=false order by created_at limit 20",
                (r, n) -> new Item(r.getString(1), r.getString(2)))) {

            try {
                var props = new MessageProperties();
                props.setContentType(MessageProperties.CONTENT_TYPE_JSON);
                props.setContentEncoding("UTF-8");
                props.setDeliveryMode(MessageDeliveryMode.PERSISTENT);
                props.setMessageId(item.id());

                var corr = new CorrelationData(item.id());

                rabbit.send(
                        ReservationConfirmed.EXCHANGE,
                        ReservationConfirmed.ROUTING_KEY,
                        new Message(item.body().getBytes(StandardCharsets.UTF_8), props),
                        corr
                );

                if (corr.getFuture().get(5, TimeUnit.SECONDS).isAck()
                        && corr.getReturned() == null) {
                    db.update(
                            "update outbox set published=true where event_id=?",
                            item.id()
                    );
                }

            } catch (Exception e) {
                LOG.warn("Événement en attente : {}", item.id(), e);
            }
        }
    }
}
