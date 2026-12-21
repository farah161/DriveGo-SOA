package tn.drivego.payment;
public class PaymentFault extends RuntimeException {final String kind;public PaymentFault(String kind,String message){super(message);this.kind=kind;}}