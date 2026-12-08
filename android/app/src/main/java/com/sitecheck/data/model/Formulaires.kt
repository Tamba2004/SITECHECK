package com.sitecheck.data.model

enum class TypeQuestion { OUI_NON, TEXTE, NOMBRE }

data class Question(
    val id: Int,
    val texte: String,
    val type: TypeQuestion,
    val obligatoire: Boolean = true,
    val gravite: String = "MINEURE",   // utilisée si la réponse est « Non conforme »
    val min: Int? = null,              // pour les questions de type NOMBRE
    val max: Int? = null
)

data class FormTemplate(
    val id: Int,
    val nom: String,
    val questions: List<Question>
)

data class Site(
    val id: Int,
    val nom: String
)

object Formulaires {

    val sites = listOf(
        Site(1, "Chantier Centre-ville"),
        Site(2, "Usine Rive-Sud"),
        Site(3, "Garage municipal")
    )

    val modeles = listOf(
        FormTemplate(
            id = 1,
            nom = "Échafaudage",
            questions = listOf(
                Question(101, "Les garde-corps sont en place et solides", TypeQuestion.OUI_NON, gravite = "MAJEURE"),
                Question(102, "Les planchers sont complets et sans jeu", TypeQuestion.OUI_NON, gravite = "CRITIQUE"),
                Question(103, "La base est stable et de niveau", TypeQuestion.OUI_NON, gravite = "CRITIQUE"),
                Question(104, "Nombre de personnes sur la plateforme", TypeQuestion.NOMBRE, min = 0, max = 10),
                Question(105, "Remarques générales", TypeQuestion.TEXTE, obligatoire = false)
            )
        ),
        FormTemplate(
            id = 2,
            nom = "Extincteurs",
            questions = listOf(
                Question(201, "L'extincteur est visible et accessible", TypeQuestion.OUI_NON, gravite = "MINEURE"),
                Question(202, "La goupille et le scellé sont intacts", TypeQuestion.OUI_NON, gravite = "MAJEURE"),
                Question(203, "Le manomètre est dans la zone verte", TypeQuestion.OUI_NON, gravite = "CRITIQUE"),
                Question(204, "Année de la dernière vérification", TypeQuestion.NOMBRE, min = 2000, max = 2100),
                Question(205, "Remarques générales", TypeQuestion.TEXTE, obligatoire = false)
            )
        ),
        FormTemplate(
            id = 3,
            nom = "Véhicule",
            questions = listOf(
                Question(301, "Les freins fonctionnent correctement", TypeQuestion.OUI_NON, gravite = "CRITIQUE"),
                Question(302, "Les pneus sont en bon état", TypeQuestion.OUI_NON, gravite = "MAJEURE"),
                Question(303, "Les feux et clignotants fonctionnent", TypeQuestion.OUI_NON, gravite = "MAJEURE"),
                Question(304, "Niveau de carburant (%)", TypeQuestion.NOMBRE, min = 0, max = 100),
                Question(305, "Remarques générales", TypeQuestion.TEXTE, obligatoire = false)
            )
        )
    )

    fun modeleParId(id: Int): FormTemplate? = modeles.find { it.id == id }
    fun siteParId(id: Int): Site? = sites.find { it.id == id }
}