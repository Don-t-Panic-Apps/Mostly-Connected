package com.dontpanicapps.mostlyconnected.data

import com.dontpanicapps.mostlyconnected.engine.Constraint
import com.dontpanicapps.mostlyconnected.engine.ConstraintType
import com.dontpanicapps.mostlyconnected.engine.Edge
import com.dontpanicapps.mostlyconnected.engine.Level
import com.dontpanicapps.mostlyconnected.engine.Marks
import com.dontpanicapps.mostlyconnected.engine.Metric
import com.dontpanicapps.mostlyconnected.engine.Play
import com.dontpanicapps.mostlyconnected.engine.Setting
import com.dontpanicapps.mostlyconnected.engine.Shape
import com.dontpanicapps.mostlyconnected.game.Language
import com.dontpanicapps.mostlyconnected.game.Achievement
import com.dontpanicapps.mostlyconnected.game.Avatar
import com.dontpanicapps.mostlyconnected.game.BoardStyle
import com.dontpanicapps.mostlyconnected.content.Content
import com.dontpanicapps.mostlyconnected.game.Attempt
import com.dontpanicapps.mostlyconnected.game.Exam
import com.dontpanicapps.mostlyconnected.game.Pack
import com.dontpanicapps.mostlyconnected.game.Report
import com.dontpanicapps.mostlyconnected.game.Workshelf
import com.dontpanicapps.mostlyconnected.game.DailyBand
import com.dontpanicapps.mostlyconnected.game.DailyResult
import com.dontpanicapps.mostlyconnected.game.GameState
import com.dontpanicapps.mostlyconnected.game.Mastery
import com.dontpanicapps.mostlyconnected.game.Memory
import com.dontpanicapps.mostlyconnected.game.Mode
import com.dontpanicapps.mostlyconnected.game.LabTool
import com.dontpanicapps.mostlyconnected.game.NodeLook
import com.dontpanicapps.mostlyconnected.game.Point
import com.dontpanicapps.mostlyconnected.game.Points
import com.dontpanicapps.mostlyconnected.game.Profile
import com.dontpanicapps.mostlyconnected.game.Progress
import com.dontpanicapps.mostlyconnected.game.Settings
import com.dontpanicapps.mostlyconnected.game.Status
import com.dontpanicapps.mostlyconnected.game.ThemeMode
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull

/**
 * Salvataggio in JSON con numero di versione. La lettura tollera campi mancanti e valori sconosciuti:
 * un aggiornamento dell'app non deve mai far perdere stelle.
 */
object Codec {
    const val VERSION = 6

    // --- Progressi --------------------------------------------------------------------------

    fun encode(p: Progress): String = obj(
        "version" to num(VERSION),
        "stars" to JsonObject(p.stars.mapValues { num(it.value) }),
        "known" to JsonArray(p.known.map { text(it.key) }),
        "seen" to JsonArray(p.seen.map { text(it.key) }),
        "mastery" to JsonObject(p.mastery.entries.associate { (m, v) -> m.key to obj("plays" to num(v.plays), "score" to num(v.score)) }),
        "seriesRun" to num(p.seriesRun),
        "seriesBest" to num(p.seriesBest),
        "seriesPoints" to num(p.seriesPoints),
        "seriesScore" to num(p.seriesScore),
        "seriesTier" to num(p.seriesTier),
        "daily" to JsonObject(p.daily.entries.associate { (d, r) ->
            "$d" to obj("seconds" to num(r.seconds), "attempts" to num(r.attempts), "won" to JsonPrimitive(r.won), "points" to num(r.points), "band" to text(r.band.name))
        }),
        "packs" to JsonArray(p.packs.map { k ->
            obj(
                "title" to text(k.title), "levels" to JsonArray(k.levels.map(::shared)), "report" to JsonPrimitive(k.report), "mine" to JsonPrimitive(k.mine),
                "results" to JsonObject(k.results.entries.associate { (i, a) -> "$i" to attempt(a) }),
                "received" to JsonArray(k.received.map { r -> obj("name" to text(r.name), "results" to JsonArray(r.results.map(::attempt))) }),
            )
        }),
        "ownLevels" to JsonArray(p.ownLevels.map(::encodeLevel)),
        "openExam" to (p.openExam?.let { e -> obj("games" to JsonArray(e.games.map { parse(encode(it))!! }), "at" to num(e.at), "elapsed" to num(e.elapsed), "limit" to num(e.limit)) } ?: JsonNull),
        "bestGrade" to num(p.bestGrade),
        "exams" to num(p.exams),
        "openDaily" to (p.openDaily?.let { parse(encode(it)) } ?: JsonNull),
        "dailyPoints" to num(p.dailyPoints),
        "dailyWins" to num(p.dailyWins),
        "profile" to obj("name" to text(p.profile.name), "avatar" to text(p.profile.avatar.name)),
        "achievements" to JsonArray(p.achievements.map { text(it.name) }),
        "settings" to p.settings.let {
            obj(
                "sound" to JsonPrimitive(it.sound), "haptics" to JsonPrimitive(it.haptics), "noTimer" to JsonPrimitive(it.noTimer),
                "theme" to text(it.theme.name), "language" to text(it.language.name), "look" to text(it.look.name), "board" to text(it.board.name),
                "mascot" to JsonPrimitive(it.mascot), "online" to JsonPrimitive(it.online), "quiz" to JsonPrimitive(it.quiz), "reminder" to JsonPrimitive(it.reminder), "reminderHour" to num(it.reminderHour),
                "dailyReminder" to JsonPrimitive(it.dailyReminder), "reminderOffered" to JsonPrimitive(it.reminderOffered),
            )
        },
        "plays" to JsonArray(p.plays.map { text(it.name) }),
        "tools" to JsonArray(p.tools.map { text(it.name) }),
        "fresh" to JsonArray(p.fresh.map { text(it) }),
        "memory" to JsonObject(p.memory.entries.associate { (m, x) ->
            m.key to obj("s" to num(x.stability), "d" to num(x.difficulty), "first" to num(x.first), "last" to num(x.last), "due" to num(x.due), "reps" to num(x.reps), "lapses" to num(x.lapses))
        }),
        "hintDay" to num(p.hintDay),
        "hints" to JsonObject(p.hints.entries.associate { (w, n) -> "$w" to num(n) }),
        "calculatorSeen" to JsonPrimitive(p.calculatorSeen),
        "lastOpen" to num(p.lastOpen),
        "unlockAll" to JsonPrimitive(p.unlockAll),
    ).toString()

    fun progress(json: String?): Progress {
        val o = parse(json)?.let(::migrate) ?: return Progress()
        val s = o.child("settings")
        val d = Settings()
        val daily = o.child("daily").mapNotNull { (k, v) ->
            val r = v.obj()
            val seconds = r.int("seconds") ?: 0
            val attempts = r.int("attempts") ?: 0
            val won = r.bool("won") ?: false
            // I risultati salvati prima dei punti li ricevono adesso.
            k.toIntOrNull()?.let { it to DailyResult(seconds, attempts, won, r.int("points") ?: Points.daily(seconds, attempts, won), enum<DailyBand>(r["band"].string()) ?: DailyBand.BEGINNERS) }
        }.toMap()
        return Progress(
            stars = o.child("stars").mapNotNull { (k, v) -> v.int()?.let { k to it.coerceIn(1, 3) } }.toMap(),
            seen = o.list("seen").mapNotNull { e -> metric(e.string()) }.toSet(),
            known = o.list("known").mapNotNull { e -> metric(e.string()) }.toSet(),
            mastery = o.child("mastery").mapNotNull { (k, v) ->
                val m = metric(k) ?: return@mapNotNull null
                m to Mastery(v.obj().int("plays") ?: 0, v.obj().double("score") ?: 0.0)
            }.toMap(),
            seriesRun = o.int("seriesRun") ?: 0,
            seriesBest = o.int("seriesBest") ?: 0,
            // Prima ogni livello valeva 10 punti.
            seriesPoints = o.int("seriesPoints") ?: (Points.SERIES * (o.int("seriesRun") ?: 0)),
            seriesScore = o.int("seriesScore") ?: (Points.SERIES * (o.int("seriesBest") ?: 0)),
            // Chi giocava già riparte vicino al proprio record.
            seriesTier = (o.int("seriesTier") ?: maxOf(o.int("seriesRun") ?: 0, (o.int("seriesBest") ?: 0) - Progress.SERIES_DROP)).coerceIn(0, Progress.SERIES_TOP),
            daily = daily,
            packs = o.list("packs").mapNotNull { e -> runCatching { pack(e.obj()) }.getOrNull() },
            ownLevels = o.list("ownLevels").mapNotNull { e -> runCatching { level(e.obj()) }.getOrNull() },
            openExam = (o["openExam"] as? JsonObject)?.let { e ->
                val games = e.list("games").mapNotNull { game(it.toString()) }
                if (games.isEmpty()) null else Exam(games, (e.int("at") ?: 0).coerceIn(games.indices), e.double("elapsed") ?: 0.0, e.int("limit") ?: 600)
            },
            bestGrade = o.int("bestGrade") ?: 0,
            exams = o.int("exams") ?: 0,
            openDaily = (o["openDaily"] as? JsonObject)?.let { game(it.toString()) },
            dailyPoints = o.int("dailyPoints") ?: daily.values.sumOf { it.points },
            dailyWins = o.int("dailyWins") ?: daily.values.count { it.won },
            profile = o.child("profile").let { Profile(Profile.clean(it["name"].string().orEmpty()), enum<Avatar>(it["avatar"].string()) ?: Avatar.CALM) },
            achievements = o.list("achievements").mapNotNull { enum<Achievement>(it.string()) }.toSet(),
            settings = Settings(
                sound = s.bool("sound") ?: d.sound,
                haptics = s.bool("haptics") ?: d.haptics,
                noTimer = s.bool("noTimer") ?: d.noTimer,
                theme = enum<ThemeMode>(s["theme"].string()) ?: d.theme,
                reminder = s.bool("reminder") ?: d.reminder,
                dailyReminder = s.bool("dailyReminder") ?: d.dailyReminder,
                reminderOffered = s.bool("reminderOffered") ?: d.reminderOffered,
                reminderHour = (s.int("reminderHour") ?: d.reminderHour).coerceIn(0, 23),
                language = enum<Language>(s["language"].string()) ?: d.language,
                look = enum<NodeLook>(s["look"].string()) ?: d.look,
                board = enum<BoardStyle>(s["board"].string()) ?: d.board,
                mascot = s.bool("mascot") ?: d.mascot,
                online = s.bool("online") ?: d.online,
                quiz = s.bool("quiz") ?: d.quiz,
            ),
            plays = o.list("plays").mapNotNull { enum<Play>(it.string()) }.toSet(),
            tools = o.list("tools").mapNotNull { enum<LabTool>(it.string()) }.toSet(),
            fresh = o.list("fresh").mapNotNull { it.string() }.toSet(),
            memory = o.child("memory").mapNotNull { (k, v) ->
                val x = v.obj()
                val s = x.double("s")?.takeIf { it > 0 } ?: return@mapNotNull null
                val last = x.int("last") ?: return@mapNotNull null
                metric(k)?.let { it to Memory(s, (x.double("d") ?: 5.0).coerceIn(1.0, 10.0), x.int("first") ?: last, last, x.int("due") ?: last, x.int("reps") ?: 1, x.int("lapses") ?: 0) }
            }.toMap(),
            hintDay = o.int("hintDay") ?: 0,
            hints = o.child("hints").mapNotNull { (w, n) -> w.toIntOrNull()?.let { k -> n.int()?.let { k to it } } }.toMap(),
            calculatorSeen = o.bool("calculatorSeen") ?: false,
            lastOpen = o.int("lastOpen") ?: 0,
            unlockAll = o.bool("unlockAll") ?: false,
        )
    }

    /** Qui vanno le conversioni tra versioni successive del formato. */
    private fun migrate(o: JsonObject): JsonObject {
        val version = o.int("version") ?: 1
        val two = if (version < 2) toVersion2(o) else o
        val three = if (version < 3) toVersion3(two) else two
        val four = if (version < 4) toVersion4(three) else three
        val five = if (version < 5) toVersion5(four) else four
        return if (version < 6) toVersion6(five) else five
    }

    /** Versione 6: otto mondi nuovi in mezzo agli altri. Gli avvisi sui mondi non valgono più: hanno cambiato numero. */
    private fun toVersion6(o: JsonObject): JsonObject {
        val moved = mapOf(7 to 8, 8 to 10, 9 to 11, 10 to 13, 11 to 15, 12 to 16, 13 to 18, 14 to 19, 15 to 20, 16 to 21, 17 to 22, 18 to 24, 19 to 25, 20 to 27)
        val stars = o.child("stars").entries.associate { (id, n) ->
            val world = id.substringBefore('-').toIntOrNull()
            "${moved[world] ?: world}-${id.substringAfter('-')}" to n
        }
        return JsonObject(o + ("stars" to JsonObject(stars)) + ("hints" to JsonObject(emptyMap())) + ("fresh" to JsonArray(o.list("fresh").filter { it.string()?.startsWith("world:") != true })))
    }

    /** Versione 5: tre mondi nuovi in mezzo agli altri. Le stelle seguono il mondo in cui sono finiti i livelli. */
    private fun toVersion5(o: JsonObject): JsonObject {
        val moved = mapOf(11 to 13, 13 to 15, 14 to 17, 15 to 18, 16 to 19, 17 to 20)
        val stars = o.child("stars").entries.associate { (id, n) ->
            val world = id.substringBefore('-').toIntOrNull()
            "${moved[world] ?: world}-${id.substringAfter('-')}" to n
        }
        return JsonObject(o + ("stars" to JsonObject(stars)))
    }

    /** Versione 4: i legami forti entrano nel sesto mondo. */
    private fun toVersion4(o: JsonObject) =
        if (o.list("seen").none { it.string() == "assort" }) o else JsonObject(o + ("seen" to JsonArray(o.list("seen") + text("stc"))))

    /** Versione 3: misure nuove dentro mondi già giocati. Chi li conosceva non deve ritrovarli chiusi. */
    private fun toVersion3(o: JsonObject): JsonObject {
        val seen = o.list("seen").mapNotNull { it.string() }
        val added = listOf("dens" to "kavg", "bet" to "har", "dag" to "pr").filter { (old, _) -> old in seen }.map { text(it.second) }
        return JsonObject(o + ("seen" to JsonArray(o.list("seen") + added)))
    }

    /** Versione 2: quattro mondi nuovi si inseriscono tra i sei esistenti, che cambiano numero. */
    private fun toVersion2(o: JsonObject): JsonObject {
        val stars = o.child("stars").mapKeys { (id, _) -> newId(id) }
        return JsonObject(o + ("stars" to JsonObject(stars)))
    }

    private val Moved = mapOf("3" to "4", "4" to "5", "5" to "9", "6" to "10")
    private fun newId(id: String) = id.substringBefore('-').let { w -> (Moved[w] ?: w) + id.removePrefix(w) }

    // --- Partita in corso -------------------------------------------------------------------

    fun encode(s: GameState): String = obj(
        "version" to num(VERSION),
        "mode" to text(s.mode.name),
        "level" to encodeLevel(s.level),
        "positions" to JsonArray(s.positions.map { JsonArray(listOf(num(it.x), num(it.y))) }),
        "edges" to edges(s.edges),
        "undo" to JsonArray(s.undo.map(::edges)),
        "redo" to JsonArray(s.redo.map(::edges)),
        "elapsed" to num(s.elapsed),
        "timeLimit" to (s.timeLimit?.let { num(it) } ?: JsonNull),
        "timeGoal" to num(s.timeGoal),
        "attemptsLeft" to num(s.attemptsLeft),
        "probe" to JsonPrimitive(s.probe),
        "hintsUsed" to num(s.hintsUsed),
        "checked" to JsonPrimitive(s.checks != null),
        "selected" to num(s.selected),
        "status" to text(s.status.name),
        "tag" to num(s.tag),
        "marks" to marks(s.marks),
        "past" to JsonArray(s.past.map(::marks)),
        "future" to JsonArray(s.future.map(::marks)),
        "active" to num(s.active),
        "worth" to num(s.worth),
        "pack" to text(s.pack),
        "seenAt" to text("${s.seenAt}"),
    ).toString()

    /** Null se non c'è una partita o se non è più leggibile: meglio ricominciare che bloccarsi. */
    fun game(json: String?): GameState? = runCatching {
        val o = parse(json) ?: return null
        // Una partita salvata prima che i livelli cambiassero può non esistere più: si ricomincia dal livello.
        if ((o.int("version") ?: 1) < 6) return null
        val level = level(o.child("level"))
        val s = GameState(
            mode = Mode.valueOf(o["mode"].string()!!),
            level = level,
            positions = o.list("positions").map { p -> (p as JsonArray).let { Point(it[0].double()!!.toFloat(), it[1].double()!!.toFloat()) } },
            edges = o["edges"].edges(),
            undo = o.list("undo").map { it.edges() },
            redo = o.list("redo").map { it.edges() },
            elapsed = o.double("elapsed") ?: 0.0,
            timeLimit = o.int("timeLimit"),
            timeGoal = o.int("timeGoal") ?: 0,
            attemptsLeft = o.int("attemptsLeft")!!,
            probe = o.bool("probe") ?: false,
            hintsUsed = o.int("hintsUsed") ?: 0,
            selected = o.int("selected") ?: -1,
            status = Status.valueOf(o["status"].string()!!),
            tag = o.int("tag") ?: 0,
            marks = o["marks"].marks(),
            past = o.list("past").map { it.marks() },
            future = o.list("future").map { it.marks() },
            active = o.int("active") ?: 1,
            pack = o["pack"].string().orEmpty(),
            worth = o.int("worth") ?: Points.SERIES,
            seenAt = o["seenAt"].string()?.toLongOrNull() ?: 0,
        )
        require(s.positions.size == level.shape.n && s.selected < level.constraints.size)
        if (o.bool("checked") == true) s.copy(checks = s.evaluate()) else s
    }.getOrNull()

    private fun attempt(a: Attempt) = ints(listOf(if (a.won) 1 else 0, a.seconds, a.tries, a.hints))
    private fun JsonElement.attempt() = (this as JsonArray).map { it.int()!! }.let { Attempt(it[0] == 1, it[1], it[2], it[3]) }

    /** I livelli del viaggio si salvano per nome: seguono le correzioni. */
    private fun shared(l: Level): JsonElement = if (Workshelf.isOwn(l)) encodeLevel(l) else text(l.id)
    private fun pack(o: JsonObject) = Pack(
        o["title"].string().orEmpty(), o.list("levels").map { e -> if (e is JsonObject) level(e) else Content.level(e.string()!!)!! }, o.bool("report") ?: false, o.bool("mine") ?: false,
        o.child("results").entries.associate { (i, a) -> i.toInt() to a.attempt() },
        o.list("received").map { r -> Report(r.obj()["name"].string().orEmpty(), r.obj().list("results").map { it.attempt() }) },
    )

    private fun encodeLevel(l: Level) = obj(
        "id" to text(l.id),
        "nodes" to num(l.shape.n),
        "directed" to JsonPrimitive(l.shape.directed),
        "sideA" to JsonArray(l.shape.sideA.map { num(it) }),
        "maxEdges" to num(l.maxEdges),
        "constraints" to JsonArray(l.constraints.map {
            obj("t" to text(it.type.key), "a" to num(it.a), "b" to num(it.b), "v" to num(it.v), "p" to num(it.p), "q" to num(it.q))
        }),
        "solution" to edges(l.solution),
        "typeB" to JsonArray(l.shape.typeB.map { num(it) }),
        "play" to text(l.play.name),
        "given" to edges(l.given),
        "answer" to marks(l.answer),
        "cutsEdges" to JsonPrimitive(l.cutsEdges),
        "layout" to JsonArray(l.layout.map { JsonArray(listOf(num(it.first), num(it.second))) }),
        "setting" to l.setting.let { s ->
            obj(
                "times" to JsonArray(l.given.mapNotNull { s.times[it] }.map { num(it) }), "before" to ints(s.before), "groups" to num(s.groups),
                "opinions" to ints(s.opinions), "confidence" to num(s.confidence), "sources" to ints(s.sources),
                "thresholds" to ints(s.thresholds), "blocked" to ints(s.blocked), "matrix" to JsonArray(s.matrix.map(::ints)), "sets" to JsonArray(s.sets.map(::ints)),
                "signs" to edges(s.signs), "fixed" to edges(s.fixed), "weights" to JsonArray(l.given.mapNotNull { s.weights[it] }.map { num(it) }), "layers" to JsonArray(l.given.mapNotNull { s.layers[it] }.map { num(it) }),
                "loads" to ints(s.loads), "limits" to ints(s.limits),
            )
        },
    )

    private fun marks(m: Marks) = obj(
        "trail" to JsonArray(m.trail.map { num(it) }), "nodes" to JsonArray(m.nodes.map { num(it) }), "edges" to edges(m.edges),
        "pairs" to JsonObject(m.pairs.entries.associate { (i, e) -> "$i" to JsonArray(listOf(num(e.u), num(e.v))) }),
        "colours" to ints(m.colours), "moves" to edges(m.moves), "sets" to JsonArray(m.sets.map(::ints)),
        "cells" to ints(m.cells), "order" to ints(m.order), "answers" to JsonArray(m.answers.map { (i, x) -> ints(listOf(i, x)) }),
    )

    private fun JsonElement?.marks(): Marks = obj().let { o ->
        Marks(
            o.list("trail").mapNotNull { it.int() }, o.list("nodes").mapNotNull { it.int() }, (o["edges"] ?: JsonArray(emptyList())).edges(),
            o.child("pairs").entries.associate { (i, e) -> i.toInt() to JsonArray(listOf(e)).edges().first() },
            o.list("colours").mapNotNull { it.int() }, (o["moves"] ?: JsonArray(emptyList())).edges(), o.rows("sets"),
            o.list("cells").mapNotNull { it.int() }, o.list("order").mapNotNull { it.int() }, o.rows("answers").associate { (i, x) -> i to x },
        )
    }

    private fun level(o: JsonObject) = Level(
        id = o["id"].string()!!,
        shape = Shape(o.int("nodes")!!, o.bool("directed") ?: false, o.list("sideA").mapNotNull { it.int() }.toSet(), o.list("typeB").mapNotNull { it.int() }.toSet()),
        maxEdges = o.int("maxEdges")!!,
        constraints = o.list("constraints").map { e ->
            val c = e.obj()
            Constraint(ConstraintType.of(c["t"].string()!!), c.int("a")!!, c.int("b")!!, c.int("v")!!, c.int("p")!!, c.int("q")!!)
        },
        solution = o["solution"].edges(),
        play = Play.valueOf(o["play"].string()!!),
        given = o["given"].edges(),
        answer = o["answer"].marks(),
        cutsEdges = o.bool("cutsEdges") ?: false,
        layout = o.list("layout").map { p -> (p as JsonArray).let { it[0].double()!!.toFloat() to it[1].double()!!.toFloat() } },
        setting = o.child("setting").let { s ->
            Setting(
                o["given"].edges().zip(s.list("times").mapNotNull { it.int() }).toMap(), s.list("before").mapNotNull { it.int() }, s.int("groups") ?: 0,
                s.list("opinions").mapNotNull { it.int() }, s.int("confidence") ?: 0, s.list("sources").mapNotNull { it.int() },
                s.list("thresholds").mapNotNull { it.int() }, s.list("blocked").mapNotNull { it.int() }, s.rows("matrix"), s.rows("sets"),
                (s["signs"] ?: JsonArray(emptyList())).edges(), (s["fixed"] ?: JsonArray(emptyList())).edges(), o["given"].edges().zip(s.list("weights").mapNotNull { it.int() }).toMap(),
                o["given"].edges().zip(s.list("layers").mapNotNull { it.int() }).toMap(), s.list("loads").mapNotNull { it.int() }, s.list("limits").mapNotNull { it.int() },
            )
        },
    )

    // --- Utilità ----------------------------------------------------------------------------

    private fun parse(json: String?) = json?.let { runCatching { Json.parseToJsonElement(it) as? JsonObject }.getOrNull() }
    private fun obj(vararg p: Pair<String, JsonElement>) = JsonObject(p.toMap())
    private fun num(x: Number) = JsonPrimitive(x)
    private fun text(s: String) = JsonPrimitive(s)
    private fun JsonObject.rows(key: String) = list(key).map { s -> (s as JsonArray).mapNotNull { it.int() } }
    private fun ints(l: List<Int>) = JsonArray(l.map { num(it) })
    private fun edges(l: List<Edge>) = JsonArray(l.map { JsonArray(listOf(num(it.u), num(it.v))) })
    private fun metric(key: String?) = Metric.entries.firstOrNull { it.key == key }
    private inline fun <reified T : Enum<T>> enum(name: String?) = enumValues<T>().firstOrNull { it.name == name }

    private fun JsonElement?.obj() = this as? JsonObject ?: JsonObject(emptyMap())
    private fun JsonElement?.string() = (this as? JsonPrimitive)?.contentOrNull
    private fun JsonElement?.int() = (this as? JsonPrimitive)?.intOrNull
    private fun JsonElement?.double() = (this as? JsonPrimitive)?.doubleOrNull
    private fun JsonElement?.edges() = (this as JsonArray).map { e -> (e as JsonArray).let { Edge(it[0].int()!!, it[1].int()!!) } }
    private fun JsonObject.child(k: String) = this[k].obj()
    private fun JsonObject.list(k: String) = this[k] as? JsonArray ?: JsonArray(emptyList())
    private fun JsonObject.int(k: String) = this[k].int()
    private fun JsonObject.double(k: String) = this[k].double()
    private fun JsonObject.bool(k: String) = (this[k] as? JsonPrimitive)?.booleanOrNull
}
