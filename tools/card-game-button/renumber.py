# renumber.py IN.luac OUT.luac : renumbers the opcodes for the client (only the known ones; main function only is renumbered recursively)
import struct,sys
from opcodes import OP
# the order of the opcodes in the 7.3.0 client
ORDER="ADD SUB MUL MOD POW DIV IDIV BAND BOR BXOR SHL SHR UNM BNOT NOT LEN CONCAT JMP EQ LT LE MOVE LOADK EXTRAARG LOADBOOL RETURN GETUPVAL SETLIST LOADKX SELF FORLOOP SETTABLE TAILCALL TFORLOOP SETTABUP TESTSET GETTABUP VARARG LOADNIL TFORCALL SETUPVAL GETTABLE FORPREP NEWTABLE CALL CLOSURE TEST".split()
M={n:i for i,n in enumerate(ORDER)}; assert sorted(M)==sorted(OP)
def run(b):
    b=bytearray(b); o=0x21
    def s():
        nonlocal o
        n=b[o]; o+=1
        if n==255: n=struct.unpack_from('<I',b,o)[0]; o+=4
        if n: o+=n-1
    def i():
        nonlocal o
        v=struct.unpack_from('<I',b,o)[0]; o+=4; return v
    def f():
        nonlocal o
        s(); o+=11
        for _ in range(i()):
            w=struct.unpack_from('<I',b,o)[0]; n=OP[w&63]
            if n not in M: raise SystemExit('unknown op '+n)
            struct.pack_into('<I',b,o,w&~63|M[n]); o+=4
        for _ in range(i()):
            t=b[o]; o+=1
            if t in(4,20): s()
            elif t in(3,19): o+=8
            elif t==1: o+=1
        n=i(); o+=2*n
        for _ in range(i()): f()
        n=i(); o+=4*n
        for _ in range(i()): s(); o+=8
        for _ in range(i()): s()
    f(); return bytes(b)
if __name__=='__main__': open(sys.argv[2],'wb').write(run(open(sys.argv[1],'rb').read()))
