package com.medexam.app.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class ExamType(val id: String, val displayName: String, val abbreviation: String) {
    FMGE("fmge", "Foreign Medical Graduate Examination", "FMGE"),
    INI_CET("ini_cet", "Institute of National Importance Combined Entrance Test", "INI CET"),
    NEET_PG("neet_pg", "National Eligibility cum Entrance Test Postgraduate", "NEET PG"),
    NEET_SS("neet_ss", "National Eligibility cum Entrance Test Super Specialty", "NEET SS"),
    AIIMS_PG("aiims_pg", "AIIMS Postgraduate Entrance Exam", "AIIMS PG"),
    PGI_CHANDIGARH("pgi_chandigarh", "PGIMER Chandigarh Entrance Exam", "PGI"),
    JIPMER_PG("jipmer_pg", "JIPMER Postgraduate Entrance Exam", "JIPMER PG");

    companion object {
        fun fromId(id: String): ExamType? = values().find { it.id == id }
        val mainExams = listOf(FMGE, INI_CET, NEET_PG)
    }
}

@Serializable
data class Exam(
    val type: ExamType,
    val year: Int,
    val session: Session = Session.MAY,
    val isActive: Boolean = true
) {
    val displayName: String
        get() = "${type.displayName} ${year} ${session.displayName}"

    val shortName: String
        get() = "${type.abbreviation} ${year} ${session.shortName}"

    @Serializable
    enum class Session(val displayName: String, val shortName: String) {
        JANUARY("January", "Jan"),
        MAY("May", "May"),
        NOVEMBER("November", "Nov"),
        DECEMBER("December", "Dec");
    }
}