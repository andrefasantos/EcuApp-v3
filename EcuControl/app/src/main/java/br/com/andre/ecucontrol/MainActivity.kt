package br.com.andre.ecucontrol

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.addCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.GravityCompat
import androidx.fragment.app.Fragment
import br.com.andre.ecucontrol.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var b: ActivityMainBinding

    private val notifPermLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityMainBinding.inflate(layoutInflater)
        setContentView(b.root)

        MqttController.init(applicationContext)
        MachineStore.init(applicationContext)

        setSupportActionBar(b.toolbar)

        val toggle = ActionBarDrawerToggle(
            this, b.drawer, b.toolbar,
            R.string.drawer_open, R.string.drawer_close
        )
        b.drawer.addDrawerListener(toggle)
        toggle.syncState()

        b.navView.setNavigationItemSelectedListener { item ->
            navigate(item.itemId)
            b.drawer.closeDrawer(GravityCompat.START)
            true
        }

        if (savedInstanceState == null) {
            navigate(R.id.nav_machines)
            b.navView.setCheckedItem(R.id.nav_machines)
        }

        onBackPressedDispatcher.addCallback(this) {
            if (b.drawer.isDrawerOpen(GravityCompat.START)) {
                b.drawer.closeDrawer(GravityCompat.START)
            } else {
                isEnabled = false
                onBackPressedDispatcher.onBackPressed()
            }
        }

        requestNotificationPermission()
    }

    private fun navigate(id: Int) {
        val (fragment, title) = when (id) {
            R.id.nav_log -> LogFragment() to "Registro"
            R.id.nav_command -> CommandFragment() to "Comando manual"
            R.id.nav_config -> ConfigFragment() to "Configuracao"
            else -> MachinesFragment() to "Maquinas"
        }
        supportFragmentManager.beginTransaction()
            .replace(R.id.container, fragment)
            .commit()
        supportActionBar?.title = title
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33) {
            val granted = ContextCompat.checkSelfPermission(
                this, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
