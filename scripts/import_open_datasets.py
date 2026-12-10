#!/usr/bin/env python3
"""
Streams and imports curated, quality-filtered, open-licensed medical PG questions
from MedMCQA (Apache-2.0 license, mirrored in JSONL at lighteval/med_mcqa on Hugging Face)
across all 19 MBBS subjects into compact subject QBank pack files:

    content/{subject}/qbank/pack_medmcqa.json

Why compact per-subject packs instead of thousands of individual QID_*.json files?
- Keeps GitHub raw sync fast (~19 HTTP calls instead of thousands)
- Keeps APK size compact (~0.6 MB compressed) and Room SQLite seeding instant
- Avoids GitHub directory truncation (>1,000 files per folder)

Usage (from repository root):
    python3 scripts/import_open_datasets.py --per-subject 150
    python3 scripts/rebuild_indexes.py --bump-version
"""
from __future__ import annotations

import argparse
import glob
import html
import json
import os
import re
import urllib.request
from collections import defaultdict

CONTENT_DIR = "content"
MEDMCQA_URLS = [
    "https://huggingface.co/datasets/lighteval/med_mcqa/resolve/main/dev.json",
    "https://huggingface.co/datasets/lighteval/med_mcqa/resolve/main/train.json",
]

SUBJECT_MAP = {
    "anatomy": "anatomy",
    "physiology": "physiology",
    "biochemistry": "biochemistry",
    "pathology": "pathology",
    "pharmacology": "pharmacology",
    "microbiology": "microbiology",
    "forensic medicine": "forensic",
    "social & preventive medicine": "psm",
    "ent": "ent",
    "ophthalmology": "ophthalmology",
    "medicine": "medicine",
    "surgery": "surgery",
    "gynaecology & obstetrics": "obgyn",
    "pediatrics": "pediatrics",
    "orthopaedics": "orthopedics",
    "skin": "dermatology",
    "psychiatry": "psychiatry",
    "radiology": "radiology",
    "anaesthesia": "anesthesia",
}

ALL_19_SUBJECTS = list(SUBJECT_MAP.values())

IMAGE_DEPENDENT_PATTERNS = re.compile(
    r"\b("
    r"given\s+image|shown\s+in\s+the\s+(image|picture|figure|diagram|ecg|x-?ray|ct|mri|photograph|slide|histology)|"
    r"following\s+(image|picture|figure|diagram|photograph|x-?ray|ecg|ct|mri)|"
    r"identify\s+the\s+(marked|labeled|labelled|arrow|structure\s+marked|instrument\s+shown|condition\s+shown)|"
    r"arrow\s+(points|shows|indicates|marked)|"
    r"as\s+shown\s+(below|above|in\s+figure|in\s+the)|"
    r"this\s+(image|picture|photograph|x-?ray|ecg|diagram|graph|histology|slide)|"
    r"look\s+at\s+the\s+(image|picture|figure|diagram)|"
    r"image\s+below|figure\s+below|picture\s+below|diagram\s+below|shown\s+below|shown\s+above"
    r")\b",
    re.IGNORECASE,
)

CLINICAL_STEM_RE = re.compile(
    r"\b(\d+\s*[-]?\s*(year|yr|month|week|day)[-\s]*old|presents\s+with|brought\s+to\s+the|admitted\s+with|complains\s+of|patient\s+with)\b",
    re.IGNORECASE,
)


def clean_text(raw: str | None) -> str:
    if not raw:
        return ""
    text = html.unescape(str(raw))
    text = text.replace("\r\n", "\n").replace("\r", "\n")
    text = re.sub(r"['`\"]\)\s*$", "", text.strip())
    text = re.sub(r"[ \t]+", " ", text)
    text = re.sub(r"\n{3,}", "\n\n", text)
    return text.strip()


def clean_option(raw: str | None) -> str:
    text = clean_text(raw)
    text = re.sub(r"^[A-Da-d]\s*[.)\-:]\s*", "", text)
    return text.strip()


def clean_explanation(raw: str | None, max_chars: int = 850) -> str:
    text = clean_text(raw)
    if not text:
        return ""
    text = re.sub(r"(?i)^ans\.?\s*[:\-]?\s*(is\s+)?['\"(]?[a-d]['\")\.]?\s*(i\.e\.?,?)?\s*[,;:\-]?\s*", "", text).strip()
    text = re.sub(r"\s*\n+\s*", " ", text)
    text = re.sub(r"\s{2,}", " ", text).strip()
    if len(text) > max_chars:
        cut = text[:max_chars]
        last_period = max(cut.rfind(". "), cut.rfind("; "))
        if last_period > max_chars // 2:
            text = cut[: last_period + 1].strip()
        else:
            text = cut.rstrip() + "…"
    return text


def normalize_stem_key(stem: str) -> str:
    return re.sub(r"\s+", " ", re.sub(r"[^a-z0-9\s]", "", stem.lower())).strip()


def slugify(text: str, fallback: str = "high_yield") -> str:
    slug = re.sub(r"[^a-z0-9]+", "_", text.lower()).strip("_")
    return slug[:48] if slug else fallback


def extract_key_points(explanation: str, correct_option: str) -> list[str]:
    sentences = [
        s.strip()
        for s in re.split(r"(?<=[.!?])\s+", explanation)
        if 25 <= len(s.strip()) <= 200
    ]
    points = sentences[:3]
    if not points:
        points = [f"Key answer: {correct_option}"]
    return points


def infer_tags(stem: str, explanation: str) -> list[str]:
    tags = ["#QBank", "#MedMCQA"]
    combined = f"{stem} {explanation}".lower()
    if "drug of choice" in combined or "first-line drug" in combined or "first line treatment" in combined:
        tags.append("#DrugOfChoice")
    if "investigation of choice" in combined or "gold standard" in combined or "best initial test" in combined:
        tags.append("#InvestigationOfChoice")
    if "most common" in combined:
        tags.append("#MostCommon")
    if "not true" in combined or "except" in combined or "false" in combined:
        tags.append("#ExceptTrap")
    return tags


def infer_difficulty(stem: str, explanation: str) -> str:
    if len(stem) >= 220 or "except" in stem.lower() or "not true" in stem.lower():
        return "HARD"
    if len(stem) >= 95 or len(explanation) >= 260:
        return "MEDIUM"
    return "EASY"


def load_existing_stems() -> tuple[set[str], set[str]]:
    seen_ids: set[str] = set()
    seen_stems: set[str] = set()
    for path in glob.glob(os.path.join(CONTENT_DIR, "**", "QID_*.json"), recursive=True):
        try:
            with open(path, "r", encoding="utf-8") as f:
                q = json.load(f)
            if isinstance(q, dict):
                qid = str(q.get("qid") or q.get("id") or "").strip().upper()
                stem = str(q.get("stem") or "").strip()
                if qid:
                    seen_ids.add(qid)
                if stem:
                    seen_stems.add(normalize_stem_key(stem))
        except Exception:
            continue
    return seen_ids, seen_stems


def is_clean_row(row: dict) -> tuple[bool, str, int]:
    subj_raw = clean_text(row.get("subject_name")).lower()
    subject_id = SUBJECT_MAP.get(subj_raw)
    if not subject_id:
        return False, "", -1

    # lighteval/med_mcqa JSONL uses 1-indexed cop (1=A, 2=B, 3=C, 4=D)
    raw_cop = row.get("cop")
    if not isinstance(raw_cop, int) or raw_cop not in (1, 2, 3, 4):
        return False, "", -1
    zero_cop = raw_cop - 1

    stem = clean_text(row.get("question"))
    if len(stem) < 25 or len(stem) > 950:
        return False, "", -1
    if IMAGE_DEPENDENT_PATTERNS.search(stem):
        return False, "", -1

    options = [
        clean_option(row.get("opa")),
        clean_option(row.get("opb")),
        clean_option(row.get("opc")),
        clean_option(row.get("opd")),
    ]
    if any(len(o) < 1 or len(o) > 220 for o in options):
        return False, "", -1
    if len({o.lower() for o in options}) < 4:
        return False, "", -1

    exp = clean_explanation(row.get("exp"))
    if len(exp) < 75:
        return False, "", -1

    # Skip reference-only stubs without real explanation content
    exp_no_ref = re.sub(r"(?i)ref(erence)?[:.\s].*", "", exp).strip()
    if len(exp_no_ref) < 55:
        return False, "", -1

    return True, subject_id, zero_cop


def row_to_medexam_question(row: dict, subject_id: str, zero_cop: int, seq_num: int) -> dict:
    stem = clean_text(row.get("question"))
    options = [
        clean_option(row.get("opa")),
        clean_option(row.get("opb")),
        clean_option(row.get("opc")),
        clean_option(row.get("opd")),
    ]
    exp = clean_explanation(row.get("exp"))

    raw_topic = clean_text(row.get("topic_name"))
    if not raw_topic or raw_topic.lower() in ("none", "null", "unknown", "all", "general"):
        topic_name = f"{subject_id.capitalize()} High-Yield"
    else:
        topic_name = raw_topic[:80]

    is_clinical = len(stem) >= 145 or bool(CLINICAL_STEM_RE.search(stem))
    q_format = "CLINICAL_VIGNETTE" if is_clinical else "ONE_LINER"
    tags = infer_tags(stem, exp)
    difficulty = infer_difficulty(stem, exp)

    short_uid = re.sub(r"[^a-zA-Z0-9]", "", str(row.get("id") or ""))[:8].upper()
    qid = f"QID_MEDMCQA_{subject_id[:4].upper()}_{seq_num:04d}" + (f"_{short_uid}" if short_uid else "")

    return {
        "qid": qid,
        "sourceType": "QBANK",
        "exam": "NEET_PG",
        "year": 2022,
        "subjectId": subject_id,
        "topicId": slugify(topic_name, fallback=f"{subject_id}_general"),
        "topicName": topic_name,
        "repeatTags": [],
        "format": q_format,
        "difficulty": difficulty,
        "highYieldTags": tags,
        "stem": stem,
        "options": options,
        "correctOptionIndex": zero_cop,
        "peerDistribution": [],
        "explanationSummary": exp,
        "distractorExclusions": [],
        "pearl": {
            "title": topic_name,
            "keyPoints": extract_key_points(exp, options[zero_cop]),
        },
        "referenceCitation": "MedMCQA Open Medical Dataset (Apache-2.0)",
        "avgTimeSec": 45 if is_clinical else 32,
    }


def main() -> None:
    parser = argparse.ArgumentParser(description="Stream & import curated MedMCQA (Apache-2.0) subject QBank packs.")
    parser.add_argument("--per-subject", type=int, default=150, help="Target questions per subject (0 = unlimited)")
    args = parser.parse_args()

    target_per_subject = args.per_subject
    seen_ids, seen_stems = load_existing_stems()
    collected: dict[str, list[dict]] = defaultdict(list)

    scanned = 0
    for url in MEDMCQA_URLS:
        if target_per_subject > 0 and all(len(collected[s]) >= target_per_subject for s in ALL_19_SUBJECTS):
            break
        print(f"Streaming {url} ...")
        req = urllib.request.Request(url, headers={"User-Agent": "MedExam-OpenDataset-Importer/1.0"})
        with urllib.request.urlopen(req, timeout=30) as resp:
            for raw_line in resp:
                if target_per_subject > 0 and all(len(collected[s]) >= target_per_subject for s in ALL_19_SUBJECTS):
                    print("All 19 MBBS subjects reached target! Stopping stream early.")
                    break
                scanned += 1
                try:
                    row = json.loads(raw_line)
                except Exception:
                    continue
                ok, subject_id, zero_cop = is_clean_row(row)
                if not ok:
                    continue
                if target_per_subject > 0 and len(collected[subject_id]) >= target_per_subject:
                    continue
                stem_key = normalize_stem_key(clean_text(row.get("question")))
                if not stem_key or stem_key in seen_stems:
                    continue
                q = row_to_medexam_question(row, subject_id, zero_cop, len(collected[subject_id]) + 1)
                if q["qid"] in seen_ids:
                    continue
                seen_ids.add(q["qid"])
                seen_stems.add(stem_key)
                collected[subject_id].append(q)

                if scanned % 25000 == 0:
                    done = sum(1 for s in ALL_19_SUBJECTS if target_per_subject > 0 and len(collected[s]) >= target_per_subject)
                    tot = sum(len(v) for v in collected.values())
                    print(f"  Scanned {scanned:,} rows | Collected {tot:,} Qs | {done}/19 subjects full")

    total_written = 0
    total_bytes = 0
    for subj in sorted(ALL_19_SUBJECTS):
        qs = collected[subj]
        qbank_dir = os.path.join(CONTENT_DIR, subj, "qbank")
        os.makedirs(qbank_dir, exist_ok=True)
        out_path = os.path.join(qbank_dir, "pack_medmcqa.json")
        payload = {
            "packId": f"qbank_medmcqa_{subj}",
            "subjectId": subj,
            "sourceType": "QBANK",
            "source": "MedMCQA (openlifescienceai/medmcqa)",
            "license": "Apache-2.0",
            "totalQuestions": len(qs),
            "questions": qs,
        }
        with open(out_path, "w", encoding="utf-8") as f:
            json.dump(payload, f, ensure_ascii=False, separators=(",", ":"))
            f.write("\n")
        sz = os.path.getsize(out_path)
        total_bytes += sz
        total_written += len(qs)
        print(f"  - {subj:14s}: {len(qs):4d} Qs ({sz / 1024:.1f} KB)")

    print(f"\nDone! Scanned {scanned:,} rows -> wrote {total_written:,} curated MedMCQA questions ({total_bytes / (1024*1024):.2f} MB uncompressed).")


if __name__ == "__main__":
    main()
