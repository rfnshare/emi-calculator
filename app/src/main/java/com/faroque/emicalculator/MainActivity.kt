package com.faroque.emicalculator

import android.os.Bundle
import android.view.View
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

        showFragment(calculatorFragment)

        tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                currentTabIndex = tab?.position ?: 0
                val fragment = when (currentTabIndex) {
                    0 -> calculatorFragment
                    1 -> summaryFragment
                    else -> scheduleFragment
                }
                showFragment(fragment)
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

    private fun showFragment(target: Fragment) {
        val fm = supportFragmentManager
        val tx = fm.beginTransaction()
        if (!target.isAdded) tx.add(R.id.fragmentContainer, target)
        listOf(calculatorFragment, summaryFragment, scheduleFragment).forEach { f ->
            if (f.isAdded && f != target) {
                tx.hide(f)
                f.view?.visibility = View.GONE  // ← add this
            }
        }
        tx.show(target)
        target.view?.visibility = View.VISIBLE  // ← add this
        tx.commit()
        fm.executePendingTransactions()
    }

    fun switchToSummary() {
        tabLayout.getTabAt(1)?.select()
        (summaryFragment as? UpdatableFragment)?.updateDisplay()
    }
}