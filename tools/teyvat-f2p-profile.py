#!/usr/bin/env python3
"""Prepare a separate conservative progression config for v7.3.0-15."""
import argparse
import copy
import json
import os
from pathlib import Path

GAME = "server.game."
OPTIONS = GAME + "gameOptions."
JOIN = GAME + "joinOptions."
SETTINGS = {
    GAME + "enableScriptInBigWorld": True,
    OPTIONS + "questing.enabled": True,
    OPTIONS + "questing.triggerAllOnLogin": False,
    OPTIONS + "rates.adventureExp": 1.0,
    OPTIONS + "rates.mora": 1.0,
    OPTIONS + "rates.rewards": 1.0,
    OPTIONS + "rates.battlePassFree": 1.0,
    OPTIONS + "rates.battlePassPaid": 1.0,
    OPTIONS + "storyKeys": 0,
    OPTIONS + "artifactShop.enabled": False,
    OPTIONS + "battlePassPaidForAll": False,
    OPTIONS + "unlockAllOpenStatesOnLogin": False,
    OPTIONS + "resinOptions.resinUsage": True,
    OPTIONS + "resinOptions.cap": 200,
    OPTIONS + "resinOptions.rechargeTime": 480,
    OPTIONS + "bannerRotation.enabled": True,
    OPTIONS + "bannerRotation.weeks": 3,
    OPTIONS + "bannerRotation.chronicle": False,
    OPTIONS + "bannerRotation.weaponBanners": True,
    OPTIONS + "bannerRotation.loop": True,
    OPTIONS + "miliastraStartCurrency": 0,
    OPTIONS + "staminaUsage": True,
    OPTIONS + "energyUsage": True,
    OPTIONS + "disableCutscenes": False,
    OPTIONS + "mapFogEnabled": True,
    OPTIONS + "tower.skipEntranceFloors": False,
    OPTIONS + "iceCreature.unlimitedMaterial": False,
    JOIN + "welcomeMail.items": [],
    JOIN + "extraWelcomeMails": [],
    JOIN + "welcomeMail.title": "Welcome to Teyvat Offline",
    JOIN + "welcomeMail.sender": "Teyvat Offline",
    JOIN + "welcomeMail.content": "Enjoy the journey! This profile disables starter currency and reward boosts. Thanks to the Grasscutter contributors.",
    JOIN + "welcomeMessage": "Welcome to Teyvat Offline! Enjoy exploring at your own pace.",
}


def compatible(old, new):
    if type(new) is float:
        return type(old) in (int, float)
    return type(old) is type(new)


def apply_profile(original):
    """Return a copy and names of changed settings; reject schema mismatches."""
    if not isinstance(original, dict):
        raise ValueError("Expected a JSON object.")
    if type(original.get("version")) is not int or original["version"] != 20:
        raise ValueError("Expected config schema version 20 (v7.3.0-15).")
    updated = copy.deepcopy(original)
    changed = []
    for setting, value in SETTINGS.items():
        node = updated
        parts = setting.split(".")
        for part in parts[:-1]:
            if not isinstance(node, dict) or part not in node:
                raise ValueError("Missing config path: " + setting)
            node = node[part]
        key = parts[-1]
        if not isinstance(node, dict) or key not in node:
            raise ValueError("Missing config path: " + setting)
        if not compatible(node[key], value):
            raise ValueError("Unexpected type at: " + setting)
        if node[key] != value:
            changed.append(setting)
            node[key] = copy.deepcopy(value)
    return updated, changed


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("config", type=Path, help="Existing generated server config JSON")
    parser.add_argument("--output", type=Path, help="New output file; must not exist. Omit for dry run.")
    args = parser.parse_args()
    try:
        with args.config.open(encoding="utf-8") as source:
            original = json.load(source)
        updated, changed = apply_profile(original)
        if args.output:
            # Exclusive creation protects the source, any existing configs and symlinks.
            payload = json.dumps(updated, ensure_ascii=False, indent=2, allow_nan=False) + "\n"
            fd = os.open(args.output, os.O_WRONLY | os.O_CREAT | os.O_EXCL, 0o600)
            try:
                with os.fdopen(fd, "w", encoding="utf-8") as target:
                    target.write(payload)
            except OSError:
                args.output.unlink(missing_ok=True)
                raise
        print(f"{len(changed)} setting(s) changed" + ("" if args.output else " (dry run; nothing written)"))
        for name in changed:
            print(name)
    except (OSError, ValueError) as error:
        parser.exit(2, f"Profile not applied: {error}\n")


if __name__ == "__main__":
    main()
