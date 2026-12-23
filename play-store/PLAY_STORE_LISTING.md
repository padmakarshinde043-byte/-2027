# संचय समृद्धी — Google Play Store Listing & Compliance Kit

> **Package Name (`applicationId`):** `com.padmakarshinde.smartbachatplus`
> **Version:** `2.3.0` (`versionCode: 26`)
> **Target SDK:** `36` | **Min SDK:** `24` (Android 7.0+)
> **Release Bundle (from GitHub Actions):** `SmartBachatPlus-release.aab` (also at `app/build/outputs/bundle/release/app-release.aab`)
> **Play Store Icon:** `play-store/play-store-icon-512x512.png` (`512x512`, 24-bit opaque PNG, no alpha)
> **Feature Graphic:** `play-store/feature-graphic-1024x500.png` (`1024x500`, 24-bit opaque PNG, no alpha)
> **Privacy Policy HTML:** `play-store/privacy-policy.html`
> **Delete Account HTML:** `play-store/delete-account.html`
> **Desktop Web App URL:** `https://bachatgat.savezpschools.in/desktop/`

---

## ⚠️ IMPORTANT BEFORE UPLOADING TO GOOGLE PLAY CONSOLE

1. **Upload Keystore Signing (CRITICAL):**
   Use the **`SmartBachatPlus-release.aab`** artifact built and signed with your **Upload Keystore** via GitHub Actions (`.github/workflows/build-play-store-release.yml`). **Google Play Console rejects debug-signed AABs.**
   - **No Firebase / No Google Sign-In:** संचय समृद्धी uses direct **Group Code + Member/Officer Password** login (plus optional on-device 4-digit PIN / Biometric unlock for officers) with HTTPS sync to `https://bachatgat.savezpschools.in`, so no SHA-1 fingerprints or `google-services.json` are needed.

2. **Store Listing Branding Update (Icon, Name, Banner):**
   In **Play Console → Grow users → Store presence → Main store listing**:
   - **App name:** `संचय समृद्धी`
   - **App icon:** Replace with `play-store/play-store-icon-512x512.png`
   - **Feature graphic:** Replace with `play-store/feature-graphic-1024x500.png`

3. **Privacy Policy & Account Deletion Pages:**
   Use `https://bachatgat.savezpschools.in/privacy-policy.html` and `https://bachatgat.savezpschools.in/delete-account.html` in **Play Console → App content**.

---

## 1. Store Listing — English (en-US / en-IN)

### App Name (12 / 30 characters)
```text
संचय समृद्धी
```

### Short Description (77 / 80 characters)
```text
Digital savings and ledger bookkeeping app for Self Help Groups (Bachat Gat).
```

### Full Description (Copy-Paste Ready)
```text
संचय समृद्धी is a structured digital bookkeeping and record-keeping application built for Self Help Groups (बचत गट / SHG) and community savings circles. It replaces paper registers with an organized ledger that group officers and members can review cleanly from Android phones or the desktop web portal.

IMPORTANT DISCLAIMER:
संचय समृद्धी is strictly a bookkeeping, accounting, and record-keeping utility for member-managed Self Help Groups. It does NOT provide personal loans, does NOT disburse money, does NOT facilitate financial transfers, and is NOT affiliated with any bank, NBFC, lender, or government agency. All savings, loan, interest, and investment figures displayed in the app are manually recorded by the group's authorized officers for internal tracking only.

KEY FEATURES:
• Multi-Group Access via Group Code: Each Self Help Group uses its own unique group code, displaying its own group name, logged-in member name, role badge, and isolated ledger records.
• Officer Quick Login (4-Digit PIN & Biometric): President and Secretary accounts stay signed in until explicit logout and can optionally unlock with a 4-digit PIN or device fingerprint/biometric verification.
• Up to 24 Members per Group: Add, edit, and manage member profiles (President, Secretary, Member) with individual passbooks. Deleting a member requires a mandatory written reason and confirmation checkbox, recorded in an audit log.
• Smart Monthly Batch Entry: Clean sticky-header table with blank numeric inputs (no confusing prefilled zeros), locked monthly saving column, crisp row separators, alternating row shading, and a single bulk-save button enabled only after edits to prevent duplicate entries.
• Savings, Internal Loans & Max Loan Limit: Track monthly savings, extra savings, refunds, internal loan disbursements, repayments, interest, and late fees. Groups can configure a per-member maximum loan limit enforced during loan disbursement, and active loans are grouped into one clear combined balance per member.
• One-Time Opening Setup (Draft & Finalize): Record historical group balances step-by-step using Draft Save, then permanently lock them with Finalize (with Super Admin reset option if needed).
• External Borrowings & Investments Ledger: Track loans taken from banks or other SHGs alongside bank FDs or external funds lent, with suggested interest calculation.
• Reports & Desktop Web Companion: Generate 23-column Master Register PDFs, Excel files, and WhatsApp-ready summaries without broad storage permissions. Also includes a responsive desktop web app for big-screen review and entry.
• Local-First Cloud Sync: Fast offline-first local storage paired with lightweight version-checked, compressed HTTPS sync so records stay quick and up to date across devices.

PRIVACY & SECURITY:
• Minimal permissions only: Internet, Network State, and Biometric (for optional on-device officer unlock).
• Zero ads, zero third-party ad tracking, and zero data selling.
• Passwords and quick PINs are stored using salted cryptographic hashing.
• All cloud synchronization runs over encrypted HTTPS connections with token-authenticated access.

Support & Group Registration Inquiries:
Email: padmakarshinde043@gmail.com
```

---

## 2. Store Listing — Marathi (mr-IN)

### App Name (12 / 30 characters)
```text
संचय समृद्धी
```

### Short Description (71 / 80 characters)
```text
बचत गटाच्या दैनंदिन बचत, कर्ज व मासिक हिशोबासाठी डिजिटल वही व अहवाल ॲप.
```

### Full Description (Copy-Paste Ready)
```text
संचय समृद्धी हे बचत गटांसाठी (Self Help Groups) तयार केलेले सुरक्षित डिजिटल हिशोब व नोंदवही (Bookkeeping & Ledger) अ‍ॅप आहे. कागदी रजिस्टरऐवजी बचत गटाचे सर्व जमा-खर्च, सभासद पासबुक, अंतर्गत कर्ज, बाह्य कर्ज, बाह्य गुंतवणूक आणि मासिक अहवाल एकाच ठिकाणी स्पष्टपणे पाहण्यासाठी आणि नोंदवण्यासाठी हे अ‍ॅप उपयुक्त आहे.

महत्त्वाची सूचना:
संचय समृद्धी हे केवळ बचत गटांच्या अंतर्गत हिशोब नोंदीसाठी (Record-keeping) बनवलेले अ‍ॅप आहे. हे अ‍ॅप कोणत्याही प्रकारचे वैयक्तिक कर्ज देत नाही, पैसे वितरित करत नाही किंवा बँकिंग व्यवहार करत नाही. तसेच हे अ‍ॅप कोणत्याही बँक, वित्तीय संस्था किंवा शासकीय विभागाशी संलग्न नाही. अ‍ॅपमधील सर्व नोंदी संबंधित बचत गटाच्या अधिकृत पदाधिकाऱ्यांकडून स्वतः नोंदवल्या जातात.

प्रमुख वैशिष्ट्ये:
• स्वतंत्र गट कोड प्रणाली व स्पष्ट ओळख: प्रत्येक बचत गटासाठी वेगळा गट कोड असून होम स्क्रीनवर तुमचे नाव आणि पद स्पष्टपणे दिसते.
• ४-अंकी पिन व बायोमेट्रिक लॉगिन: अध्यक्ष आणि सचिव एकदा लॉगिन केल्यावर लॉगआउट करेपर्यंत लॉगिन राहतात आणि ४-अंकी पिन किंवा फिंगरप्रिंटने जलद प्रवेश मिळवू शकतात.
• सदस्य व्यवस्थापन व सुरक्षा नोंद: प्रत्येक गटात कमाल २४ सदस्य जोडता येतात (अध्यक्ष, सचिव, सदस्य). अध्यक्ष/सचिवांना सदस्यांची माहिती बदलण्याचे अधिकार असून सदस्य डिलीट करताना लेखी कारण व संमती अनिवार्य आहे.
• सुधारित मासिक बॅच माहिती भरा तक्ता: रिकामे रकाने (शून्य न भरलेले), लॉक केलेला बचत रकाना, स्थिर (Sticky) हेडिंग, स्पष्ट ओळी व रंगछटा आणि फक्त बदल केल्यासच सुरू होणारे 'एकदाच जतन करा' बटन. ड्युप्लिकेट नोंदी टाळण्यासाठी एकच बल्क सेव्ह प्रणाली.
• कमाल कर्ज मर्यादा व एकत्रित कर्ज यादी: गटासाठी प्रति सदस्य कमाल कर्ज मर्यादा ठरवता येते व नवीन कर्ज देताना शिल्लक पात्र रक्कम आपोआप दाखवली जाते. एकाच सदस्याची अनेक सक्रिय कर्जे एकत्रित एकाच रकमेत दिसतात.
• वन-टाइम सेटअप (ड्राफ्ट व फायनलाईज): सुरुवातीच्या नोंदी टप्प्याटप्प्याने ड्राफ्टमध्ये जतन करून पूर्ण झाल्यावर फायनलाईज (लॉक) करता येतात (गरज पडल्यास सुपर ॲडमिन रिसेट पर्यायासह).
• बाह्य कर्ज, गुंतवणूक व व्यवहार खातेवही: बँक कर्ज, FD, इतर गट गुंतवणूक तसेच खातेवहीतील प्रत्येक व्यवहारासाठी थेट संपादन (Edit) सुविधा.
• PDF, Excel, WhatsApp आणि डेस्कटॉप वेब ॲप: २३-स्तंभी मास्टर रजिस्टर PDF (कोऱ्या शेरा रकान्यासह), Excel, WhatsApp सारांश आणि संगणकासाठी वेब अ‍ॅपची सोय.
• जलद व हलके क्लाउड सिंक: स्थानिक स्टोरेजसह फक्त बदल झाल्यावरच सिंक होणारी GZIP-सक्षम HTTPS प्रणाली.

गोपनीयता व सुरक्षा:
• कोणत्याही जाहिराती नाहीत किंवा तृतीय-पक्ष ट्रॅकिंग नाही.
• फक्त आवश्यक परवानग्या: Internet, Network State आणि ऐच्छिक बायोमेट्रिक लॉकसाठी USE_BIOMETRIC.
• सर्व पासवर्ड व पिन सुरक्षित हॅशिंग पद्धतीने जतन केले जातात.

संपर्क व सहाय्य:
ईमेल: padmakarshinde043@gmail.com
```

---

## 3. Release Notes — Version 2.3.0 (versionCode 26)

### English (en-US) — under 500 chars
```text
संचय समृद्धी v2.3.0:
• New app name, golden-glow logo, icon, and emerald-gold design.
• Persistent officer login with 4-digit PIN & biometric unlock.
• Member edit rights & mandatory reason + confirmation on delete.
• Upgraded Batch Entry: blank cells, locked saving, sticky headers, bulk save (no duplicates).
• One-Time Setup Draft & Finalize (+ Super Admin reset), Max Loan Limit, combined active loans, ledger Edit button, and cleaner PDF register.
• Smarter lightweight cloud sync.
```

### Marathi (mr-IN) — under 500 chars
```text
संचय समृद्धी v2.3.0:
• नवीन नाव, गोल्डन-ग्लो लोगो, आयकॉन आणि आकर्षक रंगसंगती.
• अध्यक्ष/सचिवांसाठी कायमचे लॉगिन, ४-अंकी पिन व फिंगरप्रिंट लॉक.
• सदस्य माहिती बदलण्याचे अधिकार आणि डिलीट करताना लेखी कारण व संमती नोंद.
• सुधारित बॅच माहिती तक्ता: रिकामे रकाने, लॉक बचत, स्थिर हेडिंग व ड्युप्लिकेटविरहित बल्क सेव्ह.
• वन-टाइम सेटअप ड्राफ्ट/फायनलाईज, कमाल कर्ज मर्यादा, एकत्रित सक्रिय कर्ज, खातेवही Edit बटन आणि हलके जलद सिंक.
```

---

## 4. Play Console Setup Answers (Prevent Rejections)

### Category & Tags
- **App or Game:** App
- **Category:** **Finance** (with Financial Features declaration checked ONLY as *"My app doesn't provide any financial features"*)
- **Tags:** `Finance`, `Budgeting`, `Personal finance`, `Bookkeeping`
- **Contact Email:** `padmakarshinde043@gmail.com`

### Ads / Content Rating / Target Audience
- **Ads:** No
- **Content Rating:** Everyone / PEGI 3 / Rated for 3+ (No violence, gambling, public chat, or in-app billing)
- **Target Age Group:** 18 and over
- **News / Government / Financial Features:** No / No / *"My app doesn't provide any financial features"*

### Data Safety Form Answers
- **Collect or share required user data:** Yes (collected for group ledger sync; **NOT shared** with third parties)
- **Encrypted in transit:** Yes (HTTPS / TLS)
- **Deletion request URL:** `https://bachatgat.savezpschools.in/delete-account.html`
- **Collected data types:**
  - Personal info → **Name** (App functionality)
  - Personal info → **Phone number** (Optional member contact inside group ledger)
  - Financial info → **Other financial info** (Manually entered SHG bookkeeping entries)
- **Biometric data:** NOT collected or transmitted; `USE_BIOMETRIC` uses Android's on-device `BiometricPrompt` solely for local unlock verification.

### Permissions Check (`AndroidManifest.xml`)
- `android.permission.INTERNET` (Normal)
- `android.permission.ACCESS_NETWORK_STATE` (Normal)
- `android.permission.USE_BIOMETRIC` (Normal — optional on-device officer unlock)
- Zero dangerous/restricted permissions.

### Screenshot Checklist (Upload 4–8 portrait screenshots, 1080×1920 or 1080×2400)
1. Group Code login screen (`संचय समृद्धी` new logo & golden glow)
2. Home Dashboard showing logged-in name/role pill and KPI cards
3. Monthly Batch Entry table (sticky header, locked saving, zebra rows)
4. Combined Active Loans screen & Max Loan Limit dialog
5. Tools screen (Officer account / PIN & Biometric / Cloud Sync / Rules)
