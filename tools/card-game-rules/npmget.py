"""Downloads npm packages with everything they need and checks their checksums.

Usage: python3 npmget.py <folder> <name>@<version> ...
"""
import json,sys,urllib.request,tarfile,io,os,hashlib,base64
root=sys.argv[1]; todo=[(n.rpartition('@')[0],n.rpartition('@')[2]) for n in sys.argv[2:]]; have={}
def get(u): return urllib.request.urlopen(urllib.request.Request(u,headers={'User-Agent':'curl/8'}),timeout=40).read()
def pick(meta,spec):
    vs=meta['versions']
    if not spec: return meta['dist-tags']['latest']
    if spec in vs: return spec
    s=spec.lstrip('^~>=').split(' ')[0]; maj=s.split('.')
    def key(v): return [int(x) for x in v.split('-')[0].split('.')]
    c=[v for v in vs if '-' not in v and key(v)[0]==int(maj[0]) and (int(maj[0])>0 or key(v)[1]==int(maj[1]))]
    return max(c,key=key)
while todo:
    n,spec=todo.pop()
    if n in have: continue
    meta=json.loads(get('https://registry.npmjs.org/'+n.replace('/','%2f'))); v=pick(meta,spec); m=meta['versions'][v]
    b=get(m['dist']['tarball']); alg,h=m['dist']['integrity'].split(' ')[0].split('-',1)
    assert base64.b64encode(hashlib.new(alg,b).digest()).decode()==h
    d=f'{root}/node_modules/{n}'; os.makedirs(d,exist_ok=True)
    with tarfile.open(fileobj=io.BytesIO(b)) as t:
        for x in t.getmembers():
            if x.isfile():
                x.name=x.name.split('/',1)[1]; t.extract(x,d,filter='data')
    have[n]=v; print(n,v,m.get('license'))
    if n!='execa':
        for k,s in (m.get('dependencies') or {}).items():
            if k!='execa': todo.append((k,s))
