#!/usr/bin/env python3
"""Offline validator for Eternia's non-executable content authoring drafts.

This tool NEVER modifies runtime registries, generates game code, or enables abilities.
It checks an authoring contract and reports reusable operation requirements.
"""
from __future__ import annotations

import argparse
from collections import Counter
import json
from pathlib import Path
import re
import sys
from typing import Any

ROOT = Path(__file__).resolve().parents[1]
DEFAULT_DRAFT = ROOT / "content/authoring/ability_drafts.json"
DEFAULT_ABILITIES = ROOT / "src/main/resources/eternia/registry/abilities.json"
DEFAULT_WORDS = ROOT / "src/main/resources/eternia/registry/words.json"
ID = re.compile(r"[a-z][a-z0-9]*(?:_[a-z0-9]+)*\Z")
WORD = re.compile(r"[A-Z][A-Z0-9_]*\Z")
LIVE_AFFINITIES = {"Fire", "Water", "Earth", "Air", "Light", "Ice", "Sound"}
REVIEW_AFFINITIES = {"Lightning", "Thunder", "Acid", "Psychic", "Poison", "Darkness"}
TARGETS = {"SELF", "ALLY", "HOSTILE", "ENTITY", "PROJECTILE", "PLANT", "AREA", "BLOCK", "INVENTORY", "CONNECTION"}
OPS = {"DAMAGE", "SHIELD", "STATUS", "DISPLACE", "VISIBILITY", "HEAL", "GROW", "PERCEIVE",
       "TRANSFORM", "BLOCK_CHANGE", "RESOURCE_TRANSFER", "CREATE_ITEM", "MONARCH_CONNECTION"}
GATES = {"MAGIKA_SPELL": "LEARNED_MONARCH_SPELL", "TECHNIQUE": "LEARNED_FORCE_TECHNIQUE",
         "RACIAL_ACTIVE": "AUTHORED_LINEAGE_TRAIT", "WORD_AUTHORITY": "TRUE_SOUL"}
COST_KEYS = {"cost", "cooldown_ticks", "range_blocks", "duration_ticks", "power"}
ENTRY_KEYS = {"id", "name", "scope", "affinity", "affinity_status", "word", "lineage", "status",
              "enabled", "rollable", "gate", "fuel", "ambient_rule", "operations", "target",
              "intent", "limits", "acceptance", "tuning", "lore_refs", "notes"}


def read_json(path: Path) -> Any:
    def unique(pairs: list[tuple[str, Any]]) -> dict[str, Any]:
        result: dict[str, Any] = {}
        for key, value in pairs:
            if key in result:
                raise ValueError(f"duplicate JSON key: {key}")
            result[key] = value
        return result
    def reject_constant(value: str) -> None:
        raise ValueError(f"non-finite JSON constant: {value}")
    return json.loads(path.read_text(encoding="utf-8"), object_pairs_hook=unique, parse_constant=reject_constant)


def nonempty(value: Any) -> bool:
    return isinstance(value, str) and bool(value.strip())


def string_list(value: Any) -> bool:
    return isinstance(value, list) and bool(value) and all(nonempty(x) for x in value)


def validate(doc: Any, runtime_ids: set[str] | None = None,
             runtime_words: set[str] | None = None) -> list[str]:
    errors: list[str] = []
    if not isinstance(doc, dict):
        return ["document: expected object"]
    if type(doc.get("schema_version")) is not int or doc["schema_version"] != 1:
        errors.append("document: unsupported schema version (expected integer 1)")
    if doc.get("kind") != "ETERNIA_AUTHORING_DRAFT_ONLY" or doc.get("status") != "PROPOSAL_ONLY":
        errors.append("document: must declare draft-only/proposal-only status")
    if doc.get("runtime_import") is not False:
        errors.append("document: runtime_import must be false")
    for k in ("title", "date", "policy"):
        if not nonempty(doc.get(k)):
            errors.append(f"document: missing {k}")
    contracts = doc.get("operation_contracts")
    if not isinstance(contracts, dict) or set(contracts) != OPS or not all(nonempty(v) for v in contracts.values()):
        errors.append("document: operation_contracts must describe each recognized primitive")
    entries = doc.get("abilities")
    if not isinstance(entries, list) or not entries:
        return errors + ["document: expected non-empty abilities array"]
    seen: set[str] = set()
    names: set[tuple[str, str]] = set()
    for i, entry in enumerate(entries):
        loc = f"abilities[{i}]"
        if not isinstance(entry, dict):
            errors.append(f"{loc}: expected object")
            continue
        loc += f" ({entry.get('id', '?')})"
        def bad(message: str) -> None:
            errors.append(f"{loc}: {message}")
        if set(entry) != ENTRY_KEYS:
            bad(f"missing fields {sorted(ENTRY_KEYS - set(entry))}; unknown fields {sorted(set(entry) - ENTRY_KEYS)}")
        aid = entry.get("id")
        if not isinstance(aid, str) or not ID.fullmatch(aid):
            bad("invalid stable ability id")
        else:
            if aid in seen:
                bad("duplicate ability id")
            seen.add(aid)
            if runtime_ids is not None and aid in runtime_ids:
                bad("id collides with an existing runtime ability")
        scope = entry.get("scope")
        if not isinstance(scope, str) or scope not in GATES:
            bad("unknown scope")
            continue
        if nonempty(entry.get("name")):
            name_key = (scope, entry["name"].strip().casefold())
            if name_key in names:
                bad("duplicate display name within scope")
            names.add(name_key)
        else:
            bad("missing display name")
        if entry.get("status") != "PROPOSAL" or entry.get("enabled") is not False or entry.get("rollable") is not False:
            bad("draft entries must stay PROPOSAL, disabled, and unrollable")
        if entry.get("gate") != GATES[scope]:
            bad(f"incorrect gate for {scope} (expected {GATES[scope]})")
        affinity, ast = entry.get("affinity"), entry.get("affinity_status")
        word, lineage = entry.get("word"), entry.get("lineage")
        fuel, ambient = entry.get("fuel"), entry.get("ambient_rule")
        ops = entry.get("operations")
        valid_ops = string_list(ops) and len(ops) == len(set(ops)) and set(ops) <= OPS
        if not valid_ops:
            bad("operations must be non-empty unique recognized primitive names")
            ops = []
        if not isinstance(entry.get("target"), str) or entry["target"] not in TARGETS:
            bad("unknown target")
        if scope == "MAGIKA_SPELL":
            if fuel != "MANA" or ambient != "SUPPLEMENT_FOREIGN_AFFINITY":
                bad("Magika spells require MANA and foreign-affinity ambient supplementation")
            if not isinstance(affinity, str) or affinity not in LIVE_AFFINITIES | REVIEW_AFFINITIES:
                bad("unknown Magika affinity")
            elif ast != ("EXISTING_PROTOTYPE" if affinity in LIVE_AFFINITIES else "HISTORICAL_AFFINITY_REVIEW"):
                bad("affinity must distinguish existing prototype from historical review")
            if word is not None or lineage is not None:
                bad("spell does not grant a native Word or lineage")
        elif scope == "TECHNIQUE":
            if (affinity, ast, fuel, ambient) != ("Force", "TECHNIQUE_FORCE", "STAMINA", "NOT_APPLICABLE"):
                bad("learned techniques require Force/STAMINA and no foreign-affinity surcharge")
            if word is not None or lineage is not None:
                bad("technique must not grant a native Word or lineage")
        elif scope == "RACIAL_ACTIVE":
            expected = {"Light": ("light_dragon", "EXISTING_PROTOTYPE"),
                        "Darkness": ("darkness_dragon", "ANCESTRAL_CONFIRMED")}
            if not isinstance(affinity, str) or affinity not in expected or (lineage, ast) != expected[affinity]:
                bad("racial draft must identify one of the two ancestral lineages")
            if word is not None or ambient != "NOT_APPLICABLE":
                bad("racial ability is not a generic Word or Magika spell")
            if fuel not in ("TAO", "SOURCE_RESERVE", "UNRESOLVED_PHYSIOLOGY"):
                bad("invalid provisional dragon fuel")
            if fuel == "SOURCE_RESERVE" and "RESOURCE_TRANSFER" not in ops:
                bad("SOURCE_RESERVE requires a transfer operation")
            if "RESOURCE_TRANSFER" in ops and fuel != "SOURCE_RESERVE":
                bad("dragon extraction must debit a real source reserve")
        else:  # direct Word authority, deliberately not executable
            if affinity is not None or ast != "UNASSIGNED" or lineage is not None:
                bad("Word draft must not assign an innate affinity or lineage")
            if not isinstance(word, str) or not WORD.fullmatch(word):
                bad("invalid Word key")
            elif runtime_words is not None and word not in runtime_words:
                bad("Word key absent from the existing catalog")
            if fuel != "UNRESOLVED_WORD_FUEL" or ambient != "NOT_APPLICABLE":
                bad("Word authority must leave exact Nth/Tao fuel unresolved")
        if any(op in ("CREATE_ITEM", "MONARCH_CONNECTION", "RESOURCE_TRANSFER") for op in ops):
            if scope not in ("WORD_AUTHORITY", "RACIAL_ACTIVE"):
                bad("privileged operations require an explicit authority or lineage scope")
            if scope == "RACIAL_ACTIVE" and set(ops) & {"CREATE_ITEM", "MONARCH_CONNECTION"}:
                bad("dragon lineage not sufficient for creation or Monarch operations")
        for k in ("intent", "notes"):
            if not nonempty(entry.get(k)):
                bad(f"missing {k}")
        for k in ("limits", "lore_refs"):
            if not string_list(entry.get(k)):
                bad(f"{k} must be non-empty strings")
        acc = entry.get("acceptance")
        if not isinstance(acc, dict) or set(acc) != {"positive", "negative"} or not all(nonempty(x) for x in acc.values()):
            bad("both positive and negative acceptance cases are required")
        tuning = entry.get("tuning")
        if not isinstance(tuning, dict) or set(tuning) != COST_KEYS or any(v is not None for v in tuning.values()):
            bad("draft tuning fields must be explicit null placeholders; balance before runtime promotion")
    return errors


def contracts_report(doc: dict[str, Any]) -> dict[str, Any]:
    abilities = doc["abilities"]
    return {
        "total_drafts": len(abilities),
        "by_scope": dict(sorted(Counter(a["scope"] for a in abilities).items())),
        "by_operation": dict(sorted(Counter(op for a in abilities for op in a["operations"]).items())),
        "historical_affinity_review": sum(a["affinity_status"] == "HISTORICAL_AFFINITY_REVIEW" for a in abilities),
        "runtime_enabled": sum(a["enabled"] is True for a in abilities),
    }


def registry_keys(path: Path, field: str) -> set[str]:
    raw = read_json(path)
    if not isinstance(raw, list) or not all(isinstance(a, dict) and nonempty(a.get(field)) for a in raw):
        raise ValueError(f"{path}: expected array of objects with string {field!r}")
    keys = [a[field] for a in raw]
    if len(keys) != len(set(keys)):
        raise ValueError(f"{path}: duplicate {field!r}")
    return set(keys)


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("draft", nargs="?", type=Path, default=DEFAULT_DRAFT)
    parser.add_argument("--runtime-abilities", type=Path, default=None,
                        help="Read-only existing abilities registry; automatically checked in a full checkout")
    parser.add_argument("--runtime-words", type=Path, default=None,
                        help="Read-only existing Word registry; automatically checked in a full checkout")
    parser.add_argument("--report-json", action="store_true", help="Print operation-count summary as JSON")
    args = parser.parse_args()
    try:
        doc = read_json(args.draft)
        ability_path = args.runtime_abilities or (DEFAULT_ABILITIES if DEFAULT_ABILITIES.exists() else None)
        word_path = args.runtime_words or (DEFAULT_WORDS if DEFAULT_WORDS.exists() else None)
        ids = registry_keys(ability_path, "id") if ability_path else None
        keys = registry_keys(word_path, "key") if word_path else None
        errors = validate(doc, ids, keys)
    except (ValueError, OSError) as exc:
        print(f"Invalid content input: {exc}", file=sys.stderr)
        return 1
    if errors:
        for error in errors:
            print(error, file=sys.stderr)
        return 1
    report = contracts_report(doc)
    report["runtime_ability_collision_check"] = "passed" if ids is not None else "not available"
    report["word_catalog_key_check"] = "passed" if keys is not None else "not available"
    if args.report_json:
        print(json.dumps(report, indent=2, sort_keys=True))
    else:
        print(f"Validated {report['total_drafts']} disabled proposal entries; runtime enabled: 0.")
        for name, count in report["by_scope"].items():
            print(f"  {name}: {count}")
        print(f"Runtime ID collision check: {report['runtime_ability_collision_check']}")
        print(f"Word catalog key check: {report['word_catalog_key_check']}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
