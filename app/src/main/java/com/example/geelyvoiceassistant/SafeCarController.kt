package com.example.geelyvoiceassistant

import android.content.Context
import android.util.Log

class SafeCarController(private val context: Context) {

    private var carInstance: Any? = null
    private var carPropertyManager: Any? = null

    init {
        connectCarService()
    }

    private fun connectCarService() {
        try {
            val carClass = Class.forName("android.car.Car")
            val createCarMethod = carClass.getMethod("createCar", Context::class.java)
            carInstance = createCarMethod.invoke(null, context)

            val getCarManagerMethod = carClass.getMethod("getCarManager", String::class.java)
            carPropertyManager = getCarManagerMethod.invoke(carInstance, "property")
            Log.d("SafeCarController", "CarPropertyManager connected via Reflection")
        } catch (e: Exception) {
            Log.e("SafeCarController", "Car Service Connection Error: ${e.message}")
        }
    }

    fun setDriverTemperature(targetTemp: Float) {
        val manager = carPropertyManager ?: return
        try {
            val managerClass = manager.javaClass
            val setFloatPropertyMethod = managerClass.getMethod(
                "setFloatProperty",
                Int::class.javaPrimitiveType,
                Int::class.javaPrimitiveType,
                Float::class.javaPrimitiveType
            )
            val hvacTempId = 356517123
            val driverSeatId = 1
            setFloatPropertyMethod.invoke(manager, hvacTempId, driverSeatId, targetTemp)
            Log.d("SafeCarController", "Temperature set to $targetTemp")
        } catch (e: Exception) {
            Log.e("SafeCarController", "Error setting temperature: ${e.message}")
        }
    }

    fun setFanSpeed(speed: Int) {
        val manager = carPropertyManager ?: return
        try {
            val managerClass = manager.javaClass
            val setIntPropertyMethod = managerClass.getMethod(
                "setIntProperty",
                Int::class.javaPrimitiveType,
                Int::class.javaPrimitiveType,
                Int::class.javaPrimitiveType
            )
            val hvacFanSpeedId = 356517120
            val driverSeatId = 1
            setIntPropertyMethod.invoke(manager, hvacFanSpeedId, driverSeatId, speed)
            Log.d("SafeCarController", "Fan speed set to $speed")
        } catch (e: Exception) {
            Log.e("SafeCarController", "Error setting fan speed: ${e.message}")
        }
    }

    fun getEvBatteryLevel(): String {
        val manager = carPropertyManager ?: return "ไม่สามารถดึงข้อมูลแบตเตอรี่ได้"
        try {
            val managerClass = manager.javaClass
            val getFloatPropertyMethod = managerClass.getMethod(
                "getFloatProperty",
                Int::class.javaPrimitiveType,
                Int::class.javaPrimitiveType
            )
            val evBatteryLevelId = 291505415 // EV_BATTERY_LEVEL
            val valResult = getFloatPropertyMethod.invoke(manager, evBatteryLevelId, 0) as? Float
            if (valResult != null) {
                return "${valResult.toInt()}%"
            }
        } catch (e: Exception) {
            Log.e("SafeCarController", "Error reading EV Battery: ${e.message}")
        }
        return "ระดับแบตเตอรี่ปกติ"
    }

    fun disconnect() {
        try {
            if (carInstance != null) {
                val carClass = carInstance!!.javaClass
                val disconnectMethod = carClass.getMethod("disconnect")
                disconnectMethod.invoke(carInstance)
            }
        } catch (e: Exception) {
            Log.e("SafeCarController", "Disconnect Error: ${e.message}")
        }
    }
}