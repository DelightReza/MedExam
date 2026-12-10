#!/usr/bin/env python3
"""
Rebuilds ONLY the production index files under content/ (removing any redundant
nested sub-folder index.json files):
  - content/papers/index.json
  - content/pyqs_index.json
  - content/qbank_index.json
  - content/flashcards_index.json
  - content/index.json
  - content/manifest.json
  - content/{subject}/qbank/MedMCQ/metadata.json (syncs counts & timestamps)

Run from repository root:
    python3 scripts/rebuild_indexes.py
    python3 scripts/rebuild_indexes.py --bump-version
"""
from __future__ import annotations

import argparse
import datetime as dt
import glob
import json
import os
import sys
from concurrent.futures import ThreadPoolExecutor

CONTENT_DIR = "content"
EXAM_SLUGS = ("fmge", "inicet", "neetpg")
EXAM_CODE_BY_SLUG = {
    "fmge": "FMGE",
    "inicet": "INI_CET",
    "neetpg": "NEET_PG",
}
NON_SUBJECT_DIRS = {"papers"}
ACTIVE_INDEX_FILES = {
    "content/index.json",
    "content/pyqs_index.json",
    "content/qbank_index.json",
    "content/flashcards_index.json",
    "content/papers/index.json",
}


def write_json(path: str, payload: dict) -> None:
    os.makedirs(os.path.dirname(path) or ".", exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(payload, f, indent=2, ensure_ascii=False)
        f.write("\n")


def read_json(path: str) -> dict:
    with open(path, "r", encoding="utf-8") as f:
        return json.load(f)


def norm_path(path: str) -> str:
    return path.replace("\\", "/")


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


def make_question_entry(q_path: str, q: dict, default_source: str) -> dict:
    img_url = q.get("imageUrl", "")
    has_media = bool(img_url or q.get("format") == "IMAGE_BASED")
    entry = {
        "qid": q["qid"],
        "sourceType": q.get("sourceType", default_source),
        "exam": q["exam"],
        "year": q["year"],
        "subjectId": q["subjectId"],
        "topicId": q["topicId"],
        "topicName": q["topicName"],
        "format": q["format"],
        "difficulty": q["difficulty"],
        "hasMedia": has_media,
        "jsonPath": norm_path(q_path),
        "highYieldTags": q.get("highYieldTags", []),
        "repeatTags": q.get("repeatTags", []),
    }
    if img_url:
        entry["imageUrl"] = img_url
    return entry


def read_question_entries(files: list[str], default_source: str, pool: ThreadPoolExecutor) -> list[dict]:
    if not files:
        return []
    payloads = list(pool.map(read_json, files))
    return [make_question_entry(f, q, default_source) for f, q in zip(files, payloads)]


def main() -> None:
    parser = argparse.ArgumentParser(description="Rebuild MedExam production content index files.")
    parser.add_argument("--bump-version", action="store_true", help="Increment patch version in manifest.json")
    parser.add_argument("--version", type=str, default="", help="Explicit manifest version override")
    args = parser.parse_args()

    manifest_path = os.path.join(CONTENT_DIR, "manifest.json")
    manifest = read_json(manifest_path) if os.path.exists(manifest_path) else {}
    current_version = manifest.get("version", "2026.12.10")
    if args.version.strip():
        version = args.version.strip()
    elif args.bump_version:
        version = bump_patch_version(current_version)
    else:
        version = current_version
    updated_at = dt.datetime.now(dt.timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")

    io_pool = ThreadPoolExecutor(max_workers=32)

    # 0. Remove any redundant nested sub-folder index.json files
    existing_idx_files = [
        norm_path(p) for p in glob.glob(os.path.join(CONTENT_DIR, "**", "*index.json"), recursive=True)
    ]
    redundant_idx = sorted(p for p in existing_idx_files if p not in ACTIVE_INDEX_FILES)
    if redundant_idx:
        list(io_pool.map(os.remove, redundant_idx))
        print(f"Removed {len(redundant_idx)} redundant nested index.json files.")

    subject_dirs = sorted(
        name
        for name in os.listdir(CONTENT_DIR)
        if os.path.isdir(os.path.join(CONTENT_DIR, name))
        and name not in NON_SUBJECT_DIRS
        and not name.startswith(".")
    )

    all_pyq_entries: list[dict] = []
    all_qbank_entries: list[dict] = []
    all_qbank_packs: list[dict] = []
    all_flashcard_entries: list[dict] = []
    subject_summaries: list[dict] = []

    for subj in subject_dirs:
        subj_root = os.path.join(CONTENT_DIR, subj)
        subj_pyq_total = 0
        subj_qbank_total = 0
        subj_fc_total = 0
        medmcq_meta_path: str | None = None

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
                entries = read_question_entries(q_files, "PYQ", io_pool)
                all_pyq_entries.extend(entries)
                subj_pyq_total += len(entries)

        # 2. QBank -> content/{subject}/qbank/ (QID_*.json, collection subfolders like MedMCQ/, pack_*.json)
        qbank_dir = os.path.join(subj_root, "qbank")
        if os.path.isdir(qbank_dir):
            qb_files = discover_question_files(qbank_dir)
            qb_entries = read_question_entries(qb_files, "QBANK", io_pool)
            all_qbank_entries.extend(qb_entries)
            subj_qbank_total += len(qb_entries)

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
                sub_entries = read_question_entries(sub_q_files, "QBANK", io_pool)
                all_qbank_entries.extend(sub_entries)
                subj_qbank_total += len(sub_entries)

                sub_media_dir = os.path.join(sub_dir, "media")
                sub_media_files = sorted(
                    norm_path(p)
                    for p in glob.glob(os.path.join(sub_media_dir, "*"))
                    if os.path.isfile(p) and not os.path.basename(p).startswith(".")
                )
                sub_meta_path = norm_path(os.path.join(sub_dir, "metadata.json"))
                if os.path.isfile(sub_meta_path):
                    meta_obj = read_json(sub_meta_path)
                    tagged_pyq_count = sum(
                        1
                        for e in sub_entries
                        if e.get("year", 0) > 0
                        and (
                            any(t.lower() == "#pyq" for t in e.get("highYieldTags", []))
                            or bool(e.get("repeatTags"))
                        )
                    )
                    meta_obj["totalQuestions"] = len(sub_entries)
                    meta_obj["taggedPyqCount"] = tagged_pyq_count
                    meta_obj["mediaCount"] = len(sub_media_files)
                    meta_obj["indexPath"] = "content/qbank_index.json"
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
                subj_qbank_total += p_count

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
            "totalPyqs": subj_pyq_total,
            "totalQbank": subj_qbank_total,
            "totalQuestions": subj_pyq_total + subj_qbank_total,
            "totalFlashcards": subj_fc_total,
        }
        if medmcq_meta_path:
            subj_summary["medMcqMetadataPath"] = medmcq_meta_path
        subject_summaries.append(subj_summary)

    # 4. Papers index -> content/papers/index.json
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

    # 5. Top-level production indexes
    all_pyq_entries.sort(key=lambda e: (-e["year"], e["subjectId"], e["qid"]))
    write_json(
        norm_path(os.path.join(CONTENT_DIR, "pyqs_index.json")),
        {
            "version": version,
            "updatedAt": updated_at,
            "sourceType": "PYQ",
            "totalQuestions": len(all_pyq_entries),
            "questions": all_pyq_entries,
        },
    )

    total_pack_qbank = sum(p["totalQuestions"] for p in all_qbank_packs)
    total_all_qbank = len(all_qbank_entries) + total_pack_qbank

    all_qbank_entries.sort(key=lambda e: (e["subjectId"], e["qid"]))
    all_qbank_packs.sort(key=lambda p: (p["subjectId"], p["id"]))
    write_json(
        norm_path(os.path.join(CONTENT_DIR, "qbank_index.json")),
        {
            "version": version,
            "updatedAt": updated_at,
            "sourceType": "QBANK",
            "totalQuestions": total_all_qbank,
            "individualQuestions": len(all_qbank_entries),
            "packQuestions": total_pack_qbank,
            "packs": all_qbank_packs,
            "questions": all_qbank_entries,
        },
    )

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

    root_index_path = norm_path(os.path.join(CONTENT_DIR, "index.json"))
    write_json(
        root_index_path,
        {
            "version": version,
            "updatedAt": updated_at,
            "totalSubjects": len(subject_summaries),
            "totalPyqs": len(all_pyq_entries),
            "totalQbank": total_all_qbank,
            "totalQuestions": len(all_pyq_entries) + total_all_qbank,
            "totalFlashcards": len(all_flashcard_entries),
            "totalPapers": total_papers,
            "totalPacks": len(all_qbank_packs),
            "pyqsIndexPath": "content/pyqs_index.json",
            "qbankIndexPath": "content/qbank_index.json",
            "flashcardsIndexPath": "content/flashcards_index.json",
            "papersIndexPath": papers_index_path,
            "imageBankPath": "content/image_bank.json",
            "subjects": subject_summaries,
        },
    )

    # 6. Update manifest.json
    discovered_pack_paths = {p["path"] for p in all_qbank_packs}
    preserved_extra_packs = [
        p
        for p in manifest.get("questionPacks", [])
        if isinstance(p, dict)
        and p.get("path") not in discovered_pack_paths
        and p.get("path")
        and os.path.exists(p["path"])
    ]
    manifest.update(
        {
            "version": version,
            "updatedAt": updated_at,
            "repository": manifest.get("repository", "DelightReza/MedExam"),
            "rootIndexPath": root_index_path,
            "pyqsIndexPath": "content/pyqs_index.json",
            "qbankIndexPath": "content/qbank_index.json",
            "flashcardsIndexPath": "content/flashcards_index.json",
            "papersIndexPath": papers_index_path,
            "papersPaths": paper_paths,
            "questionPacks": all_qbank_packs + preserved_extra_packs,
            "imageBankPath": "content/image_bank.json",
        }
    )
    write_json(manifest_path, manifest)

    # 7. Verify every pointer in all active index files + manifest.json exists on disk
    all_idx_files = sorted(glob.glob(os.path.join(CONTENT_DIR, "**", "*index.json"), recursive=True))
    files_to_verify = sorted(set(all_idx_files + [manifest_path]))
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
            "pyqsIndexPath",
            "qbankIndexPath",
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
        print("BROKEN INDEX POINTERS:", broken, file=sys.stderr)
        sys.exit(1)

    print(f"Rebuilt {len(all_idx_files)} production index files cleanly (verified {len(unique_list)} unique file pointers).")
    print(
        f"Totals -> Subjects: {len(subject_summaries)}, PYQs: {len(all_pyq_entries)}, "
        f"QBank: {total_all_qbank} ({len(all_qbank_entries)} individual + {total_pack_qbank} in {len(all_qbank_packs)} packs), "
        f"Total Qs: {len(all_pyq_entries) + total_all_qbank}, Flashcards: {len(all_flashcard_entries)}, Papers: {total_papers}"
    )


if __name__ == "__main__":
    main()
