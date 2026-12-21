# SmartBachat Plus (v2.2.0) — GitHub वरून AAB आणि Play Store फाईल्स बनवण्याची मार्गदर्शिका

या प्रोजेक्टमध्ये **`.github/workflows/build-play-store-release.yml`** हा तयार **GitHub Actions** वर्कफ्लो आहे. तुम्ही प्रोजेक्ट GitHub वर Push केल्यावर GitHub आपोआप `.aab`, `.apk` आणि सर्व Play Store फाईल्स एकाच ZIP पॅकेजमध्ये तयार करून देतो.

> **टीप (v2.2.0):** अ‍ॅपमधून Firebase व Google Sign-In पूर्ण काढले आहेत. आता थेट **`https://bachatgat.savezpschools.in`** सर्व्हर वापरला जातो — त्यामुळे GitHub मध्ये `GOOGLE_SERVICES_JSON` किंवा Firebase मध्ये **SHA-1 की जोडण्याची अजिबात गरज नाही!**

---

## पायरी 1: AI Studio मधून GitHub वर Push करा
1. AI Studio मधील **Settings / Export** मेनूमधून **Push to GitHub** निवडा (तुमच्या आधीच्या repository वर Push करा).
2. कोणतीही अतिरिक्त `google-services.json` फाईल किंवा Firebase secret जोडायची गरज नाही.

## पायरी 2: Google Play Store साठी Upload Keystore Secrets तपासा
जर तुम्ही आधीच GitHub Repo मध्ये ही **4 Secrets** जोडली असतील, तर ती तशीच ठेवा (पुन्हा तयार करू नका):
- **Settings → Secrets and variables → Actions** मध्ये खालील 4 Secrets असणे आवश्यक आहे:
  1. `UPLOAD_KEYSTORE_BASE64` → तुमच्या Play Store Upload Keystore (`.jks`) चा Base64 मजकूर
  2. `UPLOAD_STORE_PASSWORD` → keystore पासवर्ड
  3. `UPLOAD_KEY_ALIAS` → उदा. `upload`
  4. `UPLOAD_KEY_PASSWORD` → key पासवर्ड

*(जर कधी नवीन Keystore बनवायची असल्यास:*
`keytool -genkey -v -keystore smartbachat-upload.jks -keyalg RSA -keysize 2048 -validity 10000 -alias upload`
*आणि Linux/Mac: `base64 -w 0 smartbachat-upload.jks` किंवा Windows PowerShell: `[Convert]::ToBase64String([IO.File]::ReadAllBytes("smartbachat-upload.jks")) | Set-Clipboard` वापरून Base64 काढा.)*

## पायरी 3: GitHub Actions चालवा (Run Workflow)
1. GitHub वर तुमच्या Repository मध्ये **Actions** टॅब उघडा.
2. डावीकडे **Build Play Store AAB & Release Kit** निवडा.
3. जर Push केल्यावर रन आपोआप सुरू झाला नसेल, तर **Run workflow → Run workflow** दाबा.
4. सुमारे ३–५ मिनिटांत हिरवी टिक (✅) येईल.

## पायरी 4: तयार `.aab`, `.apk` व इतर फाईल्स डाउनलोड करा
1. पूर्ण झालेल्या हिरव्या (✅) रनवर क्लिक करा.
2. पानाच्या खाली **Artifacts** भागातून **`SmartBachatPlus-PlayStore-Package`** डाउनलोड करा व Unzip करा.
3. आत तुम्हाला खालील सर्व फाईल्स मिळतील:
   - `SmartBachatPlus-release.aab` *(तुमच्या Upload Key ने साइन केलेली — थेट Play Console वर अपलोड करण्यासाठी)*
   - `SmartBachatPlus-release.apk` *(थेट मोबाईल / USB इन्स्टॉलसाठी)*
   - `play-store-icon-512x512.png`
   - `feature-graphic-1024x500.png`
   - `privacy-policy.html`
   - `delete-account.html`
   - `PLAY_STORE_LISTING.md`

## पायरी 5: Google Play Console वर Update अपलोड करा
1. Google Play Console उघडून तुमचे **SmartBachat Plus** अ‍ॅप निवडा.
2. **Testing / Production → Create new release** वर जा.
3. फक्त **`SmartBachatPlus-release.aab`** (Version Code `22`, Version Name `2.2.0`) अपलोड करा.
4. Release notes लिहून **Save → Review release → Start rollout / Send for review** करा.

*(टीप: Privacy Policy आणि Delete Account ची सर्व्हरवरील पाने `https://bachatgat.savezpschools.in/privacy-policy.html` आणि `https://bachatgat.savezpschools.in/delete-account.html` येथेही किंवा GitHub Pages वर वापरता येतात.)*
