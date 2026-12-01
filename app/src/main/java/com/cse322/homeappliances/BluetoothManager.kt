package com.cse322.homeappliances

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStreamReader
import java.io.OutputStream
import java.nio.charset.StandardCharsets
import java.util.UUID
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Manages a Bluetooth Classic SPP connection to the HC-05 module.
 * Reads newline-delimited ASCII messages on a background thread and sends commands thread-safely.
 */
class BluetoothManager(
    private val onConnected: (String) -> Unit,
    private val onDisconnected: (String?) -> Unit,
    private val onLineReceived: (String) -> Unit
) {
    companion object {
        // Standard Serial Port Profile (SPP) UUID used by HC-05 modules
        private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    }

    private val writeExecutor = Executors.newSingleThreadExecutor()
    private val connected = AtomicBoolean(false)

    @Volatile
    private var socket: BluetoothSocket? = null

    @Volatile
    private var outputStream: OutputStream? = null

    @Volatile
    private var readerThread: Thread? = null

    fun isConnected(): Boolean = connected.get()

    @SuppressLint("MissingPermission")
    fun connect(device: BluetoothDevice) {
        disconnect()

        val deviceLabel = device.name ?: device.address
        readerThread = Thread {
            var localSocket: BluetoothSocket? = null
            try {
                localSocket = device.createRfcommSocketToServiceRecord(SPP_UUID)
                localSocket.connect()

                socket = localSocket
                outputStream = localSocket.outputStream
                connected.set(true)
                onConnected(deviceLabel)

                val reader = BufferedReader(
                    InputStreamReader(localSocket.inputStream, StandardCharsets.US_ASCII)
                )
                while (connected.get()) {
                    val line = reader.readLine() ?: break
                    onLineReceived(line)
                }
                if (connected.getAndSet(false)) {
                    onDisconnected("Connection closed by device")
                }
            } catch (e: IOException) {
                val wasConnected = connected.getAndSet(false)
                closeQuietly(localSocket)
                onDisconnected(if (wasConnected) "Disconnected: ${e.message}" else "Could not connect to $deviceLabel")
            } finally {
                closeQuietly(localSocket)
                socket = null
                outputStream = null
            }
        }.apply {
            name = "HC05-Reader"
            start()
        }
    }

    fun sendCommand(command: String) {
        if (!connected.get()) return
        val payload = if (command.endsWith("\n")) command else "$command\n"
        writeExecutor.execute {
            try {
                outputStream?.let { out ->
                    out.write(payload.toByteArray(StandardCharsets.US_ASCII))
                    out.flush()
                }
            } catch (e: IOException) {
                if (connected.getAndSet(false)) {
                    closeQuietly(socket)
                    onDisconnected("Write failed: ${e.message}")
                }
            }
        }
    }

    fun disconnect() {
        val wasConnected = connected.getAndSet(false)
        closeQuietly(socket)
        socket = null
        outputStream = null
        readerThread?.interrupt()
        readerThread = null
        if (wasConnected) {
            onDisconnected(null)
        }
    }

    fun shutdown() {
        disconnect()
        writeExecutor.shutdownNow()
    }

    private fun closeQuietly(sock: BluetoothSocket?) {
        try {
            sock?.close()
        } catch (_: IOException) {
        }
    }
}
