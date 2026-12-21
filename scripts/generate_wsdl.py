#!/usr/bin/env python3
"""Contract-first: regenerate the document/literal SOAP 1.1 WSDL from payment.xsd."""
from pathlib import Path
import xml.etree.ElementTree as ET
p=Path(__file__).resolve().parents[1]/'contracts/src/main/resources/wsdl/payment.xsd'
xsd=p.read_text().strip(); root=ET.fromstring(xsd); ns=root.attrib['targetNamespace']
fields=[e.attrib['name'] for e in root.findall('{http://www.w3.org/2001/XMLSchema}element')]
ops=[n[:-7] for n in fields if n.endswith('Request')]
faults={'ProcessPayment':['InsufficientFundsFault','InvalidCardFault'],'GetPaymentStatus':['PaymentNotFoundFault'],'RefundPayment':['PaymentNotFoundFault']}
for op in ops:
 assert op+'Response' in fields and all(f in fields for f in faults[op])
messages=''.join(f'<wsdl:message name="{n}"><wsdl:part name="parameters" element="tns:{n}"/></wsdl:message>\n' for n in fields)
port=''.join(f'<wsdl:operation name="{op}"><wsdl:input message="tns:{op}Request"/><wsdl:output message="tns:{op}Response"/>'+''.join(f'<wsdl:fault name="{f}" message="tns:{f}"/>' for f in faults[op])+'</wsdl:operation>\n' for op in ops)
bind=''.join(f'<wsdl:operation name="{op}"><soap:operation soapAction="{ns}/{op}"/><wsdl:input><soap:body use="literal"/></wsdl:input><wsdl:output><soap:body use="literal"/></wsdl:output>'+''.join(f'<wsdl:fault name="{f}"><soap:fault name="{f}" use="literal"/></wsdl:fault>' for f in faults[op])+'</wsdl:operation>\n' for op in ops)
wsdl=f'''<wsdl:definitions xmlns:wsdl="http://schemas.xmlsoap.org/wsdl/" xmlns:soap="http://schemas.xmlsoap.org/wsdl/soap/" xmlns:tns="{ns}" targetNamespace="{ns}" name="PaymentService"><wsdl:types>{xsd}</wsdl:types>
{messages}<wsdl:portType name="PaymentPort">{port}</wsdl:portType><wsdl:binding name="PaymentSoapBinding" type="tns:PaymentPort"><soap:binding style="document" transport="http://schemas.xmlsoap.org/soap/http"/>{bind}</wsdl:binding><wsdl:service name="PaymentService"><wsdl:port name="PaymentPort" binding="tns:PaymentSoapBinding"><soap:address location="http://localhost:8083/ws"/></wsdl:port></wsdl:service></wsdl:definitions>'''
p.with_suffix('.wsdl').write_text(wsdl,encoding='utf-8')
print('WSDL generated:',p.with_suffix('.wsdl'))
