# ParentControl App — مراقبة هاتف الطفل (v1.3)

كود تطبيق مراقبة هاتف الطفل، الإصدار 1.3. نفس التطبيق يُثبَّت على هاتف الأب وهاتف الطفل: الأب يفتح لوحة التحكم (الحظر، الرسائل، الموقع، التنبيهات)، والطفل يُربط برمز من هاتف الأب ويعمل التطبيق في الخلفية بوضع التخفي.

## البناء (يدوي)

لا يوجد Gradle في هذا المستودع. البناء يدوي بأدوات Android SDK: aapt2 + kotlinc + d8 + zipalign + apksigner، عبر السكربت:

```bash
bash build-release-v1.3.sh
```

## توقيع الإصدار

توقيع الإصدار يتم بمفتاح محفوظ محلياً فقط (release.keystore) وليس في هذا المستودع. لا يُرفع المفتاح ولا كلمة مروره (‎.release-pw) ولا ملف release-key-info.txt ولا أي قاعدة بيانات (‎*.db / sync.db) إلى GitHub أبداً — يمنعها ملف .gitignore. التحديثات المستقبلية تُبنى بنفس المفتاح المحفوظ محلياً.

## خادم المزامنة

التطبيق يتزامن مع خادم المزامنة المجاني في المستودع parentcontrol-sync (Python stdlib + SQLite) المنشور على Render. أدخل عنوان الخادم في التطبيق: الإعدادات ← عنوان الخادم.

## الملفات

- `app/src/main/java/com/hood/parentcontrol/` — كود Kotlin (MainActivity.kt وStore.kt وSync.kt وشاشات الأب والخدمات)
- `app/src/main/AndroidManifest.xml`
- `app/src/main/res/` — الموارد (xml وvalues)
- `firebase-test-lab/` — سكربت Robo ودليل اختبار Firebase Test Lab
