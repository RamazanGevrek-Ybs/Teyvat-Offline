import struct,sys
OP="MOVE LOADK LOADKX LOADBOOL LOADNIL GETUPVAL GETTABUP GETTABLE SETTABUP SETUPVAL SETTABLE NEWTABLE SELF ADD SUB MUL MOD POW DIV IDIV BAND BOR BXOR SHL SHR UNM BNOT NOT LEN CONCAT JMP EQ LT LE TEST TESTSET CALL TAILCALL RETURN FORLOOP FORPREP TFORCALL TFORLOOP SETLIST CLOSURE VARARG EXTRAARG".split()
def read(b,names=None):
    o=33+1; o=0x20
    o+=1
    def s():
        nonlocal o
        n=b[o]; o+=1
        if n==255: n=struct.unpack_from('<I',b,o)[0]; o+=4
        if n==0: return None
        r=b[o:o+n-1]; o+=n-1; return r
    s(); o+=8; o+=3
    n=struct.unpack_from('<I',b,o)[0]; o+=4
    for i in range(n):
        w=struct.unpack_from('<I',b,o)[0]; o+=4; op=w&63
        print(i,op,OP[op] if names else '', 'A',w>>6&255,'B',w>>23,'C',w>>14&511)
    n=struct.unpack_from('<I',b,o)[0]; o+=4
    for i in range(n):
        t=b[o]; o+=1
        if t in(4,20): print(' K',i,t,s())
        elif t in(3,19): print(' K',i,t,struct.unpack_from('<q' if t==19 else '<d',b,o)[0]); o+=8
        elif t==1: print(' K',i,'bool',b[o]); o+=1
        else: print(' K',i,'nil',t)
if __name__=='__main__': read(open(sys.argv[1],'rb').read())
