#!/usr/bin/env python3
"""Stands in for Xvfb: reports a display number on -displayfd, then idles until stopped."""
import os
import sys
import time

args = sys.argv[1:]
fd = int(args[args.index("-displayfd") + 1])
os.write(fd, b"%d\n" % (500 + os.getpid() % 400))
os.close(fd)
with open(os.environ["FAKE_QA_STATE"] + "/xvfb-%d.pid" % os.getpid(), "w") as f:
    f.write(str(os.getpid()))
while True:
    time.sleep(1)
