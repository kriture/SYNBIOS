#!/usr/bin/env python3
"""Re-create the compact, offline GloVe vocabulary using a verified upstream file."""
import gzip, hashlib, math, re, struct, sys
from pathlib import Path
source=Path(sys.argv[1])
if hashlib.sha256(source.read_bytes()).hexdigest()!='5c55f98957aa9fed8d2ac5fb1dcff57af3b23c5a3ee7af3f7945f8d49198eb24':
    raise SystemExit('GloVe download mismatch')
entries={}
with gzip.open(source,'rt',encoding='utf-8') as f:
    assert f.readline().strip()=='400000 50'
    for line in f:
        term,*parts=line.split()
        if not re.fullmatch('[a-z]{2,40}',term):continue
        row=[float(v) for v in parts]
        assert len(row)==50
        scale=127/math.sqrt(sum(x*x for x in row))
        entries[term]=struct.pack('50b',*(round(x*scale) for x in row))
        if len(entries)==50000:break
out=Path('app/src/main/res/raw/vectors.bin')
out.parent.mkdir(parents=True,exist_ok=True)
with out.open('wb') as f:
    f.write(b'SYV1'+struct.pack('>i',len(entries)))
    for word,row in sorted(entries.items()):
        f.write(bytes([len(word)])+word.encode('ascii')+row)
print(len(entries),hashlib.sha256(out.read_bytes()).hexdigest())
