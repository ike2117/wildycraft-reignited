"""Read and validate a client's results.jsonl against the run spec (fail closed)."""
from __future__ import annotations

import json

TYPES = ("TEST_START", "TEST_RESULT", "SUITE_COMPLETE", "FATAL")


class Tail:
    """Incrementally yields complete JSON records appended to a growing file."""

    def __init__(self, path):
        self.path, self.offset, self.buffer = path, 0, b""

    def poll(self):
        try:
            with open(self.path, "rb") as f:
                f.seek(self.offset)
                chunk = f.read()
        except FileNotFoundError:
            return []
        self.offset += len(chunk)
        self.buffer += chunk
        *lines, self.buffer = self.buffer.split(b"\n")
        out = []
        for line in lines:
            try:
                rec = json.loads(line.decode("utf-8"))
            except ValueError:
                continue  # reported by validate()
            if isinstance(rec, dict):
                out.append(rec)
        return out


def _is_int(v):
    return isinstance(v, int) and not isinstance(v, bool)


def validate(path, token, expected_ids, *, label="client"):
    """Return (tests, complete, issues).

    tests: {id: {"status": passed|failed|started|missing, "detail", "duration_ms"}}
    complete: SUITE_COMPLETE "passed" value, or None when missing/invalid.
    issues: problems that make the target fail even if every test claims to pass.
    """
    tests = {tid: {"status": "missing", "detail": "", "duration_ms": None} for tid in expected_ids}
    issues, complete = [], None
    try:
        raw = path.read_bytes()
    except FileNotFoundError:
        return tests, None, ["results.jsonl was not written"]
    except OSError as e:
        return tests, None, ["cannot read results.jsonl: %s" % e]
    if raw and not raw.endswith(b"\n"):
        issues.append("results.jsonl ends with an incomplete line (%s stopped mid-write)" % label)
    expected = list(expected_ids)
    next_index, current, finished = 0, None, False
    lines = raw.split(b"\n")
    for n, line in enumerate(lines, 1):
        if not line.strip():
            continue
        where = "results.jsonl line %d" % n
        try:
            rec = json.loads(line.decode("utf-8"))
        except (UnicodeDecodeError, ValueError):
            if n != len(lines):  # an incomplete last line is reported above
                issues.append("%s is not valid UTF-8 JSON" % where)
            continue
        if not isinstance(rec, dict):
            issues.append("%s is not a JSON object" % where)
            continue
        if rec.get("run_token") != token:
            issues.append("%s has a stale or foreign run_token (ignored)" % where)
            continue
        kind = rec.get("type")
        if kind not in TYPES:
            issues.append("%s has unknown type %r" % (where, kind))
            continue
        if finished:
            issues.append("%s: %s after SUITE_COMPLETE" % (where, kind))
            continue
        tid = rec.get("id")
        if kind in ("TEST_START", "TEST_RESULT") and not isinstance(tid, str):
            issues.append("%s: %s requires a string id" % (where, kind))
            continue
        if kind == "TEST_START":
            if current is not None:
                issues.append("%s: %s started before %s reported a result" % (where, tid, current))
            if tid not in tests:
                issues.append("%s: unexpected test %r was run" % (where, tid))
                current = None
                continue
            if tests[tid]["status"] != "missing":
                issues.append("%s: %s started twice" % (where, tid))
            elif next_index < len(expected) and expected[next_index] != tid:
                issues.append("%s: %s ran out of order (expected %s)" % (where, tid, expected[next_index]))
            if tid in expected:
                next_index = max(next_index, expected.index(tid) + 1)
            tests[tid]["status"], current = "started", tid
        elif kind == "TEST_RESULT":
            passed, duration, detail = rec.get("passed"), rec.get("duration_ms"), rec.get("detail", "")
            if tid not in tests:
                issues.append("%s: result for unexpected test %r" % (where, tid))
                continue
            if tid != current:
                state = "already has a result" if tests[tid]["status"] in ("passed", "failed") else "was never started"
                issues.append("%s: result for %s, which %s" % (where, tid, state))
                if tests[tid]["status"] in ("passed", "failed"):
                    continue
            if not isinstance(passed, bool) or not _is_int(duration) or duration < 0 \
                    or not isinstance(detail, str):
                issues.append("%s: malformed TEST_RESULT for %s (passed must be boolean, "
                              "duration_ms a non-negative integer, detail a string)" % (where, tid))
                tests[tid].update(status="failed", detail="malformed result record")
            else:
                tests[tid].update(status="passed" if passed else "failed",
                                  detail=detail, duration_ms=duration)
            current = None
        elif kind == "SUITE_COMPLETE":
            passed = rec.get("passed")
            if not isinstance(passed, bool):
                issues.append("%s: SUITE_COMPLETE.passed must be a boolean" % where)
            else:
                complete = passed
            finished = True
        else:  # FATAL
            detail = rec.get("detail")
            issues.append("%s reported FATAL: %s" % (label, detail if isinstance(detail, str) else "(no detail)"))
    statuses = [t["status"] for t in tests.values()]
    missing = [tid for tid, test in tests.items() if test["status"] == "missing"]
    if missing:
        issues.append("missing tests: " + ", ".join(missing))
    if complete is None and not finished:
        issues.append("no SUITE_COMPLETE record (%s crashed, hung or was stopped)" % label)
    if complete is True and any(s != "passed" for s in statuses):
        issues.append("SUITE_COMPLETE claims success but not every test passed")
    if complete is False and statuses and all(s == "passed" for s in statuses):
        issues.append("SUITE_COMPLETE reports failure although every test passed")
    return tests, complete, issues
