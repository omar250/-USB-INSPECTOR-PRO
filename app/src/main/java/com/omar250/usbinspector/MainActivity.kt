package com.omar250.usbinspector

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.os.Build
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import android.app.Activity

class MainActivity : Activity() {
    private lateinit var usbManager: UsbManager
    private lateinit var content: LinearLayout
    private lateinit var statusText: TextView
    private val permissionAction by lazy { "$packageName.USB_PERMISSION" }

    private val usbReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                permissionAction -> {
                    val device = getUsbDevice(intent) ?: return
                    val granted = intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)
                    Toast.makeText(
                        this@MainActivity,
                        if (granted) "USB permission granted" else "USB permission denied",
                        Toast.LENGTH_SHORT
                    ).show()
                    showDeviceDetails(device, granted)
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        usbManager = getSystemService(Context.USB_SERVICE) as UsbManager
        buildScreen()
        val filter = IntentFilter(permissionAction)
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(usbReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(usbReceiver, filter)
        }
        refreshDevices()
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(16))
            setBackgroundColor(0xFF101827.toInt())
        }

        val title = TextView(this).apply {
            text = "USB INSPECTOR PRO"
            textSize = 25f
            setTextColor(0xFFFFFFFF.toInt())
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
        root.addView(title)

        val subtitle = TextView(this).apply {
            text = "USB OTG device detection and diagnostics"
            textSize = 14f
            setTextColor(0xFFB7C4D6.toInt())
            setPadding(0, dp(6), 0, dp(18))
        }
        root.addView(subtitle)

        statusText = TextView(this).apply {
            textSize = 14f
            setTextColor(0xFF72E0C2.toInt())
            setPadding(0, 0, 0, dp(12))
        }
        root.addView(statusText)

        val scanButton = Button(this).apply {
            text = "SCAN USB DEVICES"
            isAllCaps = false
            setOnClickListener { refreshDevices() }
        }
        root.addView(scanButton)

        val scroll = ScrollView(this)
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(14), 0, dp(24))
        }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))
        setContentView(root)
    }

    private fun refreshDevices() {
        content.removeAllViews()
        val devices = usbManager.deviceList.values.toList()
        statusText.text = if (devices.isEmpty()) {
            "No USB device detected. Connect a device using an OTG adapter, then scan."
        } else {
            "Detected devices: ${devices.size}"
        }

        if (devices.isEmpty()) {
            addInfoCard(
                "Waiting for a USB device",
                "Connect an ESP32, Arduino, USB drive, keyboard, mouse, or another USB device using OTG. Then tap SCAN USB DEVICES."
            )
            return
        }

        devices.forEach { device ->
            addDeviceCard(device)
        }
    }

    private fun addDeviceCard(device: UsbDevice) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(14), dp(14), dp(14))
            setBackgroundColor(0xFF1D2A3D.toInt())
        }
        val heading = TextView(this).apply {
            text = device.productName?.takeIf { it.isNotBlank() } ?: "USB device"
            textSize = 18f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            setTextColor(0xFFFFFFFF.toInt())
        }
        card.addView(heading)

        val manufacturer = device.manufacturerName?.takeIf { it.isNotBlank() } ?: "Not provided"
        val details = """
            Manufacturer: $manufacturer
            Vendor ID: 0x${device.vendorId.toString(16).uppercase().padStart(4, '0')}
            Product ID: 0x${device.productId.toString(16).uppercase().padStart(4, '0')}
            Device class: ${className(device.deviceClass)} (${device.deviceClass})
            Subclass: ${device.deviceSubclass}
            Protocol: ${device.deviceProtocol}
            USB version: ${device.version}
            Interfaces: ${device.interfaceCount}
            Device name: ${device.deviceName}
        """.trimIndent()
        val body = TextView(this).apply {
            text = details
            textSize = 13f
            setTextColor(0xFFD6E0EC.toInt())
            setPadding(0, dp(10), 0, dp(8))
        }
        card.addView(body)

        val inspect = Button(this).apply {
            text = if (usbManager.hasPermission(device)) "VIEW INTERFACES" else "REQUEST USB PERMISSION"
            isAllCaps = false
            setOnClickListener {
                if (usbManager.hasPermission(device)) {
                    showDeviceDetails(device, true)
                } else {
                    requestUsbPermission(device)
                }
            }
        }
        card.addView(inspect)
        content.addView(card, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(12) })
    }

    private fun showDeviceDetails(device: UsbDevice, granted: Boolean) {
        content.removeAllViews()
        addInfoCard(
            device.productName?.takeIf { it.isNotBlank() } ?: "USB device details",
            "Permission: ${if (granted) "Granted" else "Not granted"}\n" +
                "Chipset / processor: Not exposed by standard USB descriptors. " +
                "A device-specific protocol is required to identify it."
        )
        for (index in 0 until device.interfaceCount) {
            val usbInterface = device.getInterface(index)
            val lines = StringBuilder()
            lines.append("Interface: ${usbInterface.id}\n")
            lines.append("Class: ${className(usbInterface.interfaceClass)} (${usbInterface.interfaceClass})\n")
            lines.append("Subclass: ${usbInterface.interfaceSubclass}\n")
            lines.append("Protocol: ${usbInterface.interfaceProtocol}\n")
            lines.append("Endpoints: ${usbInterface.endpointCount}\n")
            for (endpointIndex in 0 until usbInterface.endpointCount) {
                val endpoint = usbInterface.getEndpoint(endpointIndex)
                lines.append("\nEndpoint ${endpoint.endpointNumber}: ")
                lines.append("${if (endpoint.direction == UsbConstants.USB_DIR_IN) "IN" else "OUT"}, ")
                lines.append("${endpointType(endpoint.type)}, max packet ${endpoint.maxPacketSize}")
            }
            addInfoCard("Interface ${index + 1}", lines.toString())
        }
        val back = Button(this).apply {
            text = "BACK TO DEVICE LIST"
            isAllCaps = false
            setOnClickListener { refreshDevices() }
        }
        content.addView(back)
    }

    private fun requestUsbPermission(device: UsbDevice) {
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
        val permissionIntent = PendingIntent.getBroadcast(
            this, device.deviceId, Intent(permissionAction).setPackage(packageName), flags
        )
        usbManager.requestPermission(device, permissionIntent)
        Toast.makeText(this, "Waiting for Android USB permission…", Toast.LENGTH_SHORT).show()
    }

    private fun addInfoCard(title: String, message: String) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(14), dp(14), dp(14))
            setBackgroundColor(0xFF1D2A3D.toInt())
        }
        val heading = TextView(this).apply {
            text = title
            textSize = 17f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            setTextColor(0xFFFFFFFF.toInt())
        }
        val body = TextView(this).apply {
            text = message
            textSize = 13f
            setTextColor(0xFFD6E0EC.toInt())
            setPadding(0, dp(8), 0, 0)
        }
        card.addView(heading)
        card.addView(body)
        content.addView(card, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(12) })
    }

    private fun className(value: Int): String = when (value) {
        UsbConstants.USB_CLASS_PER_INTERFACE -> "Per interface"
        UsbConstants.USB_CLASS_AUDIO -> "Audio"
        UsbConstants.USB_CLASS_COMM -> "Communications"
        UsbConstants.USB_CLASS_HID -> "HID"
        UsbConstants.USB_CLASS_PHYSICAL -> "Physical"
        UsbConstants.USB_CLASS_STILL_IMAGE -> "Still image"
        UsbConstants.USB_CLASS_PRINTER -> "Printer"
        UsbConstants.USB_CLASS_MASS_STORAGE -> "Mass storage"
        UsbConstants.USB_CLASS_HUB -> "Hub"
        UsbConstants.USB_CLASS_CDC_DATA -> "CDC data"
        UsbConstants.USB_CLASS_CSCID -> "Smart card"
        UsbConstants.USB_CLASS_CONTENT_SEC -> "Content security"
        UsbConstants.USB_CLASS_VIDEO -> "Video"
        UsbConstants.USB_CLASS_WIRELESS_CONTROLLER -> "Wireless controller"
        else -> "Unknown / vendor-specific"
    }

    private fun endpointType(value: Int): String = when (value) {
        UsbConstants.USB_ENDPOINT_XFER_CONTROL -> "Control"
        UsbConstants.USB_ENDPOINT_XFER_ISOC -> "Isochronous"
        UsbConstants.USB_ENDPOINT_XFER_BULK -> "Bulk"
        UsbConstants.USB_ENDPOINT_XFER_INT -> "Interrupt"
        else -> "Unknown"
    }

    private fun getUsbDevice(intent: Intent): UsbDevice? {
        return if (Build.VERSION.SDK_INT >= 33) {
            intent.getParcelableExtra(UsbManager.EXTRA_DEVICE, UsbDevice::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(UsbManager.EXTRA_DEVICE)
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        unregisterReceiver(usbReceiver)
        super.onDestroy()
    }
}
