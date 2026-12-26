#!/usr/bin/env python3
"""Writes res/values/strings.xml (English) and res/values-si/strings.xml (Sinhala) from one table."""
import os
from xml.sax.saxutils import escape
T = r'''
app_name|Paperklar|Paperklar
search|Search your documents|ඔයාගේ ලියවිලි හොයන්න
settings|Settings|Settings
back|Back|ආපහු
scan_title|Scan a\ndocument|ලියවිල්ලක්\nscan කරන්න
open_camera|Open camera|කැමරාව අරින්න
open_pdf|Open a PDF|PDF එකක් අරින්න
tools|Tools|මෙවලම්
recent|Recent|අලුත්ම ඒවා
upcoming|Coming up|ළඟදී එන දවස්
no_docs|Scan a letter or open a PDF. It will show up here.|ලිපියක් scan කරන්න, නැත්නම් PDF එකක් අරින්න. ඒක මෙතන පේනවා.
nothing_found|Nothing found|මුකුත් හම්බුණේ නෑ
t_letter|Read a letter|ලිපිය කියවන්න
t_sign|Sign|අත්සන් කරන්න
t_hide|Hide info|විස්තර හංගන්න
t_size|Fit to size|Size අඩු කරන්න
t_merge|Merge|එකතු කරන්න
t_photo|Photo to PDF|Photo එක PDF
t_reply|Reply letters|උත්තර ලිපි
t_id|ID card|ID card
t_text|Copy text|අකුරු copy
pick_doc|Which document?|මොන ලියවිල්ලද?
pick_merge|Tap in the order you want|ඕන පිළිවෙළට තෝරන්න
new_scan|New scan|අලුතෙන් scan කරන්න
merge_need|Choose at least two documents|අඩුම ගානේ දෙකක් තෝරන්න
ok|OK|හරි
cancel|Cancel|එපා
save|Save|Save කරන්න
done|Done|ඉවරයි
delete|Delete|මකන්න
pages_n|%1$d pages|පිටු %1$d
page_1|1 page|එක පිටුවයි
doc_scan|Scan %1$s|Scan %1$s
doc_photo|Photos %1$s|Photos %1$s
doc_id|ID card %1$s|ID card %1$s
doc_merged|Merged %1$s|එකතු කරපු එක %1$s
suffix_signed|signed|අත්සන් කළා
suffix_safe|safe copy|හංගපු copy එක
suffix_part|part|කොටසක්
opening|Opening…|අරිනවා…
working|Working…|වැඩ කරනවා…
reading|Reading the text…|අකුරු කියවනවා…
b_understand|Understand|තේරුම් ගන්න
b_sign|Sign|අත්සන
b_send|Send|යවන්න
more|More|තව
m_rename|Rename|නම වෙනස් කරන්න
m_pages|Arrange pages|පිටු හදන්න
m_add|Add pages|පිටු එකතු කරන්න
m_photo|Add photos|Photos එකතු කරන්න
m_text|Copy text|අකුරු copy කරන්න
m_hide|Hide private info|පෞද්ගලික විස්තර හංගන්න
m_save|Save to phone|Phone එකට save කරන්න
m_print|Print|Print කරන්න
delete_q|Delete this document?|මේ ලියවිල්ල මකන්නද?
delete_note|It cannot be brought back.|ආපහු ගන්න බෑ.
copied|Text copied|අකුරු copy කළා
no_text|No text found on these pages|මේ පිටු වල අකුරු හම්බුණේ නෑ
whole_text|All text|ඔක්කොම අකුරු
copy_all|Copy all|ඔක්කොම copy කරන්න
send_title|Send|යවන්න
send_size|File size|File එකේ size එක
size_full|Best|හොඳම එක
size_mb|Under %1$d MB|%1$d MB ට අඩුව
size_ready|Ready: %1$s|ලෑස්තියි: %1$s
size_fail|This document cannot get that small. Split it into parts.|මේක එච්චර පොඩි කරන්න බෑ. කොටස් වලට කඩන්න.
email|Email|Email
other_apps|Other apps|වෙන apps
no_app|No app found for this|ඒකට app එකක් නෑ
saved|Saved|Save කළා
sign_title|Sign page %1$d of %2$d|අත්සන් කරන්න: %2$d න් %1$d වෙනි පිටුව
your_signs|Your signatures|ඔයාගේ අත්සන්
draw_new|Draw new|අලුත් එකක්
draw_title|Sign with your finger|ඇඟිල්ලෙන් අත්සන් කරන්න
clear|Clear|මකන්න
add_date|Date|දවස
add_words|Words|වචන
add_words_hint|What should it say?|මොනවද ලියන්න ඕන?
sign_help|Drag to move. Pull the corner to resize.|ඇදලා තියන්න. කොනෙන් ලොකු පොඩි කරන්න.
sign_none|Tap a signature to put it on the page|අත්සන tap කරලා පිටුවට දාන්න
sign_law|This is a picture of your signature. In Germany, ending a job or a rental contract needs a paper letter signed by hand.|මේක ඔයාගේ අත්සනේ පින්තූරයක් විතරයි. ජර්මනියේ රස්සාවක් හෝ ගෙයක් නවත්තන ලිපියට, කොළේ අතින්ම අත්සන් කරන්න ඕන.
remove_sign_q|Delete this signature?|මේ අත්සන මකන්නද?
blue_ink|Blue ink|නිල් පාට
black_ink|Black ink|කළු පාට
prev_page|Previous page|කලින් පිටුව
next_page|Next page|ඊළඟ පිටුව
hide_title|Hide private info|විස්තර හංගන්න
hide_found|Found on this page|මේ පිටුවේ හම්බුණ ඒවා
hide_help|Drag over anything else you want to hide. Tap a box to show it again.|තව හංගන්න ඕන තැන් උඩින් අඳින්න. ආපහු පෙන්නන්න කොටුව tap කරන්න.
hide_unread|Some pages could not be read. Look at every page and drag over what you want to hide.|සමහර පිටු කියවන්න බැරි වුණා. හැම පිටුවක්ම බලලා, හංගන්න ඕන තැන් උඩින් අඳින්න.
hide_none|Nothing found by itself. Drag over what you want to hide.|තනියම මුකුත් හම්බුණේ නෑ. හංගන්න ඕන තැන උඩින් අඳින්න.
hide_make|Make safe copy|හංගපු copy එක හදන්න
hide_note|Hidden parts are removed, not just covered. Check every page before you send it.|හංගපු කොටස් අයින්ම වෙනවා. යවන්න කලින් හැම පිටුවම බලන්න.
k_iban|Bank account (IBAN)|බැංකු ගිණුම (IBAN)
k_phone|Phone number|Phone නම්බර් එක
k_email|Email address|Email එක
k_address|Address|ලිපිනය
k_birth|Date of birth|උපන් දවස
k_number|Customer or tax number|Customer / tax නම්බර්
pages_title|Arrange pages|පිටු හදන්න
pages_help|Tap pages to choose them|පිටු tap කරලා තෝරන්න
p_left|Earlier|ඉස්සරහට
p_right|Later|පස්සට
p_rotate|Rotate|කරකවන්න
p_split|Split off|වෙන් කරන්න
p_keep_one|A document needs at least one page|එක පිටුවක්වත් තියෙන්න ඕන
split_done|Saved as a new document|වෙනම ලියවිල්ලක් විදිහට save කළා
letter_from|From %1$s|එව්වේ: %1$s
german_word|German word: %1$s|ජර්මන් වචනය: %1$s
last_day|Last day|අන්තිම දවස
amount|Amount|ගාණ
days_left|%1$d days left|තව දවස් %1$d යි
day_left_1|1 day left|තව එක දවසයි
day_today|Today|අද
day_over|%1$d days ago|දවස් %1$d කට කලින්
estimated|Worked out from the date of the letter|ලිපියේ දවසෙන් ගණන් හැදුවා
where|Where it says this|ලිපියේ තියෙන්නේ මෙතන
no_date|No last day found. Look in the letter.|අන්තිම දවසක් හම්බුණේ නෑ. ලිපියේ බලන්න.
set_date|Set the date yourself|දවස ඔයාම දාන්න
change_date|Change date|දවස වෙනස් කරන්න
remind_me|Remind me|මතක් කරන්න
remind_before|Remind me how early?|කීයකට කලින් මතක් කරන්නද?
remind_1|1 day before|දවසකට කලින්
remind_3|3 days before|දවස් 3 කට කලින්
remind_7|1 week before|සතියකට කලින්
reminding|Reminder is on: %1$s|මතක් කරනවා: %1$s
remind_off|Turn reminder off|මතක් කරන එක නවත්තන්න
remind_past|That day is already over|ඒ දවස ඉවරයි
remind_late|The last day is today and reminders come at 9 in the morning, so there is none left|අන්තිම දවස අද. මතක් කරන්නේ උදේ 9ට නිසා තව එකක් එන්නේ නෑ
notif_needed|Allow notifications so the reminder can reach you|මතක් කරන්න නම් notifications වලට ඉඩ දෙන්න
notif_title|%1$s: last day %2$s|%1$s: අන්තිම දවස %2$s
notif_channel|Deadlines|අන්තිම දවස්
translate_b|Translate with Google: %1$s|Translate with Google: %1$s
translated_h|The whole letter in %1$s|මුළු ලිපියම: %1$s
translating|Translating… The first time needs the internet (about 30 MB).|පරිවර්තනය කරනවා… පළවෙනි පාරට internet ඕන (30 MB විතර).
translate_fail|Could not translate. Check the internet and try again.|පරිවර්තනය කරන්න බැරි වුණා. Internet එක බලලා ආපහු උත්සාහ කරන්න.
translate_by|Automatic translation by Google Translate. It can contain mistakes. More|Google Translate වලින් කරපු auto පරිවර්තනයක්. වැරදි තියෙන්න පුළුවන්. විස්තර
translate_title|About the translation|පරිවර්තනය ගැන
translate_note|This text was translated automatically by Google Translate, on this phone. It is not checked by a person.|මේ අකුරු Google Translate වලින් auto පරිවර්තනය කළේ, මේ phone එකේම. මනුස්සයෙක් මේක බලලා නෑ.
pay_qr|QR code to pay|ගෙවන්න QR එකක්
reply_b|Write a reply|උත්තරයක් ලියන්න
check_letter|The app can misread. Check the letter before you pay or reply.|App එකට වැරදෙන්න පුළුවන්. ගෙවන්න හෝ උත්තර දෙන්න කලින් ලිපිය බලන්න.
what_to_do|What to do|මොකද කරන්න ඕන
qr_name|Name of the receiver|ලබන කෙනාගේ නම
qr_iban|IBAN|IBAN
qr_amount|Amount in euro|ගාණ (euro)
qr_purpose|Reference|Reference එක
qr_make|Make QR code|QR එක හදන්න
qr_bad|Check the name, the IBAN and the amount|නම, IBAN එක, ගාණ බලන්න
qr_note|Scan it with your banking app, or share the picture to it. Compare the IBAN with the letter first.|Bank app එකෙන් scan කරන්න, නැත්නම් පින්තූරය ඒකට share කරන්න. මුලින්ම IBAN එක ලිපියත් එක්ක බලන්න.
share_qr|Share QR picture|QR පින්තූරය share කරන්න
r_title|Reply letters|උත්තර ලිපි
r_cancel|End a contract|Contract එකක් නවත්තන්න
r_cancel_d|Phone, internet, gym, insurance|Phone, internet, gym, insurance
r_object|Object to a letter|ලිපියකට විරුද්ධ වෙන්න
r_object_d|When you think a letter or fine is wrong|ලිපියක් හෝ දඩයක් වැරදියි කියලා හිතෙනවා නම්
r_time|Ask for more time to pay|ගෙවන්න කල් ඉල්ලන්න
r_time_d|When you cannot pay by the last day|අන්තිම දවසට ගෙවන්න බැරි නම්
r_addr|Tell them my new address|අලුත් ලිපිනය දන්වන්න
r_addr_d|After you move|ගෙයක් මාරු වුණාම
f_name|Your name|ඔයාගේ නම
f_addr|Your address|ඔයාගේ ලිපිනය
f_to|Who gets the letter|ලිපිය යන්නේ කාටද
f_to_addr|Their address|එයාලගේ ලිපිනය
f_place|Your city|ඔයාගේ නගරය
f_ref|Customer or file number|Customer / file නම්බර් එක
f_end|End date (empty: as soon as possible)|නවත්තන දවස (හිස් නම් ඉක්මනින්ම)
f_letterdate|Date of their letter|එයාලගේ ලිපියේ දවස
f_until|Until when do you need time?|කවදා වෙනකම් කල් ඕනද?
f_new|New address|අලුත් ලිපිනය
f_make|Make the letter|ලිපිය හදන්න
f_missing|Fill in your name and who gets the letter|ඔයාගේ නමයි, ලිපිය යන කෙනයි දාන්න
r_note|A general letter, not legal advice. For court letters or large sums, ask an advice centre.|මේක සාමාන්‍ය ලිපියක්, නීති උපදෙසක් නෙවෙයි. උසාවි ලිපි හෝ ලොකු ගණන් නම් උපදෙස් මධ්‍යස්ථානයකින් අහන්න.
s_language|Language of the app|App එකේ භාෂාව
s_look|Look|පෙනුම
look_phone|Auto|Auto
look_light|Light|Light
look_dark|Dark|Dark
s_target|Translate letters into|ලිපි පරිවර්තනය කරන භාෂාව
s_lock|Lock with fingerprint or PIN|Fingerprint හෝ PIN එකෙන් lock කරන්න
s_lock_need|Set a screen lock on your phone first|මුලින්ම phone එකට screen lock එකක් දාන්න
s_backup|Back up everything|ඔක්කොම backup කරන්න
s_backup_d|One file. You can choose Google Drive as the place.|එක file එකයි. තියන තැන විදිහට Google Drive තෝරන්න පුළුවන්.
s_restore|Bring back a backup|Backup එකක් ආපහු ගන්න
s_restored|%1$d documents brought back|ලියවිලි %1$d ක් ආපහු ගත්තා
s_restore_bad|This is not a backup of this app|මේක මේ app එකේ backup එකක් නෙවෙයි
s_privacy|Privacy|පෞද්ගලිකත්වය
s_privacy_d|Your documents are read and translated on this phone. The app does not upload them. The internet is used to download the translation language, and Google\'s tools send Google technical usage data, not your documents.|ඔයාගේ ලියවිලි කියවන්නෙයි පරිවර්තනය කරන්නෙයි මේ phone එකේමයි. App එක ඒවා කොහේටවත් යවන්නේ නෑ. Internet ඕන වෙන්නේ පරිවර්තන භාෂාව download කරන්න. Google tools වලින් Google එකට යන්නේ තාක්ෂණික පාවිච්චි data, ඔයාගේ ලියවිලි නෙවෙයි.
s_terms|Terms and responsibility|කොන්දේසි සහ වගකීම්
s_policy|Privacy policy|Privacy policy
s_sources|Official websites|රජයේ නිල websites
s_sources_d|Paperklar is not a government app and does not belong to any authority. For official information use these websites.|Paperklar රජයේ app එකක් නෙවෙයි, කිසිම රජයේ ආයතනයකට අයිතිත් නෑ. නිල තොරතුරු වලට මේ websites බලන්න.
open_web|Read on the web|Web එකේ කියවන්න
w_accept|With Start you accept the terms. Read them|"පටන් ගන්න" එබුවම කොන්දේසි වලට එකඟ වෙනවා. කියවන්න
accept|I agree|එකඟයි
terms_text|Paperklar is a free reading aid. Please keep in mind:\n\n1. The app can misread. The kind of letter, the amount, the date, the IBAN and the translation can be wrong or missing. Always check the original letter before you pay, reply or let a date pass.\n\n2. This is not legal, tax or financial advice. For important letters ask an advice centre, a lawyer or the sender.\n\n3. Reminders can come late or not at all, for example when the phone is off or saves battery.\n\n4. A signature made in the app is a picture. It does not replace a signature on paper where the law asks for one.\n\n5. Hidden details: look at every page yourself before you send it.\n\n6. You use the app at your own risk. As far as the law allows, the developer is not liable for damage from using the app or trusting its results, such as missed dates, wrong payments, fees or lost files.\n\nThis does not limit liability for intent or gross negligence, for harm to life, body or health, or where the law does not allow a limit.\n\nPaperklar is not a government app and does not belong to any authority.|Paperklar කියන්නේ ලිපි කියවන්න උදව් වෙන free app එකක්. මේවා මතක තියාගන්න:\n\n1. App එකට වැරදෙන්න පුළුවන්. ලිපි වර්ගය, ගාණ, දවස, IBAN එක, පරිවර්තනය වැරදි වෙන්න හෝ නැති වෙන්න පුළුවන්. ගෙවන්න, උත්තර දෙන්න, දවසක් අතාරින්න කලින් හැම වෙලාවෙම මුල් ලිපිය බලන්න.\n\n2. මේක නීති, tax හෝ මුදල් උපදෙසක් නෙවෙයි. වැදගත් ලිපි ගැන උපදෙස් මධ්‍යස්ථානයකින්, lawyer කෙනෙක්ගෙන් හෝ ලිපිය එව්ව තැනින් අහන්න.\n\n3. මතක් කිරීම් පරක්කු වෙන්න හෝ නොඑන්න පුළුවන්. උදාහරණයක් විදිහට phone එක off නම්, battery save කරනවා නම්.\n\n4. App එකෙන් දාන අත්සන පින්තූරයක් විතරයි. නීතියෙන් කොළේ අත්සන් කරන්න ඕන තැන් වලට මේක මදි.\n\n5. හංගපු විස්තර: යවන්න කලින් හැම පිටුවක්ම ඔයාම බලන්න.\n\n6. App එක පාවිච්චි කරන්නේ ඔයාගේ වගකීමෙන්. App එක පාවිච්චි කරලා හෝ එකේ ප්‍රතිඵල විශ්වාස කරලා වෙන පාඩු වලට, නීතියෙන් ඉඩ දෙන තාක් දුරට, developer වගකියන්නේ නෑ. උදාහරණ: පැනපු දවස්, වැරදි ගෙවීම්, දඩ, නැති වුණ files.\n\nඕනෑකමින් හෝ බරපතල නොසැලකිල්ලෙන් කරන දේවල්, ජීවිතයට හෝ සෞඛ්‍යයට වෙන හානි, සහ නීතියෙන් සීමා කරන්න බැරි දේවල් වලට මේක අදාළ නෑ.\n\nPaperklar රජයේ app එකක් නෙවෙයි, කිසිම රජයේ ආයතනයකට අයිතිත් නෑ.
stay_here|Your files stay on this phone|ඔයාගේ files මේ phone එකේ විතරයි
unlock|Unlock %1$s|%1$s අරින්න
err_open|This file could not be opened|මේ file එක අරින්න බැරි වුණා
err_password|This PDF has a password. Remove it first.|මේ PDF එකට password එකක් තියෙනවා. මුලින්ම ඒක අයින් කරන්න.
err_scan|The scanner did not start. Choose a photo instead.|Scanner එක පටන් ගත්තේ නෑ. Photo එකක් තෝරන්න.
err_any|Something went wrong. Try again.|මොකක් හරි වැරදුණා. ආපහු උත්සාහ කරන්න.
err_space|There is not enough free space|ඉඩ මදි
y_COURT_ORDER|Court letter about unpaid money|නොගෙවපු සල්ලි ගැන උසාවි ලිපියක්
d_COURT_ORDER|Act now. You usually have only two weeks to object. Ask an advice centre or a lawyer.|දැන්ම මොකක් හරි කරන්න. විරුද්ධ වෙන්න සාමාන්‍යයෙන් තියෙන්නේ සති දෙකයි. උපදෙස් මධ්‍යස්ථානයකින් හෝ lawyer කෙනෙක්ගෙන් අහන්න.
y_COLLECTION|A company collecting a debt|ණය එකතු කරන company එකක ලිපියක්
d_COLLECTION|Check that you really owe this. If yes, pay by the last day. If not, object in writing.|මේ සල්ලි ඇත්තටම දෙන්න තියෙනවද බලන්න. ඔව් නම් අන්තිම දවසට කලින් ගෙවන්න. නැත්නම් ලියලා විරුද්ධ වෙන්න.
y_REMINDER|Reminder to pay a bill|බිලක් ගෙවන්න මතක් කරන ලිපියක්
d_REMINDER|Check if you already paid. If not, pay by the last day, or it gets more expensive.|දැනටමත් ගෙව්වද බලන්න. නැත්නම් අන්තිම දවසට කලින් ගෙවන්න, නැත්නම් ගාණ වැඩි වෙනවා.
y_FINE|Fine|දඩයක්
d_FINE|Pay by the last day. If you think it is wrong, object in writing before then.|අන්තිම දවසට කලින් ගෙවන්න. වැරදියි කියලා හිතෙනවා නම් ඊට කලින් ලියලා විරුද්ධ වෙන්න.
y_TAX|Letter from the tax office|Tax office එකේ ලිපියක්
d_TAX|See if you get money back or have to pay. Keep this letter for years.|සල්ලි ආපහු ලැබෙනවද, ගෙවන්න ඕනද බලන්න. මේ ලිපිය අවුරුදු ගාණක් තියාගන්න.
y_UTILITY|Yearly bill for heating, water or power|රස්නෙ, වතුර හෝ current වල වාර්ෂික බිලක්
d_UTILITY|Compare it with last year. Check if you get money back or have to pay more.|ගිය අවුරුද්දේ එක එක්ක බලන්න. සල්ලි ආපහු ලැබෙනවද, තව ගෙවන්න ඕනද බලන්න.
y_BROADCAST|TV and radio fee|TV සහ radio ගාස්තුව
d_BROADCAST|Every home pays this once. If someone you live with already pays, tell them the number.|එක ගෙයකට එක පාරයි ගෙවන්නේ. එකට ඉන්න කෙනෙක් දැනටමත් ගෙවනවා නම්, එයාගේ නම්බර් එක දන්වන්න.
y_RENT_INCREASE|Rent is going up|ගෙවල් කුලිය වැඩි වෙනවා
d_RENT_INCREASE|Do not sign at once. You have time to check it. A tenants\' association can help.|එකපාරටම අත්සන් කරන්න එපා. බලන්න කල් තියෙනවා. Mieterverein එකකින් උදව් ගන්න පුළුවන්.
y_TERMINATION|A contract is ending|Contract එකක් ඉවර වෙනවා
d_TERMINATION|See which contract and which day. If it is your job or home, get advice quickly.|මොන contract එකද, කවදද කියලා බලන්න. රස්සාව හෝ ගෙදර නම් ඉක්මනින්ම උපදෙස් ගන්න.
y_RESIDENCE|Letter about your residence permit|වීසා / residence permit ගැන ලිපියක්
d_RESIDENCE|Note the day and collect the papers they list. Keep a copy.|දවස ලියාගන්න, ඉල්ලන papers එකතු කරන්න. Copy එකක් තියාගන්න.
y_JOBCENTER|Letter from the job office|Job office එකේ ලිපියක්
d_JOBCENTER|Go to every appointment and answer in time, or they may cut your money.|හැම appointment එකකටම යන්න, වෙලාවට උත්තර දෙන්න. නැත්නම් සල්ලි කපන්න පුළුවන්.
y_HEALTH|Letter from the health insurance|Health insurance එකේ ලිපියක්
d_HEALTH|See if they ask for a form, a photo or a payment.|Form එකක්, photo එකක් හෝ ගෙවීමක් ඉල්ලනවද බලන්න.
y_UNIVERSITY|Letter from the university|University එකේ ලිපියක්
d_UNIVERSITY|Pay the semester fee in time, or you can lose your place.|Semester ගාස්තුව වෙලාවට ගෙවන්න, නැත්නම් තැන නැති වෙන්න පුළුවන්.
y_PAYSLIP|Pay slip|පඩි විස්තරය (pay slip)
d_PAYSLIP|Nothing to pay. Keep it. You need it for rent, visa and tax.|ගෙවන්න දෙයක් නෑ. තියාගන්න. ගෙවල් වලට, visa එකට, tax එකට ඕන වෙනවා.
y_BANK|Letter from the bank|Bank එකේ ලිපියක්
d_BANK|Check the numbers. Your bank never asks for your PIN in a letter.|ගණන් හරිද බලන්න. Bank එකක් ලිපියකින් PIN එක ඉල්ලන්නේ නෑ.
y_INVOICE|Bill|බිලක්
d_INVOICE|Pay by the last day. If it says Lastschrift, the money is taken by itself.|අන්තිම දවසට කලින් ගෙවන්න. Lastschrift කියලා තියෙනවා නම් සල්ලි තනියම කැපෙනවා.
y_APPOINTMENT|Appointment|Appointment එකක්
d_APPOINTMENT|Note the day and time. If you cannot go, tell them before.|දවසයි වෙලාවයි ලියාගන්න. යන්න බැරි නම් කලින් දන්වන්න.
y_CONTRACT|Contract|Contract එකක්
d_CONTRACT|Read how long it lasts and how to end it before you sign.|අත්සන් කරන්න කලින්, කොච්චර කල්ද, නවත්තන්නේ කොහොමද කියලා බලන්න.
y_UNKNOWN|A letter|ලිපියක්
d_UNKNOWN|The app does not know this kind of letter. Open the translation to see what it says.|මේ වර්ගයේ ලිපි app එක දන්නේ නෑ. පරිවර්තනය බලන්න.
law_short|Only a picture of your signature. When is that not enough?|මේක අත්සනේ පින්තූරයක් විතරයි. මදි වෙන්නේ කවදද?
law_title|About this signature|මේ අත්සන ගැන
w_title|German letters, made clear|ජර්මන් ලිපි, තේරෙන විදිහට
w_1|Scan a letter|ලිපියක් scan කරන්න
w_1d|Or open a PDF from WhatsApp or email.|නැත්නම් WhatsApp, email වලින් ආපු PDF එකක් අරින්න.
w_2|See what it wants|මොනවද ඕන කියලා බලන්න
w_2d|What it is, how much, and until when.|මොන ලිපියක්ද, කීයද, කවදා වෙනකම්ද.
w_3|Sign and send|අත්සන් කරලා යවන්න
w_3d|As a PDF, small enough for any form.|PDF එකක් විදිහට, ඕන size එකකට.
w_go|Start|පටන් ගන්න
w_free|Free. No account, no ads.|Free. Account නෑ, ads නෑ.
zoom_help|Pinch to zoom|ඇඟිලි දෙකෙන් ලොකු කරන්න
page_of|Page %1$d of %2$d|පිටු %2$d න් %1$d
no_docs_title|No documents yet|තාම ලියවිලි නෑ
widget_empty|No deadlines|අන්තිම දවස් නෑ
'''
root = os.path.join(os.path.dirname(__file__), '..', 'app', 'src', 'main', 'res')
out = {'values': [], 'values-si': []}
for line in T.strip().split('\n'):
    k, en, si = line.split('|')
    for d, v in (('values', en), ('values-si', si)):
        v = escape(v).replace("\\'", "'").replace("'", "\\'")
        out[d].append(f'  <string name="{k}">{v}</string>')
for d, l in out.items():
    os.makedirs(os.path.join(root, d), exist_ok=True)
    with open(os.path.join(root, d, 'strings.xml'), 'w', encoding='utf-8') as f:
        f.write('<?xml version="1.0" encoding="utf-8"?>\n<!-- Written by tools/strings.py -->\n<resources>\n' + '\n'.join(l) + '\n</resources>\n')
print(len(out['values']), 'texts')
