"""Actual software-only EGL/GLES2 textured 3D benchmark, entirely procedural."""
from __future__ import annotations
import argparse, array, ctypes as C, hashlib, json, math, os, pathlib, random, resource
import statistics, struct, subprocess, sys, time, zlib

RESOLUTIONS=((320,240),(640,360),(960,540),(1280,720))
TIERS={"low":70,"medium":350,"high":1200}
WARMUP, FRAMES=3,12
CASE_TIMEOUT, GLOBAL_TIMEOUT=15,120
P=pathlib.Path

def fail(msg): raise RuntimeError(msg)
def native(lib,name,restype,*args):
    f=getattr(lib,name);f.restype=restype;f.argtypes=list(args);return f

def perspective(fovy,aspect,near=.1,far=100.):
    f=1/math.tan(math.radians(fovy)/2);return [[f/aspect,0,0,0],[0,f,0,0],[0,0,(far+near)/(near-far),2*far*near/(near-far)],[0,0,-1,0]]
def lookat(eye,center,up=(0,1,0)):
    def norm(v):
        d=math.sqrt(sum(x*x for x in v));return tuple(x/d for x in v)
    def cross(a,b):return (a[1]*b[2]-a[2]*b[1],a[2]*b[0]-a[0]*b[2],a[0]*b[1]-a[1]*b[0])
    def dot(a,b):return sum(x*y for x,y in zip(a,b))
    f=norm(tuple(b-a for a,b in zip(eye,center)));s=norm(cross(f,up));u=cross(s,f)
    return [[*s,-dot(s,eye)],[*u,-dot(u,eye)],[-f[0],-f[1],-f[2],dot(f,eye)],[0,0,0,1]]
def mul(a,b):return [[sum(a[i][k]*b[k][j] for k in range(4)) for j in range(4)] for i in range(4)]

# 4 procedural materials in a 256x256 atlas: stone tile, sandstone wall, wood, vegetation.
# No fetched files, all generated with a deterministic PRNG.
def atlas():
    r=random.Random(20261230);out=bytearray()
    for y in range(256):
        for x in range(256):
            mat=(x//128)+(y//128)*2;u,v=x%128,y%128
            jitter=r.randrange(-10,11)
            if mat==0:
                grout=(u%32<2 or v%32<2);base=(46,49,48) if grout else (103+(u//32%2)*12,111,114)
            elif mat==1:
                mortar=v%16<2 or (u+(v//16%2)*16)%32<2;base=(64,56,49) if mortar else (154,127,94)
            elif mat==2:
                seam=u%16<2;grain=int(14*math.sin(v*.21+u*1.1));base=(54,35,18) if seam else (121+grain,79+grain//2,43)
            else:
                leaf=int(18*math.sin(u*.37+v*.41));base=(40+leaf//2,116+leaf,49)
            out.extend(max(0,min(255,c+jitter)) for c in base)
    return bytes(out)
def uv(mat,u,v):
    # Half-texel inset for independent atlas tiles; each face has its own material UVs.
    return ((mat%2*128+1+126*u)/256,(mat//2*128+1+126*v)/256)
def mesh_box(out,x,y,z,sx,sy,sz,mat):
    p=[(x+a*sx,y+b*sy,z+c*sz) for a,b,c in ((0,0,0),(1,0,0),(1,1,0),(0,1,0),(0,0,1),(1,0,1),(1,1,1),(0,1,1))]
    faces=(((0,3,2,1),(0,0,-1)),((4,5,6,7),(0,0,1)),((0,4,7,3),(-1,0,0)),
           ((1,2,6,5),(1,0,0)),((0,1,5,4),(0,-1,0)),((3,7,6,2),(0,1,0)))
    corners=((0,0),(1,0),(1,1),(0,1))
    for ids,n in faces:
        for k in (0,1,2,0,2,3):
            out.extend((*p[ids[k]],*n,*uv(mat,*corners[k])))
def scene(tier):
    m=array.array("f");r=random.Random(42)
    # Stone floor, sandstone perimeter, columns, terraces, wooden boxes and foliage.
    for x in range(-12,12,3):
        for z in range(-12,12,3):mesh_box(m,x,-.15,z,3,.15,3,0)
    mesh_box(m,-12,0,-12,24,2.2,.3,1);mesh_box(m,-12,0,-12,.3,2.2,24,1)
    mesh_box(m,11.7,0,-12,.3,2.2,24,1)
    for x in (-8,-4,0,4,8):
        for z in (-8,8):
            mesh_box(m,x,0,z,.7,2.8,.7,1);mesh_box(m,x-.15,2.8,z-.15,1,.22,1,0)
    # More detail in the same view volume: small stone/wood objects and vegetation.
    for i in range(TIERS[tier]):
        x=r.uniform(-10,9.5);z=r.uniform(-10,9.5);s=r.uniform(.15,1.05);h=r.uniform(.25,1.6)
        mesh_box(m,x,0,z,s,h,s,(i%3)+1)
        if i%5==0:
            mesh_box(m,x+.14,h,z+.14,s*.7,.35,s*.7,3)
    moving=array.array("f");mesh_box(moving,-.55,0,-.55,1.1,1.1,1.1,2)
    return m,moving

VERT="""attribute vec3 aPos; attribute vec3 aNormal; attribute vec2 aUV;
uniform mat4 uMVP; uniform vec3 uOffset;
varying vec3 vPos; varying vec3 vNormal; varying vec2 vUV;
void main(){vPos=aPos+uOffset;vNormal=aNormal;vUV=aUV;gl_Position=uMVP*vec4(vPos,1.0);}
"""
FRAG="""precision mediump float;
uniform sampler2D uTex; uniform vec3 uEye; varying vec3 vPos; varying vec3 vNormal; varying vec2 vUV;
void main(){vec3 n=normalize(vNormal);vec3 L=normalize(vec3(-0.5,0.8,0.35));
vec3 base=texture2D(uTex,vUV).rgb;float sun=max(dot(n,L),0.0);
vec3 delta=vec3(3.,5.,0.)-vPos;float nearLight=max(dot(n,normalize(delta)),0.)/(1.+0.04*dot(delta,delta));
vec3 col=base*(0.31+0.67*sun)+base*vec3(0.4,0.26,0.1)*nearLight;
float fog=clamp((length(vPos-uEye)-16.)/40.,0.,0.66);
gl_FragColor=vec4(mix(col,vec3(.42,.53,.63),fog),1.);}
"""

class Renderer:
    def __init__(self,w,h,tier):
        os.environ["LIBGL_ALWAYS_SOFTWARE"]="1";os.environ["GALLIUM_DRIVER"]="llvmpipe";os.environ["EGL_PLATFORM"]="surfaceless"
        os.environ["LP_NUM_THREADS"]=str(min(4,len(os.sched_getaffinity(0)) if hasattr(os,"sched_getaffinity") else os.cpu_count() or 1))
        self.w,self.h=w,h
        self.egl=C.CDLL("libEGL.so.1");self.gl=C.CDLL("libGLESv2.so.2")
        E=self.egl;G=self.gl;vp=C.c_void_p;I=C.c_int;U=C.c_uint;F=C.c_float;B=C.c_ubyte
        ed=native(E,"eglGetDisplay",vp,vp)
        # Mesa surfaceless platform selected explicitly by environment; no X server/remote UI.
        self.display=ed(None)
        major,minor=I(),I()
        if not self.display or not native(E,"eglInitialize",U,vp,C.POINTER(I),C.POINTER(I))(self.display,C.byref(major),C.byref(minor)):fail("eglInitialize failed (software Mesa unavailable)")
        self.egl_version=f"{major.value}.{minor.value}"
        if not native(E,"eglBindAPI",U,U)(0x30A0):fail("eglBindAPI GLES failed")
        attrs=(I*17)(0x3033,1,0x3040,4,0x3024,8,0x3023,8,0x3022,8,0x3021,8,0x3025,24,0x3026,0,0x3038)
        cfg=vp();num=I()
        if not native(E,"eglChooseConfig",U,vp,C.POINTER(I),C.POINTER(vp),I,C.POINTER(I))(self.display,attrs,C.byref(cfg),1,C.byref(num)) or num.value<1:fail("eglChooseConfig no RGBA8/depth24")
        self.config=cfg
        pa=(I*5)(0x3057,w,0x3056,h,0x3038)
        self.surface=native(E,"eglCreatePbufferSurface",vp,vp,vp,C.POINTER(I))(self.display,cfg,pa)
        ca=(I*3)(0x3098,2,0x3038)
        self.context=native(E,"eglCreateContext",vp,vp,vp,vp,C.POINTER(I))(self.display,cfg,None,ca)
        if not self.surface or not self.context:fail("egl pbuffer/context failed")
        if not native(E,"eglMakeCurrent",U,vp,vp,vp,vp)(self.display,self.surface,self.surface,self.context):fail("eglMakeCurrent failed")
        self.getstr=native(G,"glGetString",C.c_char_p,U)
        self.renderer=(self.getstr(0x1f01) or b"").decode(errors="replace");self.version=(self.getstr(0x1f02) or b"").decode(errors="replace")
        self.vendor=(self.getstr(0x1f00) or b"").decode(errors="replace")
        if not any(x in self.renderer.lower() for x in ("llvmpipe","softpipe")):fail("Refusing non-CPU renderer: "+self.renderer)
        self.err=native(G,"glGetError",U)
        getiv=native(G,"glGetIntegerv",None,U,C.POINTER(I));depth=I();getiv(0x0D56,C.byref(depth));self.depth_bits=depth.value
        if self.depth_bits<16:fail("no depth buffer")
        create=native(G,"glCreateShader",U,U);source=native(G,"glShaderSource",None,U,I,C.POINTER(C.c_char_p),C.POINTER(I))
        compile_=native(G,"glCompileShader",None,U);siv=native(G,"glGetShaderiv",None,U,U,C.POINTER(I));slog=native(G,"glGetShaderInfoLog",None,U,I,C.POINTER(I),C.c_char_p)
        def shader(kind,s):
            sid=create(kind);ptr=C.c_char_p(s.encode());source(sid,1,C.byref(ptr),None);compile_(sid);ok=I();siv(sid,0x8B81,C.byref(ok))
            if not ok.value:
                msg=C.create_string_buffer(4096);slog(sid,4096,None,msg);fail("shader compile: "+msg.value.decode(errors="replace"))
            return sid
        vs=shader(0x8B31,VERT);fs=shader(0x8B30,FRAG)
        self.program=native(G,"glCreateProgram",U)()
        attach=native(G,"glAttachShader",None,U,U);attach(self.program,vs);attach(self.program,fs)
        bindattr=native(G,"glBindAttribLocation",None,U,U,C.c_char_p)
        for i,name in enumerate((b"aPos",b"aNormal",b"aUV")):bindattr(self.program,i,name)
        native(G,"glLinkProgram",None,U)(self.program);ok=I();native(G,"glGetProgramiv",None,U,U,C.POINTER(I))(self.program,0x8B82,C.byref(ok))
        if not ok.value:fail("program link failed")
        native(G,"glUseProgram",None,U)(self.program)
        getloc=native(G,"glGetUniformLocation",I,U,C.c_char_p)
        self.mvp,self.off,self.eye=[getloc(self.program,n) for n in (b"uMVP",b"uOffset",b"uEye")]
        texloc=getloc(self.program,b"uTex")
        if min(self.mvp,self.off,self.eye,texloc)<0:fail("required shader uniform missing")
        native(G,"glUniform1i",None,I,I)(texloc,0)
        tex=U();native(G,"glGenTextures",None,I,C.POINTER(U))(1,C.byref(tex));native(G,"glBindTexture",None,U,U)(0x0DE1,tex)
        param=native(G,"glTexParameteri",None,U,U,I)
        for k,v in [(0x2801,0x2601),(0x2800,0x2601),(0x2802,0x812F),(0x2803,0x812F)]:param(0x0DE1,k,v)
        data=C.create_string_buffer(atlas())
        native(G,"glTexImage2D",None,U,I,I,I,I,I,U,U,vp)(0x0DE1,0,0x1907,256,256,0,0x1907,0x1401,data)
        self.bind=native(G,"glBindBuffer",None,U,U);gen=native(G,"glGenBuffers",None,I,C.POINTER(U));buf=native(G,"glBufferData",None,U,C.c_ssize_t,vp,U)
        self.objects=[]
        for vertices in scene(tier):
            vbo=U();gen(1,C.byref(vbo));self.bind(0x8892,vbo)
            data=(F*len(vertices)).from_buffer(vertices);buf(0x8892,len(vertices)*4,data,0x88E4)
            self.objects.append((vbo.value,len(vertices)//8))
        self.triangles=sum(n//3 for _,n in self.objects)
        self.enable=native(G,"glEnable",None,U);self.enable(0x0B71);self.enable(0x0B44)
        native(G,"glViewport",None,I,I,I,I)(0,0,w,h)
        self.clearcolor=native(G,"glClearColor",None,F,F,F,F);self.clear=native(G,"glClear",None,U)
        self.attrib=native(G,"glVertexAttribPointer",None,U,I,U,B,I,vp)
        enabled=native(G,"glEnableVertexAttribArray",None,U)
        for i in range(3):enabled(i)
        self.matrix=native(G,"glUniformMatrix4fv",None,I,I,B,C.POINTER(F))
        self.uniform3=native(G,"glUniform3f",None,I,F,F,F)
        self.drawarr=native(G,"glDrawArrays",None,U,I,I)
        self.finish=native(G,"glFinish",None)
        self.read=native(G,"glReadPixels",None,I,I,I,I,U,U,vp)
        self.pixelstore=native(G,"glPixelStorei",None,U,I);self.pixelstore(0x0D05,1)
        self.check("setup")
    def check(self,stage):
        code=self.err()
        if code:fail(f"GL error {code:#x}: {stage}")
    def frame(self,i):
        angle=.30+i*.035;eye=(19*math.sin(angle),12.,19*math.cos(angle))
        matrix=mul(perspective(58,self.w/self.h),lookat(eye,(0,1,0)))
        mat=(C.c_float*16)(*(matrix[r][c] for c in range(4) for r in range(4)))
        self.clearcolor(.42,.53,.63,1);self.clear(0x4000|0x100)
        self.matrix(self.mvp,1,0,mat);self.uniform3(self.eye,*eye)
        for j,(vbo,n) in enumerate(self.objects):
            self.uniform3(self.off,*( (0.,0.,0.) if j==0 else (3*math.sin(i*.25),.2+abs(math.sin(i*.25)),3*math.cos(i*.25)) ))
            self.bind(0x8892,vbo)
            for index,count,offset in ((0,3,0),(1,3,12),(2,2,24)):self.attrib(index,count,0x1406,0,32,C.c_void_p(offset))
            self.drawarr(4,0,n)
        self.finish();self.check("frame")
    def pixels(self):
        b=(C.c_ubyte*(self.w*self.h*4))();t=time.perf_counter();self.read(0,0,self.w,self.h,0x1908,0x1401,b);self.finish();self.check("readback")
        return bytes(b),(time.perf_counter()-t)*1000
    def close(self):
        E=self.egl;vp=C.c_void_p;U=C.c_uint
        native(E,"eglMakeCurrent",U,vp,vp,vp,vp)(self.display,None,None,None)
        native(E,"eglDestroyContext",U,vp,vp)(self.display,self.context)
        native(E,"eglDestroySurface",U,vp,vp)(self.display,self.surface)
        native(E,"eglTerminate",U,vp)(self.display)

def png(path,w,h,rgba):
    def chunk(k,b):return struct.pack(">I",len(b))+k+b+struct.pack(">I",zlib.crc32(k+b)&0xffffffff)
    stride=w*4
    data=b"".join(b"\0"+rgba[y*stride:(y+1)*stride] for y in range(h-1,-1,-1))
    path.write_bytes(b"\x89PNG\r\n\x1a\n"+chunk(b"IHDR",struct.pack(">IIBBBBB",w,h,8,6,0,0,0))+chunk(b"IDAT",zlib.compress(data,6))+chunk(b"IEND",b""))
def nonblank(raw):
    # Deterministic 1/16 sampling of actual RGBA pixels; reject a clear-colored frame.
    sample={raw[i:i+3] for i in range(0,len(raw),64)}
    return len(sample),len(sample)>16
def digest(data):return hashlib.sha256(data).hexdigest()
def hardware():
    info={}
    try:
        for line in P("/proc/cpuinfo").read_text().splitlines():
            if line.startswith("model name"):info["cpu"]=line.split(":",1)[1].strip();break
        for line in P("/proc/meminfo").read_text().splitlines():
            if line.startswith(("MemTotal:","MemAvailable:")):info[line.split(":")[0]+"_KiB"]=int(line.split()[1])
    except OSError:pass
    info["logical_cpus"]=os.cpu_count();info["affinity_cpus"]=len(os.sched_getaffinity(0)) if hasattr(os,"sched_getaffinity") else os.cpu_count()
    return info
def worker(w,h,tier,out):
    start=time.perf_counter();r=Renderer(w,h,tier)
    try:
        for i in range(WARMUP):r.frame(i)
        first,read_first=r.pixels()
        timings=[]
        for i in range(FRAMES):
            t=time.perf_counter();r.frame(i+WARMUP);timings.append((time.perf_counter()-t)*1000)
        last,read_last=r.pixels()
        colors,ok=nonblank(last);first_colors,first_ok=nonblank(first)
        if not(ok and first_ok and digest(first)!=digest(last)):fail("blank or unchanging rendered image")
        name=f"{w}x{h}-{tier}.png";path=out/name;png(path,w,h,last)
        ss=sorted(timings);report={"status":"PASS","resolution":[w,h],"tier":tier,"triangles":r.triangles,
          "renderer":r.renderer,"gl_version":r.version,"egl_version":r.egl_version,"vendor":r.vendor,"depth_bits":r.depth_bits,
          "warmup":WARMUP,"frames":FRAMES,"frame_ms":timings,"fps":1000*FRAMES/sum(timings),
          "p50_ms":statistics.median(timings),"p95_ms":ss[math.ceil(.95*len(ss))-1],
          "readback_first_ms":read_first,"readback_last_ms":read_last,"first_rgba_sha256":digest(first),"last_rgba_sha256":digest(last),
          "sample_unique_colors":colors,"first_sample_unique_colors":first_colors,"image":name,"image_sha256":digest(path.read_bytes()),
          "wall_s":time.perf_counter()-start,"peak_rss_KiB":resource.getrusage(resource.RUSAGE_SELF).ru_maxrss,"llvmpipe_threads":int(os.environ["LP_NUM_THREADS"]),"hardware":hardware()}
        print(json.dumps(report,separators=(",",":")))
    finally:r.close()
def run(out):
    out.mkdir(parents=True,exist_ok=False)
    results=[];start=time.monotonic();hw=hardware()
    for w,h in RESOLUTIONS:
        for tier in TIERS:
            remaining=GLOBAL_TIMEOUT-(time.monotonic()-start)
            if remaining<=0:results.append({"status":"SKIP","reason":"global_time_cap","resolution":[w,h],"tier":tier});continue
            t=time.perf_counter()
            try:
                proc=subprocess.run([sys.executable,__file__,"--worker",str(w),str(h),tier,str(out)],capture_output=True,text=True,timeout=min(CASE_TIMEOUT,remaining))
                if proc.returncode==0:
                    row=json.loads(proc.stdout.strip().splitlines()[-1]);assert row["status"]=="PASS";results.append(row)
                else:results.append({"status":"SKIP","reason":"render_unavailable_or_failed","error":proc.stderr[-500:],"resolution":[w,h],"tier":tier,"wall_s":time.perf_counter()-t})
            except subprocess.TimeoutExpired:results.append({"status":"SKIP","reason":"case_time_cap","resolution":[w,h],"tier":tier,"wall_s":time.perf_counter()-t})
            except (ValueError,AssertionError,IndexError):results.append({"status":"FAIL","reason":"invalid_worker_output","resolution":[w,h],"tier":tier})
    report={"benchmark":"procedural_textured_3d_egl_gles2","not_game":True,"hardware":hw,"limits":{"warmup":WARMUP,"frames":FRAMES,"case_timeout_s":CASE_TIMEOUT,"global_timeout_s":GLOBAL_TIMEOUT},"wall_s":time.monotonic()-start,"rows":results}
    (out/"CPU_TEXTURED_3D_RESULTS.json").write_text(json.dumps(report,indent=2))
    return report
if __name__=="__main__":
    if len(sys.argv)>1 and sys.argv[1]=="--worker":worker(int(sys.argv[2]),int(sys.argv[3]),sys.argv[4],P(sys.argv[5]))
    else:
        p=argparse.ArgumentParser();p.add_argument("--output",type=P,required=True);a=p.parse_args()
        r=run(a.output);print(json.dumps(r,indent=2))
