# संचय समृद्धी (v2.3.0) — GitHub वरून AAB आणि Play Store फाईल्स बनवण्याची मार्गदर्शिका

या प्रोजेक्टमध्ये **`.github/workflows/build-play-store-release.yml`** हा तयार **GitHub Actions** वर्कफ्लो आहे. तुम्ही प्रोजेक्ट GitHub वर Push केल्यावर GitHub आपोआप `.aab`, `.apk` आणि सर्व Play Store फाईल्स एकाच ZIP पॅकेजमध्ये तयार करून देतो.

> **टीप:** अ‍ॅपमधून Firebase व Google Sign-In पूर्ण काढले आहेत. आता थेट **`https://bachatgat.savezpschools.in`** सर्व्हर वापरला जातो — त्यामुळे GitHub मध्ये `GOOGLE_SERVICES_JSON` किंवा Firebase मध्ये **SHA-1 की जोडण्याची गरज नाही.** तसेच `:app:lintVitalRelease` त्रुटी टाळण्यासाठी `androidx.fragment:1.8.6` पिन केलेले आहे.

---

## पायरी 1: AI Studio मधून GitHub वर Push करा
1. AI Studio मधील **Settings / Export** मेनूमधून **Push to GitHub** निवडा (तुमच्या आधीच्या repository वर Push करा).
2. `app/build.gradle.kts` मध्ये आधीच `versionCode = 26` आणि `versionName = "2.3.0"` सेट केले आहे.
3. नवीन `play-store-icon-512x512.png`, `feature-graphic-1024x500.png`, आणि `PLAY_STORE_LISTING.md` आपोआप रिपॉझिटरीमध्ये जातील.

## पायरी 2: GitHub Secrets तपासा (आधीच असतील तर बदलू नका)
**Settings → Secrets and variables → Actions** मध्ये खालील 4 Secrets तपासा:
1. `UPLOAD_KEYSTORE_BASE64` → Play Store Upload Keystore (`.jks`) चा Base64 मजकूर
2. `UPLOAD_STORE_PASSWORD` → keystore पासवर्ड
3. `UPLOAD_KEY_ALIAS` → उदा. `upload`
4. `UPLOAD_KEY_PASSWORD` → key पासवर्ड

## पायरी 3: GitHub Actions चालवा (Run Workflow)
1. GitHub वर तुमच्या Repository मध्ये **Actions** टॅब उघडा.
2. डावीकडे **Build Play Store AAB & Release Kit** निवडा.
3. Push केल्यावर रन आपोआप सुरू न झाल्यास **Run workflow → Run workflow** दाबा.
4. सुमारे ३–५ मिनिटांत हिरवी टिक (✅) येईल.

## पायरी 4: तयार `.aab`, `.apk` व Play Store फाईल्स डाउनलोड करा
1. पूर्ण झालेल्या रनवर क्लिक करा आणि **Artifacts** मधून **`SmartBachatPlus-PlayStore-Package`** डाउनलोड करून Unzip करा.
2. आत खालील सर्व तयार फाईल्स मिळतील:
   - `SmartBachatPlus-release.aab` *(Upload Key ने साइन केलेली — थेट Play Console वर अपलोडसाठी)*
   - `SmartBachatPlus-release.apk` *(मोबाईल चाचणीसाठी)*
   - `play-store-icon-512x512.png` *(512×512, no-alpha PNG)*
   - `feature-graphic-1024x500.png` *(1024×500, no-alpha PNG)*
   - `privacy-policy.html` व `delete-account.html`
   - `PLAY_STORE_LISTING.md`

## पायरी 5: Google Play Console वर Update अपलोड करा
1. Google Play Console उघडून तुमचे ॲप निवडा.
2. **Store presence → Main store listing** मध्ये नाव (`संचय समृद्धी`), नवीन **Icon**, **Feature Graphic**, **Short Description** आणि **Full Description** अपडेट करा.
3. **Production / Testing → Create new release** मध्ये **`SmartBachatPlus-release.aab`** (Version Code `26`, Version Name `2.3.0`) अपलोड करा.
4. **Release notes** पेस्ट करून **Save → Review release → Send for review** करा.

## पायरी 6: HostKarle सर्व्हर अपडेट (लवकरच/सोबत करा)
`config.php` आणि `.htaccess` ला हात न लावता खालील २ फाईल्स अपलोड करा:
- `server/bachatgat/api.php` → `/domains/bachatgat.savezpschools.in/public_html/api.php`
- `server/bachatgat/desktop/index.html` → `/domains/bachatgat.savezpschools.in/public_html/desktop/index.html`
