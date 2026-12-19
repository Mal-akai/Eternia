"""Standard-library regression tests for the offline Eternia authoring validator."""
from copy import deepcopy
from pathlib import Path
import tempfile
import unittest

from validate_content_drafts import DEFAULT_DRAFT, contracts_report, read_json, validate


class ContentDraftTests(unittest.TestCase):
    def setUp(self):
        self.doc = read_json(DEFAULT_DRAFT)

    def mutate(self, selected_scope, **changes):
        entry = next(x for x in self.doc["abilities"] if x["scope"] == selected_scope)
        entry.update(changes)
        return validate(self.doc)

    def test_valid_pack_and_report(self):
        self.assertEqual(validate(self.doc), [])
        report = contracts_report(self.doc)
        self.assertEqual(report["total_drafts"], 90)
        self.assertEqual(report["runtime_enabled"], 0)
        self.assertEqual(report["by_scope"]["MAGIKA_SPELL"], 52)

    def test_cannot_enable_or_roll(self):
        self.assertTrue(self.mutate("WORD_AUTHORITY", enabled=True, rollable=True))

    def test_duplicate_id(self):
        self.doc["abilities"].append(deepcopy(self.doc["abilities"][0]))
        self.assertTrue(any("duplicate ability id" in e for e in validate(self.doc)))

    def test_existing_runtime_id_collision(self):
        aid = self.doc["abilities"][0]["id"]
        self.assertTrue(any("collides" in e for e in validate(self.doc, {aid})))

    def test_word_must_be_in_catalog(self):
        known = {a["word"] for a in self.doc["abilities"] if a["word"]}
        self.assertEqual(validate(self.doc, runtime_words=known), [])
        known.remove("CREATE")
        self.assertTrue(any("absent" in e for e in validate(self.doc, runtime_words=known)))

    def test_word_cannot_be_latent(self):
        self.assertTrue(self.mutate("WORD_AUTHORITY", gate="LATENT"))

    def test_word_cannot_assume_nth_cost(self):
        self.assertTrue(self.mutate("WORD_AUTHORITY", fuel="NTH"))

    def test_spell_fuel_and_ambient(self):
        self.assertTrue(self.mutate("MAGIKA_SPELL", fuel="TAO", ambient_rule="NOT_APPLICABLE"))

    def test_technique_force_stamina(self):
        self.assertTrue(self.mutate("TECHNIQUE", affinity="Fire", fuel="MANA"))

    def test_lineage_not_enough_for_creation(self):
        self.assertTrue(self.mutate("RACIAL_ACTIVE", operations=["CREATE_ITEM"]))

    def test_spells_cannot_gain_monarch_control(self):
        self.assertTrue(self.mutate("MAGIKA_SPELL", operations=["MONARCH_CONNECTION"]))

    def test_unknown_target_and_operation(self):
        self.assertTrue(self.mutate("MAGIKA_SPELL", target="EVERYTHING", operations=["UNKNOWN"]))

    def test_malformed_scope_type(self):
        self.assertTrue(self.mutate("TECHNIQUE", scope=[]))

    def test_non_null_balance_rejected(self):
        tuning = self.doc["abilities"][0]["tuning"]
        tuning["cost"] = 0
        self.assertTrue(validate(self.doc))

    def test_runtime_import_must_be_off(self):
        self.doc["runtime_import"] = True
        self.assertTrue(validate(self.doc))

    def test_duplicate_json_keys(self):
        with tempfile.TemporaryDirectory() as root:
            file = Path(root) / "duplicate.json"
            file.write_text('{"enabled": true, "enabled": false}', encoding="utf-8")
            with self.assertRaises(ValueError):
                read_json(file)


if __name__ == "__main__":
    unittest.main()
