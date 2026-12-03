package com.hood.parentcontrol

import android.app.Activity
import android.app.AppOpsManager
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Process
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    lateinit var store: Store
    lateinit var ui: Ui
    var current: String = "home"
    var showLink: Boolean = false
    var msgFilter: String = "الكل"
    var msgQuery: String = ""

    // v1.3 step-by-step permission wizard (child mode, after linking).
    // One permission at a time, no list screen. Step order:
    // 0 Location (system Allow/Deny dialog) -> 1 Device Admin (system
    // Activate/Cancel screen) -> 2 Accessibility -> 3 Notification
    // Listener -> 4 Usage Access (each opens its Android settings page
    // directly from a one-permission screen). Granted or skipped, the
    // wizard always advances; after step 4 the app locks into child mode.
    var permStep: Int = 0
    var permAutoFired: Boolean = false
    var permAwaitingSettings: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = Store(this)
        render()
        // Sync polling every 30 seconds on a background thread.
        Thread {
            while (true) {
                try { Thread.sleep(30000) } catch (e: InterruptedException) { break }
                try {
                    val newEvents = Sync.pollOnce(store, this@MainActivity)
                    if (newEvents > 0) runOnUiThread { render() }
                } catch (e: Exception) { /* silent: status text only */ }
            }
        }.apply { isDaemon = true }.start()
    }

    override fun onResume() {
        super.onResume()
        // Returning from a settings page (steps 2-4): granted or skipped,
        // always move to the next permission.
        if (store.role == "child" && !store.permissionsDone && permAwaitingSettings) {
            permAwaitingSettings = false
            advancePermStep()
            return
        }
        render()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        // Step 0 Location: the system Allow/Deny dialog answered -> next step.
        if (requestCode == 1001) advancePermStep() else render()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        // Step 1 Device Admin: the system Activate/Cancel screen closed -> next step.
        if (requestCode == 1002) advancePermStep() else render()
    }

    private fun advancePermStep() {
        permStep++
        permAutoFired = false
        permAwaitingSettings = false
        if (permStep >= 5) {
            permStep = 0
            store.setPermissionsDone()
        }
        render()
    }

    fun render() {
        ui = Ui(this)
        val root = when {
            store.role == null -> if (showLink) linkScreen() else roleScreen()
            store.role == "child" -> if (!store.permissionsDone) wizardScreen() else childScreen()
            else -> fatherShell()
        }
        root.setBackgroundColor(ui.p.surface)
        setContentView(root)
    }

    fun go(screen: String) {
        current = screen
        render()
    }

    private fun roleScreen(): View {
        val col = ui.column()
        col.addView(ui.title("مراقبة هاتف الطفل"))
        col.addView(ui.body("نفس التطبيق يثبّت على هاتف الأب وهاتف الطفل. اختر الدور عند أول تشغيل."))
        col.addView(ui.spacer(16))
        val fatherCard = ui.card()
        fatherCard.addView(ui.titleMed("أنا الأب"))
        fatherCard.addView(ui.body("أفتح لوحة التحكم الكاملة: الحظر، المراقبة المباشرة، الرسائل، الموقع والتنبيهات."))
        fatherCard.addView(ui.filledButton("دخول كأب") { store.setRoleFather(); render() })
        col.addView(fatherCard)
        val childCard = ui.card()
        childCard.addView(ui.titleMed("هذا هاتف الطفل"))
        childCard.addView(ui.body("أدخل رمز الربط من هاتف الأب، ويعمل التطبيق في الخلفية بوضع التخفي بدون لوحة تحكم ظاهرة للطفل."))
        childCard.addView(ui.outlinedButton("دخول كهاتف طفل") { showLink = true; render() })
        col.addView(childCard)
        return ui.scroll(col)
    }

    private fun linkScreen(): View {
        val col = ui.column()
        col.addView(ui.title("ربط هاتف الطفل"))
        col.addView(ui.body("أدخل رمز الربط المكون من 6 أرقام الظاهر في لوحة تحكم الأب."))
        val codeInput = ui.input("رمز الربط — 6 أرقام", numeric = true)
        col.addView(codeInput)
        val error = ui.body("", ui.p.error)
        col.addView(error)
        col.addView(ui.filledButton("ربط وتفعيل الحماية") {
            val code = codeInput.text.toString()
            if (code.length != 6) {
                error.text = "الرمز يجب أن يكون 6 أرقام"
            } else {
                store.setRoleChild(code)
                permStep = 0
                permAutoFired = false
                permAwaitingSettings = false
                render()
            }
        })
        col.addView(ui.outlinedButton("رجوع") { showLink = false; render() })
        return ui.scroll(col)
    }

    // v1.2 locked child screen: NO linking-code row and NO exit button/input.
    // The only way back from child mode is reinstalling the app or clearing
    // its data manually on the child's phone. The code stays visible only
    // in the father's dashboard.
    private fun childScreen(): View {
        val col = ui.column()
        col.gravity = Gravity.CENTER_VERTICAL
        col.addView(ui.title("الحماية مفعّلة"))
        col.addView(ui.body("هذا الهاتف مربوط بحساب الأب ويعمل في الخلفية بوضع التخفي. لا توجد لوحة تحكم ظاهرة هنا."))
        col.addView(ui.spacer(16))
        val card = ui.card()
        card.addView(ui.statusRow("الحالة", "مربوط ومفعّل"))
        card.addView(ui.statusRow("وضع التخفي", if (store.stealthMode) "مفعّل" else "متوقف"))
        card.addView(ui.statusRow("حماية من الحذف", if (store.uninstallProtection) "مفعّلة" else "متوقفة"))
        card.addView(ui.statusRow("المراقبة", "تعمل في الخلفية"))
        col.addView(card)
        col.addView(ui.spacer(12))
        col.addView(ui.body("تم منح الصلاحيات عبر طلب مباشر خطوة بخطوة بعد الربط. الحظر والقراءة الصامتة والموقع تعمل فقط مع الصلاحيات الممنوحة فعلاً."))
        return ui.scroll(col)
    }

    // ---- v1.3 permission wizard: one permission at a time, direct ----
    // ---- system request each time. No list screen.                 ----

    private fun isAccessibilityGranted(): Boolean {
        val enabled = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: ""
        return enabled.contains(packageName)
    }

    private fun isNotificationListenerGranted(): Boolean {
        val enabled = Settings.Secure.getString(contentResolver, "enabled_notification_listeners") ?: ""
        return enabled.contains(packageName)
    }

    private fun isDeviceAdminGranted(): Boolean {
        val dpm = getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        return dpm.isAdminActive(ComponentName(this, AdminReceiver::class.java))
    }

    private fun isUsageAccessGranted(): Boolean {
        val appOps = getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        return appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), packageName) == AppOpsManager.MODE_ALLOWED
    }

    private fun isLocationGranted(): Boolean {
        return checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    }

    private fun requestDeviceAdmin() {
        val comp = ComponentName(this, AdminReceiver::class.java)
        val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
        intent.putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, comp)
        intent.putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, "تفعيل حماية تطبيق مراقبة هاتف الطفل من الحذف.")
        startActivityForResult(intent, 1002)
    }

    private fun wizardScreen(): View {
        val col = ui.column()
        col.addView(ui.title("منح الصلاحيات — خطوة بخطوة"))
        col.addView(ui.body("بعد الربط، يطلب التطبيق كل صلاحية مباشرة وحدها: وافق أو ألغِ، ثم ينتقل للتي بعدها. بعد آخر خطوة يختفي التطبيق ويعمل في الخلفية."))
        col.addView(ui.spacer(8))
        col.addView(ui.body("الخطوة ${permStep + 1} من 5"))
        col.addView(ui.spacer(8))
        when (permStep) {
            0 -> {
                // Step 1 — Location: system Allow/Deny dialog, fired directly.
                col.addView(ui.titleMed("صلاحية الموقع"))
                col.addView(ui.body("لازمة لمعرفة مكان الطفل والتنبيه عند خروجه من المنطقة الآمنة (البيت/المدرسة). سيظهر الآن طلب نظام: اضغط «سماح» أو «رفض»."))
                if (isLocationGranted()) {
                    col.addView(ui.body("ممنوحة بالفعل — يتم الانتقال للخطوة التالية.", ui.p.tertiary))
                    col.post { if (permStep == 0) advancePermStep() }
                } else {
                    if (!permAutoFired) {
                        permAutoFired = true
                        col.post { requestPermissions(arrayOf(android.Manifest.permission.ACCESS_FINE_LOCATION), 1001) }
                    }
                    col.addView(ui.filledButton("اطلب صلاحية الموقع") {
                        requestPermissions(arrayOf(android.Manifest.permission.ACCESS_FINE_LOCATION), 1001)
                    })
                    col.addView(ui.outlinedButton("تخطي") { advancePermStep() })
                }
            }
            1 -> {
                // Step 2 — Device Admin: system Activate/Cancel screen, fired directly.
                col.addView(ui.titleMed("مسؤول الجهاز"))
                col.addView(ui.body("لازم لمنع الحذف: يمنع حذف التطبيق أو إيقافه بدون رمز الأب. ستظهر الآن شاشة نظام: اضغط «تفعيل» أو «إلغاء»."))
                if (isDeviceAdminGranted()) {
                    col.addView(ui.body("ممنوحة بالفعل — يتم الانتقال للخطوة التالية.", ui.p.tertiary))
                    col.post { if (permStep == 1) advancePermStep() }
                } else {
                    if (!permAutoFired) {
                        permAutoFired = true
                        col.post { requestDeviceAdmin() }
                    }
                    col.addView(ui.filledButton("فتح شاشة التفعيل") { requestDeviceAdmin() })
                    col.addView(ui.outlinedButton("تخطي") { advancePermStep() })
                }
            }
            2 -> {
                // Step 3 — Accessibility: Android has no direct dialog for
                // this; the system settings page opens directly, one permission.
                col.addView(ui.titleMed("صلاحية الوصول (Accessibility)"))
                col.addView(ui.body("لازمة للحظر والمراقبة: تسمح للتطبيق بمعرفة التطبيق المفتوح ومنعه عند الحاجة. أندرويد لا يعرض لها نافذة موافقة مباشرة، بل يفتح صفحة الإعدادات الخاصة بها: فعّل «مراقبة هاتف الطفل» هناك، أو ارجع بدون تفعيل لإلغائها."))
                if (isAccessibilityGranted()) {
                    col.addView(ui.body("ممنوحة بالفعل — يتم الانتقال للخطوة التالية.", ui.p.tertiary))
                    col.post { if (permStep == 2) advancePermStep() }
                } else {
                    col.addView(ui.filledButton("اطلب الصلاحية") {
                        permAwaitingSettings = true
                        startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                    })
                    col.addView(ui.outlinedButton("تخطي") { advancePermStep() })
                }
            }
            3 -> {
                // Step 4 — Notification Listener: settings page, one permission.
                col.addView(ui.titleMed("قارئ الإشعارات"))
                col.addView(ui.body("لازم للقراءة الصامتة: تصل الرسائل والإشعارات هنا بدون فتح التطبيق عند الطفل وبدون تشغيل شاشته. أندرويد يفتح صفحة الإعدادات الخاصة بها مباشرة: فعّل «مراقبة هاتف الطفل» هناك، أو ارجع بدون تفعيل لإلغائها."))
                if (isNotificationListenerGranted()) {
                    col.addView(ui.body("ممنوحة بالفعل — يتم الانتقال للخطوة التالية.", ui.p.tertiary))
                    col.post { if (permStep == 3) advancePermStep() }
                } else {
                    col.addView(ui.filledButton("اطلب الصلاحية") {
                        permAwaitingSettings = true
                        startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                    })
                    col.addView(ui.outlinedButton("تخطي") { advancePermStep() })
                }
            }
            else -> {
                // Step 5 — Usage Access: settings page, one permission.
                col.addView(ui.titleMed("الوصول لاستخدام التطبيقات"))
                col.addView(ui.body("لازم لمعرفة وقت استخدام كل تطبيق وتطبيق الحد اليومي لوقت الشاشة. أندرويد يفتح صفحة الإعدادات الخاصة بها مباشرة: فعّل «مراقبة هاتف الطفل» هناك، أو ارجع بدون تفعيل لإلغائها."))
                if (isUsageAccessGranted()) {
                    col.addView(ui.body("ممنوحة بالفعل — يتم الانتقال للخطوة التالية.", ui.p.tertiary))
                    col.post { if (permStep == 4) advancePermStep() }
                } else {
                    col.addView(ui.filledButton("اطلب الصلاحية") {
                        permAwaitingSettings = true
                        startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                    })
                    col.addView(ui.outlinedButton("تخطي") { advancePermStep() })
                }
            }
        }
        return ui.scroll(col)
    }

    private fun fatherShell(): View {
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.layoutDirection = View.LAYOUT_DIRECTION_RTL
        root.setBackgroundColor(ui.p.surface)
        root.layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)

        val title = when (current) {
            "home" -> "مراقبة هاتف الطفل"
            "block" -> "الحظر"
            "monitor" -> "المراقبة المباشرة"
            "messages" -> "الرسائل والإشعارات"
            "track" -> "التتبع"
            "location" -> "الموقع"
            "alerts" -> "التنبيهات الذكية"
            else -> "الإعدادات"
        }
        val isSub = current == "track" || current == "location" || current == "alerts"
        val topBar = LinearLayout(this)
        topBar.orientation = LinearLayout.HORIZONTAL
        topBar.layoutDirection = View.LAYOUT_DIRECTION_RTL
        topBar.setBackgroundColor(ui.p.surfaceContainer)
        topBar.setPadding(ui.dp(16), ui.dp(12), ui.dp(16), ui.dp(12))
        if (isSub) {
            val back = Button(this)
            back.text = "‹ رجوع"
            back.isAllCaps = false
            back.setTextColor(ui.p.primary)
            back.setBackgroundColor(android.graphics.Color.TRANSPARENT)
            back.setOnClickListener { go("home") }
            topBar.addView(back)
        }
        val titleView = ui.title(title, 20)
        titleView.layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        topBar.addView(titleView)
        root.addView(topBar)

        val content = LinearLayout(this)
        content.orientation = LinearLayout.VERTICAL
        content.layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        val body: View = when (current) {
            "home" -> homeScreen()
            "block" -> blockScreen()
            "monitor" -> monitorScreen()
            "messages" -> messagesScreen()
            "track" -> trackScreen()
            "location" -> locationScreen()
            "alerts" -> alertsScreen()
            else -> settingsScreen()
        }
        content.addView(body)
        root.addView(content)

        val nav = LinearLayout(this)
        nav.orientation = LinearLayout.HORIZONTAL
        nav.layoutDirection = View.LAYOUT_DIRECTION_RTL
        nav.setBackgroundColor(ui.p.surfaceContainer)
        val items = listOf(
            "home" to "الرئيسية", "block" to "الحظر", "monitor" to "المراقبة",
            "messages" to "الرسائل", "settings" to "الإعدادات"
        )
        for ((key, label) in items) {
            val selected = current == key || (isSub && key == "home")
            val b = Button(this)
            b.text = label
            b.isAllCaps = false
            b.textSize = 12f
            b.setTypeface(null, if (selected) android.graphics.Typeface.BOLD else android.graphics.Typeface.NORMAL)
            b.setTextColor(if (selected) ui.p.primary else ui.p.onSurfaceVariant)
            b.setBackgroundColor(android.graphics.Color.TRANSPARENT)
            b.layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            b.minHeight = ui.dp(56)
            b.setOnClickListener { go(key) }
            nav.addView(b)
        }
        root.addView(nav)
        return root
    }
}
