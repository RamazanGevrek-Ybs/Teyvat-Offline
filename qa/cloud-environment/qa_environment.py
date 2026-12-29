"""Short, synthetic CPU-only notebook diagnostics; no client or remote service."""
import argparse, hashlib, json, os, pathlib, re, shutil, signal, subprocess, tempfile, time
MIB=2**20
PACKAGES=("xvfb","xauth","mesa-utils","mesa-vulkan-drivers","vulkan-tools")
SIZES=(1,10,32)
def run(cmd, timeout=20, env=None):
    t=time.monotonic()
    with tempfile.TemporaryFile() as log:
        try:
            p=subprocess.Popen(cmd,stdout=log,stderr=subprocess.STDOUT,start_new_session=True,env=env)
        except OSError as e:
            return dict(status="UNAVAILABLE",detail=str(e))
        try:
            code=p.wait(timeout=timeout); status="PASS" if code==0 else "FAIL"
        except subprocess.TimeoutExpired:
            status="TIMEOUT"; code=None
        finally:
            try: os.killpg(p.pid,signal.SIGKILL)
            except ProcessLookupError: pass
            p.wait()
        log.seek(0); output=log.read(65536).decode("utf-8","replace")
    return dict(status=status,code=code,seconds=round(time.monotonic()-t,3),output=output)
def accelerator_signals():
    found=[]
    for key in ("COLAB_GPU","COLAB_TPU_ADDR","TPU_NAME","TPU_WORKER_ID","TPU_CHIPS_PER_HOST","XRT_TPU_CONFIG"):
        if os.environ.get(key,"").strip().lower() not in ("","0","none","false","-1"): found.append(key)
    if list(pathlib.Path("/dev").glob("nvidia[0-9]*")) or pathlib.Path("/dev/nvidiactl").exists(): found.append("NVIDIA-device")
    if pathlib.Path("/dev/accel").exists() or list(pathlib.Path("/dev").glob("accel[0-9]*")): found.append("accelerator-device")
    if shutil.which("nvidia-smi"):
        probe=run(["nvidia-smi","-L"],5)
        if probe["status"]=="PASS" and re.search(r"GPU\s+\d+:",probe.get("output","")): found.append("nvidia-smi-device")
    return found
def preflight():
    signals=accelerator_signals(); mem={}
    for line in pathlib.Path("/proc/meminfo").read_text().splitlines():
        if line.startswith(("MemTotal:","MemAvailable:")):
            k,v=line.split(":",1); mem[k+"_bytes"]=int(v.split()[0])*1024
    cg=pathlib.Path("/sys/fs/cgroup/memory.max")
    if cg.exists() and cg.read_text().strip().isdigit(): mem["cgroup_limit_bytes"]=int(cg.read_text())
    cpu=len(os.sched_getaffinity(0)) if hasattr(os,"sched_getaffinity") else os.cpu_count()
    d=shutil.disk_usage(tempfile.gettempdir())
    ok=not signals and mem.get("MemAvailable_bytes",0)>=512*MIB and d.free>=256*MIB
    return dict(status="PASS" if ok else "BLOCKED",accelerator_signals=signals,cpu_affinity=cpu,
        cpu_quota=pathlib.Path("/sys/fs/cgroup/cpu.max").read_text().strip() if pathlib.Path("/sys/fs/cgroup/cpu.max").exists() else None,
        memory=mem,disk_free_bytes=d.free,disk_total_bytes=d.total,billing="UNVERIFIABLE: manually confirm free CPU session")
def require_safe():
    p=preflight()
    if p["status"]!="PASS": raise RuntimeError("CPU/resources preflight blocked")
    return p
def sha(path):
    digest=hashlib.sha256()
    with path.open("rb") as f:
        for b in iter(lambda:f.read(MIB),b""): digest.update(b)
    return digest.hexdigest()
def io_bench(root):
    root=pathlib.Path(root); root.mkdir(exist_ok=False)
    owned=[]; results=[]
    try:
        for size in SIZES+(0,):
            count=16 if size==0 else 1; n=4096 if size==0 else size*MIB
            data=os.urandom(n); expected=hashlib.sha256(data).hexdigest()
            targets=[root/f"synthetic-{size}-{i}.bin" for i in range(count)]
            t=time.monotonic()
            for p in targets:
                with p.open("xb") as f:
                    owned.append(p); f.write(data); f.flush(); os.fsync(f.fileno())
            write=max(time.monotonic()-t,1e-9); t=time.monotonic()
            verified=all(sha(p)==expected for p in targets); read=max(time.monotonic()-t,1e-9)
            results.append(dict(bytes=n*count,files=count,sha256=expected,verified=verified,
                write_seconds=round(write,6),read_verify_seconds=round(read,6),
                write_mib_s=round(n*count/MIB/write,3),read_verify_mib_s=round(n*count/MIB/read,3)))
            if not verified: raise RuntimeError("SHA mismatch")
        return dict(status="PASS",results=results,cache_note="read-back may be cached; not remote durable proof")
    finally:
        for p in owned: p.unlink(missing_ok=True)
        root.rmdir()
def install_graphics(wine=False):
    require_safe()
    packages=("wine64","wine") if wine else PACKAGES
    limit=128*MIB if wine else 64*MIB
    max_packages=60 if wine else 30
    missing=[p for p in packages if run(["dpkg","-s",p],5).get("output","").find("Status: install ok installed")<0]
    if not missing: return dict(status="SKIP",reason="already installed")
    if os.geteuid()!=0: return dict(status="SKIP",reason="not notebook root; no privilege escalation")
    env={**os.environ,"DEBIAN_FRONTEND":"noninteractive","LC_ALL":"C"}
    cmd=["apt-get","--no-install-recommends","--no-upgrade","-y","install",*missing]
    plan=run(cmd[:1]+["--print-uris","--download-only"]+cmd[1:],30,env)
    sizes=[]
    for line in plan.get("output","").splitlines():
        if line.startswith("'"):
            m=re.match(r"^'https?://[^']+'\s+\S+\s+(\d+)\s+",line)
            if not m: return dict(status="BLOCKED",reason="unparsed size",plan=plan)
            sizes.append(int(m.group(1)))
    if plan["status"]!="PASS" or not sizes or len(sizes)>max_packages or sum(sizes)>limit:
        return dict(status="BLOCKED",reason="package plan missing or exceeds bound",plan=plan)
    disk_plan=None
    if wine:
        match=re.search(r"After this operation, ([0-9,.]+) (B|kB|MB|GB) of additional disk space will be used",plan.get("output",""))
        if match:
            disk_plan=float(match.group(1).replace(",",""))*{"B":1,"kB":1000,"MB":1000000,"GB":1000000000}[match.group(2)]
        if disk_plan is None or disk_plan>512*MIB or shutil.disk_usage(tempfile.gettempdir()).free<disk_plan+sum(sizes)+256*MIB:
            return dict(status="BLOCKED",reason="wine disk plan uncertain or above 512MiB",plan=plan)
    return dict(status="ATTEMPTED",planned_download_bytes=sum(sizes),planned_disk_bytes=disk_plan,missing=missing,
        result=run(cmd[:1]+["-o","Acquire::Retries=0","-o","Acquire::http::Timeout=15","-o","Acquire::https::Timeout=15"]+cmd[1:],120,env))
def graphics():
    require_safe()
    result={}
    env={**os.environ,"LIBGL_ALWAYS_SOFTWARE":"1","GALLIUM_DRIVER":"llvmpipe","LP_NUM_THREADS":"2","MESA_SHADER_CACHE_DISABLE":"true"}
    x=all(shutil.which(s) for s in ("Xvfb","xvfb-run","xauth"))
    head=["xvfb-run","-a","-s","-screen 0 320x240x24 -nolisten tcp"]
    if x and shutil.which("glxinfo"):
        result["opengl"]=run(head+["glxinfo","-B"],20,env)
        r=result["opengl"]
        r["software_seen"]=bool(re.search(r"llvmpipe|softpipe",r.get("output",""),re.I))
        if r["status"]=="PASS" and not r["software_seen"]: r["status"]="UNVERIFIED_SOFTWARE"
        if r["status"]=="PASS" and shutil.which("glxgears"):
            result["opengl_demo"]=run(head+["glxgears","-geometry","160x120"],7,env)
            result["opengl_demo"]["note"]="bounded synthetic demo; timeout expected, not game FPS"
    else: result["opengl"]=dict(status="SKIP",reason="Xvfb/xauth/glxinfo absent")
    lvp=list(pathlib.Path("/usr/share/vulkan/icd.d").glob("lvp_icd*.json"))
    if lvp and shutil.which("vulkaninfo"):
        vk={**env,"VK_ICD_FILENAMES":str(lvp[0]),"VK_DRIVER_FILES":str(lvp[0])}
        r=result["vulkan"]=run(["vulkaninfo","--summary"],20,vk)
        if r["status"]=="PASS" and not re.search(r"llvmpipe|lavapipe|PHYSICAL_DEVICE_TYPE_CPU",r.get("output",""),re.I):r["status"]="UNVERIFIED_SOFTWARE"
        if r["status"]=="PASS" and x and shutil.which("vkcube"):
            result["vulkan_demo"]=run(head+["vkcube","--c","20"],20,vk)
    else: result["vulkan"]=dict(status="SKIP",reason="lavapipe ICD/vulkaninfo absent")
    wine=shutil.which("wine")
    wineserver=shutil.which("wineserver")
    if wine and wineserver and x:
        with tempfile.TemporaryDirectory(prefix="qa-wine-builtin-") as tmp:
            wenv={**env,"WINEPREFIX":str(pathlib.Path(tmp)/"prefix"),"WINEDEBUG":"-all","WINEDLLOVERRIDES":"mscoree,mshtml="}
            try:
                r=result["wine_builtin"]=run(head+[wine,"cmd","/c","echo","TEYVAT_WINE_OK"],45,wenv)
                if r["status"]=="PASS" and not any(line.strip()=="TEYVAT_WINE_OK" for line in r.get("output","").splitlines()):r["status"]="FAIL"
            finally:run([wineserver,"-k"],10,wenv)
    else:result["wine_builtin"]=dict(status="SKIP",reason="Wine/wineserver/Xvfb absent; builtin smoke not executed")
    cc=shutil.which("x86_64-w64-mingw32-gcc")
    if cc and x and wine and wineserver:
        with tempfile.TemporaryDirectory(prefix="qa-wine-") as tmp:
            p=pathlib.Path(tmp); src=p/"hello.c"; exe=p/"hello.exe"
            src.write_text('#include <stdio.h>\nint main(void){puts("TEYVAT_QA_SYNTHETIC_PE_OK");return 0;}\n')
            result["wine_compile"]=run([cc,str(src),"-o",str(exe)],20,env)
            if result["wine_compile"]["status"]=="PASS":
                wenv={**env,"WINEPREFIX":str(p/"prefix"),"WINEDEBUG":"-all","WINEDLLOVERRIDES":"mscoree,mshtml="}
                try:
                    r=result["wine"]=run(head+["wine",str(exe)],45,wenv)
                    if r["status"]=="PASS" and "TEYVAT_QA_SYNTHETIC_PE_OK" not in r.get("output",""):r["status"]="FAIL"
                finally:run(["wineserver","-k"],10,wenv)
    else: result["wine"]=dict(status="SKIP",reason="Wine/mingw/Xvfb absent; no large downloads")
    return result
def main():
    parser=argparse.ArgumentParser()
    parser.add_argument("mode",choices=["preflight","local","graphics","install","install-wine","drive"])
    parser.add_argument("--drive-run"); args=parser.parse_args()
    if args.mode=="preflight": value=preflight()
    else:
        require_safe()
        if args.mode=="graphics":value=graphics()
        elif args.mode=="install":value=install_graphics()
        elif args.mode=="install-wine":value=install_graphics(wine=True)
        elif args.mode=="local":
            with tempfile.TemporaryDirectory(prefix="qa-local-") as tmp: value=io_bench(pathlib.Path(tmp)/"io")
        else:
            p=pathlib.Path(args.drive_run or "")
            if p.parent != pathlib.Path("/content/drive/MyDrive/Teyvat_Cloud_QA/results") or not re.fullmatch(r"run-[0-9a-f]{32}",p.name) or not p.is_absolute():raise RuntimeError("outside dedicated run path")
            value=io_bench(p/"io")
    print(json.dumps(value,ensure_ascii=False,indent=2))
if __name__=="__main__":main()
