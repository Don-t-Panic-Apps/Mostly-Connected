#!/usr/bin/env python3
"""Riassume i dati di gioco esportati dall'app: quali livelli sono più duri o più facili del previsto.

Uso: python3 strumenti/tara-difficolta.py *.csv
Ogni file viene da un telefono. Serve solo Python, senza librerie.
"""
import csv
import statistics
import sys
from collections import defaultdict


def read(paths):
    for path in paths:
        with open(path, encoding="utf-8-sig", newline="") as f:
            for row in csv.DictReader(f):
                row["chi"] = path
                yield row


def summary(rows):
    won = [r for r in rows if r["esito"] == "risolto"]
    first = [r for r in won if r["verifiche"] == "1" and r["aiuti"] == "0" and r["sonda"] == "0"]
    return {
        "giocatori": len({r["chi"] for r in rows}), "partite": len(rows), "risolte": len(won) / len(rows), "al_primo_colpo": len(first) / len(rows),
        "secondi": statistics.median(int(r["secondi"]) for r in won) if won else None, "aiuti": statistics.mean(int(r["aiuti"]) for r in rows),
    }


def verdict(s, goal):
    if s["partite"] < 5:
        return "pochi dati"
    if s["risolte"] < 0.5:
        return "troppo duro"
    if s["al_primo_colpo"] > 0.9 and goal and s["secondi"] < goal / 3:
        return "troppo facile"
    if goal and s["secondi"] > goal * 1.5:
        return "tempo stretto"
    return ""


def table(title, groups, goals):
    print(f"\n{title}\n{'':14}{'gioc.':>6}{'part.':>6}{'risolte':>9}{'1° colpo':>10}{'secondi':>9}{'obiett.':>9}{'aiuti':>7}  nota")
    for key, rows in groups:
        s = summary(rows)
        goal = goals.get(key)
        print(f"{key:14}{s['giocatori']:6}{s['partite']:6}{s['risolte']:9.0%}{s['al_primo_colpo']:10.0%}{(s['secondi'] if s['secondi'] is not None else '-'):>9}{goal or '-':>9}{s['aiuti']:7.1f}  {verdict(s, goal)}")


def main(paths):
    if not paths:
        sys.exit(__doc__)
    levels, tiers, measures, goals = defaultdict(list), defaultdict(list), defaultdict(list), {}
    for r in read(paths):
        if r["livello"] and r["modo"] == "campaign":
            levels[r["livello"]].append(r)
            goals[r["livello"]] = int(r["obiettivo_secondi"])
        if r["modo"] == "series" and r["difficolta"]:
            tiers["gradino " + r["difficolta"]].append(r)
        for m in r["misure"].split("+"):
            measures[m].append(r)
    if levels:
        table("Livelli del viaggio", sorted(levels.items(), key=lambda x: [int(n) for n in x[0].split("-")]), goals)
    if tiers:
        table("Serie infinita: i punti seguono davvero la difficoltà?", sorted(tiers.items(), key=lambda x: int(x[0].split()[1])), {})
    table("Misure, dalla più ostica", sorted(measures.items(), key=lambda x: summary(x[1])["risolte"]), {})


if __name__ == "__main__":
    main(sys.argv[1:])
