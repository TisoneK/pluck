package com.pluck.app.ui.about

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.pluck.app.R
import com.pluck.app.databinding.FragmentAboutBinding

/**
 * About tab (spec §9): what Pluck is, its version, and the responsible-gambling
 * note that rides with the app. The version is read from the installed package
 * so it always matches the running build.
 */
class AboutFragment : Fragment() {

    private var _binding: FragmentAboutBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentAboutBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val pm = requireContext().packageManager
        val info = pm.getPackageInfo(requireContext().packageName, 0)
        @Suppress("DEPRECATION")
        val code = info.longVersionCodeCompat()
        binding.aboutVersion.text = getString(R.string.about_version, info.versionName, code)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

private fun android.content.pm.PackageInfo.longVersionCodeCompat(): Long =
    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) longVersionCode
    else @Suppress("DEPRECATION") versionCode.toLong()
