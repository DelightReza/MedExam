#!/usr/bin/env python3
"""
Streams and imports curated, quality-filtered, open-licensed medical PG questions
from MedMCQA (Apache-2.0 license, mirrored in JSONL at lighteval/med_mcqa on Hugging Face)
across all 19 MBBS subjects as individual, pretty-formatted JSON files:

    content/{subject}/qbank/MedMCQ/MedMCQID_0001.json
    content/{subject}/qbank/MedMCQ/MedMCQID_0002.json
    content/{subject}/qbank/MedMCQ/metadata.json
    content/{subject}/qbank/MedMCQ/media/MedMCQIDMedia_0001.jpg   (when media is attached)

No artificial 150-question restriction: pass --per-subject 0 to import ALL clean
explained rows (~135,000+ across 19 subjects), or pass a specific count like
--per-subject 200 / 500 / 1000 depending on your APK and repo size budget.

Usage (from repository root):
    python3 scripts/import_open_datasets.py --per-subject 200
    python3 scripts/import_open_datasets.py --per-subject 0      # all clean rows
    python3 scripts/rebuild_indexes.py --bump-version
"""
from __future__ import annotations

import argparse
import datetime as dt
import glob
import html
import json
import os
import re
import urllib.request
from collections import defaultdict
from concurrent.futures import ThreadPoolExecutor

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


EXAM_YEAR_RE = re.compile(
    r"\b(NEET[\s-]?PG|NEET|INI[\s-]?CET|INICET|AIIMS|FMGE)\b"
    r"[\s,.\-:/]*(?:(Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Sept|Oct|Nov|Dec)[a-z]*\.?[\s,.\-:/]*)?"
    r"((?:19|20)\d{2})\b",
    re.IGNORECASE,
)


def extract_exam_and_year(stem: str, raw_explanation: str) -> tuple[str | None, int, list[str]]:
    """
    Extracts genuine Exam + 4-digit Year citations (e.g., 'NEET PG 2019', 'AIIMS May 2019',
    'INI-CET Nov 2020', 'FMGE June 2019') from stem or explanation text.
    Returns (exam_code_or_none, year_or_0, repeat_tags).
    """
    combined = f"{stem}\n{raw_explanation}"
    primary_exam: str | None = None
    primary_year = 0
    repeat_tags: list[str] = []
    seen_labels: set[str] = set()

    for m in EXAM_YEAR_RE.finditer(combined):
        raw_exam, raw_month, raw_year = m.group(1), m.group(2), m.group(3)
        year_int = int(raw_year)
        if not (2005 <= year_int <= 2026):
            continue
        norm = re.sub(r"[\s-]+", "_", raw_exam.upper())
        if norm.startswith("NEET"):
            exam_code = "NEET_PG"
            display = "NEET PG"
        elif norm in ("INI_CET", "INICET"):
            exam_code = "INI_CET"
            display = "INI-CET"
        elif norm == "AIIMS":
            exam_code = "INI_CET"
            display = "AIIMS"
        elif norm == "FMGE":
            exam_code = "FMGE"
            display = "FMGE"
        else:
            continue

        month_part = f" {raw_month.capitalize()}" if raw_month else ""
        label = f"{display}{month_part} {year_int}"
        if label.lower() not in seen_labels:
            seen_labels.add(label.lower())
            repeat_tags.append(label)
        if primary_exam is None or year_int > primary_year:
            primary_exam = exam_code
            primary_year = year_int

    return primary_exam, primary_year, repeat_tags


def infer_tags(stem: str, explanation: str, is_tagged_pyq: bool = False) -> list[str]:
    tags = ["#PYQ", "#QBank", "#MedMCQA"] if is_tagged_pyq else ["#QBank", "#MedMCQA"]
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


def _read_qid_stem(path: str) -> tuple[str, str]:
    try:
        with open(path, "r", encoding="utf-8") as f:
            q = json.load(f)
        if isinstance(q, dict):
            qid = str(q.get("qid") or q.get("id") or "").strip().upper()
            stem = str(q.get("stem") or "").strip()
            return qid, normalize_stem_key(stem) if stem else ""
    except Exception:
        pass
    return "", ""


def load_existing_non_medmcqa_stems() -> tuple[set[str], set[str]]:
    seen_ids: set[str] = set()
    seen_stems: set[str] = set()
    paths = glob.glob(os.path.join(CONTENT_DIR, "**", "QID_*.json"), recursive=True)
    with ThreadPoolExecutor(max_workers=24) as pool:
        for qid, stem_key in pool.map(_read_qid_stem, paths):
            if qid:
                seen_ids.add(qid)
            if stem_key:
                seen_stems.add(stem_key)
    return seen_ids, seen_stems


def is_clean_row(row: dict, allowed_subjects: set[str]) -> tuple[bool, str, int]:
    subj_raw = clean_text(row.get("subject_name")).lower()
    subject_id = SUBJECT_MAP.get(subj_raw)
    if not subject_id or subject_id not in allowed_subjects:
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


def index_attached_media(medmcq_dir: str) -> dict[int, str]:
    """Scans optional content/{subject}/qbank/MedMCQ/media/MedMCQIDMedia_{seq_num:04d}.* once."""
    media_dir = os.path.join(medmcq_dir, "media")
    mapping: dict[int, str] = {}
    if not os.path.isdir(media_dir):
        return mapping
    for entry in sorted(os.listdir(media_dir)):
        m = re.match(r"^MedMCQIDMedia_(\d+)\.(jpg|jpeg|png|webp)$", entry, re.IGNORECASE)
        if m:
            mapping[int(m.group(1))] = os.path.join(media_dir, entry).replace("\\", "/")
    return mapping


def row_to_medexam_question(
    row: dict,
    subject_id: str,
    zero_cop: int,
    seq_num: int,
    media_by_seq: dict[int, str],
) -> tuple[str, dict]:
    stem = clean_text(row.get("question"))
    options = [
        clean_option(row.get("opa")),
        clean_option(row.get("opb")),
        clean_option(row.get("opc")),
        clean_option(row.get("opd")),
    ]
    raw_exp = clean_text(row.get("exp"))
    exp = clean_explanation(row.get("exp"))

    raw_topic = clean_text(row.get("topic_name"))
    if not raw_topic or raw_topic.lower() in ("none", "null", "unknown", "all", "general"):
        topic_name = f"{subject_id.capitalize()} High-Yield"
    else:
        topic_name = raw_topic[:80]

    detected_exam, detected_year, repeat_tags = extract_exam_and_year(stem, raw_exp)
    is_tagged_pyq = detected_exam is not None and detected_year > 0

    attached_media = media_by_seq.get(seq_num)
    is_clinical = len(stem) >= 145 or bool(CLINICAL_STEM_RE.search(stem))
    q_format = "IMAGE_BASED" if attached_media else ("CLINICAL_VIGNETTE" if is_clinical else "ONE_LINER")
    tags = infer_tags(stem, exp, is_tagged_pyq=is_tagged_pyq)
    difficulty = infer_difficulty(stem, exp)

    file_stem = f"MedMCQID_{seq_num:04d}"
    qid = f"MedMCQID_{subject_id.upper()}_{seq_num:04d}"

    payload = {
        "qid": qid,
        "sourceType": "QBANK",
        "exam": detected_exam or "NEET_PG",
        "year": detected_year,
        "subjectId": subject_id,
        "topicId": slugify(topic_name, fallback=f"{subject_id}_general"),
        "topicName": topic_name,
        "repeatTags": repeat_tags,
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
        "license": "Apache-2.0",
        "avgTimeSec": 45 if is_clinical else 32,
    }
    if attached_media:
        payload["imageUrl"] = attached_media
    return file_stem, payload


def main() -> None:
    parser = argparse.ArgumentParser(
        description="Stream & import MedMCQA (Apache-2.0) questions as pretty-formatted MedMCQID_XXXX.json files."
    )
    parser.add_argument(
        "--per-subject",
        type=int,
        default=0,
        help="Questions per subject (0 = unlimited / import all clean explained rows)",
    )
    parser.add_argument(
        "--subjects",
        type=str,
        default="",
        help="Optional comma-separated subset of subjects (e.g. medicine,surgery). Empty = all 19.",
    )
    args = parser.parse_args()

    target_per_subject = max(0, args.per_subject)
    if args.subjects.strip():
        allowed_subjects = {s.strip().lower() for s in args.subjects.split(",") if s.strip().lower() in ALL_19_SUBJECTS}
        if not allowed_subjects:
            raise SystemExit("No valid subject IDs provided in --subjects.")
    else:
        allowed_subjects = set(ALL_19_SUBJECTS)

    seen_ids, seen_stems = load_existing_non_medmcqa_stems()
    tagged_rows: dict[str, list[tuple[dict, int]]] = defaultdict(list)
    untagged_rows: dict[str, list[tuple[dict, int]]] = defaultdict(list)

    # Remove legacy pack_medmcqa.json, parent-level MedMCQID_*.json, and stale MedMCQ/MedMCQID_*.json
    stale_files: list[str] = []
    media_maps: dict[str, dict[int, str]] = {}
    for subj in sorted(allowed_subjects):
        qbank_dir = os.path.join(CONTENT_DIR, subj, "qbank")
        medmcq_dir = os.path.join(qbank_dir, "MedMCQ")
        os.makedirs(medmcq_dir, exist_ok=True)
        media_maps[subj] = index_attached_media(medmcq_dir)
        legacy_pack = os.path.join(qbank_dir, "pack_medmcqa.json")
        if os.path.exists(legacy_pack):
            stale_files.append(legacy_pack)
        stale_files.extend(glob.glob(os.path.join(qbank_dir, "MedMCQID_*.json")))
        stale_files.extend(glob.glob(os.path.join(medmcq_dir, "MedMCQID_*.json")))
    if stale_files:
        with ThreadPoolExecutor(max_workers=32) as pool:
            list(pool.map(os.remove, stale_files))

    scanned = 0
    for url in MEDMCQA_URLS:
        print(f"Streaming {url} ...")
        req = urllib.request.Request(url, headers={"User-Agent": "MedExam-OpenDataset-Importer/2.2"})
        with urllib.request.urlopen(req, timeout=60) as resp:
            for raw_line in resp:
                scanned += 1
                try:
                    row = json.loads(raw_line)
                except Exception:
                    continue
                ok, subject_id, zero_cop = is_clean_row(row, allowed_subjects)
                if not ok:
                    continue
                stem = clean_text(row.get("question"))
                stem_key = normalize_stem_key(stem)
                if not stem_key or stem_key in seen_stems:
                    continue

                raw_exp = clean_text(row.get("exp"))
                det_exam, det_year, _ = extract_exam_and_year(stem, raw_exp)
                is_tagged = det_exam is not None and det_year > 0

                if not is_tagged and target_per_subject > 0 and len(untagged_rows[subject_id]) >= target_per_subject:
                    continue

                seen_stems.add(stem_key)
                if is_tagged:
                    tagged_rows[subject_id].append((row, zero_cop))
                else:
                    untagged_rows[subject_id].append((row, zero_cop))

                if scanned % 25000 == 0:
                    t_cnt = sum(len(v) for v in tagged_rows.values())
                    u_cnt = sum(len(v) for v in untagged_rows.values())
                    print(f"  Scanned {scanned:,} rows | Tagged PYQs: {t_cnt:,} | Untagged QBank: {u_cnt:,}")

    updated_at = dt.datetime.now(dt.timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")

    def _write_json_file(task: tuple[str, dict]) -> None:
        out_path, payload = task
        with open(out_path, "w", encoding="utf-8") as f:
            json.dump(payload, f, indent=2, ensure_ascii=False)
            f.write("\n")

    write_tasks: list[tuple[str, dict]] = []
    total_written = 0
    total_tagged_written = 0
    for subj in sorted(allowed_subjects):
        medmcq_dir = os.path.join(CONTENT_DIR, subj, "qbank", "MedMCQ")
        ordered_rows = tagged_rows[subj] + untagged_rows[subj]
        if target_per_subject > 0:
            # Always keep all exam+year tagged PYQ rows, and fill up to target_per_subject with untagged QBank rows
            limit = max(target_per_subject, len(tagged_rows[subj]))
            ordered_rows = ordered_rows[:limit]

        items: list[tuple[str, dict]] = []
        subj_tagged = 0
        for row, zero_cop in ordered_rows:
            seq_num = len(items) + 1
            file_stem, q = row_to_medexam_question(row, subj, zero_cop, seq_num, media_maps[subj])
            if q["qid"] in seen_ids:
                continue
            seen_ids.add(q["qid"])
            if q["year"] > 0 and q["repeatTags"]:
                subj_tagged += 1
            items.append((file_stem, q))

        for file_stem, payload in items:
            write_tasks.append((os.path.join(medmcq_dir, f"{file_stem}.json"), payload))

        # Write content/{subject}/qbank/MedMCQ/metadata.json
        media_dir = os.path.join(medmcq_dir, "media")
        media_files = sorted(
            p.replace("\\", "/")
            for p in glob.glob(os.path.join(media_dir, "*"))
            if os.path.isfile(p) and not os.path.basename(p).startswith(".")
        )
        metadata_payload = {
            "collection": "MedMCQ",
            "source": "MedMCQA (openlifescienceai/medmcqa)",
            "datasetUrl": "https://huggingface.co/datasets/openlifescienceai/medmcqa",
            "license": "Apache-2.0",
            "subjectId": subj,
            "sourceType": "QBANK",
            "totalQuestions": len(items),
            "taggedPyqCount": subj_tagged,
            "mediaCount": len(media_files),
            "filePattern": "MedMCQID_XXXX.json",
            "mediaPattern": "media/MedMCQIDMedia_XXXX.jpg",
            "indexPath": f"content/indexes/subjects/{subj}.json",
            "updatedAt": updated_at,
        }
        write_tasks.append((os.path.join(medmcq_dir, "metadata.json"), metadata_payload))
        total_written += len(items)
        total_tagged_written += subj_tagged
        print(f"  - {subj:14s}: {len(items):5d} files ({subj_tagged:3d} exam+year tagged) in content/{subj}/qbank/MedMCQ/")

    with ThreadPoolExecutor(max_workers=32) as pool:
        list(pool.map(_write_json_file, write_tasks))

    print(
        f"\nDone! Scanned {scanned:,} rows -> wrote {total_written:,} pretty-formatted MedMCQID_*.json files "
        f"({total_tagged_written:,} exam+year tagged PYQs)."
    )


if __name__ == "__main__":
    main()
