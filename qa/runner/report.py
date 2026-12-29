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
    pic_note = ""
    if sel.get("pictures"):
        pic_note = ", with all pictures"
    elif sel.get("pictures_for"):
        pic_note = ", pictures for %s" % ", ".join(sel["pictures_for"])
    out.append("Started %s, took %s. %s run, %d target(s), %d test(s) each, %d job(s)%s%s." % (
        s["started_at"], fmt_secs(s["duration_s"]), "Full" if sel["full"] else "Focused",
        len(sel["targets"]), len(sel["tests"]), sel["jobs"],
        pic_note, ", failure injected on purpose" if sel["inject_failure"] else ""))
    out += ["", "| Step | Result | Time | Evidence |", "| --- | --- | ---: | --- |"]
    g = s.get("gradle")
    if g:
        if g.get("skipped"):
            out.append("| Gradle (skipped) | %s | %s | cached specs |" % (
                _mark(g["passed"]), fmt_secs(g["duration_s"])))
        else:
            out.append("| Gradle (%s) | %s | %s | [gradle.log](gradle.log) |" % (
                ", ".join(g["tasks"]), _mark(g["passed"]), fmt_secs(g["duration_s"])))
    for p in s.get("packaged", []):
        out.append("| Packaged jar, %s | %s | - | %s |" % (
            p["target"], _mark(p["passed"]), "[result.json](%s), %d checks" % (p["result"], p["checks"])
            if p["checks"] else "no result"))
    for t in s["targets"]:
        passed = sum(1 for x in t["tests"] if x["passed"])
        out.append("| %s | %s %d/%d | %s | %s |" % (
            t["target"], _mark(t["passed"], t["status"]), passed, len(t["tests"]),
            fmt_secs(t["duration_s"]), _target_evidence(t)))
    if s["issues"]:
        out += ["", "## Problems", ""] + ["- %s" % i for i in s["issues"]]
    for t in s["targets"]:
        out += ["", "## %s" % t["target"], ""]
        out.append(_target_header(t))
        out += ["", "| Test | Result | Time | Detail | Screenshots |",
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


def _target_evidence(t):
    server_log = t.get("server_log")
    if server_log and server_log == t["log"]:
        results_path = t.get("results", "%s/server/results.jsonl" % t["dir"])
        return "[server.log](%s), [results](%s)" % (server_log, results_path)
    if server_log:
        parts = ["[client.log](%s)" % t["log"], "[server.log](%s)" % server_log,
                 "[results](%s/results.jsonl)" % t["dir"]]
        if t.get("server_results"):
            parts.append("[server results](%s)" % t["server_results"])
        return ", ".join(parts)
    return "[client.log](%s), [results](%s/results.jsonl)" % (t["log"], t["dir"])


def _target_header(t):
    server_log = t.get("server_log")
    if server_log and server_log == t["log"]:
        return "Headless server. Startup to first test: %s. Exit code: %s. Log: [server.log](%s)." % (
            fmt_secs(t["startup_s"]), t["exit_code"], server_log)
    if server_log:
        return ("Client: %s (startup %s, exit %s, [client.log](%s)). "
                "Server: %s (startup %s, exit %s, [server.log](%s)).") % (
            fmt_secs(t.get("client_duration_s")), fmt_secs(t["startup_s"]), t["exit_code"], t["log"],
            fmt_secs(t.get("server_duration_s")), fmt_secs(t.get("server_startup_s")),
            t.get("server_exit_code"), server_log)
    return "Startup to first test: %s. Exit code: %s." % (
        fmt_secs(t["startup_s"]), t["exit_code"])


def _mark(passed, status=None):
    if passed:
        return "PASS"
    return "INTERRUPTED" if status == "interrupted" else "FAIL"


def _cell(text):
    text = " ".join((text or "").split()).replace("|", "\\|")
    return text[:200] + ("..." if len(text) > 200 else "")
