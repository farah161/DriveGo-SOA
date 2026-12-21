package tn.drivego.contracts;
import org.junit.jupiter.api.Test;
import tn.drivego.contracts.fleet.*;
import tn.drivego.contracts.payment.ProcessPaymentRequest;
import jakarta.xml.bind.JAXBContext;
import javax.xml.validation.SchemaFactory;
import javax.xml.XMLConstants;
import java.io.StringWriter;
import static org.junit.jupiter.api.Assertions.*;
class ContractTest {
 @Test void protoRoundTrip() throws Exception {
  var q=AvailabilityRequest.newBuilder().setVehicleId("V001").setStartDate("2027-01-01").setEndDate("2027-01-03").build();
  assertEquals(q,AvailabilityRequest.parseFrom(q.toByteArray()));
  assertEquals(io.grpc.MethodDescriptor.MethodType.SERVER_STREAMING,FleetServiceGrpc.getStreamVehiclePositionMethod().getType());
 }
 @Test void generatedSoapClassMatchesSchema() throws Exception {
  var q=new ProcessPaymentRequest();q.setReservationId("r1");q.setAmountCents(5000L);q.setCardToken("TEST_OK");
  var marshaller=JAXBContext.newInstance(ProcessPaymentRequest.class).createMarshaller();
  marshaller.setSchema(SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI).newSchema(getClass().getResource("/wsdl/payment.xsd")));
  var out=new StringWriter();marshaller.marshal(q,out);assertTrue(out.toString().contains("TEST_OK"));
 }
}
