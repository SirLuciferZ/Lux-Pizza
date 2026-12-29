package com.lux.app.domain.search

import kotlin.math.abs
import kotlin.math.min

/** Why a recipe or lesson matched a search. */
enum class MatchReasonKind { NAME, INGREDIENT, DESCRIPTION, STEPS, NOTE, TAG, SYNONYM }

/** The field that made an item match. [text] is the ingredient, tag or word when there is one. */
data class MatchReason(val kind: MatchReasonKind, val text: String? = null)

/** One searchable text of an item. Higher [weight] means a match here ranks higher. */
data class SearchField(
    val text: String,
    val weight: Int = 1,
    /** Words from this field can be offered as "did you mean" corrections. */
    val suggestable: Boolean = false,
    val kind: MatchReasonKind = MatchReasonKind.DESCRIPTION,
    val label: String? = null,
)

/** An item prepared for [FuzzySearch]: a display [name] plus every extra searchable field. */
class SearchDocument(
    val id: String,
    val name: String,
    fields: List<SearchField> = emptyList(),
) {
    val normalizedName: String = SearchText.normalize(name)
    internal val nameTokens: List<String> = SearchText.tokens(name)
    internal val tokens: List<WeightedToken> = buildList {
        nameTokens.forEach { add(WeightedToken(it, FuzzySearch.NAME_WEIGHT, MatchReason(MatchReasonKind.NAME))) }
        fields.forEach { field ->
            SearchText.tokens(field.text).forEach { token ->
                add(WeightedToken(token, field.weight, MatchReason(field.kind, field.label)))
            }
        }
    }
    internal val vocabulary: List<VocabToken> = buildList {
        SearchText.displayTokens(name).forEach { (term, display) ->
            add(VocabToken(term, display, inName = true))
        }
        fields.filter { it.suggestable }.forEach { field ->
            SearchText.tokens(field.text).forEach { term ->
                add(VocabToken(term, term, inName = false))
            }
        }
    }
}

internal data class WeightedToken(val text: String, val weight: Int, val reason: MatchReason)

internal data class VocabToken(val term: String, val display: String, val inName: Boolean)

/** How one query word matched one word of an item. */
enum class TokenMatchKind { EXACT, PREFIX, FUZZY, NONE }

data class TokenMatch(val kind: TokenMatchKind, val distance: Int = 0, val score: Int = 0)

/** One ranked search hit. */
data class SearchHit(val id: String, val score: Int, val reason: MatchReason? = null)

/** Ranked hits plus live suggestions and a "did you mean" correction. */
data class SearchResult(
    val hits: List<SearchHit>,
    val suggestions: List<String>,
    val correction: String?,
)

/**
 * Typo-tolerant search over small in-memory lists.
 *
 * Every query word must match a word of the item: exactly, as a prefix, or within a small
 * edit distance (one typo for 3-5 letter words, two for 6+). Adjacent swapped letters count
 * as one typo, so "marghertia" still finds "Margherita". Matches in the name rank above
 * matches in ingredients and descriptions. Words in [synonyms] are tried at a lower weight
 * when the typed word itself does not match.
 */
object FuzzySearch {
    const val NAME_WEIGHT = 3
    const val DEFAULT_SUGGESTION_LIMIT = 5

    private const val SCORE_EXACT = 100
    private const val SCORE_PREFIX = 80
    private const val SCORE_FUZZY = 65
    private const val FUZZY_DISTANCE_PENALTY = 12
    private const val SYNONYM_WEIGHT_PERCENT = 60
    private const val NAME_EXACT_BONUS = 1000
    private const val NAME_PREFIX_BONUS = 300
    private const val NAME_CONTAINS_BONUS = 150
    private const val CORRECTION_CANDIDATES = 3

    /** How many typos a word of [length] may have and still match. Short words must be exact. */
    fun maxDistance(length: Int): Int = when {
        length <= 2 -> 0
        length <= 5 -> 1
        else -> 2
    }

    /**
     * Optimal string alignment distance: Levenshtein plus adjacent transpositions.
     * Returns a value above [maxDistance] as soon as the distance is known to exceed it.
     */
    fun distance(a: String, b: String, maxDistance: Int = Int.MAX_VALUE): Int {
        if (a == b) return 0
        if (abs(a.length - b.length) > maxDistance) return maxDistance + 1
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length

        var prevPrev = IntArray(b.length + 1)
        var prev = IntArray(b.length + 1) { it }
        var curr = IntArray(b.length + 1)

        for (i in 1..a.length) {
            curr[0] = i
            var rowMin = curr[0]
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                var value = min(min(prev[j] + 1, curr[j - 1] + 1), prev[j - 1] + cost)
                if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) {
                    value = min(value, prevPrev[j - 2] + 1)
                }
                curr[j] = value
                if (value < rowMin) rowMin = value
            }
            // Later rows can lower the distance by at most one per remaining character.
            if (rowMin - (a.length - i) > maxDistance) return maxDistance + 1
            val recycled = prevPrev
            prevPrev = prev
            prev = curr
            curr = recycled
        }
        return prev[b.length]
    }

    /** How well one normalized query word matches one normalized target word. */
    fun matchToken(query: String, target: String): TokenMatch {
        if (query.isEmpty() || target.isEmpty()) return TokenMatch(TokenMatchKind.NONE)
        if (query == target) return TokenMatch(TokenMatchKind.EXACT, 0, SCORE_EXACT)
        if (target.startsWith(query)) return TokenMatch(TokenMatchKind.PREFIX, 0, SCORE_PREFIX)
        val max = maxDistance(query.length)
        if (max > 0) {
            val d = distance(query, target, max)
            if (d <= max) {
                return TokenMatch(TokenMatchKind.FUZZY, d, SCORE_FUZZY - d * FUZZY_DISTANCE_PENALTY)
            }
        }
        return TokenMatch(TokenMatchKind.NONE)
    }

    /** Score of [document] for [query]. Zero means the document does not match. */
    fun score(
        document: SearchDocument,
        query: String,
        synonyms: Map<String, List<String>> = emptyMap(),
    ): Int = scoreDocument(document, query, synonyms)?.score ?: 0

    private data class Scored(val score: Int, val reason: MatchReason?)

    private fun scoreDocument(
        document: SearchDocument,
        query: String,
        synonyms: Map<String, List<String>>,
    ): Scored? {
        val normalizedQuery = SearchText.normalize(query)
        if (normalizedQuery.isEmpty()) return null
        var total = 0
        var bestReason: MatchReason? = null
        var bestReasonScore = 0
        for (queryToken in normalizedQuery.split(' ')) {
            var best = 0
            var tokenReason: MatchReason? = null
            for (token in document.tokens) {
                val match = matchToken(queryToken, token.text)
                if (match.kind == TokenMatchKind.NONE) continue
                val weighted = match.score * token.weight
                if (weighted > best) {
                    best = weighted
                    tokenReason = token.reason
                }
            }
            if (best == 0) {
                val expansions = synonyms[queryToken].orEmpty()
                for (synonym in expansions) {
                    for (token in document.tokens) {
                        val match = matchToken(synonym, token.text)
                        if (match.kind == TokenMatchKind.NONE) continue
                        val weighted = match.score * token.weight * SYNONYM_WEIGHT_PERCENT / 100
                        if (weighted > best) {
                            best = weighted
                            tokenReason = MatchReason(MatchReasonKind.SYNONYM, queryToken)
                        }
                    }
                }
            }
            if (best == 0) return null
            total += best
            if (best > bestReasonScore) {
                bestReasonScore = best
                bestReason = tokenReason
            }
        }
        total += when {
            document.normalizedName == normalizedQuery -> NAME_EXACT_BONUS
            document.normalizedName.startsWith(normalizedQuery) -> NAME_PREFIX_BONUS
            document.normalizedName.contains(normalizedQuery) -> NAME_CONTAINS_BONUS
            else -> 0
        }
        return Scored(total, bestReason)
    }

    /**
     * Ranked hits, up to [suggestionLimit] live suggestions and a "did you mean" correction.
     * A blank query returns an empty result.
     */
    fun search(
        documents: List<SearchDocument>,
        query: String,
        suggestionLimit: Int = DEFAULT_SUGGESTION_LIMIT,
        synonyms: Map<String, List<String>> = emptyMap(),
    ): SearchResult {
        val normalizedQuery = SearchText.normalize(query)
        if (normalizedQuery.isEmpty()) return SearchResult(emptyList(), emptyList(), null)
        val ranked = rank(documents, query, synonyms)
        val correction = correctionFor(query, documents, ranked.map { it.first.id }.toSet())
        val suggestions = suggestionsFor(normalizedQuery, ranked, correction, suggestionLimit)
        return SearchResult(
            hits = ranked.map { it.first },
            suggestions = suggestions,
            correction = correction,
        )
    }

    private fun rank(
        documents: List<SearchDocument>,
        query: String,
        synonyms: Map<String, List<String>>,
    ): List<Pair<SearchHit, SearchDocument>> =
        documents.mapNotNull { document ->
            val scored = scoreDocument(document, query, synonyms) ?: return@mapNotNull null
            SearchHit(document.id, scored.score, scored.reason) to document
        }.sortedByDescending { it.first.score }

    private fun suggestionsFor(
        normalizedQuery: String,
        ranked: List<Pair<SearchHit, SearchDocument>>,
        correction: String?,
        limit: Int,
    ): List<String> {
        if (limit <= 0) return emptyList()
        val suggestions = LinkedHashMap<String, String>()
        fun add(text: String) {
            val key = SearchText.normalize(text)
            if (key.isNotEmpty() && key != normalizedQuery && key !in suggestions) {
                suggestions[key] = text
            }
        }
        correction?.let(::add)
        for ((_, document) in ranked) {
            if (suggestions.size >= limit) break
            if (nameMatches(document, normalizedQuery)) add(document.name)
        }
        return suggestions.values.take(limit)
    }

    private fun nameMatches(document: SearchDocument, normalizedQuery: String): Boolean =
        normalizedQuery.split(' ').all { queryToken ->
            document.nameTokens.any { nameToken -> matchToken(queryToken, nameToken).kind != TokenMatchKind.NONE }
        }

    private data class VocabEntry(
        val term: String,
        val display: String,
        val inName: Boolean,
        val frequency: Int,
    )

    private fun correctionFor(
        query: String,
        documents: List<SearchDocument>,
        originalIds: Set<String>,
    ): String? {
        val queryTokens = SearchText.tokens(query)
        if (queryTokens.isEmpty()) return null
        val vocabulary = buildVocabulary(documents)
        if (vocabulary.isEmpty()) return null
        val knownTokens = buildSet {
            documents.forEach { document -> document.tokens.forEach { add(it.text) } }
        }
        val displays = queryTokens.toMutableList()
        val unknownIndices = mutableListOf<Int>()
        val candidateLists = mutableMapOf<Int, List<VocabEntry>>()
        for (index in queryTokens.indices) {
            val token = queryTokens[index]
            val exact = vocabulary[token]
            if (exact != null) {
                displays[index] = exact.display
                continue
            }
            if (knownTokens.any { it.startsWith(token) }) continue
            val candidates = closestTokens(token, vocabulary)
            if (candidates.isNotEmpty()) {
                displays[index] = candidates.first().display
                unknownIndices += index
                candidateLists[index] = candidates
            }
        }
        if (unknownIndices.isEmpty()) return null

        fun buildQuery(): String = SearchText.capitalizeFirst(displays.joinToString(" "))
        fun acceptable(candidateQuery: String): Boolean {
            val ranked = rank(documents, candidateQuery, emptyMap())
            if (ranked.isEmpty()) return false
            return originalIds.isEmpty() || ranked.any { it.first.id in originalIds }
        }
        fun result(): String? = buildQuery().takeIf { SearchText.normalize(it) != SearchText.normalize(query) }

        if (acceptable(buildQuery())) return result()

        // The closest word did not lead to a good match: try the next closest words one at a time.
        for (index in unknownIndices) {
            val original = displays[index]
            for (candidate in candidateLists.getValue(index).drop(1)) {
                displays[index] = candidate.display
                if (acceptable(buildQuery())) return result()
            }
            displays[index] = original
        }
        return null
    }

    private fun buildVocabulary(documents: List<SearchDocument>): Map<String, VocabEntry> {
        val entries = LinkedHashMap<String, VocabEntry>()
        for (document in documents) {
            for (token in document.vocabulary) {
                val existing = entries[token.term]
                entries[token.term] = if (existing == null) {
                    VocabEntry(token.term, token.display, token.inName, 1)
                } else {
                    VocabEntry(
                        term = token.term,
                        display = if (existing.inName) existing.display else token.display,
                        inName = existing.inName || token.inName,
                        frequency = existing.frequency + 1,
                    )
                }
            }
        }
        return entries
    }

    private fun closestTokens(token: String, vocabulary: Map<String, VocabEntry>): List<VocabEntry> {
        val max = maxDistance(token.length)
        if (max == 0) return emptyList()
        return vocabulary.values
            .mapNotNull { entry ->
                if (abs(entry.term.length - token.length) > max) return@mapNotNull null
                val d = distance(token, entry.term, max)
                if (d > max) null else entry to d
            }
            .sortedWith(
                compareBy<Pair<VocabEntry, Int>> { it.second }
                    .thenBy { if (it.first.inName) 0 else 1 }
                    .thenByDescending { it.first.frequency }
                    .thenBy { abs(it.first.term.length - token.length) }
                    .thenBy { it.first.term },
            )
            .take(CORRECTION_CANDIDATES)
            .map { it.first }
    }
}
