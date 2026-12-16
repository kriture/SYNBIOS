#!/usr/bin/env python3
# Host-only failure injection. This process has no model and is never packaged in the APK.
import sys,struct,os,time
from pathlib import Path
infile=sys.stdin.buffer
outfile=sys.stdout.buffer
mode=Path(sys.argv[1]).read_text()
def send(n):
    outfile.write(struct.pack(">i",n))
def frame(payload):
    send(len(payload))
    outfile.write(payload)
    outfile.flush()
if mode=="fail-first":
    Path(sys.argv[1]).write_text("split")
    sys.exit(9)
if mode=="stall":
    time.sleep(30)
    sys.exit(0)
send(0x53594231)
send(os.getpid())
outfile.flush()
limit,length = struct.unpack(">ii",infile.read(8))
infile.read(length)
if mode=="partial":
    frame(b"draft")
    sys.exit(9)
elif mode=="oversize":
    send(65537)
elif mode=="split":
    b="A🌙猫⟐".encode("utf8")
    for digit in b:
        frame(bytes([digit]))
    send(0)
    send(3)
    send(len(b))
    send(1)
elif mode=="old":
    frame(b"not a valid sequence")
    send(0)
    send(1)
    send(1)
    send(9)
outfile.flush()
