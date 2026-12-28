package vn.pepper.test

import android.content.SharedPreferences
import android.graphics.Point
import android.graphics.PointF
import kotlin.math.roundToLong
import kotlin.math.sqrt

val targets = listOf("Joystick", "Đánh", "Ô 1", "Ô 2", "Ô 3", "Nhảy")
val corners = listOf("Trên trái", "Trên phải", "Dưới trái", "Dưới phải")
data class Field(val key: String, val label: String, val initial: Int, val range: IntRange)
val fields = listOf(
    Field("resetHoldMs", "Ép góc (ms)", 3000, 100..60000),
    Field("offsetXms", "Ra giữa theo X (ms)", 1050, 0..30000),
    Field("offsetYms", "Ra giữa theo Y (ms)", 800, 0..30000),
    Field("rounds", "Số vòng trước khi căn lại", 3, 1..100),
    Field("span", "Cạnh vùng chạy (ms)", 1200, 400..10000),
    Field("radius", "Kéo joystick (% chiều cao)", 12, 3..30),
    Field("timer3", "Ô 2 · Micro-Converter (giây)", 300, 2..86400),
    Field("timer4", "Ô 3 · Snowflakes (giây)", 90, 2..86400),
    Field("timer5", "Nhảy chống AFK (giây)", 120, 2..86400)
)
fun SharedPreferences.value(f: Field) = getInt(f.key, f.initial)
fun Point.prefix(i: Int) = "${x}x${y}_$i"
fun SharedPreferences.position(d: Point, i: Int): PointF? {
    val k = d.prefix(i)
    if (!contains(k+"x")) return null
    return PointF(getFloat(k+"x", 0f), getFloat(k+"y", 0f))
}

data class Leg(val label: String, val x: Int, val y: Int, val ms: Long, val hit: Boolean = true, val tap: Int = -1)

fun pattern(side: Long): List<Leg> = buildList {
    val half = side / 2
    val diagonal = (half * sqrt(2.0)).roundToLong()
    // Centre -> each corner -> centre, crossing through both diagonals.
    for ((x,y) in listOf(-1 to -1, 1 to 1, 1 to -1, -1 to 1)) {
        add(Leg("X", x,y,diagonal))
        add(Leg("X", -x,-y,diagonal))
    }
    add(Leg("Rắn",-1,0,half))
    add(Leg("Rắn",0,-1,half))
    repeat(5) { row ->
        add(Leg("Rắn", if (row % 2 == 0) 1 else -1,0,side))
        if (row < 4) add(Leg("Rắn",0,1,side/4))
    }
    add(Leg("Về tâm",-1,0,half))
    add(Leg("Về tâm",0,-1,half))
}

class Farm(private val p: SharedPreferences, val d: Point) {
    val points = targets.indices.map { p.position(d,it) }
    val radius = d.y * p.getInt("radius",12) / 100f
    val timers = (3..5).filter { p.getBoolean("enable$it",false) }
        .associateWith { p.getInt("timer$it", fields[it+3].initial)*1000L }
    val rounds = p.getInt("rounds",3)
    private val scale = p.getFloat("speedScale",1f).toDouble()
    private val corner = p.getInt("corner",0)
    private val x = if (corner%2 == 0) 1 else -1
    private val y = if (corner < 2) 1 else -1
    private fun ms(i: Int) = (p.value(fields[i])*scale).roundToLong()
    private val reset = buildList {
        add(Leg("Ép góc",-x,-y,ms(0),false))
        if (ms(1)>0) add(Leg("Ra giữa X",x,0,ms(1),false))
        if (ms(2)>0) add(Leg("Ra giữa Y",0,y,ms(2),false))
        add(Leg("Đặt Saturator",0,0,90,false,2))
    }
    val route = pattern((ms(4)/4).coerceAtLeast(1)*4)
    fun cycle() = sequence {
        yieldAll(reset)
        repeat(rounds) { n ->
            for (leg in route) yield(leg.copy(label="${leg.label} · ${n+1}/$rounds"))
        }
    }
}