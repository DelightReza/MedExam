package com.medexam.app.data.seed

import com.medexam.app.domain.MedicalSubject
import com.medexam.app.domain.SubjectCategory

object MedicalSubjectsData {

    val allSubjects: List<MedicalSubject> = listOf(
        // PRE-CLINICAL (3)
        MedicalSubject(
            id = "anatomy",
            name = "Anatomy",
            shortName = "Anat",
            category = SubjectCategory.PRE,
            iconKey = "accessibility",
            isHighYield = true
        ),
        MedicalSubject(
            id = "physiology",
            name = "Physiology",
            shortName = "Physio",
            category = SubjectCategory.PRE,
            iconKey = "monitor_heart",
            isHighYield = true
        ),
        MedicalSubject(
            id = "biochemistry",
            name = "Biochemistry",
            shortName = "Biochem",
            category = SubjectCategory.PRE,
            iconKey = "science",
            isHighYield = true
        ),

        // PARA-CLINICAL (4)
        MedicalSubject(
            id = "pathology",
            name = "Pathology",
            shortName = "Patho",
            category = SubjectCategory.PARA,
            iconKey = "biotech",
            isHighYield = true
        ),
        MedicalSubject(
            id = "pharmacology",
            name = "Pharmacology",
            shortName = "Pharma",
            category = SubjectCategory.PARA,
            iconKey = "medication",
            isHighYield = true
        ),
        MedicalSubject(
            id = "microbiology",
            name = "Microbiology",
            shortName = "Micro",
            category = SubjectCategory.PARA,
            iconKey = "coronavirus",
            isHighYield = true
        ),
        MedicalSubject(
            id = "forensic",
            name = "Forensic Medicine",
            shortName = "FMT",
            category = SubjectCategory.PARA,
            iconKey = "gavel",
            isHighYield = false
        ),

        // CLINICAL (12)
        MedicalSubject(
            id = "psm",
            name = "Community Medicine (PSM)",
            shortName = "PSM",
            category = SubjectCategory.CLINICAL,
            iconKey = "public",
            isHighYield = true
        ),
        MedicalSubject(
            id = "ent",
            name = "ENT (Otorhinolaryngology)",
            shortName = "ENT",
            category = SubjectCategory.CLINICAL,
            iconKey = "hearing",
            isHighYield = false
        ),
        MedicalSubject(
            id = "ophthalmology",
            name = "Ophthalmology",
            shortName = "Ophthal",
            category = SubjectCategory.CLINICAL,
            iconKey = "visibility",
            isHighYield = false
        ),
        MedicalSubject(
            id = "medicine",
            name = "General Medicine",
            shortName = "Medicine",
            category = SubjectCategory.CLINICAL,
            iconKey = "medical_services",
            isHighYield = true
        ),
        MedicalSubject(
            id = "surgery",
            name = "General Surgery",
            shortName = "Surgery",
            category = SubjectCategory.CLINICAL,
            iconKey = "healing",
            isHighYield = true
        ),
        MedicalSubject(
            id = "obgyn",
            name = "Obstetrics & Gynecology",
            shortName = "OBG",
            category = SubjectCategory.CLINICAL,
            iconKey = "pregnant_woman",
            isHighYield = true
        ),
        MedicalSubject(
            id = "pediatrics",
            name = "Pediatrics",
            shortName = "Peds",
            category = SubjectCategory.CLINICAL,
            iconKey = "child_care",
            isHighYield = true
        ),
        MedicalSubject(
            id = "orthopedics",
            name = "Orthopedics",
            shortName = "Ortho",
            category = SubjectCategory.CLINICAL,
            iconKey = "accessibility_new",
            isHighYield = false
        ),
        MedicalSubject(
            id = "dermatology",
            name = "Dermatology",
            shortName = "Derma",
            category = SubjectCategory.CLINICAL,
            iconKey = "spa",
            isHighYield = false
        ),
        MedicalSubject(
            id = "psychiatry",
            name = "Psychiatry",
            shortName = "Psych",
            category = SubjectCategory.CLINICAL,
            iconKey = "psychology",
            isHighYield = false
        ),
        MedicalSubject(
            id = "radiology",
            name = "Radiology",
            shortName = "Radio",
            category = SubjectCategory.CLINICAL,
            iconKey = "radiology",
            isHighYield = true
        ),
        MedicalSubject(
            id = "anesthesia",
            name = "Anesthesia",
            shortName = "Anesth",
            category = SubjectCategory.CLINICAL,
            iconKey = "air",
            isHighYield = false
        )
    )

    val subjectById: Map<String, MedicalSubject> = allSubjects.associateBy { it.id }

    val allHighYieldTags: List<String> = listOf(
        "#RepeatTopic",
        "#DrugOfChoice",
        "#InvestigationOfChoice",
        "#MostCommon",
        "#RecentUpdates",
        "#Instruments",
        "#Slides",
        "#Calculations"
    )
}
