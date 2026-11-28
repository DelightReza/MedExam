# MedExam Remote Content Repository (`DelightReza/MedExam`)

MedExam dynamically fetches PYQs, Previous Year Papers, Image Bank items, and Flashcards from:

`https://raw.githubusercontent.com/DelightReza/MedExam/main/content/manifest.json`

All downloaded content is cached locally in Android Room SQLite for instant offline study—no APK rebuild is required when adding new questions.

## Adding Extracted PYQs
1. Place extracted PYQ JSON files under `content/questions/<pack_name>.json`.
2. Add the file entry to `questionPacks` in `content/manifest.json` and bump `"version"`.
3. Push to `https://github.com/DelightReza/MedExam` (`main` branch).
4. Tap **Sync from GitHub** inside MedExam.

## Question JSON Object Schema
```json
{
  "id": "neet_2025_med_001",
  "subjectId": "medicine",
  "topicId": "med_wilson",
  "topicName": "Wilson's Disease",
  "exam": "NEET_PG",
  "year": 2025,
  "repeatTags": ["Repeat: FMGE 2023"],
  "format": "CLINICAL_VIGNETTE",
  "difficulty": "MEDIUM",
  "highYieldTags": ["#RepeatTopic", "#DrugOfChoice"],
  "stem": "Clinical question vignette text...",
  "options": ["Option A", "Option B", "Option C", "Option D"],
  "correctOptionIndex": 0,
  "peerDistribution": [72, 14, 9, 5],
  "imageUrl": "content/images/xray_01.jpg",
  "imageModality": "RADIOLOGY",
  "imageCaption": "PA Chest X-ray",
  "explanationSummary": "Concise explanation of the correct answer.",
  "distractorExclusions": ["Why B is wrong", "Why C is wrong"],
  "pearl": {
    "title": "High-Yield Pearl Title",
    "mnemonic": "Optional mnemonic",
    "keyPoints": ["Key point 1", "Key point 2"],
    "comparisonRows": [["Term A", "Detail A"]]
  },
  "referenceCitation": "Harrison's 21st Ed.",
  "avgTimeSec": 48
}
```
Valid `subjectId` values: `anatomy`, `physiology`, `biochemistry`, `pathology`, `pharmacology`, `microbiology`, `forensic`, `psm`, `ent`, `ophthalmology`, `medicine`, `surgery`, `obgyn`, `pediatrics`, `orthopedics`, `dermatology`, `psychiatry`, `radiology`, `anesthesia`.
Valid `exam` values: `NEET_PG`, `INI_CET`, `FMGE`.
Valid `format` values: `CLINICAL_VIGNETTE`, `ONE_LINER`, `IMAGE_BASED`, `MULTIPLE_TRUE_FALSE`.
