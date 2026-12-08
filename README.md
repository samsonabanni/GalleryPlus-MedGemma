# Gallery+ (MedGemma): run Google's MedGemma 2 medical AI offline on an Android phone

This is Google's open-source **AI Edge Gallery** app (version 1.0.23, Apache 2.0 licence), rebuilt so it can run **MedGemma 2** (Google's medical AI model, released 3 Dec 2026). The official app cannot run MedGemma 2 yet: its engine is too old (Google issue #1622). Everything runs on the phone. No internet is needed after setup, and nothing you type or photograph leaves the phone.

> Not a medical device. MedGemma can be wrong. Use it as a study and second-opinion aid, never as the only basis for a clinical decision.

## What was changed (details in `source-changes/`)
- Newer engine (LiteRT-LM 0.20.1), so MedGemma 2 loads.
- Answers keep running if a call comes in or you switch apps.
- Pictures (X-rays, ultrasound, skin) work without freezing or restarting the phone.
- Longer answers allowed (up to 32,768 tokens).
- Type `pubmed: your question` to get the 5 best PubMed papers summarised (needs internet for that one search).
- Type `evidence: your question` for a quick overview of 25 papers.
- "Import text file" in the + menu reads PDFs.

## What your phone needs
- Android **12 or newer**
- **8 GB RAM or more** (12 GB is better)
- **12 GB free storage**
- About **5 GB of internet data** for the one-time download

## Setup (about 1 hour, mostly waiting for the download)

### Step 1. Get the app
1. On the phone, open this GitHub page in Chrome and tap **Releases** (on the right, or at the bottom on a phone).
2. Tap **GalleryPlus-MedGemma.apk** (327 MB) to download it.
3. Open it from the download notification. Android will ask to **allow installing apps from Chrome**: allow it once, then tap **Install**.
4. If Play Protect warns that the app is unknown, tap **More details → Install anyway**. It is unknown to Google only because we built it ourselves; the source changes are in this repository.

### Step 2. Get the MedGemma model (Google requires each user to accept its terms)
1. Create a free account at **huggingface.co** and sign in.
2. Open **huggingface.co/litert-community/medgemma-2-e4b-it-litert-lm** and accept the terms (Health AI Developer Foundations).
3. Under **Files**, download **medgemma-2-e4b-it.litertlm** (4.7 GB). Use Wi-Fi or a big data plan. It goes to your **Download** folder.

### Step 3. Load the model into the app
1. Open **Gallery+ (MedGemma)**.
2. Go to the **Models** screen and tap **Import model** (the button at the bottom right).
3. Choose **medgemma-2-e4b-it.litertlm** from Download.
4. Use these settings, then tap **Import** (the import copies the file, a few minutes):
   - **Max tokens: 16384** (fixed at import; to change it later, delete the model and import again)
   - **Temperature: 0.3** (low = careful, consistent medical answers)
   - **Support image: ON**
   - **Accelerator: CPU** (the only one that works for this model)
   - Top-K and Top-P: leave as they are
5. After the import has finished, you may delete the copy in Download to free 4.7 GB.

### Step 4. Test it
- Open MedGemma, choose **AI Chat**, and ask: *"What is the first-line treatment for uncomplicated falciparum malaria in Nigeria?"* Expected answer: an artemisinin-based combination (artemether-lumefantrine or artesunate-amodiaquine). The first answer takes 20 to 60 seconds.
- Picture test: tap **+**, add a photo, and ask what it shows. Pictures take 5 to 15 minutes on the phone's processor. You can switch apps while it works.

## Tips
- Use **AI Chat**, not "Agent Skills" (MedGemma loops in Agent mode).
- Answers keep running in the background: you can take a call or switch apps (a notification shows it is working). Swiping the app away from Recent apps stops the answer. Charging helps with long answers.
- To change Max tokens later, delete the import and import again (the setting is fixed at import).
- The app's own Hugging Face sign-in button does not work in this build. Always use **Import model**.

## Licence
App source: Apache 2.0 (see `LICENSE`), © Google LLC, modified as described above. The MedGemma model is **not** included here; it is under Google's Health AI Developer Foundations terms, which each user accepts on Hugging Face.

Check the download (optional): SHA-256 of the APK is in `GalleryPlus-MedGemma.apk.sha256`.
