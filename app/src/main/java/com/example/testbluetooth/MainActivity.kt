package com.example.testbluetooth

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.testbluetooth.databinding.ActivityMainBinding
import android.view.Menu
import android.view.MenuItem
import androidx.activity.addCallback
import androidx.activity.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    // Binding permettant d'accéder aux éléments de l'interface
    private lateinit var binding: ActivityMainBinding
    // ViewModel partagé avec les autres composants de l'application
    private val viewModel: OscilloViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        // Transmet la nouvelle valeur du Slider au ViewModel
        binding.slider.onValueChange = { value ->
            viewModel.onAlphaChanged(value)
            binding.valueText.text = value.toString()
        }
        enableEdgeToEdge()  // Permet d'utiliser toute la surface de l'écran

        // Adapte les marges de l'interface aux barres système Android
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {

                launch {
                    viewModel.state.collect { state ->
                        binding.connectionStatus.text = state.label()


                        binding.slider.isEnabled = state == ConnectionState.Connected
                    }
                }

                launch {
                    viewModel.alpha.collect { alpha ->
                        binding.slider.value = alpha
                        binding.valueText.text = alpha.toString()
                    }
                }
            }
        }
        onBackPressedDispatcher.addCallback(this) { finish() }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.connect -> {
                ConnectFragment().show(supportFragmentManager, "connect")
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
}