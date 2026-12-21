#!/usr/bin/env python3
"""Real black-box tests against Docker Compose; no external Python packages."""
import argparse, datetime as dt, json, os, pathlib, subprocess, time, urllib.request, urllib.error, uuid
ROOT=pathlib.Path(__file__).resolve().parents[1]
BASE=os.environ.get('DRIVEGO_URL','http://localhost:8085')
env={}
for line in (ROOT/'.env').read_text().splitlines():
    if line and not line.startswith('#') and '=' in line:
        k,v=line.split('=',1);env[k]=v.strip().strip('"').strip("'")
env.update(os.environ)
token=None
def call(path,method='GET',body=None,expected=200,auth=True,override=None):
    headers={'Accept':'application/json'}
    if auth and (override or token):headers['Authorization']='Bearer '+(override or token)
    data=None if body is None else json.dumps(body).encode()
    if data is not None:headers['Content-Type']='application/json'
    req=urllib.request.Request(BASE+path,data=data,headers=headers,method=method)
    try:
        with urllib.request.urlopen(req,timeout=35) as resp:code=resp.status;raw=resp.read()
    except urllib.error.HTTPError as err:code=err.code;raw=err.read()
    assert code==expected,(method,path,code,raw)
    return json.loads(raw) if raw and code<400 else None

def compose(*args):return subprocess.check_output(['docker','compose',*args],cwd=ROOT,text=True).strip()
def db(database,sql):return compose('exec','-T','postgres','psql','-U',env['POSTGRES_USER'],'-d',database,'-Atc',sql)
def poll(fn,desc,seconds=30):
    until=time.monotonic()+seconds
    while time.monotonic()<until:
        if fn():return
        time.sleep(2)
    raise AssertionError(desc)
def booking(cid,vid,a,b,card='TEST_OK'):return {'clientId':cid,'vehicleId':vid,'startDate':a.isoformat(),'endDate':b.isoformat(),'cardToken':card,'note':'Smoke test'}
def main(degraded):
    global token
    call('/api/v1/clients',expected=401,auth=False)
    call('/login','POST',{'username':env['DEMO_USERNAME'],'password':'incorrect'},401,False)
    token=call('/login','POST',{'username':env['DEMO_USERNAME'],'password':env['DEMO_PASSWORD']},auth=False)['access_token']
    p=token.split('.');bad='.'.join([p[0],p[1],('B' if p[2][0]=='A' else 'A')+p[2][1:]])
    call('/api/v1/clients',expected=401,override=bad)
    print('PASS JWT / login / token falsifiÃ©',flush=True)
    c=call('/api/v1/clients','POST',{'name':'Smoke test','email':uuid.uuid4().hex+'@example.test','phone':'0100000000'},201)
    cid=c['id']; call('/api/v1/clients/'+cid,'PUT',{'name':'Smoke modifiÃ©','email':c['email'],'phone':'0100000001'})
    assert call('/api/v1/clients/'+cid)['name']=='Smoke modifiÃ©'
    vehicles=call('/api/v1/vehicles');assert len(vehicles)>=6
    a=dt.date.today()+dt.timedelta(days=30);b=a+dt.timedelta(days=2)
    # Find a free date even after previous runs.
    for _ in range(150):
        free=call('/api/v1/vehicles?startDate='+a.isoformat()+'&endDate='+b.isoformat())
        if all(v['available'] for v in free):break
        a+=dt.timedelta(days=3);b=a+dt.timedelta(days=2)
    else:raise AssertionError('No free test interval')
    r=call('/api/v1/reservations','POST',booking(cid,'V001',a,b),201);rid=r['id'];assert r['status']=='CONFIRMED' and r['amountCents']==7800
    assert db('payment_db',f"select status from payment where reservation_id='{rid}'")=='PAID'
    call('/api/v1/reservations','POST',booking(cid,'V001',a,b),409)
    poll(lambda:db('notification_db',f"select count(*) from notification where reservation_id='{rid}'")=='1','notification absent')
    payload=db('reservation_db',f"select payload from outbox where event_id='{rid}'")
    # Replay the exact event using RabbitMQ management HTTP API.
    import base64
    creds=base64.b64encode((env['RABBITMQ_USER']+':'+env['RABBITMQ_PASSWORD']).encode()).decode()
    pub={'properties':{'content_type':'application/json'},'routing_key':'reservation.confirmed','payload':payload,'payload_encoding':'string'}
    req=urllib.request.Request('http://localhost:15673/api/exchanges/%2F/drivego.events/publish',data=json.dumps(pub).encode(),headers={'Authorization':'Basic '+creds,'Content-Type':'application/json'},method='POST')
    with urllib.request.urlopen(req,timeout=10) as resp:assert json.load(resp)['routed']
    time.sleep(2);assert db('notification_db',f"select count(*) from notification where reservation_id='{rid}'")=='1'
    assert call('/api/v1/reservations/'+rid,'PUT',{'note':'ModifiÃ©e'})['note']=='ModifiÃ©e'
    assert call('/api/v1/reservations/'+rid,'DELETE')['status']=='CANCELLED'
    assert db('payment_db',f"select status from payment where reservation_id='{rid}'")=='REFUNDED'
    print('PASS REST -> gRPC -> SOAP -> AMQP, idempotence, annulation/remboursement',flush=True)
    for vid,card in [('V002','TEST_LOW'),('V003','TEST_INVALID')]:
        rejected=call('/api/v1/reservations','POST',booking(cid,vid,a,b,card),201)
        assert rejected['status']=='PENDING_PAYMENT' and 'refus\u00e9' in rejected['message']
        retried=call('/api/v1/reservations/'+rejected['id'],'PUT',{'cardToken':'TEST_OK'});assert retried['status']=='CONFIRMED'
        call('/api/v1/reservations/'+rejected['id'],'DELETE')
    print('PASS SOAP faults / reprise',flush=True)
    req=urllib.request.Request(BASE+'/api/v1/vehicles/V001/position',headers={'Authorization':'Bearer '+token,'Accept':'text/event-stream'})
    with urllib.request.urlopen(req,timeout=15) as stream:
        for _ in range(20):
            line=stream.readline().decode()
            if line.startswith('data:'):
                position=json.loads(line[5:]);assert position['vehicleId']=='V001';break
        else:raise AssertionError('GPS missing')
    print('PASS streaming gRPC -> SSE',flush=True)
    if degraded:
        try:
            compose('stop','payment');pending=call('/api/v1/reservations','POST',booking(cid,'V004',a,b),201)
            assert pending['status']=='PENDING_PAYMENT' and 'indisponible' in pending['message']
            print('PASS payment arrÃªtÃ© : PENDING_PAYMENT',flush=True)
        finally:compose('start','payment')
        poll(lambda:'healthy' in compose('ps','payment'), 'Payment did not recover',90)
        time.sleep(17)
        recovered=call('/api/v1/reservations/'+pending['id'],'PUT',{'cardToken':'TEST_OK'});assert recovered['status']=='CONFIRMED'
        call('/api/v1/reservations/'+pending['id'],'DELETE')
        print('PASS reprise aprÃ¨s panne',flush=True)
    print('Tous les scÃ©narios exÃ©cutÃ©s avec succÃ¨s.',flush=True)
if __name__=='__main__':
    parser=argparse.ArgumentParser();parser.add_argument('--degraded',action='store_true');main(parser.parse_args().degraded)



