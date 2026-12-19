package com.chery.eq7cockpit

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.os.IBinder

/** Read-only access to android.car through reflection, including dynamic ADAS/TSR property scan. */
class CarProbe(private val ctx: Context, private val changed: () -> Unit) {
    @Volatile private var car: Any? = null
    @Volatile private var manager: Any? = null
    @Volatile var status = "لم يبدأ"; private set
    @Volatile var connected = false; private set
    @Volatile var propertyCount = 0; private set
    @Volatile var adasPropertyHints: List<String> = emptyList(); private set
    @Volatile var tsrPropertyId: Int? = null; private set

    private val known = mapOf(
        0x11600207 to "PERF_VEHICLE_SPEED",
        0x11600309 to "EV_BATTERY_LEVEL",
        0x11600106 to "INFO_EV_BATTERY_CAPACITY",
        0x1160030C to "EV_BATTERY_INSTANTANEOUS_CHARGE_RATE",
        0x11600308 to "RANGE_REMAINING",
        0x11400400 to "GEAR_SELECTION",
        0x17600309 to "TIRE_PRESSURE",
        0x11600703 to "ENV_OUTSIDE_TEMPERATURE"
    )

    private val adasKeywords = listOf(
        "LANE", "LDW", "LKA", "LKS", "BLIND", "BSD", "BSM", "LCA",
        "CRUISE", "ACC", "COLLISION", "FCW", "AEB", "TRAFFIC_SIGN", "TSR", "SPEED_LIMIT"
    )

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(n: ComponentName?, b: IBinder?) {
            try {
                gettersResolved = false
                manager = car!!.javaClass.getMethod("getCarManager", String::class.java).invoke(car, "property")
                connected = manager != null
                status = if (connected) "متصل" else "CarPropertyManager غير متاح"
                if (connected) scanAdasHints()
            } catch (t: Throwable) {
                connected = false
                status = error(t)
            }
            changed()
        }

        override fun onServiceDisconnected(n: ComponentName?) {
            manager = null
            gettersResolved = false
            connected = false
            status = "انقطع الاتصال"
            changed()
        }
    }

    fun connect() {
        try {
            val c = Class.forName("android.car.Car")
            car = c.getMethod("createCar", Context::class.java, ServiceConnection::class.java)
                .invoke(null, ctx, connection)
            status = "جارٍ الاتصال"
            c.getMethod("connect").invoke(car)
        } catch (t: Throwable) {
            connected = false
            status = error(t)
        }
        changed()
    }

    fun disconnect() {
        try {
            car?.javaClass?.getMethod("disconnect")?.invoke(car)
        } catch (_: Throwable) {}
        car = null
        manager = null
        gettersResolved = false
        getTwo = null
        getThree = null
        connected = false
        propertyCount = 0
        adasPropertyHints = emptyList()
        tsrPropertyId = null
        status = "غير متصل"
    }

    private fun error(t: Throwable): String {
        val c = t.cause ?: t
        return "${c.javaClass.simpleName}: ${c.message}"
    }

    private val methodCache = java.util.concurrent.ConcurrentHashMap<String, java.lang.reflect.Method>()

    private fun call(o: Any, name: String): Any? {
        val m = methodCache.getOrPut(o.javaClass.name + "#" + name) { o.javaClass.getMethod(name) }
        return m.invoke(o)
    }

    @Volatile private var getTwo: java.lang.reflect.Method? = null
    @Volatile private var getThree: java.lang.reflect.Method? = null
    @Volatile private var gettersResolved = false

    /** getProperty(...) lookup is resolved once per connection instead of on every poll. */
    private fun getRaw(m: Any, id: Int, area: Int, type: Class<*>?): Any? {
        if (!gettersResolved) {
            val g = m.javaClass.methods.filter { it.name == "getProperty" }
            getTwo = g.firstOrNull { it.parameterTypes.size == 2 }
            getThree = g.firstOrNull { it.parameterTypes.size == 3 }
            gettersResolved = true
        }
        val two = getTwo
        val three = getThree
        return when {
            two != null -> two.invoke(m, id, area)
            three != null && type != null -> three.invoke(m, type, id, area)
            else -> null
        }
    }

    private fun scanAdasHints() {
        val m = manager ?: return
        val hints = mutableListOf<String>()
        var foundTsr: Int? = null
        try {
            val list = call(m, "getPropertyList") as? List<*> ?: return
            propertyCount = list.size
            for (cfg in list.filterNotNull()) {
                try {
                    val id = call(cfg, "getPropertyId") as Int
                    val name = runCatching {
                        Class.forName("android.car.VehiclePropertyIds")
                            .getMethod("toString", Int::class.javaPrimitiveType)
                            .invoke(null, id) as? String
                    }.getOrNull() ?: known[id] ?: "0x%08X".format(id)
                    val upper = name.uppercase()
                    if (adasKeywords.any { upper.contains(it) }) {
                        hints += "0x%08X %s".format(id, name)
                        if (foundTsr == null && (upper.contains("SPEED_LIMIT") || upper.contains("TRAFFIC_SIGN") || upper.contains("TSR"))) {
                            foundTsr = id
                        }
                    }
                } catch (_: Throwable) {}
            }
        } catch (_: Throwable) {}
        adasPropertyHints = hints
        tsrPropertyId = foundTsr
    }

    fun readTsrSpeedLimit(): Int? {
        val id = tsrPropertyId ?: return null
        val v = value(id, Int::class.javaObjectType) ?: value(id, Float::class.javaObjectType)
        val n = when (v) {
            is Int -> v
            is Float -> v.toInt()
            else -> null
        }
        return n?.takeIf { it in 10..200 }
    }

    private fun read(m: Any, id: Int, area: Int, type: Class<*>?): String = try {
        val result = getRaw(m, id, area, type)
        when (val v = result?.let { call(it, "getValue") }) {
            null -> "--"
            is Array<*> -> v.contentDeepToString()
            is IntArray -> v.contentToString()
            is FloatArray -> v.contentToString()
            else -> v.toString()
        }
    } catch (t: Throwable) { error(t) }

    fun report(): List<String> {
        val out = mutableListOf(
            "حالة VHAL: $status",
            "ADAS/TSR المكتشفة: ${if (adasPropertyHints.isEmpty()) "لا توجد خصائص ADAS/TSR مكشوفة" else adasPropertyHints.size.toString()}"
        )
        adasPropertyHints.forEach { out += "  [ADAS] $it" }
        val m = manager ?: return out
        try {
            val list = call(m, "getPropertyList") as List<*>
            propertyCount = list.size
            out += "عدد الخصائص المتاحة: ${list.size}"
            val seen = mutableSetOf<Int>()
            for (cfg in list.filterNotNull()) {
                try {
                    val id = call(cfg, "getPropertyId") as Int
                    seen += id
                    val type = call(cfg, "getPropertyType") as? Class<*>
                    val areas = call(cfg, "getAreaIds") as? IntArray
                    for (a in areas?.takeIf { it.isNotEmpty() } ?: intArrayOf(0))
                        out += "0x%08X %s area=%d = %s".format(id, known[id] ?: "", a, read(m, id, a, type))
                } catch (t: Throwable) { out += "خاصية: ${error(t)}" }
            }
            known.filterKeys { it !in seen }.forEach { (_, name) -> out += "$name: غير مدرجة" }
        } catch (t: Throwable) { out += "getPropertyList: ${error(t)}" }
        return out
    }

    fun value(id: Int, type: Class<*>, area: Int = 0): Any? {
        val m = manager ?: return null
        return try {
            val r = getRaw(m, id, area, type)
            r?.let { call(it, "getValue") }
        } catch (_: Throwable) {
            null
        }
    }
}
