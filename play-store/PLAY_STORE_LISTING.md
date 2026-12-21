# SmartBachat Plus — Google Play Store Listing & Compliance Kit

> **Package Name (`applicationId`):** `com.padmakarshinde.smartbachatplus`
> **Version:** `2.2.0` (`versionCode: 22`)
> **Target SDK:** `36` | **Min SDK:** `24` (Android 7.0+)
> **Release Bundle (from GitHub Actions):** `SmartBachatPlus-release.aab` (also at `app/build/outputs/bundle/release/app-release.aab`)
> **Play Store Icon:** `play-store/play-store-icon-512x512.png` (`512x512`, 24-bit opaque PNG, no alpha)
> **Feature Graphic:** `play-store/feature-graphic-1024x500.png` (`1024x500`, 24-bit opaque PNG, no alpha)
> **Privacy Policy HTML:** `play-store/privacy-policy.html`
> **Delete Account HTML:** `play-store/delete-account.html`

---

## ⚠️ IMPORTANT BEFORE UPLOADING TO GOOGLE PLAY CONSOLE

1. **Upload Keystore Signing (CRITICAL):**
   Use the **`SmartBachatPlus-release.aab`** artifact built and signed with your **Upload Keystore** via GitHub Actions (`.github/workflows/build-play-store-release.yml`). **Google Play Console rejects debug-signed AABs.**
   - **No Firebase / No Google Sign-In:** Starting with `v2.2.0`, SmartBachat Plus uses direct **Group Code + Member/Officer Password** login with HTTPS sync to `https://bachatgat.savezpschools.in`, so no SHA-1 fingerprints or `google-services.json` are needed!

2. **Host Privacy Policy & Account Deletion Pages:**
   Use your HTTPS URLs on `https://bachatgat.savezpschools.in/privacy-policy.html` and `https://bachatgat.savezpschools.in/delete-account.html` (or GitHub Pages) in **Play Console → App content**.

3. **Create a Reviewer Demo Group (App Access):**
   Create one non-personal demo group (e.g., `DEMO01`) with a test member via Super Admin before submitting so Google Play reviewers can test all features without needing personal data.

---

## 1. Store Listing — English (en-US / en-IN)

### App Name (16 / 30 characters)
```text
SmartBachat Plus
```

### Short Description (78 / 80 characters)
```text
Digital savings and ledger bookkeeping app for Self Help Groups (Bachat Gat).
```

### Full Description (Copy-Paste Ready)
```text
SmartBachat Plus is a structured digital bookkeeping and record-keeping application built for Self Help Groups (बचत गट / SHG) and community savings circles. It replaces paper registers with an organized ledger that group officers and members can review cleanly from their Android phones.

IMPORTANT DISCLAIMER:
SmartBachat Plus is strictly a bookkeeping, accounting, and record-keeping utility for member-managed Self Help Groups. It does NOT provide personal loans, does NOT disburse money, does NOT facilitate financial transfers, and is NOT affiliated with any bank, NBFC, lender, or government agency. All savings, loan, interest, and investment figures displayed in the app are manually recorded by the group's authorized officers for internal tracking only.

KEY FEATURES:
• Multi-Group Access via Group Code: Each Self Help Group uses its own unique group code, displaying the group's own name and isolated ledger records.
• Up to 24 Members per Group: Manage member profiles, roles (President, Secretary, Member), and individual passbooks clearly.
• Savings & Internal Loan Tracking: Record monthly savings, extra savings, refunds, internal member loan disbursements, principal repayments, interest entries, and late fees.
• External Borrowings & Investments Ledger: Log loans taken by the group from banks or other SHGs alongside external investments (such as bank FDs or funds lent to other groups) with suggested interest calculation so officers can record actual paid/received interest into monthly expenses or income.
• Automatic Monthly Summary & 23-Column Master Register: Track total group corpus, pending savings, pending EMIs, bank balance, cash on hand, monthly income, and monthly expenses in one place.
• PDF, Excel & WhatsApp Summaries: Generate clean monthly PDF reports, Excel spreadsheets, and formatted WhatsApp-ready text summaries using Android's standard share sheet and Storage Access Framework (no broad storage permission required).
• Local Backup & Cloud Sync: Create local JSON backups and synchronize group records securely over HTTPS with your group cloud ledger.
• Officer-Protected Editing: Only authorized President and Secretary accounts can add or update financial records, while regular members have read-only access to group transparency screens.

PRIVACY & SECURITY:
• Uses only minimal permissions (Internet and Network State).
• Zero ads, zero third-party ad tracking, and zero data selling.
• Passwords are stored using salted cryptographic hashing.
• All cloud synchronization runs over encrypted HTTPS connections with token-authenticated access.

Support & Group Registration Inquiries:
Email: padmakarshinde043@gmail.com
```

---

## 2. Store Listing — Marathi (mr-IN)

### App Name (16 / 30 characters)
```text
SmartBachat Plus
```

### Short Description (73 / 80 characters)
```text
बचत गटाच्या दैनंदिन बचत, कर्ज व मासिक हिशोबासाठी डिजिटल वही व अहवाल ॲप.
```

### Full Description (Copy-Paste Ready)
```text
SmartBachat Plus हे बचत गटांसाठी (Self Help Groups) तयार केलेले सुरक्षित डिजिटल हिशोब व नोंदवही (Bookkeeping & Ledger) अ‍ॅप आहे. कागदी रजिस्टरऐवजी बचत गटाचे सर्व जमा-खर्च, सभासद पासबुक, अंतर्गत कर्ज, बाह्य कर्ज, बाह्य गुंतवणूक आणि मासिक अहवाल एकाच ठिकाणी स्पष्टपणे पाहण्यासाठी आणि नोंदवण्यासाठी हे अ‍ॅप उपयुक्त आहे.

महत्त्वाची सूचना:
SmartBachat Plus हे केवळ बचत गटांच्या अंतर्गत हिशोब नोंदीसाठी (Record-keeping) बनवलेले अ‍ॅप आहे. हे अ‍ॅप कोणत्याही प्रकारचे वैयक्तिक कर्ज देत नाही, पैसे वितरित करत नाही किंवा बँकिंग व्यवहार करत नाही. तसेच हे अ‍ॅप कोणत्याही बँक, वित्तीय संस्था किंवा शासकीय विभागाशी संलग्न नाही. अ‍ॅपमधील सर्व नोंदी संबंधित बचत गटाच्या अधिकृत पदाधिकाऱ्यांकडून स्वतः नोंदवल्या जातात.

प्रमुख वैशिष्ट्ये:
• स्वतंत्र गट कोड प्रणाली: प्रत्येक बचत गटासाठी वेगळा गट कोड असल्याने लॉगिननंतर त्याच गटाचे नाव आणि स्वतंत्र हिशोब दिसतो.
• 24 सदस्यांपर्यंत व्यवस्थापन: प्रत्येक गटात कमाल 24 सदस्य जोडता येतात; अध्यक्ष, सचिव आणि सदस्यांसाठी स्वतंत्र प्रवेश व वैयक्तिक पासबुक उपलब्ध आहे.
• बचत व कर्ज नोंदी: मासिक बचत, जादा बचत, बचत परतावा, अंतर्गत कर्ज वाटप, मुद्दल परतफेड, व्याज आणि दंड यांच्या अचूक नोंदी.
• बाह्य कर्ज व बाह्य गुंतवणूक: बँक किंवा इतर बचत गटाकडून घेतलेले कर्ज आणि बँक FD किंवा इतर गटाला दिलेले कर्ज यांची स्वतंत्र नोंद ठेवा. सुचवलेल्या व्याजासह अधिकारी प्रत्यक्ष दिलेले/मिळालेले व्याज खर्च किंवा उत्पन्नात नोंदवू शकतात.
• एकूण संचित निधी व मास्टर रजिस्टर: मासिक जमा-खर्च, थकबाकी, बँक शिल्लक, रोख शिल्लक आणि 23-स्तंभी मास्टर रजिस्टर एका क्लिकवर उपलब्ध.
• PDF, Excel आणि WhatsApp अहवाल: मासिक अहवाल PDF व Excel मध्ये सेव्ह करा किंवा थेट WhatsApp वर शेअर करा (कोणत्याही अतिरिक्त स्टोरेज परवानगीशिवाय).
• लोकल बॅकअप आणि क्लाउड सिंक: गटाचा डेटा फोनवर JSON बॅकअपमध्ये सुरक्षित ठेवता येतो आणि HTTPS द्वारे सुरक्षित क्लाउड सर्व्हरवर सिंक करता येतो.
• पदाधिकारी नियंत्रित संपादन: आर्थिक नोंदींमध्ये बदल करण्याचे अधिकार फक्त अध्यक्ष व सचिवांना असून सदस्य सर्व हिशोब पारदर्शकपणे पाहू शकतात.

गोपनीयता व सुरक्षा:
• अ‍ॅपमध्ये कोणत्याही जाहिराती नाहीत किंवा तृतीय-पक्ष ट्रॅकिंग नाही.
• फक्त आवश्यक इंटरनेट परवानगी वापरली जाते.
• सर्व पासवर्ड सुरक्षित हॅशिंग पद्धतीने जतन केले जातात.

संपर्क व सहाय्य:
ईमेल: padmakarshinde043@gmail.com
```

---

## 3. Release Notes — Version 2.2.0 (22)

### English (en-US)
```text
SmartBachat Plus v2.2.0:
• Direct Group Code + Member/Officer Password login on launch (no external Google Sign-In required).
• Upgraded cloud synchronization over dedicated HTTPS server for faster, reliable multi-device updates.
• Includes External Borrowings and External Investments ledgers, 24-member limit per group, and improved performance.
```

### Marathi (mr-IN)
```text
SmartBachat Plus आवृत्ती 2.2.0:
• आता थेट गट कोड, सभासद नाव आणि पासवर्डद्वारे त्वरित लॉगिन (Google Sign-In ची आवश्यकता नाही).
• अधिक वेगवान आणि विश्वासार्ह क्लाउड सिंकसाठी समर्पित HTTPS सर्व्हर जोडला आहे.
• बाह्य कर्ज, बाह्य गुंतवणूक, 24-सदस्य मर्यादा आणि संपूर्ण मासिक अहवाल सुधारणांसह.
```

---

## 4. Play Console Setup Answers (Prevent Rejections)

### Category & Tags
- **App or Game:** App
- **Category:** **Finance** (with Financial Features declaration checked ONLY as *"My app doesn't provide any financial features"* — **DO NOT** check Personal Loans / Banking / Crypto / Payments!).
- **Tags:** `Finance`, `Budgeting`, `Personal finance`, `Bookkeeping`
- **Contact Email:** `padmakarshinde043@gmail.com`

### Ads Declaration
- Does your app contain ads? **No**

### Content Rating (IARC Questionnaire)
- Violence / Sexual content / Profanity / Drugs / Gambling: **No** to all.
- Users interact / share info publicly with strangers? **No** (private group-code circles only).
- Digital purchases / in-app billing? **No**.
- Expected Rating: **Everyone / PEGI 3 / Rated for 3+**

### Target Audience
- Target age group: **18 and over**

### News / Government / Financial Apps
- Is your app a news app? **No**
- Is your app affiliated with a government entity? **No**
- Financial Features Declaration: Select **"My app doesn't provide any financial features"**

### Data Safety Form Answers (Exact Match to v2.2.0 Codebase)
- Does your app collect or share any required user data types? **Yes** (collected for group ledger sync; **NOT shared** with third parties/advertisers)
- Is all user data encrypted in transit? **Yes** (HTTPS / TLS)
- Do you provide a way for users to request data deletion? **Yes** → `https://bachatgat.savezpschools.in/delete-account.html` (or your GitHub Pages URL)
- Data types collected (**Collected only, NOT shared, Required for core group sync**):
  - **Personal info → Name** (App functionality / Group member identification)
  - **Personal info → Phone number** (Optional member contact record inside group ledger)
  - **Financial info → Other financial info** (Manually entered SHG savings/loan/expense bookkeeping entries)
- Email address, Location, Contacts, SMS, Call Logs, Photos/Videos, Audio, Device IDs for Ads: **Not collected**

### Permissions Check (`AndroidManifest.xml`)
- `android.permission.INTERNET` (Normal)
- `android.permission.ACCESS_NETWORK_STATE` (Normal)
- Zero dangerous/restricted permissions.

### App Access Instructions (Paste into Play Console → App content → App access)
```text
SmartBachat Plus uses Group Code + Member Name + Password login to access isolated Self Help Group (SHG) ledgers.

To review the app:
1. On the Group Login screen, enter the demo Group Code: [INSERT_DEMO_GROUP_CODE]
2. Tap "पुढे जा / लॉगिन" or select the demo member name: [INSERT_DEMO_MEMBER_NAME]
3. Enter the test password: [INSERT_DEMO_PASSWORD]

Note: Before submitting, create a demo group in the Super Admin dashboard with sample non-personal entries and replace the bracketed placeholders above with real working credentials.
```

### Screenshot Checklist (Upload manually to Play Console)
Capture **4 to 8 portrait phone screenshots** (`1080 × 1920` or `1080 × 2400`, PNG/JPG):
1. Group Code login screen (`SmartBachat Plus` branding)
2. Main Home Dashboard showing `एकूण संचित निधी`, `एकूण सभासद खाते (X / 24)`, `बाह्य कर्ज`, `बाह्य गुंतवणूक`
3. External Borrowings (`बाह्य कर्ज`) or External Investments (`बाह्य गुंतवणूक`) screen
4. 23-column Master Register / Monthly Report screen
5. Tools screen showing `क्लाउड सिंक`, `लोकल बॅकअप`, `बचत गट नियम व सूचना`
