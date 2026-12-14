#!/usr/bin/env python3
"""
Rebuilds ONLY the lightweight split production index files under content/
(and removes the obsolete monolithic content/qbank_index.json, content/pyqs_index.json,
and any redundant nested sub-folder index.json files):

  - content/indexes/subjects/{subject}.json   (19 compact per-subject indexes with per-question sha)
  - content/indexes/exams/{exam}.json         (3 compact per-exam indexes: neetpg, inicet, fmge)
  - content/papers/index.json
  - content/flashcards_index.json
  - content/index.json                        (~6 KB root directory with per-subject & per-exam shas)
  - content/manifest.json
  - content/{subject}/qbank/MedMCQ/metadata.json

Run from repository root:
    python3 scripts/rebuild_indexes.py
    python3 scripts/rebuild_indexes.py --bump-version
"""
from __future__ import annotations

import argparse
import datetime as dt
import glob
import hashlib
import json
import os
import sys
from concurrent.futures import ThreadPoolExecutor

CONTENT_DIR = "content"
INDEXES_DIR = os.path.join(CONTENT_DIR, "indexes")
SUBJECT_INDEXES_DIR = os.path.join(INDEXES_DIR, "subjects")
EXAM_INDEXES_DIR = os.path.join(INDEXES_DIR, "exams")

EXAM_SLUGS = ("fmge", "inicet", "neetpg")
EXAM_CODE_BY_SLUG = {
    "fmge": "FMGE",
    "inicet": "INI_CET",
    "neetpg": "NEET_PG",
}
SLUG_BY_EXAM_CODE = {v: k for k, v in EXAM_CODE_BY_SLUG.items()}
NON_SUBJECT_DIRS = {"papers", "indexes"}
ACTIVE_ROOT_INDEX_FILES = {
    "content/index.json",
    "content/flashcards_index.json",
    "content/papers/index.json",
}
OBSOLETE_MONOLITHIC_INDEXES = (
    "content/qbank_index.json",
    "content/pyqs_index.json",
)


def write_json(path: str, payload: dict, compact: bool = False) -> None:
    os.makedirs(os.path.dirname(path) or ".", exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        if compact:
            json.dump(payload, f, separators=(",", ":"), ensure_ascii=False)
        else:
            json.dump(payload, f, indent=2, ensure_ascii=False)
        f.write("\n")


def read_json(path: str) -> dict:
    with open(path, "r", encoding="utf-8") as f:
        return json.load(f)


def read_json_with_sha(path: str) -> tuple[dict, str]:
    with open(path, "rb") as f:
        raw = f.read()
    sha = hashlib.sha256(raw).hexdigest()[:10]
    return json.loads(raw.decode("utf-8")), sha


def norm_path(path: str) -> str:
    return path.replace("\\", "/")


def compute_collection_sha(entries: list[dict]) -> str:
    h = hashlib.sha256()
    for e in sorted(entries, key=lambda x: x["qid"]):
        h.update(f"{e['qid']}:{e.get('sha', '')}\n".encode("utf-8"))
    return h.hexdigest()[:12]


def bump_patch_version(ver: str) -> str:
    parts = ver.strip().split(".")
    if len(parts) == 3 and all(p.isdigit() for p in parts):
        return f"{parts[0]}.{parts[1]}.{int(parts[2]) + 1}"
    now = dt.datetime.now(dt.timezone.utc)
    return f"{now.year}.{now.month}.1"


def discover_question_files(directory: str) -> list[str]:
    files = glob.glob(os.path.join(directory, "QID_*.json")) + glob.glob(
        os.path.join(directory, "MedMCQID_*.json")
    )
    return sorted(set(files))


def make_compact_question_entry(q_path: str, q: dict, default_source: str, content_sha: str) -> tuple[dict, bool]:
    """
    Returns (compact_index_entry, is_exam_tagged_pyq).
    Keeps per-subject / per-exam index files minimal (~10x smaller than verbose indexes).
    """
    source_type = str(q.get("sourceType") or default_source).upper()
    exam = str(q.get("exam") or "NEET_PG").upper()
    year = int(q.get("year") or 0)
    high_yield_tags = q.get("highYieldTags") or []
    repeat_tags = q.get("repeatTags") or []
    is_tagged_pyq = (
        source_type == "PYQ"
        or (
            year > 0
            and (
                any(str(t).lower() == "#pyq" for t in high_yield_tags)
                or bool(repeat_tags)
            )
        )
    )
    entry = {
        "qid": q["qid"],
        "sourceType": source_type,
        "exam": exam,
        "year": year,
        "subjectId": q["subjectId"],
        "jsonPath": norm_path(q_path),
        "sha": content_sha,
    }
    return entry, is_tagged_pyq


def read_question_entries(files: list[str], default_source: str, pool: ThreadPoolExecutor) -> list[tuple[dict, bool]]:
    if not files:
        return []
    payloads = list(pool.map(read_json_with_sha, files))
    return [make_compact_question_entry(f, q, default_source, sha) for f, (q, sha) in zip(files, payloads)]


def main() -> None:
    parser = argparse.ArgumentParser(description="Rebuild MedExam split per-subject and per-exam content index files.")
    parser.add_argument("--bump-version", action="store_true", help="Increment patch version in manifest.json")
    parser.add_argument("--version", type=str, default="", help="Explicit manifest version override")
    args = parser.parse_args()

    manifest_path = os.path.join(CONTENT_DIR, "manifest.json")
    manifest = read_json(manifest_path) if os.path.exists(manifest_path) else {}
    current_version = manifest.get("version", "2026.12.13")
    if args.version.strip():
        version = args.version.strip()
    elif args.bump_version:
        version = bump_patch_version(current_version)
    else:
        version = current_version
    updated_at = dt.datetime.now(dt.timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")

    io_pool = ThreadPoolExecutor(max_workers=32)

    # 0. Remove obsolete monolithic indexes & any redundant nested sub-folder index.json files
    removed_obsolete = 0
    for old_path in OBSOLETE_MONOLITHIC_INDEXES:
        if os.path.exists(old_path):
            os.remove(old_path)
            removed_obsolete += 1

    existing_idx_files = [
        norm_path(p) for p in glob.glob(os.path.join(CONTENT_DIR, "**", "*index.json"), recursive=True)
    ]
    redundant_idx = sorted(
        p
        for p in existing_idx_files
        if p not in ACTIVE_ROOT_INDEX_FILES and not p.startswith("content/indexes/")
    )
    if redundant_idx:
        list(io_pool.map(os.remove, redundant_idx))
        print(f"Removed {len(redundant_idx)} redundant nested index.json files.")
    if removed_obsolete:
        print(f"Removed {removed_obsolete} obsolete monolithic index file(s).")

    # Clean stale split index files before regenerating
    for stale_split in glob.glob(os.path.join(INDEXES_DIR, "**", "*.json"), recursive=True):
        os.remove(stale_split)

    subject_dirs = sorted(
        name
        for name in os.listdir(CONTENT_DIR)
        if os.path.isdir(os.path.join(CONTENT_DIR, name))
        and name not in NON_SUBJECT_DIRS
        and not name.startswith(".")
    )

    exam_buckets: dict[str, list[dict]] = {slug: [] for slug in EXAM_SLUGS}
    exam_pyq_counts: dict[str, int] = {slug: 0 for slug in EXAM_SLUGS}
    exam_qbank_counts: dict[str, int] = {slug: 0 for slug in EXAM_SLUGS}

    all_qbank_packs: list[dict] = []
    all_flashcard_entries: list[dict] = []
    subject_summaries: list[dict] = []
    written_split_files: list[str] = []

    total_pyqs_all = 0
    total_qbank_individual_all = 0

    for subj in subject_dirs:
        subj_root = os.path.join(CONTENT_DIR, subj)
        subj_pyq_entries: list[dict] = []
        subj_qbank_entries: list[dict] = []
        subj_pack_qbank_total = 0
        subj_fc_total = 0
        medmcq_meta_path: str | None = None
        subj_index_path = norm_path(os.path.join(SUBJECT_INDEXES_DIR, f"{subj}.json"))

        # 1. PYQs -> content/{subject}/{exam}/{year}/QID_*.json
        for exam_slug in EXAM_SLUGS:
            exam_dir = os.path.join(subj_root, exam_slug)
            if not os.path.isdir(exam_dir):
                continue
            year_dirs = sorted(
                (
                    d
                    for d in os.listdir(exam_dir)
                    if os.path.isdir(os.path.join(exam_dir, d)) and d.isdigit()
                ),
                key=lambda y: int(y),
                reverse=True,
            )
            for year_str in year_dirs:
                year_dir = os.path.join(exam_dir, year_str)
                q_files = discover_question_files(year_dir)
                parsed = read_question_entries(q_files, "PYQ", io_pool)
                for entry, _ in parsed:
                    subj_pyq_entries.append(entry)
                    bucket_slug = SLUG_BY_EXAM_CODE.get(entry["exam"], exam_slug)
                    if bucket_slug in exam_buckets:
                        exam_buckets[bucket_slug].append(entry)
                        exam_pyq_counts[bucket_slug] += 1

        # 2. QBank -> content/{subject}/qbank/ (QID_*.json, collection subfolders like MedMCQ/, pack_*.json)
        qbank_dir = os.path.join(subj_root, "qbank")
        if os.path.isdir(qbank_dir):
            qb_files = discover_question_files(qbank_dir)
            for entry, is_tagged_pyq in read_question_entries(qb_files, "QBANK", io_pool):
                subj_qbank_entries.append(entry)
                if is_tagged_pyq:
                    bucket_slug = SLUG_BY_EXAM_CODE.get(entry["exam"])
                    if bucket_slug in exam_buckets:
                        exam_buckets[bucket_slug].append(entry)
                        exam_qbank_counts[bucket_slug] += 1

            sub_dirs = sorted(
                d
                for d in os.listdir(qbank_dir)
                if os.path.isdir(os.path.join(qbank_dir, d))
                and d.lower() != "media"
                and not d.startswith(".")
            )
            for sub_name in sub_dirs:
                sub_dir = os.path.join(qbank_dir, sub_name)
                sub_q_files = discover_question_files(sub_dir)
                sub_parsed = read_question_entries(sub_q_files, "QBANK", io_pool)
                tagged_pyq_count = 0
                for entry, is_tagged_pyq in sub_parsed:
                    subj_qbank_entries.append(entry)
                    if is_tagged_pyq:
                        tagged_pyq_count += 1
                        bucket_slug = SLUG_BY_EXAM_CODE.get(entry["exam"])
                        if bucket_slug in exam_buckets:
                            exam_buckets[bucket_slug].append(entry)
                            exam_qbank_counts[bucket_slug] += 1

                sub_media_dir = os.path.join(sub_dir, "media")
                sub_media_files = sorted(
                    norm_path(p)
                    for p in glob.glob(os.path.join(sub_media_dir, "*"))
                    if os.path.isfile(p) and not os.path.basename(p).startswith(".")
                )
                sub_meta_path = norm_path(os.path.join(sub_dir, "metadata.json"))
                if os.path.isfile(sub_meta_path):
                    meta_obj = read_json(sub_meta_path)
                    meta_obj["totalQuestions"] = len(sub_parsed)
                    meta_obj["taggedPyqCount"] = tagged_pyq_count
                    meta_obj["mediaCount"] = len(sub_media_files)
                    meta_obj["indexPath"] = subj_index_path
                    meta_obj["updatedAt"] = updated_at
                    write_json(sub_meta_path, meta_obj)
                    if sub_name == "MedMCQ":
                        medmcq_meta_path = sub_meta_path

            for pf in sorted(glob.glob(os.path.join(qbank_dir, "pack_*.json"))):
                pdata = read_json(pf)
                p_qs = pdata.get("questions", []) if isinstance(pdata, dict) else []
                p_count = len(p_qs)
                if p_count == 0:
                    continue
                pack_id = pdata.get("packId") or f"qbank_{subj}_{os.path.splitext(os.path.basename(pf))[0]}"
                pack_entry = {
                    "id": pack_id,
                    "subjectId": subj,
                    "sourceType": pdata.get("sourceType", "QBANK"),
                    "source": pdata.get("source", "Open Medical Dataset"),
                    "license": pdata.get("license", ""),
                    "totalQuestions": p_count,
                    "path": norm_path(pf),
                }
                all_qbank_packs.append(pack_entry)
                subj_pack_qbank_total += p_count

        # Deduplicate subject entries (PYQ priority over QBank) and write compact per-subject index
        seen_qids: set[str] = set()
        subj_all_entries: list[dict] = []
        subj_pyq_entries.sort(key=lambda e: (-e["year"], e["qid"]))
        subj_qbank_entries.sort(key=lambda e: e["qid"])
        for entry in subj_pyq_entries + subj_qbank_entries:
            key = entry["qid"].strip().upper()
            if key and key not in seen_qids:
                seen_qids.add(key)
                subj_all_entries.append(entry)

        subj_sha = compute_collection_sha(subj_all_entries)
        write_json(
            subj_index_path,
            {
                "version": version,
                "updatedAt": updated_at,
                "subjectId": subj,
                "subjectSha": subj_sha,
                "totalPyqs": len(subj_pyq_entries),
                "totalQbank": len(subj_qbank_entries) + subj_pack_qbank_total,
                "totalQuestions": len(subj_all_entries) + subj_pack_qbank_total,
                "questions": subj_all_entries,
            },
            compact=True,
        )
        written_split_files.append(subj_index_path)

        total_pyqs_all += len(subj_pyq_entries)
        total_qbank_individual_all += len(subj_qbank_entries)

        # 3. Flashcards -> content/{subject}/flashcards/fc_*.json
        fc_dir = os.path.join(subj_root, "flashcards")
        if os.path.isdir(fc_dir):
            fc_files = sorted(glob.glob(os.path.join(fc_dir, "fc_*.json")))
            if fc_files:
                fc_payloads = list(io_pool.map(read_json, fc_files))
                for fc_file, fc in zip(fc_files, fc_payloads):
                    all_flashcard_entries.append(
                        {
                            "id": fc["id"],
                            "subjectId": fc["subjectId"],
                            "topic": fc["topic"],
                            "examTag": fc["examTag"],
                            "jsonPath": norm_path(fc_file),
                        }
                    )
                subj_fc_total = len(fc_files)

        subj_summary = {
            "subjectId": subj,
            "totalPyqs": len(subj_pyq_entries),
            "totalQbank": len(subj_qbank_entries) + subj_pack_qbank_total,
            "totalQuestions": len(subj_all_entries) + subj_pack_qbank_total,
            "totalFlashcards": subj_fc_total,
            "indexPath": subj_index_path,
            "subjectSha": subj_sha,
        }
        if medmcq_meta_path:
            subj_summary["medMcqMetadataPath"] = medmcq_meta_path
        subject_summaries.append(subj_summary)

    # 4. Write compact per-exam indexes -> content/indexes/exams/{slug}.json
    exam_summaries: list[dict] = []
    for exam_slug in EXAM_SLUGS:
        exam_code = EXAM_CODE_BY_SLUG[exam_slug]
        raw_bucket = exam_buckets[exam_slug]
        seen_exam_qids: set[str] = set()
        deduped_exam: list[dict] = []
        raw_bucket.sort(key=lambda e: (e["sourceType"] != "PYQ", -e["year"], e["subjectId"], e["qid"]))
        for entry in raw_bucket:
            key = entry["qid"].strip().upper()
            if key and key not in seen_exam_qids:
                seen_exam_qids.add(key)
                deduped_exam.append(entry)

        exam_index_path = norm_path(os.path.join(EXAM_INDEXES_DIR, f"{exam_slug}.json"))
        exam_sha = compute_collection_sha(deduped_exam)
        write_json(
            exam_index_path,
            {
                "version": version,
                "updatedAt": updated_at,
                "exam": exam_code,
                "slug": exam_slug,
                "examSha": exam_sha,
                "totalPyqs": exam_pyq_counts[exam_slug],
                "totalQbank": exam_qbank_counts[exam_slug],
                "totalQuestions": len(deduped_exam),
                "questions": deduped_exam,
            },
            compact=True,
        )
        written_split_files.append(exam_index_path)
        exam_summaries.append(
            {
                "exam": exam_code,
                "slug": exam_slug,
                "totalPyqs": exam_pyq_counts[exam_slug],
                "totalQbank": exam_qbank_counts[exam_slug],
                "totalQuestions": len(deduped_exam),
                "indexPath": exam_index_path,
                "examSha": exam_sha,
            }
        )

    # 5. Papers index -> content/papers/index.json
    papers_dir = os.path.join(CONTENT_DIR, "papers")
    paper_exam_entries = []
    paper_paths = []
    total_papers = 0
    if os.path.isdir(papers_dir):
        for p_file in sorted(glob.glob(os.path.join(papers_dir, "*.json"))):
            if os.path.basename(p_file) == "index.json":
                continue
            slug = os.path.splitext(os.path.basename(p_file))[0].lower()
            pdata = read_json(p_file)
            papers_list = pdata.get("papers", [])
            years = sorted({p["year"] for p in papers_list}, reverse=True)
            norm_p = norm_path(p_file)
            paper_paths.append(norm_p)
            total_papers += len(papers_list)
            paper_exam_entries.append(
                {
                    "exam": EXAM_CODE_BY_SLUG.get(slug, slug.upper()),
                    "slug": slug,
                    "totalPapers": len(papers_list),
                    "years": years,
                    "paperIds": [p["id"] for p in papers_list],
                    "jsonPath": norm_p,
                }
            )

    papers_index_path = norm_path(os.path.join(papers_dir, "index.json"))
    write_json(
        papers_index_path,
        {
            "version": version,
            "updatedAt": updated_at,
            "totalPapers": total_papers,
            "exams": paper_exam_entries,
        },
    )

    # 6. Flashcards & lightweight root index
    all_flashcard_entries.sort(key=lambda e: (e["subjectId"], e["id"]))
    write_json(
        norm_path(os.path.join(CONTENT_DIR, "flashcards_index.json")),
        {
            "version": version,
            "updatedAt": updated_at,
            "totalFlashcards": len(all_flashcard_entries),
            "flashcards": all_flashcard_entries,
        },
    )

    total_pack_qbank = sum(p["totalQuestions"] for p in all_qbank_packs)
    total_all_qbank = total_qbank_individual_all + total_pack_qbank
    total_all_questions = sum(s["totalQuestions"] for s in subject_summaries)

    root_index_path = norm_path(os.path.join(CONTENT_DIR, "index.json"))
    write_json(
        root_index_path,
        {
            "version": version,
            "updatedAt": updated_at,
            "indexSchema": "split_v2",
            "totalSubjects": len(subject_summaries),
            "totalExams": len(exam_summaries),
            "totalPyqs": total_pyqs_all,
            "totalQbank": total_all_qbank,
            "totalQuestions": total_all_questions,
            "totalFlashcards": len(all_flashcard_entries),
            "totalPapers": total_papers,
            "totalPacks": len(all_qbank_packs),
            "subjectIndexesDir": norm_path(SUBJECT_INDEXES_DIR),
            "examIndexesDir": norm_path(EXAM_INDEXES_DIR),
            "flashcardsIndexPath": "content/flashcards_index.json",
            "papersIndexPath": papers_index_path,
            "imageBankPath": "content/image_bank.json",
            "subjects": subject_summaries,
            "exams": exam_summaries,
        },
    )

    # 7. Update manifest.json (remove obsolete monolithic pyqsIndexPath/qbankIndexPath)
    all_qbank_packs.sort(key=lambda p: (p["subjectId"], p["id"]))
    discovered_pack_paths = {p["path"] for p in all_qbank_packs}
    preserved_extra_packs = [
        p
        for p in manifest.get("questionPacks", [])
        if isinstance(p, dict)
        and p.get("path") not in discovered_pack_paths
        and p.get("path")
        and os.path.exists(p["path"])
    ]
    manifest.pop("pyqsIndexPath", None)
    manifest.pop("qbankIndexPath", None)
    manifest.update(
        {
            "version": version,
            "updatedAt": updated_at,
            "indexSchema": "split_v2",
            "repository": manifest.get("repository", "DelightReza/MedExam"),
            "rootIndexPath": root_index_path,
            "subjectIndexesDir": norm_path(SUBJECT_INDEXES_DIR),
            "examIndexesDir": norm_path(EXAM_INDEXES_DIR),
            "flashcardsIndexPath": "content/flashcards_index.json",
            "papersIndexPath": papers_index_path,
            "papersPaths": paper_paths,
            "questionPacks": all_qbank_packs + preserved_extra_packs,
            "imageBankPath": "content/image_bank.json",
        }
    )
    write_json(manifest_path, manifest)

    # 8. Verify every pointer across root, manifest, papers, flashcards, and all split indexes exists on disk
    files_to_verify = sorted(
        set(
            list(ACTIVE_ROOT_INDEX_FILES)
            + [manifest_path]
            + written_split_files
        )
    )
    idx_payloads = list(io_pool.map(read_json, files_to_verify))
    paths_to_check: list[tuple[str, str, str]] = []
    unique_paths: set[str] = set()
    for idx_file, data in zip(files_to_verify, idx_payloads):
        for key in (
            "indexPath",
            "rootIndexPath",
            "metadataPath",
            "medMcqMetadataPath",
            "jsonPath",
            "flashcardsIndexPath",
            "papersIndexPath",
            "imageBankPath",
        ):
            val = data.get(key)
            if isinstance(val, str) and val:
                paths_to_check.append((idx_file, key, val))
                unique_paths.add(val)
        for p in data.get("papersPaths", []) or []:
            if isinstance(p, str) and p:
                paths_to_check.append((idx_file, "papersPaths", p))
                unique_paths.add(p)
        for list_key in ("subjects", "exams", "questions", "flashcards", "packs", "questionPacks"):
            items = data.get(list_key)
            if isinstance(items, list):
                for item in items:
                    if isinstance(item, dict):
                        for pk in ("indexPath", "metadataPath", "medMcqMetadataPath", "jsonPath", "path"):
                            val = item.get(pk)
                            if isinstance(val, str) and val:
                                paths_to_check.append((idx_file, pk, val))
                                unique_paths.add(val)

    unique_list = sorted(unique_paths)
    exists_map = dict(zip(unique_list, io_pool.map(os.path.exists, unique_list)))
    io_pool.shutdown(wait=True)

    broken = [item for item in paths_to_check if not exists_map.get(item[2], False)]
    if broken:
        print("BROKEN INDEX POINTERS:", broken[:20], file=sys.stderr)
        sys.exit(1)

    split_total_kb = sum(os.path.getsize(p) for p in written_split_files) / 1024.0
    max_split_kb = max((os.path.getsize(p) for p in written_split_files), default=0) / 1024.0
    print(
        f"Rebuilt {len(written_split_files)} split indexes ({len(subject_summaries)} subjects + {len(exam_summaries)} exams) "
        f"+ root/manifest cleanly (verified {len(unique_list):,} unique file pointers)."
    )
    print(
        f"Index sizes -> root index.json: {os.path.getsize(root_index_path)/1024.0:.1f} KB | "
        f"largest split file: {max_split_kb:.1f} KB | total all split files: {split_total_kb/1024.0:.2f} MB"
    )
    print(
        f"Totals -> Subjects: {len(subject_summaries)}, Exams: {len(exam_summaries)}, PYQs: {total_pyqs_all:,}, "
        f"QBank: {total_all_qbank:,}, Total Qs: {total_all_questions:,}, Flashcards: {len(all_flashcard_entries)}, Papers: {total_papers}"
    )


if __name__ == "__main__":
    main()
