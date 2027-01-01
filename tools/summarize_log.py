#!/usr/bin/env python3
"""Turns one robot log into a short report that a person or an AI agent can read.

  python3 tools/summarize_log.py robot-logs/run-0007-TeleOpBadWolf.csv
  python3 tools/summarize_log.py robot-logs/run-0007-TeleOpBadWolf.csv 41 45 transfer robot_state

The second one prints the rows from 41 s to 45 s, only the columns with those words in their names.

A full log is thousands of rows, so read this first and then look up the rows around a problem.
docs/ROBOT-LOGS.md says what every column means. Needs only Python 3.
"""
import csv
import os
import sys

STALL_AMPS = 5.0         # a guess: raise it if normal driving shows up as a stall
STALL_TICKS_PER_S = 50.0
LOW_BATTERY_VOLTS = 11.0
SLOW_LOOP_MS = 100.0


def num(row, name):
    try:
        return float(row.get(name) or "nan")
    except ValueError:
        return float("nan")


def spans(rows, test, shortest=0.0):
    """Every stretch of time where test(row) is true, as (start, end)."""
    found, start, end = [], None, None
    for r in rows + [None]:
        if r is not None and test(r):
            end = num(r, "time_s")
            start = end if start is None else start
        elif start is not None:
            if end - start >= shortest:
                found.append((start, end))
            start = None
    return found


def show(title, found, detail=None):
    print(f"\n{title}: {len(found) or 'none'}")
    for a, b in found[:15]:
        print(f"  {a:.2f}s to {b:.2f}s ({b - a:.2f}s)" + (f"  {detail(a, b)}" if detail else ""))
    if len(found) > 15:
        print(f"  ...and {len(found) - 15} more")


def words(rows, *names):
    """Says which values these columns had during a stretch of time."""
    def detail(a, b):
        part = [r for r in rows if a <= num(r, "time_s") <= b]
        seen = {n: sorted({r.get(n) for r in part if r.get(n)}) for n in names}
        return ", ".join(f"{n}={'/'.join(v)}" for n, v in seen.items() if v)
    return detail


def highest(rows, *names):
    def detail(a, b):
        part = [r for r in rows if a <= num(r, "time_s") <= b]
        return ", ".join(f"highest {n} {max((abs(num(r, n)) for r in part if r.get(n)), default=0):.2f}" for n in names)
    return detail


def load(path):
    if not os.path.isfile(path):
        folder = os.path.dirname(path) or "."
        runs = sorted(f for f in os.listdir(folder) if f.endswith(".csv")) if os.path.isdir(folder) else []
        sys.exit(f"No such file: {path}\nLogs in that folder: {', '.join(runs) or 'none'}")
    with open(path, newline="", encoding="utf-8") as f:
        rows = [r for r in csv.DictReader(f) if r.get("time_s")]
    if not rows:
        sys.exit("This log has no rows.")
    return rows


def print_rows(path, start, end, wanted):
    rows = [r for r in load(path) if start <= num(r, "time_s") <= end]
    if not rows:
        sys.exit("No rows between those times.")
    columns = ["time_s"] + [c for c in rows[0] if c != "time_s" and (not wanted or any(w in c for w in wanted))]
    print(",".join(columns))
    for r in rows:
        print(",".join(r[c] or "" for c in columns))


def main(path):
    rows = load(path)
    columns = list(rows[0])
    first, last = num(rows[0], "time_s"), num(rows[-1], "time_s")
    print(f"{path}\n{len(rows)} rows, {first:.2f}s to {last:.2f}s ({last - first:.1f}s), {len(columns)} columns")

    print("\nNumbers (lowest / average / highest)")
    for c in columns:
        values = [v for v in (num(r, c) for r in rows) if v == v]
        if values and c != "time_s" and any(values):
            print(f"  {c}: {min(values):.2f} / {sum(values) / len(values):.2f} / {max(values):.2f}")
    flat = [c for c in columns if c != "events" and not any(r[c] not in ("", "0.000", "-0.000") for r in rows)]
    print("  Always zero or empty:", ", ".join(flat) or "none")

    print("\n--- Possible problems ---")
    show(f"Battery under {LOW_BATTERY_VOLTS} V", spans(rows, lambda r: num(r, "battery_volts") < LOW_BATTERY_VOLTS))
    show(f"Loop slower than {SLOW_LOOP_MS:.0f} ms", spans(rows, lambda r: num(r, "longest_loop_ms") > SLOW_LOOP_MS))
    show("Position unknown", spans(rows, lambda r: r.get("position_known") == "false"),
         words(rows, "pinpoint", "turret_state"))
    show("Position fault", spans(rows, lambda r: bool(r.get("position_fault"))), words(rows, "position_fault"))
    show("MANUAL on, so the turret is locked forward", spans(rows, lambda r: r.get("manual") == "true"))
    show("Turret cannot reach the hive", spans(rows, lambda r: r.get("turret_reachable") == "false"))
    for c in ("shooter_encoder_fault", "shooter2_fault"):
        show(c, spans(rows, lambda r, c=c: r.get(c) == "true"))
    for m in [c[:-5] for c in columns if c.endswith("_amps") and c[:-5] + "_ticks_per_s" in columns]:
        found = spans(rows, lambda r, m=m: num(r, m + "_amps") > STALL_AMPS
                      and abs(num(r, m + "_power")) > 0.1  # amps can be 0.4 s old, power is not
                      and abs(num(r, m + "_ticks_per_s")) < STALL_TICKS_PER_S, 0.3)
        if found:
            show(f"{m} drew over {STALL_AMPS} A while barely turning (jammed, or its encoder is unplugged)", found,
                 highest(rows, m + "_power", m + "_amps", m + "_ticks_per_s"))

    for m in [c[:-5] for c in columns if c.endswith("_amps")]:
        found = spans(rows, lambda r, m=m: abs(num(r, m + "_power")) > 0.5 and num(r, m + "_amps") < 0.05, 1.0)
        if found:
            show(f"{m} was powered but drew almost no current (check its power cable)", found)
    print(f"\n(The {STALL_AMPS} A jam limit is a guess. Judge the numbers yourself.)")

    shots = spans(rows, lambda r: r.get("robot_state") == "SPINNING_UP")
    feeds = spans(rows, lambda r: r.get("robot_state") == "SHOOTING")
    show("Spinning up", shots)
    show("Shooting", feeds)
    for a, b in feeds:
        part = [num(r, "shooter_rpm") for r in rows if a <= num(r, "time_s") <= b]
        want = [num(r, "shooter_target_rpm") for r in rows if a <= num(r, "time_s") <= b]
        print(f"  at {a:.2f}s: rpm {part[0]:.0f} at the start, lowest {min(part):.0f}, target {want[0]:.0f}")

    events = [(r["time_s"], r["events"]) for r in rows if r.get("events")]
    print(f"\n--- What happened ({len(events)}) ---")
    for t, e in events[:300]:
        print(f"  {t}s  {e}")
    if len(events) > 300:
        print(f"  ...and {len(events) - 300} more, in the events column")


if __name__ == "__main__":
    if len(sys.argv) == 2:
        main(sys.argv[1])
    elif len(sys.argv) >= 4:
        print_rows(sys.argv[1], float(sys.argv[2]), float(sys.argv[3]), sys.argv[4:])
    else:
        sys.exit(__doc__)
