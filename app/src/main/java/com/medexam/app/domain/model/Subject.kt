package com.medexam.app.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class SubjectCategory(val id: String, val displayName: String, val iconName: String, val color: Int) {
    // Pre-clinical
    ANATOMY("anatomy", "Anatomy", "ic_anatomy", 0xFFE57373),
    PHYSIOLOGY("physiology", "Physiology", "ic_physiology", 0xFF81C784),
    BIOCHEMISTRY("biochemistry", "Biochemistry", "ic_biochemistry", 0xFF64B5F6),

    // Para-clinical
    PATHOLOGY("pathology", "Pathology", "ic_pathology", 0xFFBA68C8),
    PHARMACOLOGY("pharmacology", "Pharmacology", "ic_pharmacology", 0xFFFFB74D),
    MICROBIOLOGY("microbiology", "Microbiology", "ic_microbiology", 0xFF4DB6AC),
    FORENSIC_MEDICINE("forensic_medicine", "Forensic Medicine", "ic_forensic", 0xFFA1887F),
    COMMUNITY_MEDICINE("community_medicine", "Community Medicine (PSM)", "ic_community", 0xFF90A4AE),

    // Clinical - Medicine & Allied
    GENERAL_MEDICINE("general_medicine", "General Medicine", "ic_medicine", 0xFFE57373),
    PEDIATRICS("pediatrics", "Pediatrics", "ic_pediatrics", 0xFF81C784),
    DERMATOLOGY("dermatology", "Dermatology", "ic_dermatology", 0xFF64B5F6),
    PSYCHIATRY("psychiatry", "Psychiatry", "ic_psychiatry", 0xFFBA68C8),
    RADIOLOGY("radiology", "Radiology", "ic_radiology", 0xFFFFB74D),
    RADIOTHERAPY("radiotherapy", "Radiotherapy", "ic_radiotherapy", 0xFF4DB6AC),

    // Clinical - Surgery & Allied
    GENERAL_SURGERY("general_surgery", "General Surgery", "ic_surgery", 0xFFE57373),
    ORTHOPEDICS("orthopedics", "Orthopedics", "ic_orthopedics", 0xFF81C784),
    OPHTHALMOLOGY("ophthalmology", "Ophthalmology", "ic_ophthalmology", 0xFF64B5F6),
    ENT("ent", "ENT", "ic_ent", 0xFFBA68C8),
    ANESTHESIOLOGY("anesthesiology", "Anesthesiology", "ic_anesthesia", 0xFFFFB74D),

    // Obstetrics & Gynecology
    OBSTETRICS_GYNECOLOGY("obgyn", "Obstetrics & Gynecology", "ic_obgyn", 0xFFEC407A);

    companion object {
        val preClinical = listOf(ANATOMY, PHYSIOLOGY, BIOCHEMISTRY)
        val paraClinical = listOf(PATHOLOGY, PHARMACOLOGY, MICROBIOLOGY, FORENSIC_MEDICINE, COMMUNITY_MEDICINE)
        val clinicalMedicine = listOf(GENERAL_MEDICINE, PEDIATRICS, DERMATOLOGY, PSYCHIATRY, RADIOLOGY, RADIOTHERAPY)
        val clinicalSurgery = listOf(GENERAL_SURGERY, ORTHOPEDICS, OPHTHALMOLOGY, ENT, ANESTHESIOLOGY)
        val obgyn = listOf(OBSTETRICS_GYNECOLOGY)

        val allCategories = preClinical + paraClinical + clinicalMedicine + clinicalSurgery + obgyn

        fun fromId(id: String): SubjectCategory? = allCategories.find { it.id == id }
    }
}

@Serializable
data class Subject(
    val id: String,
    val category: SubjectCategory,
    val name: String,
    val shortName: String,
    val description: String = "",
    val topicCount: Int = 0,
    val questionCount: Int = 0
) {
    val color: Int = category.color
    val iconName: String = category.iconName
}