package com.dontpanicapps.mostlyconnected.content

import com.dontpanicapps.mostlyconnected.engine.Constraint
import com.dontpanicapps.mostlyconnected.engine.ConstraintType
import com.dontpanicapps.mostlyconnected.engine.Edge
import com.dontpanicapps.mostlyconnected.engine.Level
import com.dontpanicapps.mostlyconnected.engine.Marks
import com.dontpanicapps.mostlyconnected.engine.Metric
import com.dontpanicapps.mostlyconnected.engine.Play
import com.dontpanicapps.mostlyconnected.engine.Setting
import com.dontpanicapps.mostlyconnected.engine.Shape
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.float
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

data class World(val id: Int, val levels: List<Level>)

/** Scheda interattiva: grafo di partenza e obiettivo. I testi stanno nelle risorse dell'app. */
data class Tutorial(
    val metric: Metric, val shape: Shape, val edges: List<Edge>, val goal: Constraint,
    /** Per i giochi con il grafo dato: un livello in miniatura, che si gioca con le stesse regole. */
    val level: Level? = null,
)

/** Contenuti della campagna, letti dai file JSON nelle risorse del modulo. */
/** Una forma del disegno di una scheda, su una tela di 160 × 100. Con [stroke] è una linea, altrimenti è piena. */
data class Layer(val color: Char, val path: String, val stroke: Float = 0f)

/** Come si fa il conto negli esercizi, quando è diverso dalla definizione: più adatto a mano, o semplificato. */
data class Exercise(val text: String, val formula: String, val legend: List<Pair<String, String>>)

/** Una scheda da sfogliare: davanti il disegno, dietro definizione, formula, parole semplici ed esempio. */
data class Flashcard(
    val metric: Metric,
    val definition: String,
    val formula: String,
    /** Ogni simbolo della formula, con il suo significato: nessuno resta senza spiegazione. */
    val legend: List<Pair<String, String>>,
    val simple: String,
    val example: String,
    val shape: Shape,
    val edges: List<Edge>,
    /** Cosa afferma l'esempio: lo verifica un test, e il primo si evidenzia sul grafo. */
    val checks: List<Constraint>,
    val ground: Char,
    val layers: List<Layer>,
    /** Per i giochi con il grafo dato: l'esempio è un livello già risolto. */
    val level: Level? = null,
    val exercise: Exercise? = null,
)

object Content {
    /** Livelli da risolvere in un mondo per aprire il successivo. */
    const val TO_UNLOCK_NEXT = 7

    val worlds: List<World> by lazy { parseWorlds(resource("/campaign.json")) }
    val tutorials: Map<Metric, Tutorial> by lazy { parseTutorials(resource("/tutorials.json")).associateBy { it.metric } }
    /** In italiano. Disegni, reti ed esempi verificati valgono per tutte le lingue: vedi [flashcards] con la lingua. */
    val flashcards: Map<Metric, Flashcard> by lazy { parseFlashcards(resource("/cards.json")).associateBy { it.metric } }
    private val english: Map<Metric, Flashcard> by lazy {
        val words = Json.parseToJsonElement(resource("/cards_en.json")).jsonArray.associateBy { Metric.of(it.text("metric")) }
        flashcards.mapValues { (metric, card) ->
            val w = words.getValue(metric)
            card.copy(
                definition = w.text("definition"), legend = w.legend(), simple = w.text("simple"), example = w.text("example"),
                // Le formule cambiano solo se contengono parole o decimali.
                formula = if ("formula" in w.jsonObject) w.text("formula") else card.formula,
                exercise = card.exercise?.let { e -> w.jsonObject.getValue("exercise").let { Exercise(it.text("text"), e.formula, it.legend()) } },
            )
        }
    }

    /** Le schede nella lingua dei testi: "it", altrimenti inglese. */
    fun flashcards(language: String): Map<Metric, Flashcard> = if (language == "it") flashcards else english

    val levels: List<Level> by lazy { worlds.flatMap { it.levels } }
    private val byId by lazy { levels.associateBy { it.id } }

    fun level(id: String): Level? = byId[id]
    fun next(id: String): Level? = levels.getOrNull(levels.indexOfFirst { it.id == id } + 1)
    fun worldOf(id: String): Int = id.substringBefore('-').toInt()

    private fun resource(path: String) =
        checkNotNull(Content::class.java.getResourceAsStream(path)) { "Risorsa mancante: $path" }.bufferedReader().use { it.readText() }

    fun parseWorlds(text: String): List<World> = Json.parseToJsonElement(text).jsonArray.map { w ->
        World(w.int("id"), w.jsonObject.getValue("levels").jsonArray.map(::parseLevel))
    }

    fun parseTutorials(text: String): List<Tutorial> = Json.parseToJsonElement(text).jsonArray.map { t ->
        Tutorial(Metric.of(t.text("metric")), t.shape(), t.edges("edges", t.shape()), parseConstraint(t.jsonObject.getValue("goal")), t.jsonObject["level"]?.let(::parseLevel))
    }

    fun parseFlashcards(text: String): List<Flashcard> = Json.parseToJsonElement(text).jsonArray.map { c ->
        Flashcard(
            Metric.of(c.text("metric")), c.text("definition"), c.text("formula"), c.legend(), c.text("simple"), c.text("example"),
            c.shape(), c.edges("edges", c.shape()), c.jsonObject.getValue("checks").jsonArray.map(::parseConstraint), c.text("ground").single(),
            c.jsonObject.getValue("layers").jsonArray.map { l ->
                Layer(l.jsonArray[0].jsonPrimitive.content.single(), l.jsonArray[1].jsonPrimitive.content, l.jsonArray.getOrNull(2)?.jsonPrimitive?.float ?: 0f)
            },
            c.jsonObject["level"]?.let(::parseLevel),
            c.jsonObject["exercise"]?.let { Exercise(it.text("text"), it.text("formula"), it.legend()) },
        )
    }

    fun parseLevel(l: JsonElement) = Level(
        id = l.text("id"),
        shape = l.shape(),
        maxEdges = l.int("maxEdges"),
        constraints = l.jsonObject.getValue("constraints").jsonArray.map(::parseConstraint),
        solution = l.edgesOrEmpty("solution"),
        play = (l.jsonObject["play"]?.jsonPrimitive?.content ?: "build").let { name -> Play.entries.first { it.name.equals(name, ignoreCase = true) } },
        given = l.edgesOrEmpty("given"),
        answer = l.jsonObject["answer"]?.let { a ->
            Marks(
                trail = a.ints("trail"), nodes = a.ints("nodes"), edges = if ("edges" in a.jsonObject) a.edges("edges", l.shape()) else emptyList(),
                pairs = if ("pairs" in a.jsonObject) a.edges("pairs", l.shape()).withIndex().associate { it.index to it.value } else emptyMap(),
                colours = a.ints("colours"),
                // Non normalizzati: il primo nodo è chi parla.
                moves = a.jsonObject["moves"]?.jsonArray?.map { it.jsonArray.let { (u, v) -> Edge(u.jsonPrimitive.int, v.jsonPrimitive.int) } }.orEmpty(),
                sets = a.rows("sets"),
                cells = a.ints("cells"), order = a.ints("order"), answers = a.ints("answers").withIndex().associate { it.index to it.value },
            )
        } ?: Marks(),
        cutsEdges = l.jsonObject["cutsEdges"]?.jsonPrimitive?.boolean ?: false,
        layout = l.jsonObject["layout"]?.jsonArray?.map { it.jsonArray.let { (x, y) -> x.jsonPrimitive.float to y.jsonPrimitive.float } }.orEmpty(),
        setting = Setting(
            times = l.edgesOrEmpty("given").zip(l.ints("times")).toMap(), before = l.ints("before"), groups = l.int("groups", 0),
            opinions = l.ints("opinions"), confidence = l.int("confidence", 0), sources = l.ints("sources"),
            thresholds = l.ints("thresholds"), blocked = l.ints("blocked"), matrix = l.rows("matrix"), sets = l.rows("sets"),
            signs = l.edgesOrEmpty("signs"), fixed = l.edgesOrEmpty("fixed"), weights = l.edgesOrEmpty("given").zip(l.ints("weights")).toMap(),
            layers = l.edgesOrEmpty("given").zip(l.ints("layers")).toMap(), loads = l.ints("loads"), limits = l.ints("limits"),
        ),
    )

    private fun JsonElement.ints(key: String) = jsonObject[key]?.jsonArray?.map { it.jsonPrimitive.int }.orEmpty()
    private fun JsonElement.rows(key: String) = jsonObject[key]?.jsonArray?.map { s -> s.jsonArray.map { it.jsonPrimitive.int } }.orEmpty()
    private fun JsonElement.edgesOrEmpty(key: String) = if (key in jsonObject) edges(key, shape()) else emptyList()

    private fun parseConstraint(c: JsonElement) = Constraint(
        ConstraintType.of(c.text("t")), c.int("a", 0), c.int("b", 0), c.int("v", 0), c.int("p", 0), c.int("q", 1),
    )

    private fun JsonElement.legend() = jsonObject.getValue("legend").jsonArray.map { it.jsonArray.let { (s, t) -> s.jsonPrimitive.content to t.jsonPrimitive.content } }
    private fun JsonElement.text(key: String) = jsonObject.getValue(key).jsonPrimitive.content
    private fun JsonElement.int(key: String, default: Int? = null) =
        jsonObject[key]?.jsonPrimitive?.int ?: requireNotNull(default) { "Manca $key" }

    private fun JsonElement.shape() = Shape(
        n = int("nodes"),
        directed = (this as JsonObject)["directed"]?.jsonPrimitive?.boolean ?: false,
        sideA = this["sideA"]?.jsonArray?.map { it.jsonPrimitive.int }?.toSet().orEmpty(),
        typeB = this["typeB"]?.jsonArray?.map { it.jsonPrimitive.int }?.toSet().orEmpty(),
    )

    /** Gli archi passano da [Shape.edge], che li normalizza: nei file 5-2 e 2-5 sono lo stesso arco. */
    private fun JsonElement.edges(key: String, shape: Shape): List<Edge> = jsonObject.getValue(key).jsonArray.map { e ->
        shape.edge(e.jsonArray[0].jsonPrimitive.int, e.jsonArray[1].jsonPrimitive.int)
    }
}
