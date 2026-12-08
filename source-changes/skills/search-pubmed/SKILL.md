---
name: search-pubmed
description: Search PubMed for medical research papers and return titles, journals, years, PMIDs and abstracts.
---

# Search PubMed

## Instructions

Use this skill when the user asks for papers, studies, the latest research, references or evidence on a medical or scientific topic.

Call the `run_js` tool using `index.html` and a JSON string for `data` with the following fields:
- **query**: Required. Short English search keywords (e.g. "breast cancer neoadjuvant chemotherapy Nigeria"). Remove question words.
- **count**: Optional. Number of papers, 1 to 8. Default 5.
- **recent**: Optional. true to keep only papers from the last 5 years.

**Constraints:**
- Answer ONLY from the returned papers. Cite each claim with its PMID like [PMID 12345678].
- List each paper as: title, journal, year, PMID, then one sentence on what it found.
- If no papers are returned, say so. Never invent papers, PMIDs or results.
