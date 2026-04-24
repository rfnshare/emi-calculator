package com.faroque.emicalculator

import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.os.Bundle
import android.view.View
import android.view.animation.DecelerateInterpolator
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.faroque.emicalculator.ui.CalculatorFragment
import com.faroque.emicalculator.ui.ScheduleFragment
import com.faroque.emicalculator.ui.SummaryFragment
import com.faroque.emicalculator.ui.UpdatableFragment
import com.google.android.material.tabs.TabLayout

class MainActivity : AppCompatActivity() {

    private lateinit var tabLayout: TabLayout

    private val calculatorFragment = CalculatorFragment()
    private val summaryFragment = SummaryFragment()
    private val scheduleFragment = ScheduleFragment()

    private var currentTabIndex = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tabLayout = findViewById(R.id.tabLayout)

        // Initial load (no animation for the first appearance)
        showFragment(calculatorFragment)

        tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                val newIndex = tab?.position ?: 0

                // Determine direction: Moving to higher index = forward (right-to-left)
                val movingForward = newIndex > currentTabIndex

                currentTabIndex = newIndex

                val fragment = when (currentTabIndex) {
                    0 -> calculatorFragment
                    1 -> summaryFragment
                    else -> scheduleFragment
                }

                // Call the new animated switcher
                showFragmentAnimated(fragment, movingForward)

                // Trigger the update interface you implemented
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
    }

    /**
     * Standard non-animated fragment switch (used for initial setup)
     */
    private fun showFragment(target: Fragment) {
        val fm = supportFragmentManager
        val tx = fm.beginTransaction()
        if (!target.isAdded) tx.add(R.id.fragmentContainer, target)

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

    /**
     * Beautiful animated switcher with slide and fade effects
     */
    private fun showFragmentAnimated(target: Fragment, movingForward: Boolean) {
        val fm = supportFragmentManager
        val tx = fm.beginTransaction()

        // Ensure fragment is added to the manager
        if (!target.isAdded) tx.add(R.id.fragmentContainer, target)

        // 1. Instantly hide others and set target to Visible (but transparent)
        listOf(calculatorFragment, summaryFragment, scheduleFragment).forEach { f ->
            if (f.isAdded && f != target) {
                tx.hide(f)
                f.view?.visibility = View.GONE
            }
        }

        tx.show(target)
        tx.commit()
        fm.executePendingTransactions()

        // 2. Animate the view of the target fragment
        target.view?.let { view ->
            view.visibility = View.VISIBLE

            // Start offset: 150px from the right if forward, else from the left
            val startTranslation = if (movingForward) 150f else -150f

            // Set initial state
            view.translationX = startTranslation
            view.alpha = 0f

            // Create Slide animator
            val slide = ObjectAnimator.ofFloat(view, View.TRANSLATION_X, startTranslation, 0f).apply {
                duration = 350
                interpolator = DecelerateInterpolator(1.5f)
            }

            // Create Fade animator
            val fade = ObjectAnimator.ofFloat(view, View.ALPHA, 0f, 1f).apply {
                duration = 300
            }

            // Play together for a fluid "entry" effect
            AnimatorSet().apply {
                playTogether(slide, fade)
                start()
            }
        }
    }

    fun switchToSummary() {
        // When calculating, we always move from Calculator (0) to Summary (1),
        // which triggers the "movingForward" logic automatically in the listener.
        tabLayout.getTabAt(1)?.select()
    }
}