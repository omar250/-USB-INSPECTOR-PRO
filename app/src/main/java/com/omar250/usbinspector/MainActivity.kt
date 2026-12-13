package com.omar250.usbinspector

import android.app.Activity
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var usbManager: UsbManager
    private lateinit var content: LinearLayout
    private lateinit var statusText: TextView
    private var receiversRegistered = false
    private val permissionAction by lazy { "$packageName.USB_PERMISSION" }

    private val permissionReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action != permissionAction) return
            val device = getUsbDevice(intent) ?: return
            val granted = intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)
            Toast.makeText(
                this@MainActivity,
                getString(if (granted) R.string.permission_granted else R.string.permission_denied),
                Toast.LENGTH_SHORT
            ).show()
            if (granted) showDeviceDetails(device, true) else refreshDevices()
        }
    }

    private val deviceReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                UsbManager.ACTION_USB_DEVICE_ATTACHED -> {
                    Toast.makeText(this@MainActivity, R.string.usb_connected, Toast.LENGTH_SHORT).show()
                    refreshDevices()
                }
                UsbManager.ACTION_USB_DEVICE_DETACHED -> {
                    Toast.makeText(this@MainActivity, R.string.usb_disconnected, Toast.LENGTH_SHORT).show()
                    refreshDevices()
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        usbManager = getSystemService(Context.USB_SERVICE) as UsbManager
        buildScreen()
        refreshDevices()
    }

    override fun onStart() {
        super.onStart()
        if (receiversRegistered) return

        val permissionFilter = IntentFilter(permissionAction)
        val deviceFilter = IntentFilter().apply {
            addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
            addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
        }

        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(permissionReceiver, permissionFilter, Context.RECEIVER_NOT_EXPORTED)
            registerReceiver(deviceReceiver, deviceFilter, Context.RECEIVER_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(permissionReceiver, permissionFilter)
            @Suppress("DEPRECATION")
            registerReceiver(deviceReceiver, deviceFilter)
        }
        receiversRegistered = true
    }

    override fun onStop() {
        if (receiversRegistered) {
            unregisterReceiver(permissionReceiver)
            unregisterReceiver(deviceReceiver)
            receiversRegistered = false
        }
        super.onStop()
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(16))
            setBackgroundColor(0xFF101827.toInt())
        }

        val title = TextView(this).apply {
            text = getString(R.string.app_name)
            textSize = 25f
            setTextColor(0xFFFFFFFF.toInt())
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
        root.addView(title)

        val subtitle = TextView(this).apply {
            text = getString(R.string.subtitle)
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
            text = getString(R.string.scan_devices)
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
        if (!::content.isInitialized) return
        content.removeAllViews()
        val devices = usbManager.deviceList.values.sortedWith(
            compareBy<UsbDevice> { it.vendorId }.thenBy { it.productId }
        )
        statusText.text = if (devices.isEmpty()) {
            getString(R.string.no_device_status)
        } else {
            getString(R.string.devices_detected, devices.size)
        }

        if (devices.isEmpty()) {
            addInfoCard(
                getString(R.string.waiting_title),
                getString(R.string.waiting_message)
            )
            return
        }
        devices.forEach { addDeviceCard(it) }
    }

    private fun addDeviceCard(device: UsbDevice) {
        val card = newCard()
        val heading = TextView(this).apply {
            text = device.productName?.takeIf { it.isNotBlank() } ?: getString(R.string.usb_device)
            textSize = 18f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            setTextColor(0xFFFFFFFF.toInt())
        }
        card.addView(heading)

        val manufacturer = device.manufacturerName?.takeIf { it.isNotBlank() }
            ?: getString(R.string.not_provided)
        val details = getString(
            R.string.device_summary,
            manufacturer,
            hex(device.vendorId),
            hex(device.productId),
            className(device.deviceClass),
            device.deviceClass,
            device.deviceSubclass,
            device.deviceProtocol,
            device.version,
            device.interfaceCount,
            device.deviceName
        )
        val body = bodyText(details)
        card.addView(body)

        val inspect = Button(this).apply {
            text = getString(
                if (usbManager.hasPermission(device)) R.string.view_interfaces
                else R.string.request_permission
            )
            isAllCaps = false
            setOnClickListener {
                if (usbManager.hasPermission(device)) showDeviceDetails(device, true)
                else requestUsbPermission(device)
            }
        }
        card.addView(inspect)
        content.addView(card, cardParams())
    }

    private fun showDeviceDetails(device: UsbDevice, granted: Boolean) {
        content.removeAllViews()
        addInfoCard(
            device.productName?.takeIf { it.isNotBlank() } ?: getString(R.string.device_details),
            getString(
                R.string.permission_and_chipset,
                getString(if (granted) R.string.granted else R.string.not_granted),
                getString(R.string.chipset_limitation)
            )
        )

        for (index in 0 until device.interfaceCount) {
            val usbInterface = device.getInterface(index)
            val lines = StringBuilder()
            lines.append(getString(R.string.interface_id, usbInterface.id)).append('\n')
            lines.append(getString(R.string.class_value, className(usbInterface.interfaceClass), usbInterface.interfaceClass)).append('\n')
            lines.append(getString(R.string.subclass_value, usbInterface.interfaceSubclass)).append('\n')
            lines.append(getString(R.string.protocol_value, usbInterface.interfaceProtocol)).append('\n')
            lines.append(getString(R.string.endpoints_value, usbInterface.endpointCount)).append('\n')
            for (endpointIndex in 0 until usbInterface.endpointCount) {
                val endpoint = usbInterface.getEndpoint(endpointIndex)
                lines.append('\n').append(
                    getString(
                        R.string.endpoint_details,
                        endpoint.endpointNumber,
                        getString(if (endpoint.direction == UsbConstants.USB_DIR_IN) R.string.direction_in else R.string.direction_out),
                        endpointType(endpoint.type),
                        endpoint.maxPacketSize
                    )
                )
            }
            addInfoCard(getString(R.string.interface_number, index + 1), lines.toString())
        }

        if (device.interfaceCount == 0) {
            addInfoCard(getString(R.string.no_interfaces_title), getString(R.string.no_interfaces_message))
        }

        val back = Button(this).apply {
            text = getString(R.string.back_to_devices)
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
        Toast.makeText(this, R.string.waiting_for_permission, Toast.LENGTH_SHORT).show()
    }

    private fun addInfoCard(title: String, message: String) {
        val card = newCard()
        val heading = TextView(this).apply {
            text = title
            textSize = 17f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            setTextColor(0xFFFFFFFF.toInt())
        }
        card.addView(heading)
        card.addView(bodyText(message))
        content.addView(card, cardParams())
    }

    private fun newCard() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(14), dp(14), dp(14), dp(14))
        setBackgroundColor(0xFF1D2A3D.toInt())
    }

    private fun bodyText(value: String) = TextView(this).apply {
        text = value
        textSize = 13f
        setTextColor(0xFFD6E0EC.toInt())
        setPadding(0, dp(10), 0, dp(8))
        textIsSelectable = true
    }

    private fun cardParams() = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
    ).apply { bottomMargin = dp(12) }

    private fun className(value: Int): String = getString(when (value) {
        UsbConstants.USB_CLASS_PER_INTERFACE -> R.string.class_per_interface
        UsbConstants.USB_CLASS_AUDIO -> R.string.class_audio
        UsbConstants.USB_CLASS_COMM -> R.string.class_communications
        UsbConstants.USB_CLASS_HID -> R.string.class_hid
        UsbConstants.USB_CLASS_PHYSICAL -> R.string.class_physical
        UsbConstants.USB_CLASS_STILL_IMAGE -> R.string.class_still_image
        UsbConstants.USB_CLASS_PRINTER -> R.string.class_printer
        UsbConstants.USB_CLASS_MASS_STORAGE -> R.string.class_mass_storage
        UsbConstants.USB_CLASS_HUB -> R.string.class_hub
        UsbConstants.USB_CLASS_CDC_DATA -> R.string.class_cdc_data
        UsbConstants.USB_CLASS_CSCID -> R.string.class_smart_card
        UsbConstants.USB_CLASS_CONTENT_SEC -> R.string.class_content_security
        UsbConstants.USB_CLASS_VIDEO -> R.string.class_video
        UsbConstants.USB_CLASS_WIRELESS_CONTROLLER -> R.string.class_wireless
        else -> R.string.class_unknown
    })

    private fun endpointType(value: Int): String = getString(when (value) {
        UsbConstants.USB_ENDPOINT_XFER_CONTROL -> R.string.endpoint_control
        UsbConstants.USB_ENDPOINT_XFER_ISOC -> R.string.endpoint_isochronous
        UsbConstants.USB_ENDPOINT_XFER_BULK -> R.string.endpoint_bulk
        UsbConstants.USB_ENDPOINT_XFER_INT -> R.string.endpoint_interrupt
        else -> R.string.endpoint_unknown
    })

    private fun getUsbDevice(intent: Intent): UsbDevice? =
        if (Build.VERSION.SDK_INT >= 33) {
            intent.getParcelableExtra(UsbManager.EXTRA_DEVICE, UsbDevice::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(UsbManager.EXTRA_DEVICE)
        }

    private fun hex(value: Int) = "0x" + value.toString(16).uppercase().padStart(4, '0')
    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
