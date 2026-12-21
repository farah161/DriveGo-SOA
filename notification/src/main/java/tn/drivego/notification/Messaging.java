package tn.drivego.notification;
import org.springframework.amqp.core.*;import org.springframework.context.annotation.*;import tn.drivego.contracts.ReservationConfirmed;
@Configuration public class Messaging {
 @Bean DirectExchange events(){return new DirectExchange(ReservationConfirmed.EXCHANGE,true,false);}
 @Bean Queue confirmations(){return QueueBuilder.durable(ReservationConfirmed.QUEUE).deadLetterExchange("drivego.dead").build();}
 @Bean DirectExchange deadExchange(){return new DirectExchange("drivego.dead",true,false);}
 @Bean Queue deadQueue(){return QueueBuilder.durable("drivego.notification.dead").build();}
 @Bean Binding binding(Queue confirmations,DirectExchange events){return BindingBuilder.bind(confirmations).to(events).with(ReservationConfirmed.ROUTING_KEY);}
 @Bean Binding deadBinding(Queue deadQueue,DirectExchange deadExchange){return BindingBuilder.bind(deadQueue).to(deadExchange).with(ReservationConfirmed.ROUTING_KEY);}
}