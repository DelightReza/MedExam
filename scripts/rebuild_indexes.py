#!/usr/bin/env python3
"""
Rebuilds all hierarchical and master index.json files under content/:
  - content/{subject}/{exam}/{year}/index.json
  - content/{subject}/{exam}/index.json
  - content/{subject}/qbank/index.json
  - content/{subject}/flashcards/index.json
  - content/{subject}/index.json
  - content/papers/index.json
  - content/pyqs_index.json
  - content/qbank_index.json
  - content/flashcards_index.json
  - content/index.json
  - content/manifest.json (updates metadata timestamp & preserves paths)

Run from repository root:
    python3 scripts/rebuild_indexes.py
"""
from __future__ import annotations

import argparse
import datetime as dt
import glob
import json
import os
import sys

CONTENT_DIR = "content"
EXAM_SLUGS = ("fmge", "inicet", "neetpg")
EXAM_CODE_BY_SLUG = {
    "fmge": "FMGE",
    "inicet": "INI_CET",
    "neetpg": "NEET_PG",
}
NON_SUBJECT_DIRS = {"papers"}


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


def main() -> None:
    parser = argparse.ArgumentParser(description="Rebuild all MedExam content index.json files.")
    parser.add_argument("--bump-version", action="store_true", help="Increment patch version in manifest.json")
    parser.add_argument("--version", type=str, default="", help="Explicit manifest version override")
    args = parser.parse_args()

    manifest_path = os.path.join(CONTENT_DIR, "manifest.json")
    manifest = read_json(manifest_path) if os.path.exists(manifest_path) else {}
    current_version = manifest.get("version", "2026.12.7")
    if args.version.strip():
        version = args.version.strip()
    elif args.bump_version:
        version = bump_patch_version(current_version)
    else:
        version = current_version
    updated_at = dt.datetime.now(dt.timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")

    # Discover subject directories dynamically
    subject_dirs = sorted(
        name
        for name in os.listdir(CONTENT_DIR)
        if os.path.isdir(os.path.join(CONTENT_DIR, name))
        and name not in NON_SUBJECT_DIRS
        and not name.startswith(".")
    )

    all_pyq_entries = []
    all_qbank_entries = []
    all_qbank_packs = []
    all_flashcard_entries = []
    subject_summaries = []
    index_files_written = 0

    for subj in subject_dirs:
        subj_root = os.path.join(CONTENT_DIR, subj)
        exam_summaries = []
        subj_pyq_total = 0

        # 1. Exam -> Year -> QID_*.json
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

            year_summaries = []
            exam_q_total = 0

            for year_str in year_dirs:
                year_int = int(year_str)
                year_dir = os.path.join(exam_dir, year_str)
                q_files = sorted(glob.glob(os.path.join(year_dir, "QID_*.json")))
                year_entries = []
                for q_file in q_files:
                    q = read_json(q_file)
                    entry = make_question_entry(q_file, q, "PYQ")
                    year_entries.append(entry)
                    all_pyq_entries.append(entry)

                media_dir = os.path.join(year_dir, "media")
                media_files = sorted(
                    norm_path(p)
                    for p in glob.glob(os.path.join(media_dir, "*"))
                    if os.path.isfile(p) and not os.path.basename(p).startswith(".")
                )

                year_index_path = norm_path(os.path.join(year_dir, "index.json"))
                write_json(
                    year_index_path,
                    {
                        "version": version,
                        "updatedAt": updated_at,
                        "subjectId": subj,
                        "exam": EXAM_CODE_BY_SLUG[exam_slug],
                        "examSlug": exam_slug,
                        "year": year_int,
                        "sourceType": "PYQ",
                        "totalQuestions": len(year_entries),
                        "mediaFiles": media_files,
                        "questions": year_entries,
                    },
                )
                index_files_written += 1

                exam_q_total += len(year_entries)
                year_summaries.append(
                    {
                        "year": year_int,
                        "totalQuestions": len(year_entries),
                        "mediaCount": len(media_files),
                        "indexPath": year_index_path,
                    }
                )

            exam_index_path = norm_path(os.path.join(exam_dir, "index.json"))
            write_json(
                exam_index_path,
                {
                    "version": version,
                    "updatedAt": updated_at,
                    "subjectId": subj,
                    "exam": EXAM_CODE_BY_SLUG[exam_slug],
                    "examSlug": exam_slug,
                    "sourceType": "PYQ",
                    "totalQuestions": exam_q_total,
                    "years": year_summaries,
                },
            )
            index_files_written += 1

            subj_pyq_total += exam_q_total
            exam_summaries.append(
                {
                    "exam": EXAM_CODE_BY_SLUG[exam_slug],
                    "slug": exam_slug,
                    "years": [y["year"] for y in year_summaries],
                    "totalQuestions": exam_q_total,
                    "indexPath": exam_index_path,
                }
            )

        # 2. QBank -> content/{subject}/qbank/index.json (supports both QID_*.json and bulk pack_*.json)
        qbank_dir = os.path.join(subj_root, "qbank")
        qbank_summary = None
        subj_qbank_total = 0
        if os.path.isdir(qbank_dir):
            qb_files = sorted(glob.glob(os.path.join(qbank_dir, "QID_*.json")))
            qb_entries = []
            for qb_file in qb_files:
                q = read_json(qb_file)
                entry = make_question_entry(qb_file, q, "QBANK")
                qb_entries.append(entry)
                all_qbank_entries.append(entry)

            pack_files = sorted(glob.glob(os.path.join(qbank_dir, "pack_*.json")))
            subj_packs = []
            subj_pack_q_total = 0
            for pf in pack_files:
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
                subj_packs.append(pack_entry)
                all_qbank_packs.append(pack_entry)
                subj_pack_q_total += p_count

            media_dir = os.path.join(qbank_dir, "media")
            media_files = sorted(
                norm_path(p)
                for p in glob.glob(os.path.join(media_dir, "*"))
                if os.path.isfile(p) and not os.path.basename(p).startswith(".")
            )

            subj_qbank_total = len(qb_entries) + subj_pack_q_total
            qb_index_path = norm_path(os.path.join(qbank_dir, "index.json"))
            write_json(
                qb_index_path,
                {
                    "version": version,
                    "updatedAt": updated_at,
                    "subjectId": subj,
                    "sourceType": "QBANK",
                    "totalQuestions": subj_qbank_total,
                    "individualQuestions": len(qb_entries),
                    "packQuestions": subj_pack_q_total,
                    "mediaFiles": media_files,
                    "packs": subj_packs,
                    "questions": qb_entries,
                },
            )
            index_files_written += 1
            qbank_summary = {
                "totalQuestions": subj_qbank_total,
                "packCount": len(subj_packs),
                "indexPath": qb_index_path,
            }

        # 3. Flashcards -> content/{subject}/flashcards/index.json
        fc_dir = os.path.join(subj_root, "flashcards")
        fc_summary = None
        subj_fc_total = 0
        if os.path.isdir(fc_dir):
            fc_files = sorted(glob.glob(os.path.join(fc_dir, "fc_*.json")))
            fc_entries = []
            for fc_file in fc_files:
                fc = read_json(fc_file)
                entry = {
                    "id": fc["id"],
                    "subjectId": fc["subjectId"],
                    "topic": fc["topic"],
                    "examTag": fc["examTag"],
                    "jsonPath": norm_path(fc_file),
                }
                fc_entries.append(entry)
                all_flashcard_entries.append(entry)

            fc_index_path = norm_path(os.path.join(fc_dir, "index.json"))
            write_json(
                fc_index_path,
                {
                    "version": version,
                    "updatedAt": updated_at,
                    "subjectId": subj,
                    "totalFlashcards": len(fc_entries),
                    "flashcards": fc_entries,
                },
            )
            index_files_written += 1
            subj_fc_total = len(fc_entries)
            fc_summary = {
                "totalFlashcards": subj_fc_total,
                "indexPath": fc_index_path,
            }

        # 4. Subject index -> content/{subject}/index.json
        subj_index_path = norm_path(os.path.join(subj_root, "index.json"))
        subj_payload = {
            "version": version,
            "updatedAt": updated_at,
            "subjectId": subj,
            "totalPyqs": subj_pyq_total,
            "totalQbank": subj_qbank_total,
            "totalQuestions": subj_pyq_total + subj_qbank_total,
            "totalFlashcards": subj_fc_total,
            "exams": exam_summaries,
        }
        if qbank_summary is not None:
            subj_payload["qbank"] = qbank_summary
        if fc_summary is not None:
            subj_payload["flashcards"] = fc_summary

        write_json(subj_index_path, subj_payload)
        index_files_written += 1

        subject_summaries.append(
            {
                "subjectId": subj,
                "totalPyqs": subj_pyq_total,
                "totalQbank": subj_qbank_total,
                "totalQuestions": subj_pyq_total + subj_qbank_total,
                "totalFlashcards": subj_fc_total,
                "indexPath": subj_index_path,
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
    index_files_written += 1

    # 6. Top-level fast indexes (pyqs_index.json, qbank_index.json, flashcards_index.json, index.json)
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
    index_files_written += 1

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
    index_files_written += 1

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
    index_files_written += 1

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
    index_files_written += 1

    # 7. Update manifest.json (preserve any manually listed non-auto packs alongside discovered subject packs)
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

    # 8. Verify every indexPath, jsonPath & pack path exists on disk
    all_idx_files = sorted(glob.glob(os.path.join(CONTENT_DIR, "**", "*index.json"), recursive=True))
    broken = []
    for idx_file in all_idx_files:
        data = read_json(idx_file)
        for key in ("indexPath", "jsonPath", "pyqsIndexPath", "qbankIndexPath", "flashcardsIndexPath", "papersIndexPath", "imageBankPath"):
            val = data.get(key)
            if isinstance(val, str) and val and not os.path.exists(val):
                broken.append((idx_file, key, val))
        for list_key in ("subjects", "exams", "years", "questions", "flashcards", "packs"):
            items = data.get(list_key)
            if isinstance(items, list):
                for item in items:
                    if isinstance(item, dict):
                        for pk in ("indexPath", "jsonPath", "path"):
                            val = item.get(pk)
                            if isinstance(val, str) and val and not os.path.exists(val):
                                broken.append((idx_file, pk, val))
        for nested_key in ("qbank", "flashcards"):
            val = data.get(nested_key)
            if isinstance(val, dict):
                ip = val.get("indexPath")
                if ip and not os.path.exists(ip):
                    broken.append((idx_file, f"{nested_key}.indexPath", ip))

    if broken:
        print("BROKEN INDEX POINTERS:", broken, file=sys.stderr)
        sys.exit(1)

    print(f"Rebuilt {index_files_written} index files cleanly (verified {len(all_idx_files)} index files on disk).")
    print(
        f"Totals -> Subjects: {len(subject_summaries)}, PYQs: {len(all_pyq_entries)}, "
        f"QBank: {total_all_qbank} ({len(all_qbank_entries)} individual + {total_pack_qbank} in {len(all_qbank_packs)} packs), "
        f"Total Qs: {len(all_pyq_entries) + total_all_qbank}, Flashcards: {len(all_flashcard_entries)}, Papers: {total_papers}"
    )


if __name__ == "__main__":
    main()
