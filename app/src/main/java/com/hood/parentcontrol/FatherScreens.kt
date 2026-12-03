package com.hood.parentcontrol

import android.view.View
import android.widget.LinearLayout

/**
 * Father screens (v1.3) — REAL DATA ONLY.
 * Every number and every row here comes from real events that arrived
 * from the linked child's phone through the sync server. When nothing
 * has arrived yet, the screen says so plainly instead of showing
 * invented numbers or messages.
 */
fun MainActivity.homeScreen(): View {
    val col = ui.column()
    col.addView(ui.title("أهلاً بك، أب"))
    col.addView(ui.body("لوحة تحكم هاتف طفلك — تعرض فقط البيانات الحقيقية الواصلة من هاتف الطفل المرتبط"))
    col.addView(ui.spacer(12))
    val blockedCount = store.blockedApps.count { it.blocked }
    val unreadNotif = store.notifications.count { !it.read }
    val unreadAlerts = store.alerts.count { !it.read }
    val c1 = ui.card()
    c1.addView(ui.titleMed("التطبيقات المحظورة"))
    if (store.blockedApps.isEmpty()) {
        c1.addView(ui.body("لا توجد تطبيقات في القائمة بعد — أضف تطبيقاً من شاشة الحظر", ui.p.onSurface))
    } else {
        c1.addView(ui.body("$blockedCount من ${store.blockedApps.size} محظورة — اضغط على الحظر لتعديل القائمة", ui.p.onSurface))
    }
    col.addView(c1)
    val c2 = ui.card()
    c2.addView(ui.titleMed("إشعارات غير مقروءة"))
    if (store.notifications.isEmpty()) {
        c2.addView(ui.body("لا توجد رسائل بعد — ستظهر هنا عند وصول إشعار حقيقي من هاتف الطفل", ui.p.onSurface))
    } else {
        c2.addView(ui.body("$unreadNotif — قراءة صامتة، بدون أن تظهر عند الطفل", ui.p.onSurface))
    }
    col.addView(c2)
    val c3 = ui.card()
    c3.addView(ui.titleMed("تنبيهات تحتاج انتباهك"))
    if (store.alerts.isEmpty()) {
        c3.addView(ui.body("لا توجد تنبيهات بعد", ui.p.onSurface))
    } else {
        c3.addView(ui.body("$unreadAlerts — تنبيهات ذكية وكلمات خطرة", ui.p.onSurface))
    }
    col.addView(c3)
    val c4 = ui.card()
    c4.addView(ui.titleMed("آخر موقع معروف"))
    c4.addView(ui.body(store.lastLocationText, ui.p.onSurface))
    col.addView(c4)
    val c5 = ui.card()
    c5.addView(ui.titleMed("وقت الشاشة اليوم"))
    if (store.screenTimeTodayMinutes <= 0) {
        c5.addView(ui.body("لا توجد بيانات استخدام بعد — تظهر هنا بعد وصول أول تقرير استخدام حقيقي", ui.p.onSurface))
    } else {
        c5.addView(ui.body("${store.screenTimeTodayMinutes} دقيقة (من بيانات الاستخدام الحقيقية)", ui.p.onSurface))
    }
    col.addView(c5)
    col.addView(ui.section("أقسام سريعة"))
    val items = listOf(
        "حظر التطبيقات والمواقع" to "block",
        "مراقبة الشاشة مباشرة" to "monitor",
        "سجل الرسائل والإشعارات" to "messages",
        "تتبع المواقع والبحث ويوتيوب" to "track",
        "الموقع والمناطق الآمنة" to "location",
        "التنبيهات الذكية" to "alerts"
    )
    for ((title, key) in items) {
        val card = ui.card()
        card.addView(ui.titleMed("$title  ›"))
        card.setOnClickListener { go(key) }
        col.addView(card)
    }
    col.addView(ui.spacer(8))
    col.addView(ui.filledButton("تحديث البيانات من الخادم الآن") {
        Thread {
            Sync.pollOnce(store, this)
            runOnUiThread { render() }
        }.start()
    })
    col.addView(ui.spacer(8))
    col.addView(ui.body("رمز الربط لهاتف الطفل: ${store.linkCode} — شاركه عند تثبيت نفس التطبيق على هاتف الطفل واختيار «هذا هاتف الطفل».")."))
    col.addView(ui.filledButton("توليد رمز ربط جديد") { store.regenerateCode(); render() })
    col.addView(ui.body("حد وقت الشاشة اليومي: ${store.screenLimitHours} ساعات — يضبط من الإعدادات."))
    col.addView(ui.body("وضع التخفي: ${if (store.stealthMode) "مفعّل" else "متوقف"}  •  حماية من الحذف: ${if (store.uninstallProtection) "مفعّلة" else "متوقفة"}"))
    return ui.scroll(col)
}

fun MainActivity.blockScreen(): View {
    val col = ui.column()
    col.addView(ui.title("حظر التطبيقات والمواقع", 20))
    col.addView(ui.body("الحظر يرسل أمراً حقيقياً إلى هاتف الطفل عبر خادم المزامنة، ويطبقه الطفل خلال 30 ثانية. لن يصل الأمر قبل نشر الخادم وإدخال عنوانه في الهاتفين."))
    col.addView(ui.section("التطبيقات"))
    if (store.blockedApps.isEmpty()) {
        col.addView(ui.body("لا توجد تطبيقات في القائمة بعد — أضف اسم تطبيق أدناه لحظره."))
    }
    store.blockedApps.forEachIndexed { index, app ->
        val card = ui.card()
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.layoutDirection = View.LAYOUT_DIRECTION_RTL
        val texts = LinearLayout(this)
        texts.orientation = LinearLayout.VERTICAL
        texts.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        texts.addView(ui.titleMed(app.name))
        val status = ui.body(if (app.blocked) "محظور" else "مسموح", if (app.blocked) ui.p.error else null)
        texts.addView(status)
        row.addView(texts)
        val sw = android.widget.Switch(this)
        sw.isChecked = app.blocked
        sw.thumbTintList = android.content.res.ColorStateList.valueOf(ui.p.primary)
        sw.trackTintList = android.content.res.ColorStateList.valueOf(ui.p.primaryContainer)
        sw.setOnCheckedChangeListener { _, v ->
            store.toggleApp(index)
            val a = store.blockedApps[index]
            status.text = if (a.blocked) "محظور" else "مسموح"
            status.setTextColor(if (a.blocked) ui.p.error else ui.p.onSurfaceVariant)
        }
        row.addView(sw)
        val del = android.widget.Button(this)
        del.text = "حذف"
        del.isAllCaps = false
        del.setTextColor(ui.p.error)
        del.setBackgroundColor(android.graphics.Color.TRANSPARENT)
        del.setOnClickListener { store.removeApp(index); render() }
        row.addView(del)
        card.addView(row)
        col.addView(card)
    }
    val newApp = ui.input("اسم تطبيق جديد")
    col.addView(newApp)
    col.addView(ui.filledButton("إضافة تطبيق وحظره") { store.addApp(newApp.text.toString()); render() })
    col.addView(ui.section("المواقع الإلكترونية"))
    if (store.blockedSites.isEmpty()) {
        col.addView(ui.body("لا توجد مواقع في القائمة بعد — أضف موقعاً أدناه لحظره."))
    }
    store.blockedSites.forEachIndexed { index, site ->
        val card = ui.card()
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.layoutDirection = View.LAYOUT_DIRECTION_RTL
        val texts = LinearLayout(this)
        texts.orientation = LinearLayout.VERTICAL
        texts.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        texts.addView(ui.titleMed(site.url))
        val status = ui.body(if (site.blocked) "محظور" else "مسموح", if (site.blocked) ui.p.error else null)
        texts.addView(status)
        row.addView(texts)
        val sw = android.widget.Switch(this)
        sw.isChecked = site.blocked
        sw.thumbTintList = android.content.res.ColorStateList.valueOf(ui.p.primary)
        sw.trackTintList = android.content.res.ColorStateList.valueOf(ui.p.primaryContainer)
        sw.setOnCheckedChangeListener { _, _ ->
            store.toggleSite(index)
            val s = store.blockedSites[index]
            status.text = if (s.blocked) "محظور" else "مسموح"
            status.setTextColor(if (s.blocked) ui.p.error else ui.p.onSurfaceVariant)
        }
        row.addView(sw)
        val del = android.widget.Button(this)
        del.text = "حذف"
        del.isAllCaps = false
        del.setTextColor(ui.p.error)
        del.setBackgroundColor(android.graphics.Color.TRANSPARENT)
        del.setOnClickListener { store.removeSite(index); render() }
        row.addView(del)
        card.addView(row)
        col.addView(card)
    }
    val newSite = ui.input("موقع جديد — مثال: site.com")
    col.addView(newSite)
    col.addView(ui.filledButton("إضافة موقع وحظره") { store.addSite(newSite.text.toString()); render() })
    return ui.scroll(col)
}

fun MainActivity.monitorScreen(): View {
    val col = ui.column()
    col.addView(ui.title("مراقبة الشاشة مباشرة", 20))
    col.addView(ui.body("البث المباشر لشاشة الطفل (فيديو لحظي) غير متوفر في هذا الإصدار — لا يوجد بث فيديو. تظهر هنا آخر الأحداث الحقيقية الواصلة من هاتف الطفل، وتُحدَّث كل 30 ثانية."))
    col.addView(ui.spacer(12))
    val screenCard = ui.card()
    val last = store.notifications.lastOrNull()
    if (last == null) {
        screenCard.addView(ui.titleMed("لا توجد بيانات بعد"))
        screenCard.addView(ui.body("لم يصل أي حدث حقيقي من هاتف الطفل بعد. تأكد من ربط الهاتفين، ومنح الصلاحيات على هاتف الطفل، وإدخال عنوان الخادم المنشور في الهاتفين."))
    } else {
        screenCard.addView(ui.titleMed("آخر حدث حقيقي"))
        screenCard.addView(ui.body("${last.app} — ${last.sender}: ${last.text}", ui.p.onSurface))
        screenCard.addView(ui.body(last.time))
    }
    col.addView(screenCard)
    col.addView(ui.filledButton("تحديث البيانات الآن") {
        Thread {
            Sync.pollOnce(store, this)
            runOnUiThread { render() }
        }.start()
    })
    col.addView(ui.spacer(8))
    val info = ui.card()
    info.addView(ui.statusRow("حالة المزامنة", store.lastSync))
    info.addView(ui.statusRow("آخر موقع", store.lastLocationText))
    info.addView(ui.statusRow("وقت الشاشة اليوم",
        if (store.screenTimeTodayMinutes > 0) "${store.screenTimeTodayMinutes} دقيقة" else "لا توجد بيانات بعد"))
    col.addView(info)
    return ui.scroll(col)
}
