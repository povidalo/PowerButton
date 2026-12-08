package com.povidalo.powerbutton

import android.app.Activity
import android.app.Dialog
import android.app.StatusBarManager
import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Space
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private lateinit var statusDot: View
    private lateinit var statusText: TextView
    private lateinit var hintText: TextView

    private var guideDialog: Dialog? = null
    private var guideShowingSetup = false
    private var tileCheckPending = false
    private var askedNotificationPermission = false
    private var batteryActionLabel: TextView? = null
    private var batteryDescription: TextView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        @Suppress("DEPRECATION")
        window.setDecorFitsSystemWindows(false)
        setContentView(buildContentView())
    }

    override fun onResume() {
        super.onResume()
        refreshState()
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        refreshState()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_NOTIFICATIONS) {
            PowerAccessibilityService.instance?.promoteToForeground()
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        if (askedNotificationPermission) return
        askedNotificationPermission = true
        requestPermissions(
            arrayOf(Manifest.permission.POST_NOTIFICATIONS),
            REQUEST_NOTIFICATIONS
        )
    }

    override fun onStop() {
        tileCheckPending = false
        super.onStop()
    }

    override fun onDestroy() {
        guideDialog?.dismiss()
        guideDialog = null
        super.onDestroy()
    }

    private fun refreshState() {
        val enabled = AccessibilityHelper.isEnabled(this)
        updateStatusUi(enabled)

        if (enabled) {
            if (guideShowingSetup) {
                guideDialog?.dismiss()
                guideDialog = null
            }
            if (ServiceSettings.isForegroundEnabled(this)) {
                PowerAccessibilityService.instance?.promoteToForeground()
                requestNotificationPermissionIfNeeded()
            } else {
                PowerAccessibilityService.instance?.refreshForegroundState()
            }
            ensureTileAdded()
        } else {
            showAccessibilityGuide()
        }
        refreshBatteryRowState()
    }

    private fun buildContentView(): View {
        val root = FrameLayout(this).apply {
            setBackgroundColor(Color.parseColor("#070A0F"))
        }

        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(24), dp(20), dp(24), dp(20))
        }

        root.setOnApplyWindowInsetsListener { _, insets ->
            val bars = insets.getInsets(WindowInsets.Type.systemBars())
            column.setPadding(
                dp(24) + bars.left,
                dp(20) + bars.top,
                dp(24) + bars.right,
                dp(20) + bars.bottom
            )
            insets
        }

        val statusChip = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(8), dp(14), dp(8))
            background = pillDrawable(Color.parseColor("#111722"), Color.parseColor("#243045"))
        }
        statusDot = View(this).apply {
            background = circleDrawable(Color.parseColor("#F59E0B"))
        }
        statusChip.addView(statusDot, LinearLayout.LayoutParams(dp(8), dp(8)).apply {
            marginEnd = dp(8)
        })
        statusText = TextView(this).apply {
            setTextColor(Color.parseColor("#E6EDF7"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
        }
        statusChip.addView(statusText)
        column.addView(statusChip, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            topMargin = dp(8)
        })

        val centerBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }
        val powerButton = PowerButtonView(this).apply {
            setOnClickListener { onPowerButtonTapped() }
        }
        val buttonSize = dp(248)
        centerBox.addView(powerButton, LinearLayout.LayoutParams(buttonSize, buttonSize))

        hintText = TextView(this).apply {
            setTextColor(Color.parseColor("#7D8AA3"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
        }
        centerBox.addView(hintText, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            topMargin = dp(6)
        })

        val powerMenuButton = actionButton(
            text = getString(R.string.power_menu),
            fill = Color.parseColor("#16203A"),
            stroke = Color.parseColor("#2A3A5C"),
            textColor = Color.parseColor("#A9C4FF")
        ).apply {
            setOnClickListener { onPowerMenuTapped() }
        }
        centerBox.addView(powerMenuButton, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            topMargin = dp(14)
        })

        column.addView(centerBox, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            0,
            1f
        ))

        val actions = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }

        val guideLink = linkText(getString(R.string.setup_guide)) { showSetupGuide() }
        actions.addView(guideLink, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ))

        column.addView(actions, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ))

        root.addView(column, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        ))
        return root
    }

    private fun actionButton(
        text: String,
        fill: Int,
        stroke: Int,
        textColor: Int
    ): TextView = TextView(this).apply {
        this.text = text
        setTextColor(textColor)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
        gravity = Gravity.CENTER
        setPadding(dp(18), dp(14), dp(18), dp(14))
        background = pillDrawable(fill, stroke)
        isClickable = true
        isFocusable = true
    }

    private fun linkText(label: String, onClick: () -> Unit): TextView = TextView(this).apply {
        text = label
        setTextColor(Color.parseColor("#8CA8E8"))
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
        setPadding(dp(8), dp(6), dp(8), dp(6))
        isClickable = true
        isFocusable = true
        setOnClickListener { onClick() }
    }

    private fun bodyText(text: String): TextView = TextView(this).apply {
        this.text = text
        setTextColor(Color.parseColor("#A6B1C4"))
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
        setLineSpacing(dp(3).toFloat(), 1f)
    }

    private fun stepRow(number: Int, text: String): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            isBaselineAligned = false
        }
        val badge = TextView(this).apply {
            this.text = number.toString()
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#A9C4FF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            background = circleDrawable(Color.parseColor("#1B2942"))
        }
        row.addView(badge, LinearLayout.LayoutParams(dp(26), dp(26)))
        row.addView(TextView(this).apply {
            this.text = text
            setTextColor(Color.parseColor("#C9D2E2"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
            setLineSpacing(dp(3).toFloat(), 1f)
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
            marginStart = dp(12)
        })
        return row
    }

    private fun warningCard(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(14), dp(12), dp(14), dp(10))
        background = GradientDrawable().apply {
            cornerRadius = dp(14).toFloat()
            setColor(Color.parseColor("#191307"))
            setStroke(dp(1), Color.parseColor("#3E3216"))
        }
        addView(TextView(this@MainActivity).apply {
            text = getString(R.string.guide_restricted_title)
            setTextColor(Color.parseColor("#FFD48F"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        })
        addView(TextView(this@MainActivity).apply {
            text = getString(R.string.guide_restricted)
            setTextColor(Color.parseColor("#C9B98F"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            setLineSpacing(dp(2).toFloat(), 1f)
            setPadding(0, dp(4), 0, 0)
        })
        addView(TextView(this@MainActivity).apply {
            text = getString(R.string.open_app_info)
            setTextColor(Color.parseColor("#8CA8E8"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setPadding(0, dp(8), 0, 0)
            isClickable = true
            isFocusable = true
            setOnClickListener {
                guideDialog?.dismiss()
                openAppInfo()
            }
        })
    }

    private fun keepAliveSection(): LinearLayout {
        val section = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        section.addView(TextView(this).apply {
            text = getString(R.string.keep_running_title)
            setTextColor(Color.parseColor("#E6EDF7"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        })
        section.addView(TextView(this).apply {
            text = getString(R.string.keep_running_intro)
            setTextColor(Color.parseColor("#8D99AE"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            setLineSpacing(dp(2).toFloat(), 1f)
        }, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(4) })

        section.addView(notificationToggleRow(), LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(10) })
        section.addView(divider(), LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            dp(1)
        ).apply { topMargin = dp(4) })

        val colorOs = DeviceSettings.isColorOs(this)
        val backgroundDescription = getString(
            if (colorOs) R.string.keep_running_background_desc
            else R.string.keep_running_background_desc_other
        )
        val autoLaunchDescription = getString(
            if (colorOs) R.string.keep_running_autolaunch_desc
            else R.string.keep_running_autolaunch_desc_other
        )

        section.addView(
            tipRow(
                getString(R.string.keep_running_background),
                backgroundDescription,
                getString(R.string.open_setting)
            ) { DeviceSettings.openBackgroundActivity(this) },
            rowParams()
        )
        section.addView(
            tipRow(
                getString(R.string.keep_running_autolaunch),
                autoLaunchDescription,
                getString(R.string.open_setting)
            ) { DeviceSettings.openAutoLaunch(this) },
            rowParams()
        )
        section.addView(batteryTipRow(), rowParams())
        section.addView(
            tipRow(
                getString(R.string.keep_running_recents),
                getString(R.string.keep_running_recents_desc),
                getString(R.string.show_recents)
            ) { openRecents() },
            rowParams()
        )
        return section
    }

    private fun rowParams() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.WRAP_CONTENT
    ).apply { topMargin = dp(2) }

    private fun batteryTipRow(): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(10), 0, dp(10))
            isClickable = true
            isFocusable = true
            setOnClickListener { onBatteryRowTapped() }
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        header.addView(TextView(this).apply {
            text = getString(R.string.keep_running_battery)
            setTextColor(Color.parseColor("#C9D2E2"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        batteryActionLabel = TextView(this).apply {
            setTextColor(Color.parseColor("#8CA8E8"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setPadding(dp(10), dp(2), 0, dp(2))
        }
        val actionLabel = batteryActionLabel!!
        header.addView(actionLabel)
        row.addView(header, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ))
        batteryDescription = TextView(this).apply {
            setTextColor(Color.parseColor("#8D99AE"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setLineSpacing(dp(1).toFloat(), 1f)
        }
        val descriptionView = batteryDescription!!
        row.addView(descriptionView, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(2) })
        refreshBatteryRowState()
        return row
    }

    private fun isBatteryOptimizationAllowed(): Boolean {
        val powerManager = getSystemService(PowerManager::class.java) ?: return false
        return powerManager.isIgnoringBatteryOptimizations(packageName)
    }

    private fun onBatteryRowTapped() {
        if (isBatteryOptimizationAllowed()) {
            // The request dialog is a no-op once granted, so open the list instead.
            DeviceSettings.openBatteryOptimizationList(this)
        } else {
            requestIgnoreBatteryOptimizations()
        }
    }

    private fun refreshBatteryRowState() {
        val label = batteryActionLabel ?: return
        val description = batteryDescription ?: return
        if (isBatteryOptimizationAllowed()) {
            label.text = getString(R.string.battery_allowed)
            description.text = getString(R.string.keep_running_battery_allowed_desc)
        } else {
            label.text = getString(R.string.allow)
            description.text = getString(R.string.keep_running_battery_desc)
        }
    }

    private fun notificationToggleRow(): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val labels = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        labels.addView(TextView(this).apply {
            text = getString(R.string.keepalive_toggle_title)
            setTextColor(Color.parseColor("#C9D2E2"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
        })
        labels.addView(TextView(this).apply {
            text = getString(R.string.keepalive_toggle_desc)
            setTextColor(Color.parseColor("#7D8AA3"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setLineSpacing(dp(1).toFloat(), 1f)
        }, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(2) })
        row.addView(labels, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(Switch(this).apply {
            isChecked = ServiceSettings.isForegroundEnabled(this@MainActivity)
            setOnCheckedChangeListener { _, checked ->
                ServiceSettings.setForegroundEnabled(this@MainActivity, checked)
                PowerAccessibilityService.instance?.refreshForegroundState()
                if (checked && AccessibilityHelper.isEnabled(this@MainActivity)) {
                    requestNotificationPermissionIfNeeded()
                }
            }
        }, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { marginStart = dp(12) })
        return row
    }

    private fun divider(): View = View(this).apply {
        setBackgroundColor(Color.parseColor("#243045"))
    }

    private fun tipRow(
        title: String,
        description: String,
        actionLabel: String,
        action: () -> Unit
    ): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(10), 0, dp(10))
            isClickable = true
            isFocusable = true
            setOnClickListener { action() }
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        header.addView(TextView(this).apply {
            text = title
            setTextColor(Color.parseColor("#C9D2E2"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        header.addView(TextView(this).apply {
            text = actionLabel
            setTextColor(Color.parseColor("#8CA8E8"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setPadding(dp(10), dp(2), 0, dp(2))
        })
        row.addView(header, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ))
        row.addView(TextView(this).apply {
            text = description
            setTextColor(Color.parseColor("#8D99AE"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setLineSpacing(dp(1).toFloat(), 1f)
        }, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(2) })
        return row
    }

    private fun cardDialog(
        title: String,
        primaryLabel: String,
        primaryAction: () -> Unit,
        secondaryLabel: String? = null,
        content: (LinearLayout) -> Unit
    ): Dialog {
        val dialog = Dialog(this)
        val outer = FrameLayout(this).apply {
            setPadding(dp(22), dp(22), dp(22), dp(22))
        }
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(22), dp(24), dp(14))
            background = GradientDrawable().apply {
                cornerRadius = dp(26).toFloat()
                setColor(Color.parseColor("#111722"))
                setStroke(dp(1), Color.parseColor("#243045"))
            }
        }
        outer.addView(card, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ))

        card.addView(TextView(this).apply {
            text = title
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 21f)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        })
        card.addView(Space(this), LinearLayout.LayoutParams(1, dp(14)))
        val contentColumn = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        content(contentColumn)
        val screenHeight = resources.displayMetrics.heightPixels
        val maxContentHeight = minOf(
            (screenHeight * 0.6f).toInt(),
            screenHeight - dp(230)
        ).coerceAtLeast(dp(120))
        val contentScroll = MaxHeightScrollView(
            this,
            maxContentHeight
        ).apply {
            isFillViewport = false
            addView(contentColumn, ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ))
        }
        card.addView(contentScroll, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ))

        card.addView(actionButton(
            text = primaryLabel,
            fill = Color.parseColor("#4F7CFF"),
            stroke = Color.parseColor("#4F7CFF"),
            textColor = Color.WHITE
        ).apply {
            setOnClickListener {
                dialog.dismiss()
                primaryAction()
            }
        }, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            topMargin = dp(20)
        })

        if (secondaryLabel != null) {
            card.addView(TextView(this).apply {
                text = secondaryLabel
                gravity = Gravity.CENTER
                setTextColor(Color.parseColor("#8D99AE"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
                setPadding(dp(8), dp(14), dp(8), dp(6))
                isClickable = true
                isFocusable = true
                setOnClickListener { dialog.dismiss() }
            }, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ))
        }

        dialog.setContentView(outer)
        dialog.setCanceledOnTouchOutside(true)
        dialog.setOnDismissListener {
            if (guideDialog === dialog) {
                guideDialog = null
                guideShowingSetup = false
                batteryActionLabel = null
                batteryDescription = null
            }
        }
        dialog.setOnShowListener {
            dialog.window?.apply {
                setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
                addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                setDimAmount(0.68f)
            }
        }
        dialog.show()
        return dialog
    }

    private fun updateStatusUi(enabled: Boolean) {
        statusDot.background = circleDrawable(
            Color.parseColor(if (enabled) "#34D399" else "#F59E0B")
        )
        statusText.text = getString(
            if (enabled) R.string.status_active else R.string.status_off
        )
        hintText.text = getString(
            if (enabled) R.string.tap_to_lock else R.string.set_up_to_lock
        )
    }

    private fun onPowerButtonTapped() {
        if (!AccessibilityHelper.isEnabled(this)) {
            showAccessibilityGuide()
            return
        }
        val service = PowerAccessibilityService.instance
        if (service == null) {
            Toast.makeText(this, R.string.service_not_ready, Toast.LENGTH_SHORT).show()
            return
        }
        if (!service.lockScreen()) {
            Toast.makeText(this, R.string.lock_failed, Toast.LENGTH_SHORT).show()
        }
    }

    private fun onPowerMenuTapped() {
        if (!AccessibilityHelper.isEnabled(this)) {
            showAccessibilityGuide()
            return
        }
        val service = PowerAccessibilityService.instance
        if (service == null) {
            Toast.makeText(this, R.string.service_not_ready, Toast.LENGTH_SHORT).show()
            return
        }
        service.showPowerMenu()
    }

    private fun showSetupGuide() {
        if (AccessibilityHelper.isEnabled(this)) {
            showAllSetDialog()
        } else {
            showAccessibilityGuide()
        }
    }

    private fun showAccessibilityGuide() {
        if (isFinishing || isDestroyed) return
        if (guideDialog?.isShowing == true) return

        guideShowingSetup = true
        guideDialog = cardDialog(
            title = getString(R.string.guide_title),
            primaryLabel = getString(R.string.open_settings),
            primaryAction = { openAccessibilitySettings() },
            secondaryLabel = getString(R.string.later)
        ) { card ->
            card.addView(bodyText(getString(R.string.guide_intro)))
            card.addView(Space(this), LinearLayout.LayoutParams(1, dp(16)))
            card.addView(stepRow(1, getString(R.string.guide_step_1)))
            card.addView(stepRow(2, getString(R.string.guide_step_2)),
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(12) })
            card.addView(stepRow(3, getString(R.string.guide_step_3)),
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(12) })
            card.addView(warningCard(), LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(18) })
            card.addView(keepAliveSection(), LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(20) })
        }
    }

    private fun showAllSetDialog() {
        if (isFinishing || isDestroyed) return
        if (guideDialog?.isShowing == true) return

        guideShowingSetup = false
        guideDialog = cardDialog(
            title = getString(R.string.guide_done_title),
            primaryLabel = getString(R.string.got_it),
            primaryAction = {}
        ) { card ->
            card.addView(bodyText(getString(R.string.guide_done_body)))
            card.addView(bodyText(getString(R.string.guide_done_tile)), LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(10) })
            card.addView(keepAliveSection(), LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(20) })
        }
    }

    private fun openAccessibilitySettings() {
        startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    }

    private fun openAppInfo() {
        startActivity(
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", packageName, null)
            )
        )
    }

    private fun requestIgnoreBatteryOptimizations() {
        try {
            startActivity(
                Intent(
                    Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.fromParts("package", packageName, null)
                )
            )
        } catch (e: Exception) {
            try {
                startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            } catch (e2: Exception) {
                Toast.makeText(this, R.string.setting_unavailable, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun openRecents() {
        val service = PowerAccessibilityService.instance
        if (service != null && service.openRecents()) return
        Toast.makeText(this, R.string.recents_unavailable, Toast.LENGTH_LONG).show()
    }

    private fun ensureTileAdded() {
        if (tileCheckPending) return
        val statusBarManager = getSystemService(StatusBarManager::class.java) ?: return
        tileCheckPending = true
        try {
            statusBarManager.requestAddTileService(
                ComponentName(this, PowerTileService::class.java),
                getString(R.string.tile_label),
                Icon.createWithResource(this, R.drawable.ic_tile_power),
                mainExecutor
            ) { result ->
                runOnUiThread {
                    tileCheckPending = false
                    if (result < 0) {
                        Toast.makeText(this, R.string.tile_add_failed, Toast.LENGTH_SHORT).show()
                    }
                }
            }
        } catch (e: Exception) {
            tileCheckPending = false
            Toast.makeText(this, R.string.tile_add_failed, Toast.LENGTH_SHORT).show()
        }
    }

    private fun pillDrawable(fill: Int, stroke: Int): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(999).toFloat()
            setColor(fill)
            setStroke(dp(1), stroke)
        }

    private fun circleDrawable(fill: Int): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(fill)
        }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    companion object {
        private const val REQUEST_NOTIFICATIONS = 1
    }
}

private class MaxHeightScrollView(
    context: Context,
    private val maxHeight: Int
) : ScrollView(context) {

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val cappedSpec = View.MeasureSpec.makeMeasureSpec(maxHeight, View.MeasureSpec.AT_MOST)
        super.onMeasure(widthMeasureSpec, cappedSpec)
    }
}
