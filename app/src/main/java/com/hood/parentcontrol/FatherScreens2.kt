package com.hood.parentcontrol

import android.view.View
import android.widget.Button
import android.widget.LinearLayout

/**
 * Father screens, part 2 (v1.3) — REAL DATA ONLY.
 * Messages, tracking, location and alerts show only real events that
 * arrived from the linked child's phone. Empty means "no data yet",
 * never an invented message, site, search or alert.
 */
fun MainActivity.messagesScreen(): View {
    val col = ui.column()
    col.addView(ui.title("سجل الرسائل والإشعارات", 20))
    col.addView(ui.body("قراءة صامتة: تصل الرسائل هنا من الإشعارات الحقيقية في الخلفية، بدون أن يُفتح التطبيق عند الطفل وبدون أن تشتغل شاشته. لا تظهر هنا أي رسالة حتى يصل إشعار حقيقي من هاتف الطفل."))
    val queryInput = ui.input("بحث في الرسائل")
    queryInput.setText(msgQuery)
    col.addView(queryInput)
    col.addView(ui.filledButton("بحث") { msgQuery = queryInput.text.toString(); render() })
    val chips = LinearLayout(this)
    chips.orientation = LinearLayout.HORIZONTAL
    chips.layoutDirection = View.LAYOUT_DIRECTION_RTL
    val filters = listOf("الكل", "واتساب", "الرسائل", "البريد", "يوتيوب")
    for (f in filters) {
        val chip = ui.chip(f, msgFilter == f) { msgFilter = f; render() }
        val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        lp.marginEnd = ui.dp(6); lp.topMargin = ui.dp(8)
        chip.layoutParams = lp
        chips.addView(chip)
    }
    col.addView(chips)
    col.addView(ui.spacer(8))
    col.addView(ui.outlinedButton("تحديد الكل كمقروء") { store.markAllNotificationsRead(); render() })
    val shown = store.notifications.filter {
        (msgFilter == "الكل" || it.app == msgFilter) &&
        (msgQuery.isBlank() || it.text.contains(msgQuery, ignoreCase = true) || it.sender.contains(msgQuery, ignoreCase = true))
    }
    if (shown.isEmpty()) col.addView(ui.body("لا توجد رسائل بعد — ستظهر هنا الرسائل الحقيقية الواصلة من إشعارات هاتف الطفل المرتبط."))
    for (n in shown) {
        val card = ui.card()
        if (!n.read) card.setBackgroundColor(ui.p.primaryContainer)
        card.addView(ui.titleMed("${n.app} — ${n.sender}"))
        card.addView(ui.body(n.text, ui.p.onSurface))
        card.addView(ui.body("${n.time}" + if (n.read) " • مقروءة" else " • جديدة"))
        col.addView(card)
    }
    return ui.scroll(col)
}

fun MainActivity.trackScreen(): View {
    val col = ui.column()
    col.addView(ui.title("تتبع المواقع والبحث ويوتيوب", 20))
    col.addView(ui.body("تظهر هنا فقط البيانات الحقيقية الواصلة من هاتف الطفل. لا توجد بيانات تجريبية في هذا الإصدار."))
    col.addView(ui.section("استخدام التطبيقات (بيانات حقيقية)"))
    if (store.usageLog.isEmpty()) {
        col.addView(ui.body("لا توجد بيانات استخدام بعد — تصل من هاتف الطفل بعد منح صلاحية الوصول لاستخدام التطبيقات."))
    } else {
        for (u in store.usageLog.sortedByDescending { it.minutes }) {
            val card = ui.card()
            card.addView(ui.titleMed(u.app))
            card.addView(ui.body("${u.minutes} دقيقة • ${u.time}"))
            col.addView(card)
        }
    }
    col.addView(ui.section("المواقع الإلكترونية التي زارها"))
    if (store.browseLog.isEmpty()) {
        col.addView(ui.body("لا توجد بيانات بعد."))
    } else {
        for (b in store.browseLog) {
            val card = ui.card()
            card.addView(ui.titleMed(b.site))
            card.addView(ui.body(b.url))
            card.addView(ui.body("${b.time} • ${b.duration} • ${b.category}"))
            col.addView(card)
        }
    }
    col.addView(ui.section("سجل البحث"))
    if (store.searchLog.isEmpty()) {
        col.addView(ui.body("لا توجد بيانات بعد."))
    } else {
        for (s in store.searchLog) {
            val card = ui.card()
            if (s.flagged) card.setBackgroundColor(ui.p.errorContainer)
            card.addView(ui.titleMed(s.query))
            card.addView(ui.body("${s.engine} • ${s.time}" + if (s.flagged) " • يحتاج انتباه" else ""))
            col.addView(card)
        }
    }
    col.addView(ui.section("يوتيوب"))
    if (store.youtubeLog.isEmpty()) {
        col.addView(ui.body("لا توجد بيانات بعد."))
    } else {
        for (y in store.youtubeLog) {
            val card = ui.card()
            card.addView(ui.titleMed(y.title))
            card.addView(ui.body("${y.channel} • ${y.duration} • ${y.time}"))
            col.addView(card)
        }
    }
    return ui.scroll(col)
}

fun MainActivity.locationScreen(): View {
    val col = ui.column()
    col.addView(ui.title("الموقع الجغرافي", 20))
    col.addView(ui.body("آخر موقع حقيقي للطفل والمناطق الآمنة. يصلك تنبيه فور خروجه من منطقة آمنة."))
    col.addView(ui.spacer(8))
    val info = ui.card()
    info.addView(ui.titleMed("آخر موقع"))
    info.addView(ui.body(store.lastLocationText, ui.p.onSurface))
    col.addView(info)
    col.addView(ui.section("المناطق الآمنة"))
    if (store.safeZones.isEmpty()) {
        col.addView(ui.body("لا توجد مناطق آمنة بعد."))
    } else {
        for (z in store.safeZones) {
            val card = ui.card()
            card.addView(ui.titleMed(z.name))
            card.addView(ui.body(z.address))
            card.addView(ui.body("نصف القطر: ${z.radius} • الحالة: ${if (z.inside) "الطفل بالداخل" else "الطفل خارجها الآن"}"))
            col.addView(card)
        }
    }
    col.addView(ui.spacer(8))
    col.addView(ui.body("الموقع الحقيقي يصل من هاتف الطفل بعد منح صلاحية الموقع، وعبر خادم مزامنة منشور عنوانه مدخل في الهاتفين."))
    return ui.scroll(col)
}

fun MainActivity.alertsScreen(): View {
    val col = ui.column()
    col.addView(ui.title("التنبيهات الذكية", 20))
    col.addView(ui.body("تنبيه حقيقي عند كلمة خطرة، أو محاولة حذف التطبيق، أو تثبيت تطبيق جديد، أو فتح موقع محظور. لا تظهر هنا أي تنبيهات حتى يقع حدث حقيقي."))
    col.addView(ui.outlinedButton("تحديد الكل كمقروء") { store.markAllAlertsRead(); render() })
    col.addView(ui.section("التنبيهات"))
    if (store.alerts.isEmpty()) {
        col.addView(ui.body("لا توجد تنبيهات بعد."))
    }
    for (a in store.alerts) {
        val card = ui.card()
        if (!a.read) card.setBackgroundColor(ui.p.errorContainer)
        card.addView(ui.titleMed(a.title))
        card.addView(ui.body(a.detail, ui.p.onSurface))
        card.addView(ui.body("${a.type} • ${a.time}"))
        col.addView(card)
    }
    col.addView(ui.section("الكلمات الخطرة التي تضيفها"))
    if (store.keywords.isEmpty()) {
        col.addView(ui.body("لا توجد كلمات بعد — أضف كلمة ليصلك تنبيه عند ظهورها في رسالة حقيقية."))
    }
    store.keywords.forEachIndexed { index, k ->
        val card = ui.card()
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.layoutDirection = View.LAYOUT_DIRECTION_RTL
        val t = ui.titleMed(k.word)
        t.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        row.addView(t)
        val del = Button(this)
        del.text = "حذف"
        del.isAllCaps = false
        del.setTextColor(ui.p.error)
        del.setBackgroundColor(android.graphics.Color.TRANSPARENT)
        del.setOnClickListener { store.removeKeyword(index); render() }
        row.addView(del)
        card.addView(row)
        col.addView(card)
    }
    val newWord = ui.input("كلمة خطرة جديدة")
    col.addView(newWord)
    col.addView(ui.filledButton("إضافة كلمة") { store.addKeyword(newWord.text.toString()); render() })
    return ui.scroll(col)
}

fun MainActivity.settingsScreen(): View {
    val col = ui.column()
    col.addView(ui.title("الإعدادات", 20))
    col.addView(ui.section("وضع التخفي والحماية"))
    val prot = ui.card()
    prot.addView(ui.switchRow("وضع التخفي", "إخفاء أيقونة التطبيق بعد التثبيت على هاتف الطفل", store.stealthMode) { store.setStealth(it) })
    prot.addView(ui.divider())
    prot.addView(ui.switchRow("حماية من الحذف", "منع حذف التطبيق أو إيقافه بدون رمز الأب", store.uninstallProtection) { store.setUninstallProtection(it) })
    col.addView(prot)
    col.addView(ui.section("وقت الشاشة"))
    col.addView(ui.body("الحد اليومي الحالي: ${store.screenLimitHours} ساعات"))
    val limits = LinearLayout(this)
    limits.orientation = LinearLayout.HORIZONTAL
    limits.layoutDirection = View.LAYOUT_DIRECTION_RTL
    for (h in listOf(2, 3, 4, 6)) {
        val chip = ui.chip("$h ساعات", store.screenLimitHours == h) { store.setScreenLimit(h); render() }
        val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        lp.marginEnd = ui.dp(6); lp.topMargin = ui.dp(8)
        chip.layoutParams = lp
        limits.addView(chip)
    }
    col.addView(limits)
    col.addView(ui.section("جدولة وقت الدراسة والنوم"))
    val sched = ui.card()
    sched.addView(ui.statusRow("وقت الدراسة", "16:00 — 18:00 (حظر الألعاب والترفيه)"))
    sched.addView(ui.statusRow("وقت النوم", "21:30 — 07:00 (قفل الهاتف)"))
    sched.addView(ui.body("الجدولة تُحفظ هنا؛ تطبيقها التلقائي الكامل على هاتف الطفل غير مفعّل في هذا الإصدار."))
    col.addView(sched)
    col.addView(ui.section("الربط والدور"))
    val link = ui.card()
    link.addView(ui.statusRow("الدور الحالي", "الأب"))
    link.addView(ui.statusRow("رمز الربط", store.linkCode))
    link.addView(ui.filledButton("توليد رمز ربط جديد") { store.regenerateCode(); render() })
    link.addView(ui.outlinedButton("إلغاء الربط وتغيير الدور") { store.clearRole(); render() })
    col.addView(link)
    col.addView(ui.section("خادم المزامنة (مجاني)"))
    val sync = ui.card()
    sync.addView(ui.body("الخادم يربط هاتفك بهاتف الطفل: الطفل يرسل الأحداث الحقيقية، وأنت ترسل أوامر الحظر. المزامنة كل 30 ثانية. بدون خادم منشور وعنوانه مدخل في الهاتفين، تبقى كل الشاشات فارغة."))
    sync.addView(ui.statusRow("الحالة", store.lastSync))
    col.addView(sync)
    val serverInput = ui.input("عنوان الخادم — مثال: http://10.0.2.2:8000")
    serverInput.setText(store.serverUrl)
    col.addView(serverInput)
    col.addView(ui.filledButton("حفظ عنوان الخادم") { store.setServerUrl(serverInput.text.toString()); render() })
    col.addView(ui.outlinedButton("اختبار الاتصال بالخادم") {
        Thread {
            val ok = Sync.testConnection(store)
            store.setLastSync(if (ok) "الاتصال بالخادم يعمل" else "تعذر الاتصال بالخادم — تحقق من العنوان")
            runOnUiThread { render() }
        }.start()
    })
    col.addView(ui.body("على المحاكي استخدم http://10.0.2.2:8000 ، وعلى نفس شبكة Wi-Fi استخدم IP جهاز الكمبيوتر، وبعد النشر المجاني على Render استخدم رابط خدمتك. التفاصيل في README داخل مجلد sync-server."))
    col.addView(ui.spacer(8))
    col.addView(ui.body("ملاحظة: كل البيانات المعروضة في هذا التطبيق حقيقية فقط — لا تظهر أي بيانات حتى تصل من هاتف الطفل المرتبط عبر خادم المزامنة."))
    return ui.scroll(col)
}
