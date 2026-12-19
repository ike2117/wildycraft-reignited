#!/usr/bin/env python3
"""Wildycraft gameplay QA launcher. Usually started through ./qa/run; see --help."""
import os
import sys

sys.dont_write_bytecode = True  # keep the checkout free of __pycache__
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from runner.cli import main  # noqa: E402

if __name__ == "__main__":
    sys.exit(main())
