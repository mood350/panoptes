"""Vérifie le contrat public PROPOSÉ et ses exemples synthétiques.

Contrôles :
1. le fichier OpenAPI est un document OpenAPI 3.1 valide ;
2. chaque `externalValue` du contrat désigne un fichier existant ;
3. chaque exemple de transaction valide (`0x-*.json`) est référencé par le contrat
   et respecte le schéma `TransactionSubmission` ;
4. chaque exemple invalide (`9x-*.json`) est rejeté, exactement sur les champs listés
   par le problème attendu (`errors[].pointer`) ;
5. chaque exemple de problème respecte le schéma `Problem`.

Usage : python tests/contracts/validate_contracts.py  (code de sortie 1 en cas d'échec)
"""

from __future__ import annotations

import json
import sys
from pathlib import Path

import yaml
from jsonschema.exceptions import best_match
from openapi_schema_validator import OAS31Validator, oas31_format_checker
from openapi_spec_validator import validate as validate_spec
from referencing import Registry, Resource
from referencing.jsonschema import DRAFT202012

ROOT = Path(__file__).resolve().parents[2]
SPEC_PATH = ROOT / "contracts/openapi/public/panoptes-api-v1.proposed.yaml"
EXAMPLES = ROOT / "contracts/examples"
SPEC_URI = "urn:panoptes:public-api"

# Exemple invalide -> problème attendu (le README des exemples documente ce lien).
EXPECTED_PROBLEMS = {
    "90-invalide-montant-et-date.json": "problems/422-validation-failed.json",
}


def load_json(path: Path) -> object:
    return json.loads(path.read_text(encoding="utf-8"))


def validator_for(spec: dict, schema_name: str) -> OAS31Validator:
    registry = Registry().with_resource(SPEC_URI, Resource(contents=spec, specification=DRAFT202012))
    schema = {"$ref": f"{SPEC_URI}#/components/schemas/{schema_name}"}
    # Le format date-time n'est vérifié que si rfc3339-validator est installé : on le fait échouer sinon.
    if "date-time" not in oas31_format_checker.checkers:
        raise RuntimeError("vérification du format date-time indisponible (rfc3339-validator absent)")
    return OAS31Validator(schema, registry=registry, format_checker=oas31_format_checker)


def pointer(error) -> str:
    return "".join(f"/{part}" for part in error.absolute_path)


def external_values(node: object) -> list[str]:
    if isinstance(node, dict):
        found = [node["externalValue"]] if isinstance(node.get("externalValue"), str) else []
        return found + [v for child in node.values() for v in external_values(child)]
    if isinstance(node, list):
        return [v for child in node for v in external_values(child)]
    return []


def main() -> int:
    failures: list[str] = []
    spec = yaml.safe_load(SPEC_PATH.read_text(encoding="utf-8"))

    try:
        validate_spec(spec)
    except Exception as exc:  # noqa: BLE001 - toute erreur de validation est un échec rapporté
        failures.append(f"contrat OpenAPI invalide : {str(exc)[:300]}")

    referenced = set()
    for value in external_values(spec):
        target = (SPEC_PATH.parent / value).resolve()
        referenced.add(target)
        if not target.is_file():
            failures.append(f"externalValue introuvable : {value}")

    transactions = validator_for(spec, "TransactionSubmission")
    problems = validator_for(spec, "Problem")

    example_files = sorted((EXAMPLES / "transactions").glob("*.json"))
    if not example_files:
        failures.append("aucun exemple de transaction trouvé")
    for path in example_files:
        name = path.name
        errors = list(transactions.iter_errors(load_json(path)))
        if name.startswith("9"):
            if name not in EXPECTED_PROBLEMS:
                failures.append(f"{name} : exemple invalide sans problème attendu déclaré")
                continue
            expected = {e["pointer"] for e in load_json(EXAMPLES / EXPECTED_PROBLEMS[name])["errors"]}
            actual = {pointer(e) for e in errors}
            if actual != expected:
                failures.append(f"{name} : rejeté sur {sorted(actual)}, attendu {sorted(expected)}")
        else:
            if errors:
                err = best_match(errors)
                failures.append(f"{name} : invalide en {pointer(err) or '/'} : {err.message}")
            if path.resolve() not in referenced:
                failures.append(f"{name} : non référencé par le contrat (externalValue)")

    for path in sorted((EXAMPLES / "problems").glob("*.json")):
        errors = list(problems.iter_errors(load_json(path)))
        if errors:
            err = best_match(errors)
            failures.append(f"{path.name} : invalide en {pointer(err) or '/'} : {err.message}")

    for failure in failures:
        print(f"ÉCHEC : {failure}", file=sys.stderr)
    if failures:
        return 1
    print(f"Contrat OK : {len(example_files)} exemples de transaction vérifiés.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
