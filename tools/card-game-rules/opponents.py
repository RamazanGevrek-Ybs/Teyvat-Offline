#!/usr/bin/env python3
"""Collects the characters only opponents use, with their plain skills, from the resource pack.

Usage: opponents.py <resource pack> <work folder of build.sh> > opponents.json
"""
import json
import pathlib
import re
import sys

ELEMENTS = {"Physic": "Physical", "Ice": "Cryo", "Water": "Hydro", "Fire": "Pyro",
            "Elec": "Electro", "Wind": "Anemo", "Rock": "Geo", "Grass": "Dendro"}
KINDS = {"A": "normal", "E": "elemental", "Q": "burst", "PASSIVE": "passive"}


def table(pack, name):
    rows = json.loads((pack / "ExcelBinOutput" / f"GCG{name}ExcelConfigData.json").read_text())
    return {row.get("id", row.get("Id")): row for row in rows}


def main():
    pack, work = map(pathlib.Path, sys.argv[1:3])
    characters, skills, decks = (table(pack, n) for n in ("Char", "Skill", "Deck"))
    playable = table(pack, "DeckCard")
    # Some opponents share skills with a card that players can have.
    known = set()
    for file in (work / "node_modules/@gi-tcg/data/dist").rglob("*.js"):
        known.update(map(int, re.findall(r"name:`id`,positionals:\(\)=>\[(\d+)\]", file.read_text())))
    wanted = {c for game in table(pack, "Game").values()
              for c in decks.get(game.get("enemyCardGroupId"), {}).get("characterList", [])
              if c and c not in playable}
    result = []
    for number in sorted(wanted):
        character = characters[number]
        rows = []
        for skill in character["skillList"]:
            data = skills[skill]
            row = {"id": skill, "kind": KINDS.get(data["skillTagList"][0][14:], "passive")}
            if skill in known:
                row = {"id": skill, "known": True}
            else:
                row["cost"] = [[c["costType"].split("_")[-1].capitalize(), c["count"]]
                               for c in data["costList"] if c]
                plain = re.fullmatch(r"Effect_Damage_([A-Za-z]+)_(\d+)", data.get("skillJson", ""))
                if plain:
                    row["damage"] = [ELEMENTS[plain[1]], int(plain[2])]
            rows.append(row)
        tags = [t.split("_")[-1].lower() for t in character["tagList"] if not t.endswith("NONE")]
        result.append({"id": number, "health": character["hp"], "energy": character["maxEnergy"],
                       "tags": tags, "skills": rows})
    print("[\n" + ",\n".join(json.dumps(row) for row in result) + "\n]")


main()
