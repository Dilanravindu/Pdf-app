# Paperklar Play Store එකට දාන විදිහ

## 1. Signing key එක හදන්න (එක පාරයි)

Computer එකක Java නැත්නම් https://shell.cloud.google.com අරින්න (browser එකේම වැඩ). මේක paste කරන්න. Password එකක් අහනවා, ශක්තිමත් එකක් දාලා password manager එකක save කරගන්න.

```
keytool -genkeypair -v -keystore paperklar.jks -storetype PKCS12 -alias paperklar -keyalg RSA -keysize 4096 -validity 10000 -dname "CN=Asuralabs"
base64 -w0 paperklar.jks > paperklar.txt
cloudshell download paperklar.jks
cloudshell download paperklar.txt
```

`paperklar.jks` file එක ආරක්ෂිත තැනක තියාගන්න (USB, password manager). **මේ file එකයි password එකයි repo එකට දාන්න එපා, කාටවත් යවන්න එපා.** Repo එක public.

## 2. GitHub Secrets

Repo එකේ Settings > Secrets and variables > Actions > New repository secret:

| නම | දාන්න ඕන දේ |
|---|---|
| `KEYSTORE_BASE64` | `paperklar.txt` එකේ තියෙන ඔක්කොම අකුරු |
| `KEYSTORE_PASSWORD` | ඔයා දාපු password එක |

දාලා ඉවර වුණාම `paperklar.txt` මකන්න.

## 3. AAB එක හදන්න

Actions > Build for Google Play > Run workflow. ඉවර වුණාම ඒ run එකේ යට **Paperklar-aab** download කරලා unzip කරන්න. Play Console එකට යවන්නේ `Paperklar.aab`.

## 4. Play Console

1. Create app: නම `listing.txt` එකේ TITLE එක, default language English (United States), App, Free.
2. Store listing: `store/en`, `store/de`, `store/si` folder වල `listing.txt`, `feature-graphic.png`, `1-` ඉඳන් `6-` වෙනකම් screenshots. Icon එක `store/icon-512.png`.
3. Category: Productivity. Email: dilanravindu98@gmail.com
4. Privacy policy: https://dilanravindu.github.io/paperklar/privacy.html

## 5. App content forms

මේවා මගේ යෝජනා. Form එකේ ප්‍රශ්නය කියවලා, වෙනස් දෙයක් අහනවා නම් ඒකට ගැලපෙන උත්තරේ දෙන්න.

| Form | උත්තරය |
|---|---|
| Ads | No |
| App access | All functionality is available without special access |
| Target audience | 18 and over |
| News app | No |
| Government app | No |
| Financial features | My app doesn't provide any financial features |
| Health | No health features |
| Advertising ID | No |
| Content rating | Utility / Productivity, ඔක්කොම No |

### Data safety

Collect කරනවද: **Yes** (Google ML Kit නිසා, developer ට මුකුත් එන්නේ නෑ)

- Encrypted in transit: **Yes**
- Account creation: **No, users cannot create an account**

| Data type | Collected | Shared | Required | Purpose |
|---|---|---|---|---|
| App activity > App interactions | Yes | No | Required | Analytics |
| App info and performance > Diagnostics | Yes | No | Required | Analytics |
| App info and performance > Crash logs | No | | | |
| Device or other IDs | Yes | No | Required | Analytics |
| Files and docs, Photos, Personal info, Financial info | No | | | |

ලියවිලි phone එකෙන් එළියට යන්නේ user ම share කරද්දී විතරයි, ඒ නිසා ඒවා "collected" නෙවෙයි. මූලාශ්‍රය: https://developers.google.com/ml-kit/android-data-disclosure

## 6. Closed testing

1. Testing > Closed testing > Create track. AAB එක upload කරන්න.
2. Testers ලාගේ Gmail ලිපින list එකක් හදන්න. 12ක් ඕන, 15ක් 20ක් දාන්න.
3. Opt-in link එක එයාලට යවන්න. Link එකෙන් join වෙලා, Play Store එකෙන් install කරන්න ඕන.
4. දවස් 14 ක් 12 දෙනෙක්වත් එක දිගට ඉන්න ඕන. ඊට පස්සේ Apply for production.

GitHub එකෙන් ගත්ත test APK එක තියෙන අය: key එක වෙනස් නිසා Play version එක ඒක උඩින් install වෙන්නේ නෑ. මුලින්ම Settings > ඔක්කොම backup කරන්න, app එක uninstall කරන්න, Play Store එකෙන් install කරන්න, backup එක ආපහු ගන්න.

## තාම බලන්න ඕන දේවල්

- "Paperklar" නම: Play Store එකේ සහ https://register.dpma.de එකේ search කරන්න.
- Google Translate badge එක: Google එකෙන් තමන්ගේ badge පින්තූරයක් පාවිච්චි කරන්න කියනවා (https://docs.cloud.google.com/translate/attribution). App එකේ දැනට තියෙන්නේ text credit එකයි disclaimer එකයි.
- ජර්මනියේ apps සහ websites වලට Impressum එකක් ඕන වෙන්න පුළුවන්. Free, ads නැති app එකකට ඕනද කියලා IHK එකකින් හෝ lawyer කෙනෙක්ගෙන් අහන්න.
