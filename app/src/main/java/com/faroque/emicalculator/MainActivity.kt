package com.faroque.emicalculator

import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.content.res.Configuration
import android.os.Bundle
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.widget.Button
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.fragment.app.Fragment
import com.faroque.emicalculator.ui.CalculatorFragment
import com.faroque.emicalculator.ui.ScheduleFragment
import com.faroque.emicalculator.ui.SummaryFragment
import com.faroque.emicalculator.ui.UpdatableFragment
import com.faroque.emicalculator.utils.AppLogger
import com.google.android.material.tabs.TabLayout

class MainActivity : AppCompatActivity() {

    private companion object {
        const val TAG = "MainActivity"
        const val TAG_CALC     = "frag_calc"
        const val TAG_SUMMARY  = "frag_summary"
        const val TAG_SCHEDULE = "frag_schedule"
        const val KEY_TAB      = "current_tab"
    }

    private lateinit var tabLayout: TabLayout
    private lateinit var btnDarkMode: Button

    // Initialized after super.onCreate() so we can reuse fragments the
    // FragmentManager already restored on activity recreation (e.g. dark-mode toggle).
    // Without this, recreate() adds NEW instances on top of the restored ones → crash.
    private lateinit var calculatorFragment: CalculatorFragment
    private lateinit var summaryFragment: SummaryFragment
    private lateinit var scheduleFragment: ScheduleFragment

    private var currentTabIndex = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        AppLogger.i(TAG, "onCreate — savedInstanceState=${savedInstanceState != null}")
        applyStoredNightMode()
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Reuse any fragments the FragmentManager already restored; create fresh ones only
        // when the activity is truly starting for the first time (savedInstanceState == null).
        calculatorFragment = (supportFragmentManager.findFragmentByTag(TAG_CALC)     as? CalculatorFragment) ?: CalculatorFragment()
        summaryFragment    = (supportFragmentManager.findFragmentByTag(TAG_SUMMARY)  as? SummaryFragment)    ?: SummaryFragment()
        scheduleFragment   = (supportFragmentManager.findFragmentByTag(TAG_SCHEDULE) as? ScheduleFragment)   ?: ScheduleFragment()

        tabLayout   = findViewById(R.id.tabLayout)
        btnDarkMode = findViewById(R.id.btnDarkMode)

        updateDarkModeIcon()
        btnDarkMode.setOnClickListener { toggleDarkMode() }

        showFragment(calculatorFragment)

        tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                val newIndex = tab?.position ?: 0
                AppLogger.d(TAG, "Tab selected: $newIndex (was $currentTabIndex)")

                val movingForward = newIndex > currentTabIndex
                currentTabIndex = newIndex

                val fragment = when (currentTabIndex) {
                    0    -> calculatorFragment
                    1    -> summaryFragment
                    else -> scheduleFragment
                }

                showFragmentAnimated(fragment, movingForward)
                (fragment as? UpdatableFragment)?.updateDisplay()
            }
            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (currentTabIndex != 0) {
                    tabLayout.getTabAt(0)?.select()
                } else {
                    AlertDialog.Builder(this@MainActivity)
                        .setTitle("Exit App")
                        .setMessage("Are you sure you want to close the app?")
                        .setPositiveButton("Yes") { _, _ -> finish() }
                        .setNegativeButton("No", null)
                        .show()
                }
            }
        })

        val savedTab = savedInstanceState?.getInt(KEY_TAB, 0) ?: 0
        if (savedTab != 0) {
            AppLogger.d(TAG, "Restoring saved tab: $savedTab")
            tabLayout.getTabAt(savedTab)?.select()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_TAB, currentTabIndex)
        AppLogger.d(TAG, "onSaveInstanceState — tab=$currentTabIndex")
    }

    fun switchToSummary() {
        AppLogger.d(TAG, "switchToSummary()")
        tabLayout.getTabAt(1)?.select()
    }

    // ── Dark mode ─────────────────────────────────────────────────────────────

    private fun applyStoredNightMode() {
        val prefs  = getSharedPreferences("emi_prefs", MODE_PRIVATE)
        val isDark = prefs.getBoolean("dark_mode", false)
        AppLogger.d(TAG, "applyStoredNightMode — isDark=$isDark")
        AppCompatDelegate.setDefaultNightMode(
            if (isDark) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        )
    }

    private fun toggleDarkMode() {
        val currentlyDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES
        val newDark = !currentlyDark
        AppLogger.i(TAG, "Dark mode toggled: $currentlyDark → $newDark")

        getSharedPreferences("emi_prefs", MODE_PRIVATE)
            .edit()
            .putBoolean("dark_mode", newDark)
            .apply()

        AppCompatDelegate.setDefaultNightMode(
            if (newDark) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        )
        // AppCompatDelegate triggers Activity.recreate() — MainActivity.onCreate()
        // will run again; fragments are safely reused via findFragmentByTag above.
    }

    private fun updateDarkModeIcon() {
        val isDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES
        btnDarkMode.text = if (isDark) "☀" else "🌙"
    }

    // ── Fragment switching ────────────────────────────────────────────────────

    private fun tagFor(f: Fragment) = when (f) {
        calculatorFragment -> TAG_CALC
        summaryFragment    -> TAG_SUMMARY
        else               -> TAG_SCHEDULE
    }

    private fun showFragment(target: Fragment) {
        val fm = supportFragmentManager
        val tx = fm.beginTransaction()

        if (!target.isAdded) tx.add(R.id.fragmentContainer, target, tagFor(target))

        listOf(calculatorFragment, summaryFragment, scheduleFragment).forEach { f ->
            if (f.isAdded && f != target) {
                tx.hide(f)
                f.view?.visibility = View.GONE
            }
        }
        tx.show(target)
        target.view?.visibility = View.VISIBLE
        tx.commitNow()
    }

    private fun showFragmentAnimated(target: Fragment, movingForward: Boolean) {
        val fm = supportFragmentManager
        val tx = fm.beginTransaction()

        if (!target.isAdded) tx.add(R.id.fragmentContainer, target, tagFor(target))

        listOf(calculatorFragment, summaryFragment, scheduleFragment).forEach { f ->
            if (f.isAdded && f != target) {
                tx.hide(f)
                f.view?.visibility = View.GONE
            }
        }

        tx.show(target)
        tx.commit()
        fm.executePendingTransactions()

        target.view?.let { view ->
            view.visibility = View.VISIBLE

            val startTranslation = if (movingForward) 150f else -150f
            view.translationX = startTranslation
            view.alpha = 0f

            val slide = ObjectAnimator.ofFloat(view, View.TRANSLATION_X, startTranslation, 0f).apply {
                duration = 350
                interpolator = DecelerateInterpolator(1.5f)
            }
            val fade = ObjectAnimator.ofFloat(view, View.ALPHA, 0f, 1f).apply {
                duration = 300
            }
            AnimatorSet().apply {
                playTogether(slide, fade)
                start()
            }
        }
    }
}
