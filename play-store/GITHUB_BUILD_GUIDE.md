# SmartBachat Plus — GitHub वरून AAB आणि Play Store फाईल्स बनवण्याची मार्गदर्शिका

या प्रोजेक्टमध्ये **`.github/workflows/build-play-store-release.yml`** हा तयार **GitHub Actions** वर्कफ्लो जोडला आहे. तुम्ही प्रोजेक्ट GitHub वर Push केल्यावर GitHub आपोआप `.aab`, `.apk` आणि सर्व Play Store फाईल्स एकाच बंडलमध्ये तयार करून देतो.

---

## पायरी 1: AI Studio मधून GitHub वर Push करा
1. AI Studio मधील **Settings / Export** मेनूमधून **Push to GitHub** निवडा.
2. नवीन (किंवा तुमचे सध्याचे) **Private GitHub Repository** निवडून कोड Push करा.
3. Push केल्यानंतर **`app/google-services.json`** जोडा *(AI Studio सुरक्षेसाठी ही फाईल GitHub वर पाठवत नाही)*:
   - AI Studio फाईल एक्सप्लोररमधून `app/google-services.json` मधील पूर्ण मजकूर कॉपी करा.
   - GitHub Repo → **Settings → Secrets and variables → Actions → New repository secret**:
     - **Name:** `GOOGLE_SERVICES_JSON`
     - **Secret:** कॉपी केलेला संपूर्ण JSON मजकूर पेस्ट करा व **Add secret** दाबा.
   - *(किंवा Repo **Private** असल्यास थेट GitHub वरील `app/` फोल्डरमध्ये `google-services.json` अपलोड करू शकता.)*
4. आता **GitHub → Actions → Build Play Store AAB & Release Kit → Run workflow** दाबा.

## पायरी 2: AAB, APK व Play Store फाईल्स डाउनलोड करा
1. GitHub वरील तुमच्या repo मध्ये **Actions** टॅब उघडा.
2. हिरवी टिक (✅) आलेल्या शेवटच्या रनवर क्लिक करा.
3. खाली **Artifacts** विभागातून **`SmartBachatPlus-PlayStore-Package`** डाउनलोड करा.
4. ZIP अनझिप केल्यावर तुम्हाला खालील सर्व फाईल्स मिळतील:
   - `SmartBachatPlus-release.aab` *(किंवा secrets नसल्यास `SmartBachatPlus-debug-signed.aab`)*
   - `SmartBachatPlus-release.apk` *(USB इन्स्टॉलसाठी)*
   - `play-store-icon-512x512.png`
   - `feature-graphic-1024x500.png`
   - `privacy-policy.html`
   - `delete-account.html`
   - `PLAY_STORE_LISTING.md`

---

## पायरी 3: Google Play Store साठी स्वतःची Upload Keystore जोडा (अत्यंत महत्त्वाचे)
Google Play Console **debug कीने साइन केलेला `.aab` नाकारतो**. GitHub Actions मधून थेट Play-Store-ready साइन केलेला `.aab` मिळवण्यासाठी फक्त **एकदाच** खालील करा:

1. तुमच्या संगणकावर (Terminal / Command Prompt मध्ये) स्वतःची खाजगी Upload Keystore बनवा:
   ```bash
   keytool -genkey -v -keystore smartbachat-upload.jks \
     -keyalg RSA -keysize 2048 -validity 10000 -alias upload
   ```
   *(ही `.jks` फाईल व पासवर्ड कायम सुरक्षित ठेवा.)*

2. तिचा Base64 मजकूर कॉपी करा:
   - **Linux / macOS:** `base64 -w 0 smartbachat-upload.jks`
   - **Windows PowerShell:** `[Convert]::ToBase64String([IO.File]::ReadAllBytes("smartbachat-upload.jks")) | Set-Clipboard`

3. GitHub Repository मध्ये **Settings → Secrets and variables → Actions → New repository secret** वर जाऊन ही 4 नावे जोडा:
   - `UPLOAD_KEYSTORE_BASE64` → वरील Base64 मजकूर
   - `UPLOAD_STORE_PASSWORD` → तुमचा keystore पासवर्ड
   - `UPLOAD_KEY_ALIAS` → `upload`
   - `UPLOAD_KEY_PASSWORD` → तुमचा key पासवर्ड

4. आता GitHub → **Actions → Build Play Store AAB & Release Kit → Run workflow** दाबा (किंवा `v2.1.0` टॅग Push करा). तुम्हाला थेट **Play Store साठी साइन केलेला `SmartBachatPlus-release.aab`** डाउनलोड करण्यासाठी मिळेल!

> **Firebase लक्षात ठेवा:** Google Play Console वर पहिला `.aab` अपलोड केल्यावर **Setup → App integrity** मधील **SHA-1** आणि **SHA-256** फिंगरप्रिंट्स तुमच्या Firebase प्रोजेक्टमध्ये नक्की जोडा, म्हणजे Play Store वरून डाउनलोड केलेल्या अ‍ॅपमध्ये **Google Sign-In** सुरळीत चालेल.

---

## पायरी 4: Privacy Policy व Account Deletion लिंक मोफत Live करा (GitHub Pages)
1. GitHub Repository → **Settings → Pages** उघडा.
2. **Source:** `Deploy from a branch` → Branch: `main` (`/root`) निवडून **Save** करा.
3. 1–2 मिनिटांनी तुमची दोन कायमस्वरूपी HTTPS पेज तयार होतील:
   - Privacy Policy: `https://<तुमचे-github-username>.github.io/<repo-name>/play-store/privacy-policy.html`
   - Delete Account: `https://<तुमचे-github-username>.github.io/<repo-name>/play-store/delete-account.html`
4. या दोन्ही लिंक्स **Google Play Console → App content** मध्ये पेस्ट करा.
