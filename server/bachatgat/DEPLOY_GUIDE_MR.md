# HostKarle (`savezpschools.in/bachatgat`) सेटअप मार्गदर्शक

मुख्य **`savezpschools.in`** वेबसाईटला अजिबात धक्का न लावता, स्वतंत्र **`public_html/bachatgat/`** सब-फोल्डरमध्ये **SmartBachat Plus** चा मायएसक्यूएल (MySQL) डेटाबेस व API सेटअप करण्यासाठी खालील पायऱ्या पूर्ण करा.

---

## पायरी १: cPanel मध्ये स्वतंत्र फोल्डर तयार करा
1. HostKarle cPanel मध्ये लॉगिन करा → **File Manager** उघडा.
2. `public_html/` मध्ये जा आणि **`bachatgat`** नावाचे नवीन फोल्डर तयार करा.
   - मुख्य वेबसाईटच्या कोणत्याही फाईलला हात लावू नका.
   - सर्व फाईल्स फक्त `public_html/bachatgat/` मध्येच राहतील.

## पायरी २: फाईल्स अपलोड करा
या प्रोजेक्टमधील `server/bachatgat/` फोल्डरमधील खालील फाईल्स `public_html/bachatgat/` मध्ये अपलोड करा:
- `.htaccess` *(लपलेली फाईल दिसत नसल्यास File Manager च्या Settings → "Show Hidden Files (dotfiles)" सुरू करा)*
- `api.php`
- `config.sample.php`
- `privacy-policy.html`
- `delete-account.html`

> **सूचना:** `mysql_schema.sql` फाईल `public_html` मध्ये न ठेवता फक्त phpMyAdmin मध्ये इंपोर्ट करण्यासाठी वापरा.

## पायरी ३: नवीन MySQL डेटाबेस व युजर तयार करा
1. cPanel → **MySQL Databases** (किंवा **Manage My Databases**) उघडा.
2. नवीन डेटाबेस तयार करा (उदा. `cpaneluser_bachatgat`).
3. नवीन डेटाबेस युजर आणि मजबूत पासवर्ड तयार करा.
4. **Add User To Database** मध्ये या युजरला त्या डेटाबेससाठी **`ALL PRIVILEGES`** द्या.

## पायरी ४: `mysql_schema.sql` इंपोर्ट करा
1. cPanel → **phpMyAdmin** उघडा.
2. डाव्या बाजूला तुम्ही आत्ताच तयार केलेला नवीन डेटाबेस निवडा.
3. वर **Import** वर क्लिक करा → तुमच्या कॉम्प्युटरवरील `mysql_schema.sql` फाईल निवडा → **Import / Go** दाबा.
4. सर्व `bg_` ने सुरू होणारे टेबल्स तयार झाले का ते तपासा (`bg_groups`, `bg_members`, `bg_transactions`, इ.).

## पायरी ५: `config.php` तयार करा
1. cPanel File Manager मध्ये `public_html/bachatgat/` मध्ये जा.
2. `config.sample.php` चे नाव बदलून **`config.php`** करा.
3. `config.php` एडिट करून तुमची खरी माहिती भरा:
   - `db_host` (सामान्यतः `localhost`)
   - `db_name` (तुमचा नवीन डेटाबेस नाव)
   - `db_user` (तुमचा डेटाबेस युजर)
   - `db_pass` (तुमचा डेटाबेस पासवर्ड)
   - `super_admin_setup_key` (कोणतीही मोठी व सुरक्षित गुप्त की — सुपर अ‍ॅडमिन पासवर्ड पहिल्यांदा सेट करण्यासाठी)
4. बदल सेव्ह करा. (`.htaccess` मुळे `config.php` थेट ब्राउझरमधून कोणालाही उघडता येणार नाही.)

## पायरी ६: API चालू असल्याची खात्री करा (Health Check)
तुमच्या फोन किंवा कॉम्प्युटरच्या ब्राउझरमध्ये खालील लिंक उघडा:

```text
https://savezpschools.in/bachatgat/api.php?action=health
```

तुम्हाला खालीलप्रमाणे उत्तर दिसेल:
```json
{"ok":true,"status":"online", ...}
```
तसेच खालील दोन्ही पेजेसही आता तुमच्या डोमेनवर तयार राहतील:
- `https://savezpschools.in/bachatgat/privacy-policy.html`
- `https://savezpschools.in/bachatgat/delete-account.html`

## पायरी ७: जुन्या डेटाचा बॅकअप घ्या
सध्याच्या अ‍ॅपमधून प्रत्येक बचत गटासाठी **साधने → लोकल बॅकअप (JSON)** सेव्ह करून ठेवा, म्हणजे नवीन सर्व्हरवर स्विच करताना सर्व जुन्या नोंदी सुरक्षित राहतील.

## पायरी ८: अ‍ॅप HostKarle वर स्विच करा
`api.php?action=health` लिंकवर **`"ok": true`** दिसले की मला मेसेज करा. त्यानंतर मी लगेच:
1. अ‍ॅप थेट **`https://savezpschools.in/bachatgat/api.php`** ला जोडून देईन.
2. **Google Sign-In पूर्ण काढून** थेट **गट कोड + नाव + पासवर्ड** लॉगिन सुरू करेन.
3. नवीन **v2.2.0** APK आणि Play Store `.aab` बिल्ड करून देईन.

---

### सुरक्षितता टिप
- `.htaccess` फाईल `public_html/bachatgat/` फक्त याच फोल्डरपुरती मर्यादित आहे; तिचा `savezpschools.in` च्या मुख्य वेबसाईटवर परिणाम होणार नाही.
- `config.php` मध्ये टाकलेला DB पासवर्ड कधीही कोणाला शेअर करू नका किंवा GitHub वर अपलोड करू नका.
