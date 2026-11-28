package com.medexam.app.data.seed

import com.medexam.app.domain.MedicalSubject
import com.medexam.app.domain.SubjectCategory
import com.medexam.app.domain.TopicInfo

object MedicalSubjectsData {

    val allSubjects: List<MedicalSubject> = listOf(
        // PRE-CLINICAL (3)
        MedicalSubject(
            id = "anatomy",
            name = "Anatomy",
            shortName = "Anat",
            category = SubjectCategory.PRE,
            iconKey = "accessibility",
            isHighYield = true,
            offlineSizeMb = 42.4,
            topics = listOf(
                TopicInfo("anat_neuro", "anatomy", "Neuroanatomy & Cranial Nerves", 16, listOf("Cavernous Sinus", "Brainstem Syndromes", "Brachial Plexus")),
                TopicInfo("anat_embryo", "anatomy", "Embryology & Pharyngeal Arches", 14, listOf("Aortic Arch Derivatives", "Gut Rotation", "Heart Septation"))
            )
        ),
        MedicalSubject(
            id = "physiology",
            name = "Physiology",
            shortName = "Physio",
            category = SubjectCategory.PRE,
            iconKey = "monitor_heart",
            isHighYield = true,
            offlineSizeMb = 36.8,
            topics = listOf(
                TopicInfo("phys_cvs", "physiology", "Cardiovascular & Cardiac Cycle", 15, listOf("JVP Waveforms", "PV Loops", "Baroreceptor Reflex")),
                TopicInfo("phys_renal", "physiology", "Renal & Acid-Base Physiology", 12, listOf("Countercurrent Multiplier", "Anion Gap Acidosis"))
            )
        ),
        MedicalSubject(
            id = "biochemistry",
            name = "Biochemistry",
            shortName = "Biochem",
            category = SubjectCategory.PRE,
            iconKey = "science",
            isHighYield = true,
            offlineSizeMb = 31.2,
            topics = listOf(
                TopicInfo("bio_metab", "biochemistry", "Inborn Errors & Enzymes", 18, listOf("Glycogen Storage Diseases", "Lysosomal Storage", "Vitamins & Cofactors")),
                TopicInfo("bio_mol", "biochemistry", "Molecular Biology & Genetics", 11, listOf("DNA Repair Defects", "PCR & Sequencing"))
            )
        ),

        // PARA-CLINICAL (4)
        MedicalSubject(
            id = "pathology",
            name = "Pathology",
            shortName = "Patho",
            category = SubjectCategory.PARA,
            iconKey = "biotech",
            isHighYield = true,
            offlineSizeMb = 58.6,
            topics = listOf(
                TopicInfo("path_heme", "pathology", "Hematopathology & Lymphomas", 19, listOf("Hodgkin Lymphoma", "AML Translocations", "Hemolytic Anemias")),
                TopicInfo("path_gen", "pathology", "General Pathology & Neoplasia", 14, listOf("Cell Injury & Apoptosis", "Amyloidosis", "Tumor Markers"))
            )
        ),
        MedicalSubject(
            id = "pharmacology",
            name = "Pharmacology",
            shortName = "Pharma",
            category = SubjectCategory.PARA,
            iconKey = "medication",
            isHighYield = true,
            offlineSizeMb = 49.5,
            topics = listOf(
                TopicInfo("pharm_ans", "pharmacology", "Autonomic & Cardiovascular Drugs", 17, listOf("Antiarrhythmics", "Antihypertensives", "Cholinergics")),
                TopicInfo("pharm_antimic", "pharmacology", "Antimicrobials & Chemotherapy", 15, listOf("ATT Regimens", "Drug of Choice", "Antidotes"))
            )
        ),
        MedicalSubject(
            id = "microbiology",
            name = "Microbiology",
            shortName = "Micro",
            category = SubjectCategory.PARA,
            iconKey = "coronavirus",
            isHighYield = true,
            offlineSizeMb = 44.1,
            topics = listOf(
                TopicInfo("micro_bact", "microbiology", "Systemic Bacteriology", 15, listOf("Staphylococcus & Streptococcus", "Mycobacteria", "Spirochetes")),
                TopicInfo("micro_viro", "microbiology", "Virology, Mycology & Parasitology", 13, listOf("Dimorphic Fungi", "Hepatitis Serology", "Malaria"))
            )
        ),
        MedicalSubject(
            id = "forensic",
            name = "Forensic Medicine",
            shortName = "FMT",
            category = SubjectCategory.PARA,
            iconKey = "gavel",
            isHighYield = false,
            offlineSizeMb = 26.3,
            topics = listOf(
                TopicInfo("fmt_tox", "forensic", "Toxicology & Antidotes", 13, listOf("Organophosphorus Poisoning", "Heavy Metals", "Plant Poisons")),
                TopicInfo("fmt_than", "forensic", "Thanatology & Legal Sections", 9, listOf("Postmortem Changes", "BNS / IPC Sections"))
            )
        ),

        // CLINICAL (12)
        MedicalSubject(
            id = "psm",
            name = "Community Medicine (PSM)",
            shortName = "PSM",
            category = SubjectCategory.CLINICAL,
            iconKey = "public",
            isHighYield = true,
            offlineSizeMb = 52.0,
            topics = listOf(
                TopicInfo("psm_epi", "psm", "Epidemiology & Biostatistics", 18, listOf("Study Designs", "Sensitivity & Specificity", "Biomedical Waste")),
                TopicInfo("psm_prog", "psm", "National Health Programs & Vaccines", 16, listOf("Universal Immunization", "NTEP", "Maternal Mortality"))
            )
        ),
        MedicalSubject(
            id = "ent",
            name = "ENT (Otorhinolaryngology)",
            shortName = "ENT",
            category = SubjectCategory.CLINICAL,
            iconKey = "hearing",
            isHighYield = false,
            offlineSizeMb = 34.7,
            topics = listOf(
                TopicInfo("ent_ear", "ent", "Otology & Hearing Disorders", 12, listOf("Otosclerosis", "CSOM & Cholesteatoma", "Meniere Disease")),
                TopicInfo("ent_throat", "ent", "Larynx & Neck Spaces", 10, listOf("Vocal Cord Palsy", "Juvenile Nasopharyngeal Angiofibroma"))
            )
        ),
        MedicalSubject(
            id = "ophthalmology",
            name = "Ophthalmology",
            shortName = "Ophthal",
            category = SubjectCategory.CLINICAL,
            iconKey = "visibility",
            isHighYield = false,
            offlineSizeMb = 37.9,
            topics = listOf(
                TopicInfo("oph_retina", "ophthalmology", "Retina & Neuro-Ophthalmology", 14, listOf("CRAO & CRVO", "Diabetic Retinopathy", "Pupillary Reflexes")),
                TopicInfo("oph_glauc", "ophthalmology", "Glaucoma & Lens", 11, listOf("Acute Angle Closure", "Congenital Cataract"))
            )
        ),
        MedicalSubject(
            id = "medicine",
            name = "General Medicine",
            shortName = "Medicine",
            category = SubjectCategory.CLINICAL,
            iconKey = "medical_services",
            isHighYield = true,
            offlineSizeMb = 76.4,
            topics = listOf(
                TopicInfo("med_wilson", "medicine", "Wilson's Disease & Hepatology", 14, listOf("Copper Metabolism", "Kayser-Fleischer Ring", "Chelating Agents")),
                TopicInfo("med_cardio", "medicine", "Cardiology & Acute Coronary Syndromes", 19, listOf("Anterior Wall STEMI", "Heart Failure", "Valvular Murmurs")),
                TopicInfo("med_neuro", "medicine", "Neurology & Endocrinology", 15, listOf("Stroke Localization", "DKA Management", "Thyroid Storm"))
            )
        ),
        MedicalSubject(
            id = "surgery",
            name = "General Surgery",
            shortName = "Surgery",
            category = SubjectCategory.CLINICAL,
            iconKey = "healing",
            isHighYield = true,
            offlineSizeMb = 68.2,
            topics = listOf(
                TopicInfo("surg_trauma", "surgery", "ATLS Trauma & Thoracic Emergencies", 16, listOf("Tension Pneumothorax", "Splenic Injury", "Shock Resuscitation")),
                TopicInfo("surg_gi", "surgery", "GIT, Hepatobiliary & Instruments", 14, listOf("Gallstone Ileus", "Thyroid Carcinoma", "Surgical Instruments"))
            )
        ),
        MedicalSubject(
            id = "obgyn",
            name = "Obstetrics & Gynecology",
            shortName = "OBG",
            category = SubjectCategory.CLINICAL,
            iconKey = "pregnant_woman",
            isHighYield = true,
            offlineSizeMb = 63.5,
            topics = listOf(
                TopicInfo("obg_obs", "obgyn", "High-Risk Obstetrics & Labor", 17, listOf("Eclampsia & MgSO4", "PPH Management", "Antepartum Hemorrhage")),
                TopicInfo("obg_gyn", "obgyn", "Gynecologic Oncology & Contraception", 13, listOf("Cervical Cancer Staging", "PCOS", "Emergency Contraception"))
            )
        ),
        MedicalSubject(
            id = "pediatrics",
            name = "Pediatrics",
            shortName = "Peds",
            category = SubjectCategory.CLINICAL,
            iconKey = "child_care",
            isHighYield = true,
            offlineSizeMb = 47.0,
            topics = listOf(
                TopicInfo("peds_neo", "pediatrics", "Neonatology & Milestones", 15, listOf("Neonatal Resuscitation", "Developmental Milestones", "Congenital Heart Disease")),
                TopicInfo("peds_nutr", "pediatrics", "Nutrition & Pediatric Infections", 11, listOf("SAM Management", "Kawasaki Disease"))
            )
        ),
        MedicalSubject(
            id = "orthopedics",
            name = "Orthopedics",
            shortName = "Ortho",
            category = SubjectCategory.CLINICAL,
            iconKey = "accessibility_new",
            isHighYield = false,
            offlineSizeMb = 35.4,
            topics = listOf(
                TopicInfo("ortho_trauma", "orthopedics", "Fractures, Dislocations & Nerve Palsies", 13, listOf("Supracondylar Fracture", "Monteggia vs Galeazzi", "Bone Tumors"))
            )
        ),
        MedicalSubject(
            id = "dermatology",
            name = "Dermatology",
            shortName = "Derma",
            category = SubjectCategory.CLINICAL,
            iconKey = "spa",
            isHighYield = false,
            offlineSizeMb = 38.6,
            topics = listOf(
                TopicInfo("derm_vesic", "dermatology", "Vesiculobullous & Targetoid Lesions", 12, listOf("Erythema Multiforme", "Pemphigus Vulgaris", "Leprosy Reactions"))
            )
        ),
        MedicalSubject(
            id = "psychiatry",
            name = "Psychiatry",
            shortName = "Psych",
            category = SubjectCategory.CLINICAL,
            iconKey = "psychology",
            isHighYield = false,
            offlineSizeMb = 24.8,
            topics = listOf(
                TopicInfo("psych_mood", "psychiatry", "Psychotic, Mood & Substance Disorders", 11, listOf("Schizophrenia", "Lithium Toxicity", "Alcohol Withdrawal"))
            )
        ),
        MedicalSubject(
            id = "radiology",
            name = "Radiology",
            shortName = "Radio",
            category = SubjectCategory.CLINICAL,
            iconKey = "radiology",
            isHighYield = true,
            offlineSizeMb = 54.3,
            topics = listOf(
                TopicInfo("rad_chest", "radiology", "Chest, Neuro & Contrast Imaging", 14, listOf("Pneumothorax Signs", "Extradural vs Subdural Hematoma", "Classic X-Ray Signs"))
            )
        ),
        MedicalSubject(
            id = "anesthesia",
            name = "Anesthesia",
            shortName = "Anesth",
            category = SubjectCategory.CLINICAL,
            iconKey = "air",
            isHighYield = false,
            offlineSizeMb = 22.5,
            topics = listOf(
                TopicInfo("anes_airway", "anesthesia", "Airway Management & Inhalational Agents", 10, listOf("Laryngoscopes & Capnography", "Local Anesthetic Toxicity", "Malignant Hyperthermia"))
            )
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
