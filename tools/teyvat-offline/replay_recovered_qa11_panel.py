#!/usr/bin/env python3
"""Replay the exact recovered QA10/QA11 source-only panel, in a new synthetic test directory."""
import argparse,hashlib,pathlib,subprocess,shutil,json
BASE="e2ea32e8c95a241d05523abba2edf766c5d4c3aec1a8dc530e72719e921cf44d"
CAND="33a7a8d4c127f9be147ddbfac366e7ee24a7b866072aaf35f4f99bb0ffc1d04f"
UP="63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5"
JUNIT="e62b96ac475dbcde8599ea905d088f65d90778f86e259b856a49fa5c4ea256ec"
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest()
def main():
 p=argparse.ArgumentParser(description=__doc__)
 for name in ("base","candidate","official","junit","out"):
  p.add_argument("--"+name,type=pathlib.Path,required=True)
 a=p.parse_args(); root=pathlib.Path(__file__).resolve().parent
 for f,expected in [(a.base,BASE),(a.candidate,CAND),(a.official,UP),(a.junit,JUNIT)]:
  assert sha(f.resolve())==expected, f"incorrect artifact: {f}"
 out=a.out.resolve();out.mkdir(parents=True,exist_ok=False);classes=out/"classes";classes.mkdir()
 manifest=json.loads((root/"source-manifest.json").read_text())
 for e in manifest:assert sha(root/e["path"])==e["sha256"],e["path"]
 actual={str(f.relative_to(root)) for f in (root/"src/test/java").rglob("*.java")};assert actual=={e["path"] for e in manifest}
 paths=out/"sources.txt";paths.write_text("\n".join(str(root/e["path"]) for e in manifest)+"\n")
 cp=":".join(map(str,[a.candidate.resolve(),a.official.resolve(),a.junit.resolve()]))
 with (out/"compile.log").open("w") as f:
  subprocess.run(["java","-m","jdk.compiler/com.sun.tools.javac.Main","-g","-cp",cp,"-d",str(classes),"@"+str(paths)],stdout=f,stderr=subprocess.STDOUT,timeout=120,check=True)
 selectors=[line.strip() for line in (root/"recovered-union-selectors.txt").read_text().splitlines() if line.strip()]
 assert len(selectors)==148 and len(selectors)==len(set(selectors))
 args=[x for s in selectors for x in ("--select-class",s)]
 for name,artifact,expected in [("base",a.base.resolve(),1),("candidate",a.candidate.resolve(),0)]:
  run=out/name;run.mkdir();shutil.copytree(root/"fixture/src",run/"src")
  cp=":".join(map(str,[artifact,classes,a.official.resolve(),a.junit.resolve()]))
  with (out/(name+".log")).open("w") as log:
   r=subprocess.run(["java","--add-opens","java.base/java.lang=ALL-UNNAMED","-Xmx1700m","-XX:ActiveProcessorCount=2","-cp",cp,"org.junit.platform.console.ConsoleLauncher","execute","--disable-banner","--details=summary",*args],cwd=run,stdout=log,stderr=subprocess.STDOUT,timeout=120)
  if r.returncode!=expected:raise RuntimeError(f"{name}: expected {expected}, got {r.returncode}")
  summary=(out/(name+".log")).read_text().splitlines()[-13:]; print(name,*summary,sep="\n")
 print("Exact recovered panel replay complete. Do not call this original 1081 selector panel.")
if __name__=="__main__":main()
