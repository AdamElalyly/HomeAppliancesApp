package com.cse322.homeappliances

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager as SystemBluetoothManager
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DividerItemDecoration
import androidx.recyclerview.widget.LinearLayoutManager
import com.cse322.homeappliances.databinding.ActivityMainBinding
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var btManager: BluetoothManager
    private lateinit var doorLogStore: DoorLogStore
    private lateinit var doorLogAdapter: DoorLogAdapter

    private var bluetoothAdapter: BluetoothAdapter? = null
    private var suppressSwitchCallbacks = false
    private var lastKnownDoorOpen: Boolean? = null
    private var lastAlarmActive = false

    private val requestBtPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                showPairedDevicesDialog()
            } else {
                Toast.makeText(
                    this,
                    "Bluetooth permission is required to connect to HC-05",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val sysBt = getSystemService(SystemBluetoothManager::class.java)
        bluetoothAdapter = sysBt?.adapter

        doorLogStore = DoorLogStore(this)
        val savedLog = doorLogStore.loadEntries()
        doorLogAdapter = DoorLogAdapter(savedLog)

        binding.rvDoorLog.apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = doorLogAdapter
            addItemDecoration(DividerItemDecoration(context, DividerItemDecoration.VERTICAL))
        }
        updateEmptyLogVisibility()

        btManager = BluetoothManager(
            onConnected = { deviceName ->
                runOnUiThread {
                    setConnectedUi(true, deviceName)
                    // Request full board state right after connecting
                    btManager.sendCommand("STATUS?")
                }
            },
            onDisconnected = { reason ->
                runOnUiThread {
                    setConnectedUi(false, null)
                    if (!reason.isNullOrBlank()) {
                        Toast.makeText(this, reason, Toast.LENGTH_SHORT).show()
                    }
                }
            },
            onLineReceived = { line ->
                val msg = ProtocolParser.parse(line)
                runOnUiThread { handleBoardMessage(msg) }
            }
        )

        setupControls()
    }

    private fun setupControls() {
        binding.btnConnect.setOnClickListener {
            if (btManager.isConnected()) {
                btManager.disconnect()
            } else {
                ensureBluetoothPermissionAndPickDevice()
            }
        }

        binding.btnRefresh.setOnClickListener {
            btManager.sendCommand("STATUS?")
        }

        binding.switchLamp.setOnCheckedChangeListener { _, isChecked ->
            if (!suppressSwitchCallbacks && btManager.isConnected()) {
                btManager.sendCommand(if (isChecked) "LAMP:1" else "LAMP:0")
            }
        }

        binding.switchPlug.setOnCheckedChangeListener { _, isChecked ->
            if (!suppressSwitchCallbacks && btManager.isConnected()) {
                btManager.sendCommand(if (isChecked) "PLUG:1" else "PLUG:0")
            }
        }

        binding.switchAutoLamp.setOnCheckedChangeListener { _, isChecked ->
            if (!suppressSwitchCallbacks && btManager.isConnected()) {
                btManager.sendCommand(if (isChecked) "AUTOLAMP:1" else "AUTOLAMP:0")
            }
        }

        binding.btnSetLimit.setOnClickListener {
            val text = binding.etTempLimit.text?.toString()?.trim().orEmpty()
            val limit = text.toIntOrNull()
            if (limit == null || limit !in 0..150) {
                Toast.makeText(this, "Enter a whole number between 0 and 150 °C", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            btManager.sendCommand("LIMIT:$limit")
        }

        binding.btnClearLog.setOnClickListener {
            doorLogStore.clear()
            doorLogAdapter.clearAll()
            updateEmptyLogVisibility()
        }
    }

    private fun ensureBluetoothPermissionAndPickDevice() {
        val adapter = bluetoothAdapter
        if (adapter == null) {
            Toast.makeText(this, "This device does not support Bluetooth", Toast.LENGTH_LONG).show()
            return
        }
        if (!adapter.isEnabled) {
            Toast.makeText(this, "Please turn on Bluetooth first", Toast.LENGTH_LONG).show()
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                requestBtPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                return
            }
        }
        showPairedDevicesDialog()
    }

    @SuppressLint("MissingPermission")
    private fun showPairedDevicesDialog() {
        val paired: List<BluetoothDevice> = bluetoothAdapter?.bondedDevices?.toList().orEmpty()
        if (paired.isEmpty()) {
            Toast.makeText(
                this,
                "No paired devices found. Pair with HC-05 in Android Bluetooth settings first.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val labels = paired.map { "${it.name ?: "Unknown"}\n${it.address}" }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Select HC-05 Bluetooth Device")
            .setItems(labels) { _, which ->
                binding.tvConnectionStatus.text = getString(R.string.status_connecting)
                binding.tvConnectionStatus.setTextColor(ContextCompat.getColor(this, R.color.status_amber))
                btManager.connect(paired[which])
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun setConnectedUi(connected: Boolean, deviceName: String?) {
        binding.btnConnect.text = getString(if (connected) R.string.btn_disconnect else R.string.btn_connect)
        binding.btnRefresh.isEnabled = connected
        binding.switchLamp.isEnabled = connected
        binding.switchPlug.isEnabled = connected
        binding.switchAutoLamp.isEnabled = connected
        binding.btnSetLimit.isEnabled = connected

        if (connected) {
            binding.tvConnectionStatus.text = getString(R.string.status_connected, deviceName ?: "HC-05")
            binding.tvConnectionStatus.setTextColor(ContextCompat.getColor(this, R.color.status_green))
        } else {
            binding.tvConnectionStatus.text = getString(R.string.status_disconnected)
            binding.tvConnectionStatus.setTextColor(ContextCompat.getColor(this, R.color.status_red))
        }
    }

    private fun handleBoardMessage(msg: BoardMessage) {
        when (msg) {
            is BoardMessage.Temperature -> {
                binding.tvTemperature.text = String.format(Locale.US, "%.1f °C", msg.celsius)
            }
            is BoardMessage.LampState -> {
                suppressSwitchCallbacks = true
                binding.switchLamp.isChecked = msg.isOn
                suppressSwitchCallbacks = false
            }
            is BoardMessage.PlugState -> {
                suppressSwitchCallbacks = true
                binding.switchPlug.isChecked = msg.isOn
                suppressSwitchCallbacks = false
            }
            is BoardMessage.AutoLampState -> {
                suppressSwitchCallbacks = true
                binding.switchAutoLamp.isChecked = msg.isEnabled
                suppressSwitchCallbacks = false
            }
            is BoardMessage.Motion -> {
                updateMotionBadge(msg.detected)
            }
            is BoardMessage.LimitAck -> {
                binding.tvCurrentLimit.text = "Current limit: ${msg.limitC} °C"
                Toast.makeText(this, "Temperature limit set to ${msg.limitC} °C", Toast.LENGTH_SHORT).show()
            }
            is BoardMessage.Door -> {
                updateDoorBadge(msg.isOpen)
                // Log every state transition (and avoid duplicate entries on STATUS? refresh)
                if (lastKnownDoorOpen != msg.isOpen) {
                    lastKnownDoorOpen = msg.isOpen
                    val entry = doorLogStore.appendEvent(msg.isOpen)
                    doorLogAdapter.addTop(entry)
                    binding.rvDoorLog.scrollToPosition(0)
                    updateEmptyLogVisibility()
                }
            }
            is BoardMessage.Alarm -> {
                binding.cardAlarmBanner.visibility = if (msg.isActive) View.VISIBLE else View.GONE
                if (msg.isActive && !lastAlarmActive) {
                    playAlertBeep()
                }
                lastAlarmActive = msg.isActive
            }
            is BoardMessage.Unknown -> Unit
        }
    }

    private fun updateDoorBadge(isOpen: Boolean) {
        binding.tvDoorStatus.text = getString(if (isOpen) R.string.door_open else R.string.door_closed)
        val bgRes = if (isOpen) R.color.door_open_bg else R.color.door_closed_bg
        val textRes = if (isOpen) R.color.status_amber else R.color.status_green
        binding.tvDoorStatus.setBackgroundColor(ContextCompat.getColor(this, bgRes))
        binding.tvDoorStatus.setTextColor(ContextCompat.getColor(this, textRes))
    }

    private fun updateMotionBadge(detected: Boolean) {
        binding.tvMotionStatus.text = getString(if (detected) R.string.motion_detected else R.string.motion_clear)
        val bgRes = if (detected) R.color.door_open_bg else R.color.door_closed_bg
        val textRes = if (detected) R.color.status_amber else R.color.status_green
        binding.tvMotionStatus.setBackgroundColor(ContextCompat.getColor(this, bgRes))
        binding.tvMotionStatus.setTextColor(ContextCompat.getColor(this, textRes))
    }

    private fun updateEmptyLogVisibility() {
        val empty = doorLogAdapter.itemCount == 0
        binding.tvEmptyLog.visibility = if (empty) View.VISIBLE else View.GONE
        binding.rvDoorLog.visibility = if (empty) View.GONE else View.VISIBLE
    }

    private fun playAlertBeep() {
        try {
            val tone = ToneGenerator(AudioManager.STREAM_ALARM, 90)
            tone.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 400)
        } catch (_: RuntimeException) {
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        btManager.shutdown()
    }
}
