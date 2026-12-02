package com.diehard.allvideopalyer.presentation.main

import android.os.Bundle
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.diehard.allvideopalyer.R
import com.diehard.allvideopalyer.databinding.ActivityMainBinding
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding

    private val bannerAdView: AdView?
        get() = binding.adContainer.getChildAt(0) as? AdView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        val navHost = supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        binding.bottomNavigation.setupWithNavController(navHost.navController)
        loadBannerAd()
    }

    private fun loadBannerAd() {
        val adSize = AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(
            this,
            (resources.displayMetrics.widthPixels / resources.displayMetrics.density).toInt()
        )
        val adView = AdView(this).apply {
            adUnitId = getString(R.string.admob_banner_ad_unit_id)
            setAdSize(adSize)
            loadAd(AdRequest.Builder().build())
        }
        binding.adContainer.addView(
            adView,
            ViewGroup.LayoutParams(adSize.getWidthInPixels(this), adSize.getHeightInPixels(this))
        )
    }

    override fun onResume() {
        super.onResume()
        bannerAdView?.resume()
    }

    override fun onPause() {
        bannerAdView?.pause()
        super.onPause()
    }

    override fun onDestroy() {
        bannerAdView?.destroy()
        super.onDestroy()
    }

    override fun onSupportNavigateUp(): Boolean {
        val navHost = supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        return navHost.navController.navigateUp() || super.onSupportNavigateUp()
    }
}
