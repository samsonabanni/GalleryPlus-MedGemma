package com.google.ai.edge.gallery

import android.util.Log
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Gallery+ addition. In the normal chat, a message starting with "pubmed:" or "evidence:" makes
 * the APP search PubMed (NCBI Best Match) and fetch abstracts (Europe PMC); the model then only has
 * to read and summarise. Much more reliable on a small phone model than agent tool-calling.
 */
object PubMedRetriever {
  private const val TAG = "PubMedRetriever"

  private data class Paper(
    val pmid: String,
    val title: String,
    val journal: String,
    val year: String,
    val type: String,
    val abstract: String,
  )

  /** Returns the prompt to send to the model, or null if the message has no research prefix. */
  suspend fun maybeAugment(input: String): String? {
    val m =
      Regex(
          "^\\s*(pubmed|evidence)\\s*:\\s*(.+)$",
          setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
        )
        .find(input) ?: return null
    val mode = m.groupValues[1].lowercase()
    val question = m.groupValues[2].trim()
    return withContext(Dispatchers.IO) {
      try {
        if (mode == "pubmed") pubmedPrompt(question) else evidencePrompt(question)
      } catch (e: Exception) {
        Log.w(TAG, "search failed", e)
        "The user asked: \"$question\". The PubMed search could not be completed " +
          "(${e.javaClass.simpleName}: ${e.message}). Tell the user the search failed, probably " +
          "because there is no internet, and do not invent any papers."
      }
    }
  }

  private fun pubmedPrompt(q: String): String {
    val (total, papers) = search(q, 5, false)
    if (papers.isEmpty()) return noResults(q)
    val list =
      papers
        .mapIndexed { i, p ->
          "[${i + 1}] ${p.title} | ${p.journal} | ${p.year} | PMID ${p.pmid}\n${p.abstract.take(700)}"
        }
        .joinToString("\n\n")
    return "Question: $q\n\n" +
      "PubMed found $total papers. Here are the ${papers.size} best matches:\n\n$list\n\n" +
      "Using ONLY these papers, answer the question in plain English, quoting the key numbers " +
      "(cure rates, risks, sample sizes) the abstracts give. Then list each paper as: " +
      "title, journal, year, PMID, and one sentence on what it found. Cite claims like " +
      "[PMID 12345]. Never invent papers, numbers or PMIDs. Do not give personal medical advice."
  }

  private fun evidencePrompt(q: String): String {
    val (total, papers) = search(q, 15, true)
    if (papers.isEmpty()) return noResults(q)
    val list =
      papers
        .mapIndexed { i, p -> "[${i + 1}] ${p.type}, ${p.year}, PMID ${p.pmid}: ${conclusion(p.abstract)}" }
        .joinToString("\n")
    return "Question: $q\n\n" +
      "PubMed found $total papers with abstracts. Below are the conclusions of the " +
      "${papers.size} best matches:\n\n$list\n\n" +
      "Using ONLY these conclusions:\n" +
      "1. Give a one-line verdict.\n" +
      "2. Give a consensus meter: how many papers support, how many show no effect or mixed " +
      "results, how many oppose.\n" +
      "3. Summarise the evidence in 3 to 5 sentences, giving more weight to meta-analyses, " +
      "systematic reviews and RCTs, citing [PMID x].\n" +
      "4. End with: \"Summary of abstracts, not clinical advice.\"\n" +
      "Never invent papers or numbers."
  }

  private fun noResults(q: String) =
    "The user asked: \"$q\". PubMed returned no papers for this search. Tell the user no papers " +
      "were found and suggest simpler keywords. Do not invent any papers."

  private fun conclusion(abs: String): String {
    val r =
      Regex("(CONCLUSIONS?|INTERPRETATION|Conclusions?)\\s*[:.]?\\s*(.+)$", RegexOption.DOT_MATCHES_ALL)
        .find(abs)
    val text =
      r?.groupValues?.get(2) ?: abs.split(Regex("(?<=[.!?])\\s+")).takeLast(2).joinToString(" ")
    return text.trim().take(320)
  }

  private fun get(url: String): String =
    try {
      getOnce(url)
    } catch (e: java.io.IOException) {
      Log.w(TAG, "retrying after ${e.javaClass.simpleName}")
      Thread.sleep(1500)
      getOnce(url)
    }

  private fun getOnce(url: String): String {
    val c = URL(url).openConnection() as HttpURLConnection
    c.connectTimeout = 20000
    c.readTimeout = 45000
    c.setRequestProperty("User-Agent", "gallery-plus")
    try {
      if (c.responseCode != 200) throw RuntimeException("HTTP ${c.responseCode}")
      return c.inputStream.bufferedReader().use { it.readText() }
    } finally {
      c.disconnect()
    }
  }

  private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

  private fun search(q: String, n: Int, evidence: Boolean): Pair<String, List<Paper>> {
    val clean = q.replace("?", " ").trim()
    val term = if (evidence) "($clean) AND hasabstract" else clean
    val es =
      JSONObject(
          get(
            "https://eutils.ncbi.nlm.nih.gov/entrez/eutils/esearch.fcgi?db=pubmed&retmode=json" +
              "&sort=relevance&tool=gallery-plus&retmax=$n&term=${enc(term)}"
          )
        )
        .getJSONObject("esearchresult")
    val total = es.optString("count", "0")
    val idsJson = es.getJSONArray("idlist")
    val ids = (0 until idsJson.length()).map { idsJson.getString(it) }
    if (ids.isEmpty()) return total to emptyList()
    val xml =
      get(
        "https://eutils.ncbi.nlm.nih.gov/entrez/eutils/efetch.fcgi?db=pubmed&retmode=xml" +
          "&tool=gallery-plus&id=" + ids.joinToString(",")
      )
    val byId = HashMap<String, Paper>()
    for (block in xml.split("<PubmedArticle>").drop(1)) {
      val pmid = first(block, "<PMID[^>]*>([0-9]+)</PMID>") ?: continue
      val types =
        Regex("<PublicationType[^>]*>(.*?)</PublicationType>").findAll(block)
          .joinToString(" ") { it.groupValues[1] }.lowercase()
      val type =
        when {
          "meta-analysis" in types -> "META-ANALYSIS"
          "systematic review" in types -> "SYSTEMATIC REVIEW"
          "randomized controlled trial" in types -> "RCT"
          "review" in types -> "REVIEW"
          else -> "STUDY"
        }
      val abstract =
        Regex("<AbstractText([^>]*)>(.*?)</AbstractText>", RegexOption.DOT_MATCHES_ALL)
          .findAll(block)
          .joinToString(" ") {
            val label = Regex("Label=\"([^\"]+)\"").find(it.groupValues[1])?.groupValues?.get(1)
            val text = clean(it.groupValues[2])
            if (label != null) "$label: $text" else text
          }
      val year =
        first(block, "<PubDate>.*?<Year>([0-9]{4})</Year>")
          ?: first(block, "<MedlineDate>([0-9]{4})") ?: ""
      byId[pmid] =
        Paper(
          pmid = pmid,
          title = clean(first(block, "<ArticleTitle[^>]*>(.*?)</ArticleTitle>") ?: ""),
          journal = clean(first(block, "<Journal>.*?<Title>(.*?)</Title>") ?: ""),
          year = year,
          type = type,
          abstract = abstract,
        )
    }
    return total to ids.mapNotNull { byId[it] }
  }

  private fun first(s: String, pattern: String): String? =
    Regex(pattern, RegexOption.DOT_MATCHES_ALL).find(s)?.groupValues?.get(1)

  private fun clean(s: String): String =
    s.replace(Regex("<[^>]+>"), "")
      .replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"")
      .replace("&apos;", "'").replace("&#x2009;", " ").replace("&amp;", "&")
      .replace(Regex("[ \\t\\r\\n]+"), " ").trim()
}
