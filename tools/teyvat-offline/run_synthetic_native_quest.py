#!/usr/bin/env python3
"""Run the synthetic fixture on an owned, isolated local Mongo binary. Never touch existing DBs."""
import argparse,pathlib,socket,subprocess,time

def main():
 p=argparse.ArgumentParser(description=__doc__)
 p.add_argument('--mongod',type=pathlib.Path,required=True)
 p.add_argument('--classpath',required=True)
 p.add_argument('--fixture-run-dir',type=pathlib.Path,required=True)
 p.add_argument('--outdir',type=pathlib.Path,required=True)
 p.add_argument('--expected-version',required=True)
 a=p.parse_args()
 # Fixed loopback port matches CloudNativeMongoRoundtripTest. Refuse any existing listener.
 out=a.outdir.resolve()
 out.mkdir(parents=True,exist_ok=False)
 data=out/'db';data.mkdir()
 def port_unused():
  with socket.socket(socket.AF_INET,socket.SOCK_STREAM) as s:
   s.bind(('127.0.0.1',29018))
 def run(phase):
  port_unused()
  child=subprocess.Popen([str(a.mongod.resolve()),'--dbpath',str(data),'--bind_ip','127.0.0.1',
       '--port','29018','--nounixsocket','--wiredTigerCacheSizeGB','0.25',
       '--setParameter','diagnosticDataCollectionEnabled=false','--logpath',str(out/f'mongod-{phase}.log')],
       stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL)
  try:
   for _ in range(150):
    if child.poll() is not None: raise RuntimeError(f'mongod exited {child.returncode}')
    try:
     with socket.create_connection(('127.0.0.1',29018),timeout=.2):break
    except OSError:time.sleep(.15)
   else:raise RuntimeError('owned Mongo startup timeout')
   with (out/f'java-{phase}.log').open('w') as f:
    result=subprocess.run(['java','--add-opens','java.base/java.lang=ALL-UNNAMED','-Xmx1200m',
     '-XX:ActiveProcessorCount=2',f'-Dqa.phase={phase}',f'-Dqa.mongo.version={a.expected_version}',
     '-cp',a.classpath,'org.junit.platform.console.ConsoleLauncher','execute','--disable-banner',
     '--details=summary','--select-class','emu.grasscutter.database.CloudNativeQuestSaveTest'],
     cwd=a.fixture_run_dir.resolve(),stdout=f,stderr=subprocess.STDOUT,timeout=50)
   print(phase,'test_exit',result.returncode,flush=True)
   if result.returncode: raise RuntimeError(f'fixture {phase} failed')
  finally:
   if child.poll() is None:
    child.terminate()
    try:child.wait(timeout=20)
    except subprocess.TimeoutExpired:child.kill();child.wait()
   print(phase,'owned_mongod_exit',child.returncode,flush=True)
   if child.returncode:raise RuntimeError('owned Mongo did not stop cleanly')
 run('write');run('read')
 print('NATIVE_SYNTHETIC_ASYNC_QUEST_WRITE_RESTART_PASS')

if __name__=='__main__':main()
