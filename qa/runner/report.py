"""summary.json and summary.md for a run (all paths relative to the run folder)."""
from __future__ import annotations

import json


def fmt_secs(value):
    if value is None:
        return "-"
    value = int(round(value))
    return "%dm %02ds" % divmod(value, 60) if value >= 60 else "%ds" % value


def write(run_dir, summary):
    tmp = run_dir / "summary.json.tmp"
    tmp.write_text(json.dumps(summary, indent=2) + "\n", encoding="utf-8")
    tmp.replace(run_dir / "summary.json")
    (run_dir / "summary.md").write_text(markdown(summary), encoding="utf-8")


def markdown(s):
    sel = s["selection"]
    out = ["# Wildycraft QA run %s: %s" % (s["run_id"], s["status"].upper()), ""]
    out.append("Started %s, took %s. %s run, %d target(s), %d test(s) each, %d job(s)%s%s." % (
        s["started_at"], fmt_secs(s["duration_s"]), "Full" if sel["full"] else "Focused",
        len(sel["targets"]), len(sel["tests"]), sel["jobs"],
        ", with all pictures" if sel.get("pictures") else "", ", failure injected on purpose" if sel["inject_failure"] else ""))
    out += ["", "| Step | Result | Time | Evidence |", "| --- | --- | ---: | --- |"]
    g = s.get("gradle")
    if g:
        out.append("| Gradle (%s) | %s | %s | [gradle.log](gradle.log) |" % (
            ", ".join(g["tasks"]), _mark(g["passed"]), fmt_secs(g["duration_s"])))
    for p in s.get("packaged", []):
        out.append("| Packaged jar, %s | %s | - | %s |" % (
            p["target"], _mark(p["passed"]), "[result.json](%s), %d checks" % (p["result"], p["checks"])
            if p["checks"] else "no result"))
    for t in s["targets"]:
        passed = sum(1 for x in t["tests"] if x["passed"])
        out.append("| %s | %s %d/%d | %s | [client.log](%s), [results](%s/results.jsonl) |" % (
            t["target"], _mark(t["passed"], t["status"]), passed, len(t["tests"]),
            fmt_secs(t["duration_s"]), t["log"], t["dir"]))
    if s["issues"]:
        out += ["", "## Problems", ""] + ["- %s" % i for i in s["issues"]]
    for t in s["targets"]:
        out += ["", "## %s" % t["target"], ""]
        out.append("Startup to first test: %s. Exit code: %s." % (
            fmt_secs(t["startup_s"]), t["exit_code"]))
        out += ["", "| Test | Result | Client time | Detail | Screenshots |",
                "| --- | --- | ---: | --- | --- |"]
        for x in t["tests"]:
            shots = ", ".join("[%s](%s)%s" % (sh["name"], sh["path"],
                                              " (%s)" % sh["problem"] if sh["problem"] else "")
                              for sh in x["screenshots"]) or "-"
            ms = x["duration_ms"]
            out.append("| %s | %s | %s | %s | %s |" % (
                x["id"], x["status"], "-" if ms is None else "%.1fs" % (ms / 1000.0),
                _cell(x["detail"]), shots))
        for note in t.get("notes", []):
            out.append("\nNote: %s" % note)
    out += ["", "Screenshots still need a manual look for the visual checks listed in qa/README.md.", ""]
    return "\n".join(out)


def _mark(passed, status=None):
    if passed:
        return "PASS"
    return "INTERRUPTED" if status == "interrupted" else "FAIL"


def _cell(text):
    text = " ".join((text or "").split()).replace("|", "\\|")
    return text[:200] + ("..." if len(text) > 200 else "")
