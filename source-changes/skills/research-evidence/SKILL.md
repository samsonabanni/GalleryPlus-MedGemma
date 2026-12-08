---
name: research-evidence
description: Answer a medical research question from the conclusions of many papers at once (Consensus-style evidence summary).
---

# Research Evidence

## Instructions

Use this skill when the user asks a yes/no or "does X work / is X linked to Y" research question, or asks what the evidence or consensus says.

Call the `run_js` tool using `index.html` and a JSON string for `data` with the following fields:
- **query**: Required. Short English search keywords for the question (e.g. "metformin breast cancer survival").
- **reviewsOnly**: Optional. true to use only systematic reviews, meta-analyses and randomised trials.

The tool returns up to 25 papers, each with year, study type, PMID and its conclusion.

**Constraints:**
- Read every conclusion. Start with a one-line verdict, then a "consensus meter": how many papers support, how many find no effect or mixed results, how many oppose.
- Give more weight to meta-analyses, systematic reviews and randomised trials than to single small studies, and say which kind of evidence dominates.
- Cite with [PMID 12345678]. Never invent papers or numbers.
- End by noting that this is a summary of abstracts, not clinical advice.
