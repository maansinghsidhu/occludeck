package io.appfactory.occludeck.data.anki

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.graphics.Bitmap
import io.appfactory.occludeck.data.local.CardEntity
import io.appfactory.occludeck.data.repository.DeckRepository
import io.appfactory.occludeck.data.repository.StudyRepository
import io.appfactory.occludeck.domain.fsrs.Fsrs5
import io.appfactory.occludeck.domain.model.Card
import io.appfactory.occludeck.domain.model.CardState
import io.appfactory.occludeck.domain.model.CardType
import io.appfactory.occludeck.domain.model.MaskJson
import io.appfactory.occludeck.domain.model.OcclusionMask
import io.appfactory.occludeck.domain.text.ClozeEngine
import io.appfactory.occludeck.domain.text.HtmlText
import io.appfactory.occludeck.platform.ImageStore
import io.appfactory.occludeck.platform.OcclusionRenderOptions
import io.appfactory.occludeck.platform.OcclusionRenderer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

private const val FIELD_SEP = '\u001f'
private const val BASIC_MODEL = 1_700_000_000_001L
private const val CLOZE_MODEL = 1_700_000_000_002L
private const val DATA_PREFIX = "occludeck:"

data class ApkgImportResult(val decks: Int, val cards: Int, val skipped: Int, val images: Int)

private class MediaEntry(val name: String, val file: File)

/** Writes a standard legacy Anki package (`collection.anki2` + media) that Anki / AnkiDroid can open. */
class ApkgExporter(private val context: Context, private val images: ImageStore) {
    suspend fun export(cards: List<Card>, deckNames: Map<Long, String>, out: OutputStream): Int =
        withContext(Dispatchers.IO) {
            val tmp = File(context.cacheDir, "apkg-${UUID.randomUUID()}").apply { mkdirs() }
            try {
                val dbFile = File(tmp, "collection.anki2")
                val media = mutableListOf<MediaEntry>()
                val notes = writeCollection(dbFile, tmp, cards, deckNames, media)
                ZipOutputStream(out.buffered()).use { zip ->
                    writeZipEntry(zip, "collection.anki2", dbFile)
                    val mediaJson = JSONObject()
                    media.forEachIndexed { index, entry ->
                        mediaJson.put(index.toString(), entry.name)
                        writeZipEntry(zip, index.toString(), entry.file)
                    }
                    zip.putNextEntry(ZipEntry("media"))
                    zip.write(mediaJson.toString().toByteArray())
                    zip.closeEntry()
                }
                notes
            } finally {
                tmp.deleteRecursively()
            }
        }

    private fun writeZipEntry(zip: ZipOutputStream, name: String, file: File) {
        zip.putNextEntry(ZipEntry(name))
        file.inputStream().use { it.copyTo(zip) }
        zip.closeEntry()
    }

    private fun writeCollection(
        dbFile: File,
        tmp: File,
        cards: List<Card>,
        deckNames: Map<Long, String>,
        media: MutableList<MediaEntry>,
    ): Int {
        val nowSec = System.currentTimeMillis() / 1000
        val crt = nowSec - nowSec % 86_400
        val db = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        return try {
            SCHEMA.forEach { db.execSQL(it) }
            val decksJson = JSONObject().put("1", deckJson(1, "Default", nowSec))
            deckNames.forEach { (id, name) -> decksJson.put((id + 1).toString(), deckJson(id + 1, name, nowSec)) }
            db.execSQL(
                "INSERT INTO col VALUES(1, ?, ?, ?, 11, 0, 0, 0, ?, ?, ?, ?, '{}')",
                arrayOf<Any>(
                    crt,
                    nowSec,
                    nowSec * 1000,
                    confJson(),
                    modelsJson(nowSec).toString(),
                    decksJson.toString(),
                    dconfJson(),
                ),
            )
            val writer = CollectionWriter(db, tmp, images, media, nowSec, crt)
            writer.writeCards(cards)
        } finally {
            db.close()
        }
    }

    private fun deckJson(id: Long, name: String, now: Long) = JSONObject()
        .put("id", id).put("name", name).put("mod", now).put("usn", -1)
        .put("lrnToday", JSONArray(listOf(0, 0))).put("revToday", JSONArray(listOf(0, 0)))
        .put("newToday", JSONArray(listOf(0, 0))).put("timeToday", JSONArray(listOf(0, 0)))
        .put("collapsed", false).put("browserCollapsed", false).put("desc", "").put("dyn", 0)
        .put("conf", 1).put("extendNew", 10).put("extendRev", 50)

    private fun confJson() = JSONObject()
        .put("nextPos", 1).put("estTimes", true).put("activeDecks", JSONArray(listOf(1)))
        .put("sortType", "noteFld").put("timeLim", 0).put("sortBackwards", false).put("addToCur", true)
        .put("curDeck", 1).put("newBury", true).put("newSpread", 0).put("dueCounts", true)
        .put("curModel", BASIC_MODEL.toString()).put("collapseTime", 1200).toString()

    private fun dconfJson(): String {
        val newCfg = JSONObject()
            .put("bury", true).put("delays", JSONArray(listOf(1, 10)))
            .put("initialFactor", 2500).put("ints", JSONArray(listOf(1, 4, 0)))
            .put("order", 1).put("perDay", 20)
        val revCfg = JSONObject()
            .put("bury", true).put("ease4", 1.3).put("ivlFct", 1)
            .put("maxIvl", 36500).put("perDay", 200).put("hardFactor", 1.2)
        val lapseCfg = JSONObject()
            .put("delays", JSONArray(listOf(10))).put("leechAction", 1)
            .put("leechFails", 8).put("minInt", 1).put("mult", 0)
        return JSONObject().put(
            "1",
            JSONObject()
                .put("id", 1).put("mod", 0).put("name", "Default").put("usn", 0).put("maxTaken", 60)
                .put("autoplay", true).put("timer", 0).put("replayq", true).put("dyn", false)
                .put("new", newCfg).put("rev", revCfg).put("lapse", lapseCfg),
        ).toString()
    }

    private fun modelsJson(now: Long): JSONObject {
        fun fld(name: String, ord: Int) = JSONObject().put("name", name).put("ord", ord).put("sticky", false)
            .put("rtl", false).put("font", "Arial").put("size", 20).put("media", JSONArray())

        fun tmpl(name: String, q: String, a: String) = JSONObject().put("name", name).put("ord", 0).put("qfmt", q)
            .put("afmt", a).put("bqfmt", "").put("bafmt", "").put("did", JSONObject.NULL)
            .put("bfont", "").put("bsize", 0)

        fun model(id: Long, name: String, type: Int, flds: List<String>, t: JSONObject, req: String) = JSONObject()
            .put("id", id).put("name", name).put("type", type).put("mod", now).put("usn", -1).put("sortf", 0)
            .put("did", 1).put("tags", JSONArray()).put("vers", JSONArray())
            .put("flds", JSONArray(flds.mapIndexed { i, n -> fld(n, i) })).put("tmpls", JSONArray(listOf(t)))
            .put("css", CARD_CSS)
            .put("latexPre", LATEX_PRE)
            .put("latexPost", "\\end{document}").put("req", JSONArray(req))

        val basicTmpl = tmpl("Card 1", "{{Front}}", "{{FrontSide}}<hr id=answer>{{Back}}")
        val clozeTmpl = tmpl("Cloze", "{{cloze:Text}}", "{{cloze:Text}}<br>{{Back Extra}}")
        val basicModel =
            model(BASIC_MODEL, "OccluDeck Basic", 0, listOf("Front", "Back"), basicTmpl, "[[0,\"any\",[0]]]")
        val clozeModel =
            model(CLOZE_MODEL, "OccluDeck Cloze", 1, listOf("Text", "Back Extra"), clozeTmpl, "[[0,\"all\",[0]]]")
        return JSONObject()
            .put(BASIC_MODEL.toString(), basicModel)
            .put(CLOZE_MODEL.toString(), clozeModel)
    }

    private companion object {
        const val CARD_CSS =
            ".card { font-family: serif; font-size: 20px; text-align: center; " +
                "color: #1E3A5F; background-color: #FAF7F0; } img { max-width: 100%; }"
        const val LATEX_PRE =
            "\\documentclass[12pt]{article}\n\\special{papersize=3in,5in}\n" +
                "\\usepackage[utf8]{inputenc}\n\\usepackage{amssymb,amsmath}\n\\pagestyle{empty}\n" +
                "\\setlength{\\parindent}{0in}\n\\begin{document}\n"

        val SCHEMA =
            listOf(
                "CREATE TABLE col (id integer primary key, crt integer not null, mod integer not null, " +
                    "scm integer not null, ver integer not null, dty integer not null, usn integer not null, " +
                    "ls integer not null, conf text not null, models text not null, decks text not null, " +
                    "dconf text not null, tags text not null)",
                "CREATE TABLE notes (id integer primary key, guid text not null, mid integer not null, " +
                    "mod integer not null, usn integer not null, tags text not null, flds text not null, " +
                    "sfld integer not null, csum integer not null, flags integer not null, data text not null)",
                "CREATE TABLE cards (id integer primary key, nid integer not null, did integer not null, " +
                    "ord integer not null, mod integer not null, usn integer not null, type integer not null, " +
                    "queue integer not null, due integer not null, ivl integer not null, factor integer not null, " +
                    "reps integer not null, lapses integer not null, left integer not null, odue integer not null, " +
                    "odid integer not null, flags integer not null, data text not null)",
                "CREATE TABLE revlog (id integer primary key, cid integer not null, usn integer not null, " +
                    "ease integer not null, ivl integer not null, lastIvl integer not null, factor integer not null, " +
                    "time integer not null, type integer not null)",
                "CREATE TABLE graves (usn integer not null, oid integer not null, type integer not null)",
                "CREATE INDEX ix_notes_usn on notes (usn)",
                "CREATE INDEX ix_cards_usn on cards (usn)",
                "CREATE INDEX ix_cards_nid on cards (nid)",
                "CREATE INDEX ix_cards_sched on cards (did, queue, due)",
                "CREATE INDEX ix_notes_csum on notes (csum)",
            )
    }
}

private class CollectionWriter(
    private val db: SQLiteDatabase,
    private val tmp: File,
    private val images: ImageStore,
    private val media: MutableList<MediaEntry>,
    private val nowSec: Long,
    private val crt: Long,
) {
    private var nextId = System.currentTimeMillis()
    private var noteCount = 0
    private var position = 1
    private val mediaByPath = mutableMapOf<String, String>()

    fun writeCards(cards: List<Card>): Int {
        val clozeGroups = cards.filter { it.type == CardType.CLOZE }.groupBy { it.groupId }
        for (card in cards) {
            when (card.type) {
                CardType.BASIC -> writeBasic(card)
                CardType.CLOZE -> {
                    val group = clozeGroups[card.groupId]
                    if (group?.firstOrNull()?.id == card.id) writeClozeGroup(card, group)
                }
                CardType.OCCLUSION -> writeOcclusion(card)
            }
        }
        return noteCount
    }

    private fun writeBasic(card: Card) {
        val img = imageMedia(card.imagePath.orEmpty())
        val front = (img?.let { "<img src=\"$it\"><br>" } ?: "") + HtmlText.plainToHtml(card.front)
        val nid = nextId++
        insertNote(nid, card.groupId, BASIC_MODEL, listOf(front, HtmlText.plainToHtml(card.back)), "")
        insertCard(nid, card.deckId, 0, card, position++)
    }

    private fun writeClozeGroup(leader: Card, group: List<Card>) {
        val nid = nextId++
        val fields = listOf(HtmlText.plainToHtml(leader.front), HtmlText.plainToHtml(leader.back))
        insertNote(nid, leader.groupId, CLOZE_MODEL, fields, "")
        group.forEach { c -> insertCard(nid, c.deckId, (c.clozeIndex - 1).coerceAtLeast(0), c, position++) }
    }

    private fun writeOcclusion(card: Card) {
        val source = images.load(card.imagePath) ?: return
        try {
            val srcName = imageMedia(card.imagePath.orEmpty()) ?: return
            val q = File(tmp, "q_${card.id}.jpg")
            val a = File(tmp, "a_${card.id}.jpg")
            fun writeRendered(outFile: File, reveal: Boolean) {
                val opts = OcclusionRenderOptions(card.activeMask, reveal = reveal, hideAll = card.hideAll)
                val rendered = OcclusionRenderer.render(source, card.masks, opts)
                try {
                    FileOutputStream(outFile).use { rendered.compress(Bitmap.CompressFormat.JPEG, 88, it) }
                } finally {
                    if (!rendered.isRecycled) rendered.recycle()
                }
            }
            writeRendered(q, reveal = false)
            writeRendered(a, reveal = true)
            val qName = addMedia(q, "od_q_${card.id}.jpg")
            val aName = addMedia(a, "od_a_${card.id}.jpg")
            val label = card.activeMaskOrNull?.label.orEmpty()
            val data =
                DATA_PREFIX +
                    JSONObject()
                        .put("img", srcName)
                        .put("active", card.activeMask)
                        .put("hideAll", card.hideAll)
                        .put("title", card.front)
                        .put("masks", JSONArray(MaskJson.encode(card.masks)))
                        .toString()
            val nid = nextId++
            val fields =
                listOf(
                    "<img src=\"$qName\"><br>${HtmlText.plainToHtml(card.front)}",
                    "<img src=\"$aName\"><br>${HtmlText.plainToHtml(label)}",
                )
            insertNote(nid, "${card.groupId}-${card.activeMask}", BASIC_MODEL, fields, data)
            insertCard(nid, card.deckId, 0, card, position++)
        } finally {
            if (!source.isRecycled) source.recycle()
        }
    }

    private fun addMedia(file: File, name: String): String {
        media += MediaEntry(name, file)
        return name
    }

    private fun imageMedia(path: String): String? = mediaByPath.getOrPut(path) {
        val f = File(path)
        if (!f.exists()) return@getOrPut ""
        addMedia(f, "od_${CRC32().apply { update(path.toByteArray()) }.value}.jpg")
    }.ifBlank { null }

    private fun insertNote(nid: Long, guid: String, mid: Long, fields: List<String>, data: String) {
        val sfld = HtmlText.strip(fields.first())
        val crc = CRC32().apply { update(sfld.toByteArray()) }.value
        val flds = fields.joinToString(FIELD_SEP.toString())
        db.execSQL(
            "INSERT INTO notes VALUES(?, ?, ?, ?, -1, ?, ?, ?, ?, 0, ?)",
            arrayOf<Any>(nid, guid, mid, nowSec, " occludeck ", flds, sfld, crc, data),
        )
        noteCount++
    }

    private fun insertCard(nid: Long, deckId: Long, ord: Int, card: Card, pos: Int) {
        val review = card.state == CardState.REVIEW
        val ivl = if (review) card.stability.toInt().coerceAtLeast(1) else 0
        val dueValue = if (review) ((card.due / 1000 - crt) / 86_400).toInt().coerceAtLeast(0) else pos
        db.execSQL(
            "INSERT INTO cards VALUES(?, ?, ?, ?, ?, -1, ?, ?, ?, ?, 2500, ?, ?, 0, 0, 0, 0, '')",
            arrayOf<Any>(
                nextId++, nid, deckId + 1, ord, nowSec,
                if (review) 2 else 0, if (review) 2 else 0, dueValue, ivl, card.reps, card.lapses,
            ),
        )
    }
}

/** Reads `.apkg` packages (legacy `collection.anki2` / `collection.anki21`) into the local library. */
class ApkgImporter(
    private val context: Context,
    private val decks: DeckRepository,
    private val study: StudyRepository,
    private val images: ImageStore,
) {
    suspend fun import(input: InputStream, fallbackDeckName: String = "Imported deck"): Result<ApkgImportResult> =
        withContext(Dispatchers.IO) {
            val tmp = File(context.cacheDir, "apkg-in-${UUID.randomUUID()}").apply { mkdirs() }
            try {
                runCatching { importInto(tmp, input, fallbackDeckName) }
            } finally {
                tmp.deleteRecursively()
            }
        }

    private fun extract(tmp: File, input: InputStream) {
        var total = 0L
        var entryCount = 0
        ZipInputStream(input.buffered()).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                entryCount++
                require(entryCount <= MAX_ENTRY_COUNT) { "Package contains too many entries" }
                val safeName = entry.name.takeIf { !entry.isDirectory && isSafeEntryName(it) }
                if (safeName != null) {
                    total = copyZipEntry(zip, File(tmp, safeName), total)
                }
                entry = zip.nextEntry
            }
        }
    }

    private fun isSafeEntryName(name: String): Boolean =
        name.isNotBlank() && !name.contains('/') && !name.contains('\\') && !name.contains("..")

    private fun copyZipEntry(zip: ZipInputStream, dest: File, runningTotal: Long): Long {
        var total = runningTotal
        FileOutputStream(dest).use { out ->
            val buf = ByteArray(BUFFER)
            while (true) {
                val n = zip.read(buf)
                if (n < 0) break
                total += n
                require(total <= MAX_TOTAL_BYTES) { "Package is too large" }
                out.write(buf, 0, n)
            }
        }
        return total
    }

    private suspend fun importInto(tmp: File, input: InputStream, fallbackDeckName: String): ApkgImportResult {
        extract(tmp, input)
        val collection = resolveCollectionFile(tmp)
        val fileByName = buildMediaLookup(tmp)
        val importedImages = mutableMapOf<String, String?>()

        fun imagePath(name: String?): String? {
            if (name.isNullOrBlank()) return null
            return importedImages.getOrPut(name) {
                fileByName[name]?.takeIf { it.exists() }?.let { images.importFile(it) }
            }
        }

        val db = SQLiteDatabase.openDatabase(collection.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
        return try {
            val colMeta = AnkiNoteMapper.readColMeta(db)
            val notes = AnkiNoteMapper.readNotes(db)
            importCardCursor(db, colMeta, notes, fallbackDeckName, ::imagePath, importedImages)
        } finally {
            db.close()
        }
    }

    private fun resolveCollectionFile(tmp: File): File {
        val legacy = listOf("collection.anki21", "collection.anki2").map { File(tmp, it) }.firstOrNull { it.exists() }
        require(legacy != null || !File(tmp, "collection.anki21b").exists()) {
            "This package uses Anki's newest format. In Anki, export again with 'Support older Anki versions' enabled."
        }
        return requireNotNull(legacy) { "Not an Anki package: collection.anki2 is missing." }
    }

    private fun buildMediaLookup(tmp: File): Map<String, File> {
        val mediaFile = File(tmp, "media")
        if (!mediaFile.exists() || mediaFile.length() > MAX_MEDIA_JSON_BYTES) return emptyMap()
        val raw = mediaFile.readText().ifBlank { "{}" }
        return runCatching {
            val mediaMap = JSONObject(raw)
            val fileByName = mutableMapOf<String, File>()
            mediaMap.keys().forEach { idx ->
                val name = mediaMap.optString(idx)
                if (name.isNotBlank() && isSafeEntryName(idx)) {
                    fileByName[name] = File(tmp, idx)
                }
            }
            fileByName
        }.getOrElse { emptyMap() }
    }

    @Suppress("LongParameterList")
    private suspend fun importCardCursor(
        db: SQLiteDatabase,
        colMeta: ColMeta,
        notes: Map<Long, NoteRow>,
        fallbackDeckName: String,
        imagePath: (String?) -> String?,
        importedImages: Map<String, String?>,
    ): ApkgImportResult {
        val deckIds = mutableMapOf<String, Long>()
        val batch = mutableListOf<CardEntity>()
        val seenGuids = mutableSetOf<String>()
        var created = 0
        var skipped = 0
        val now = System.currentTimeMillis()
        val sql = "SELECT nid, did, ord, type, queue, due, ivl, reps, lapses FROM cards ORDER BY id"
        db.rawQuery(sql, null).use { c ->
            while (c.moveToNext()) {
                val entity =
                    importCursorRow(c, colMeta, notes, deckIds, seenGuids, fallbackDeckName, now, imagePath)
                if (entity == null) {
                    skipped++
                    continue
                }
                batch += entity
                created++
                if (batch.size >= BATCH_SIZE) {
                    study.insertRawBatch(batch.toList())
                    batch.clear()
                }
            }
        }
        if (batch.isNotEmpty()) {
            study.insertRawBatch(batch)
        }
        return ApkgImportResult(
            decks = deckIds.size,
            cards = created,
            skipped = skipped,
            images = importedImages.values.count { it != null },
        )
    }

    @Suppress("LongParameterList")
    private suspend fun importCursorRow(
        c: android.database.Cursor,
        colMeta: ColMeta,
        notes: Map<Long, NoteRow>,
        deckIds: MutableMap<String, Long>,
        seenGuids: MutableSet<String>,
        fallbackDeckName: String,
        now: Long,
        imagePath: (String?) -> String?,
    ): CardEntity? {
        var result: CardEntity? = null
        val note = notes[c.getLong(0)]
        val ord = c.getInt(2)
        val guid = note?.let { "${it.guid}:$ord" }?.takeIf { seenGuids.add(it) && !study.hasGuid(it) }
        if (note != null && guid != null) {
            val rawDeck = colMeta.deckNames[c.getLong(1)].orEmpty()
            val deckName = if (rawDeck.isBlank() || rawDeck == "Default") fallbackDeckName else rawDeck
            val deckId = deckIds.getOrPut(deckName) { decks.getOrCreateDeck(deckName) }
            val built =
                AnkiNoteMapper.buildCardEntity(
                    note = note,
                    model = colMeta.models[note.mid],
                    deckId = deckId,
                    ord = ord,
                    now = now,
                    guid = guid,
                    imagePath = imagePath,
                )
            if (built != null) {
                result =
                    AnkiNoteMapper.applyScheduling(
                        built,
                        colMeta.crt,
                        c.getInt(3),
                        c.getInt(4),
                        c.getLong(5),
                        c.getInt(6),
                        c.getInt(7),
                        c.getInt(8),
                    )
            }
        }
        return result
    }

    private companion object {
        const val BUFFER = 16 * 1024
        const val BATCH_SIZE = 250
        const val MAX_TOTAL_BYTES = 150L * 1024 * 1024
        const val MAX_ENTRY_COUNT = 10_000
        const val MAX_MEDIA_JSON_BYTES = 16L * 1024 * 1024
    }

    private class NoteRow(val guid: String, val mid: Long, val fields: List<String>, val data: String)

    private class ModelInfo(val name: String, val type: Int, val fieldNames: List<String>)

    private class ColMeta(val crt: Long, val models: Map<Long, ModelInfo>, val deckNames: Map<Long, String>)

    private object AnkiNoteMapper {
        fun readColMeta(db: SQLiteDatabase): ColMeta {
            var crt = 0L
            val models = mutableMapOf<Long, ModelInfo>()
            val deckNames = mutableMapOf<Long, String>()
            db.rawQuery("SELECT crt, models, decks FROM col LIMIT 1", null).use { c ->
                if (c.moveToFirst()) {
                    crt = c.getLong(0)
                    runCatching {
                        val mj = JSONObject(if (c.isNull(1)) "{}" else c.getString(1).orEmpty().ifBlank { "{}" })
                        mj.keys().forEach { key ->
                            val id = key.toLongOrNull() ?: return@forEach
                            val m = mj.optJSONObject(key) ?: return@forEach
                            val flds = m.optJSONArray("flds") ?: JSONArray()
                            val names = (0 until flds.length()).mapNotNull { flds.optJSONObject(it)?.optString("name") }
                            models[id] = ModelInfo(m.optString("name"), m.optInt("type"), names)
                        }
                    }
                    runCatching {
                        val dj = JSONObject(if (c.isNull(2)) "{}" else c.getString(2).orEmpty().ifBlank { "{}" })
                        dj.keys().forEach { key ->
                            val id = key.toLongOrNull() ?: return@forEach
                            deckNames[id] = dj.optJSONObject(key)?.optString("name").orEmpty()
                        }
                    }
                }
            }
            return ColMeta(crt, models, deckNames)
        }

        fun readNotes(db: SQLiteDatabase): Map<Long, NoteRow> {
            val notes = mutableMapOf<Long, NoteRow>()
            db.rawQuery("SELECT id, guid, mid, flds, data FROM notes", null).use { c ->
                while (c.moveToNext()) {
                    val guid = if (c.isNull(1)) "" else c.getString(1).orEmpty()
                    val rawFlds = if (c.isNull(3)) "" else c.getString(3).orEmpty()
                    val data = if (c.isNull(4)) "" else c.getString(4).orEmpty()
                    if (guid.isNotBlank()) {
                        notes[c.getLong(0)] = NoteRow(guid, c.getLong(2), rawFlds.split(FIELD_SEP), data)
                    }
                }
            }
            return notes
        }

        @Suppress("LongParameterList")
        fun buildCardEntity(
            note: NoteRow,
            model: ModelInfo?,
            deckId: Long,
            ord: Int,
            now: Long,
            guid: String,
            imagePath: (String?) -> String?,
        ): CardEntity? {
            val fields = note.fields
            val field0 = fields.getOrElse(0) { "" }
            val field1 = fields.getOrElse(1) { "" }
            val common =
                CardEntity(
                    deckId = deckId,
                    type = CardType.BASIC.name,
                    front = "",
                    back = "",
                    groupId = "anki-${note.guid}",
                    createdAt = now,
                    ankiGuid = guid,
                )
            return when {
                note.data.startsWith(DATA_PREFIX) -> parseOccluDeckData(note.data, common, imagePath)
                model != null && (model.name.contains("occlusion", true) || "Occlusion" in model.fieldNames) ->
                    parseNativeOcclusionCard(note, model, ord, common, imagePath)
                model?.type == 1 -> {
                    val text = HtmlText.strip(field0)
                    if (ClozeEngine.hasCloze(text)) {
                        common.copy(
                            type = CardType.CLOZE.name,
                            front = text,
                            back = HtmlText.strip(field1),
                            clozeIndex = ord + 1,
                        )
                    } else {
                        null
                    }
                }
                else -> parseBasicCard(model, ord, field0, field1, common, imagePath)
            }
        }

        private fun parseOccluDeckData(
            rawData: String,
            common: CardEntity,
            imagePath: (String?) -> String?,
        ): CardEntity? {
            val json = runCatching { JSONObject(rawData.removePrefix(DATA_PREFIX)) }.getOrNull() ?: return null
            val path = imagePath(json.optString("img"))
            val masks = MaskJson.decode(json.optJSONArray("masks")?.toString())
            return if (path != null && masks.isNotEmpty()) {
                common.copy(
                    type = CardType.OCCLUSION.name,
                    front = json.optString("title"),
                    imagePath = path,
                    masksJson = MaskJson.encode(masks),
                    activeMask = json.optInt("active"),
                    hideAll = json.optBoolean("hideAll", false),
                    groupId = "anki-img-${json.optString("img")}",
                )
            } else {
                null
            }
        }

        private fun parseNativeOcclusionCard(
            note: NoteRow,
            model: ModelInfo,
            ord: Int,
            common: CardEntity,
            imagePath: (String?) -> String?,
        ): CardEntity? {
            val occIdx = model.fieldNames.indexOf("Occlusion").coerceAtLeast(0)
            val imgIdx = model.fieldNames.indexOf("Image").let { if (it < 0) 1 else it }
            val headerIdx = model.fieldNames.indexOf("Header")
            val masks = parseNativeOcclusion(note.fields.getOrElse(occIdx) { "" })
            val path = imagePath(HtmlText.firstImage(note.fields.getOrElse(imgIdx) { "" }))
            return if (path != null && masks.isNotEmpty()) {
                common.copy(
                    type = CardType.OCCLUSION.name,
                    front = if (headerIdx >= 0) HtmlText.strip(note.fields.getOrElse(headerIdx) { "" }) else "",
                    imagePath = path,
                    masksJson = MaskJson.encode(masks),
                    activeMask = ord + 1,
                    groupId = "anki-io-${note.guid}",
                )
            } else {
                null
            }
        }

        @Suppress("LongParameterList")
        private fun parseBasicCard(
            model: ModelInfo?,
            ord: Int,
            field0: String,
            field1: String,
            common: CardEntity,
            imagePath: (String?) -> String?,
        ): CardEntity? {
            val reversed = ord == 1 && (model?.name?.contains("reversed", true) == true)
            val frontHtml = if (reversed) field1 else field0
            val backHtml = if (reversed) field0 else field1
            val path = imagePath(HtmlText.firstImage(frontHtml) ?: HtmlText.firstImage(backHtml))
            val front = HtmlText.strip(frontHtml)
            return if (front.isNotBlank() || path != null) {
                common.copy(front = front, back = HtmlText.strip(backHtml), imagePath = path)
            } else {
                null
            }
        }

        @Suppress("LongParameterList")
        fun applyScheduling(
            entity: CardEntity,
            crt: Long,
            cardType: Int,
            queue: Int,
            rawDue: Long,
            rawIvl: Int,
            reps: Int,
            lapses: Int,
        ): CardEntity {
            val isReview = cardType == 2 && queue >= 0
            return if (!isReview) {
                entity
            } else {
                val ivl = rawIvl.coerceAtLeast(1)
                val due = crt * 1000 + rawDue.coerceIn(0, 200_000) * Fsrs5.DAY_MS
                entity.copy(
                    state = CardState.REVIEW.name,
                    due = due,
                    stability = ivl.toDouble(),
                    difficulty = 5.0,
                    reps = reps,
                    lapses = lapses,
                    lastReview = due - ivl * Fsrs5.DAY_MS,
                )
            }
        }

        private fun parseNativeOcclusion(field: String): List<OcclusionMask> {
            val rx = Regex("""c(\d+)::image-occlusion:rect:left=([\d.]+):top=([\d.]+):width=([\d.]+):height=([\d.]+)""")
            return rx.findAll(field).mapNotNull { m ->
                val g = m.groupValues
                runCatching {
                    OcclusionMask(
                        id = g[1].toInt(),
                        left = g[2].toFloat(),
                        top = g[3].toFloat(),
                        width = g[4].toFloat(),
                        height = g[5].toFloat(),
                    ).clamped()
                }.getOrNull()
            }.toList()
        }
    }
}
