package com.example.ui.applets

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.HomeRepairService
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Password
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.ui.graphics.vector.ImageVector

enum class AppletCategory(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector
) {
    PRODUCTIVITY("productivity", "Productivity", "Tasks, notes, habits & focus", Icons.Rounded.Checklist),
    CALCULATORS("calculators", "Calculators & Units", "Math, finance, dates & conversions", Icons.Rounded.Calculate),
    MONEY("money", "Money & Finance", "Expenses, wallets, budgets & goals", Icons.Rounded.AccountBalanceWallet),
    NAVIGATION("navigation", "Sensors & Time", "Compass, level, ruler, GPS & clocks", Icons.Rounded.Explore),
    ISLAMIC("islamic", "Islamic Utilities", "Prayer, Qibla, Hijri, Tasbeeh & Zakat", Icons.Rounded.Mosque),
    UTILITIES("utilities", "Everyday Tools", "QR, passwords, timers, torch & text", Icons.Rounded.QrCodeScanner),
    HOUSEHOLD("household", "Household DIY", "Room, paint, tiles, tank & recipes", Icons.Rounded.HomeRepairService),
    REMINDERS("personal_reminders", "Personal Care", "Meds, water, warranties & renewals", Icons.Rounded.NotificationsActive)
}

data class AppletMeta(
    val id: String,
    val route: String,
    val title: String,
    val subtitle: String,
    val category: AppletCategory,
    val icon: ImageVector,
    val keywords: List<String> = emptyList(),
    val requirementNote: String? = null
)

object AppletRegistry {

    val allApplets: List<AppletMeta> = listOf(
        // A. Productivity
        AppletMeta(
            id = "todo",
            route = "applet/todo",
            title = "Tasks & To-Do",
            subtitle = "Priorities, due dates & checklists",
            category = AppletCategory.PRODUCTIVITY,
            icon = Icons.Rounded.Checklist,
            keywords = listOf("todo", "task", "checklist", "list")
        ),
        AppletMeta(
            id = "notes",
            route = "applet/notes",
            title = "Quick Notes",
            subtitle = "Pinned notes & color tags",
            category = AppletCategory.PRODUCTIVITY,
            icon = Icons.Rounded.StickyNote2,
            keywords = listOf("note", "memo", "jot", "pad")
        ),
        AppletMeta(
            id = "shopping",
            route = "applet/shopping",
            title = "Shopping & Grocery",
            subtitle = "Aisle groups & basket estimate",
            category = AppletCategory.PRODUCTIVITY,
            icon = Icons.Rounded.ShoppingCart,
            keywords = listOf("grocery", "shopping", "market", "list")
        ),
        AppletMeta(
            id = "reminders",
            route = "applet/reminders",
            title = "Reminders",
            subtitle = "One-time & recurring alerts",
            category = AppletCategory.PRODUCTIVITY,
            icon = Icons.Rounded.NotificationsActive,
            keywords = listOf("alarm", "recurring", "schedule", "alert")
        ),
        AppletMeta(
            id = "important_dates",
            route = "applet/important_dates",
            title = "Important Dates",
            subtitle = "Birthdays, anniversaries & countdowns",
            category = AppletCategory.PRODUCTIVITY,
            icon = Icons.Rounded.Cake,
            keywords = listOf("birthday", "anniversary", "event", "countdown")
        ),
        AppletMeta(
            id = "calendar_agenda",
            route = "applet/calendar_agenda",
            title = "Calendar & Agenda",
            subtitle = "Monthly schedule across tasks & dates",
            category = AppletCategory.PRODUCTIVITY,
            icon = Icons.Rounded.CalendarMonth,
            keywords = listOf("calendar", "agenda", "month", "day")
        ),
        AppletMeta(
            id = "habits",
            route = "applet/habits",
            title = "Habit Tracker",
            subtitle = "Daily streaks & weekly matrix",
            category = AppletCategory.PRODUCTIVITY,
            icon = Icons.Rounded.Repeat,
            keywords = listOf("habit", "streak", "routine", "daily")
        ),
        AppletMeta(
            id = "weekly_review",
            route = "applet/weekly_review",
            title = "Weekly Review",
            subtitle = "Last 7 days: tasks, habits, money & water",
            category = AppletCategory.PRODUCTIVITY,
            icon = Icons.Rounded.DateRange,
            keywords = listOf("weekly review", "summary", "insights", "report", "last 7 days")
        ),
        AppletMeta(
            id = "pomodoro",
            route = "applet/pomodoro",
            title = "Pomodoro Focus",
            subtitle = "Focus & break interval timer",
            category = AppletCategory.PRODUCTIVITY,
            icon = Icons.Rounded.Timer,
            keywords = listOf("focus", "pomodoro", "study", "work")
        ),

        // B. Calculators & Converters
        AppletMeta(
            id = "calc_standard",
            route = "applet/calc_standard",
            title = "Calculator",
            subtitle = "Standard, scientific & history",
            category = AppletCategory.CALCULATORS,
            icon = Icons.Rounded.Calculate,
            keywords = listOf("math", "scientific", "trig", "sin", "cos", "log")
        ),
        AppletMeta(
            id = "calc_percentage",
            route = "applet/calc_percentage",
            title = "Percent, Discount & P&L",
            subtitle = "Percentages, sale price & profit",
            category = AppletCategory.CALCULATORS,
            icon = Icons.Rounded.Percent,
            keywords = listOf("discount", "sale", "profit", "loss", "margin", "tax")
        ),
        AppletMeta(
            id = "calc_tip",
            route = "applet/calc_tip",
            title = "Tip & Bill Split",
            subtitle = "Split bills & tips per person",
            category = AppletCategory.CALCULATORS,
            icon = Icons.Rounded.ReceiptLong,
            keywords = listOf("tip", "split", "restaurant", "bill", "gratuity")
        ),
        AppletMeta(
            id = "calc_date_age",
            route = "applet/calc_date_age",
            title = "Age, Date & Duration",
            subtitle = "Age, date diff, workdays & time span",
            category = AppletCategory.CALCULATORS,
            icon = Icons.Rounded.DateRange,
            keywords = listOf("age", "working days", "duration", "date difference")
        ),
        AppletMeta(
            id = "calc_finance",
            route = "applet/calc_finance",
            title = "Loan EMI & Interest",
            subtitle = "EMI, simple & compound interest",
            category = AppletCategory.CALCULATORS,
            icon = Icons.Rounded.Savings,
            keywords = listOf("loan", "emi", "mortgage", "compound", "interest")
        ),
        AppletMeta(
            id = "unit_converter",
            route = "applet/unit_converter",
            title = "Unit & Cooking Converter",
            subtitle = "Length, weight, temp, cooking & more",
            category = AppletCategory.CALCULATORS,
            icon = Icons.Rounded.SwapHoriz,
            keywords = listOf("length", "weight", "temperature", "area", "volume", "speed", "cooking", "cups", "storage")
        ),
        AppletMeta(
            id = "calc_energy",
            route = "applet/calc_energy",
            title = "Fuel & Electricity Cost",
            subtitle = "Mileage, trip fuel & appliance kWh",
            category = AppletCategory.CALCULATORS,
            icon = Icons.Rounded.LocalGasStation,
            keywords = listOf("fuel", "mileage", "mpg", "electricity", "watt", "kwh", "appliance")
        ),

        // C. Money & Finance
        AppletMeta(
            id = "expense_tracker",
            route = "applet/expense_tracker",
            title = "Money & Expenses",
            subtitle = "Wallets, budgets, bills, goals & charts",
            category = AppletCategory.MONEY,
            icon = Icons.Rounded.AccountBalanceWallet,
            keywords = listOf("expense", "income", "wallet", "budget", "bill", "savings", "chart", "recurring")
        ),
        AppletMeta(
            id = "zakat_money",
            route = "applet/zakat/money",
            title = "Zakat Calculator",
            subtitle = "Nisab threshold & 2.5% wealth due",
            category = AppletCategory.MONEY,
            icon = Icons.Rounded.VolunteerActivism,
            keywords = listOf("zakat", "nisab", "charity", "gold", "silver")
        ),

        // D. Navigation & Measurement
        AppletMeta(
            id = "compass",
            route = "applet/compass",
            title = "Digital Compass",
            subtitle = "Heading, degrees & calibration",
            category = AppletCategory.NAVIGATION,
            icon = Icons.Rounded.Explore,
            keywords = listOf("north", "bearing", "magnetometer", "direction"),
            requirementNote = "Requires magnetometer sensor"
        ),
        AppletMeta(
            id = "spirit_level",
            route = "applet/spirit_level",
            title = "Level & Inclinometer",
            subtitle = "Bubble level, pitch/roll & slope %",
            category = AppletCategory.NAVIGATION,
            icon = Icons.Rounded.Tune,
            keywords = listOf("spirit level", "bubble", "inclinometer", "tilt", "slope"),
            requirementNote = "Requires accelerometer sensor"
        ),
        AppletMeta(
            id = "ruler",
            route = "applet/ruler",
            title = "Digital Ruler",
            subtitle = "Calibrated cm/inch scale & calipers",
            category = AppletCategory.NAVIGATION,
            icon = Icons.Rounded.Straighten,
            keywords = listOf("ruler", "measure", "inch", "cm", "mm")
        ),
        AppletMeta(
            id = "protractor",
            route = "applet/protractor",
            title = "Protractor",
            subtitle = "Touch-drag angle measurement",
            category = AppletCategory.NAVIGATION,
            icon = Icons.Rounded.Tune,
            keywords = listOf("angle", "degree", "protractor", "geometry")
        ),
        AppletMeta(
            id = "gps_speed",
            route = "applet/gps_speed",
            title = "GPS, Speed & Altitude",
            subtitle = "Coordinates, speedometer & elevation",
            category = AppletCategory.NAVIGATION,
            icon = Icons.Rounded.MyLocation,
            keywords = listOf("gps", "coordinates", "speedometer", "altitude", "elevation"),
            requirementNote = "Requires Location permission"
        ),
        AppletMeta(
            id = "sun_world_clock",
            route = "applet/sun_world_clock",
            title = "Sun Times & World Clock",
            subtitle = "Sunrise/sunset, world cities & timezones",
            category = AppletCategory.NAVIGATION,
            icon = Icons.Rounded.WbTwilight,
            keywords = listOf("sunrise", "sunset", "world clock", "timezone", "utc")
        ),

        // E. Islamic Utilities
        AppletMeta(
            id = "prayer_times",
            route = "applet/prayer_times",
            title = "Prayer Times & Ramadan",
            subtitle = "Salah timetable, prayer alerts, Sehri & Iftar",
            category = AppletCategory.ISLAMIC,
            icon = Icons.Rounded.Mosque,
            keywords = listOf("fajr", "dhuhr", "asr", "maghrib", "isha", "azan", "ramadan", "sehri", "iftar")
        ),
        AppletMeta(
            id = "qibla",
            route = "applet/qibla",
            title = "Qibla Finder",
            subtitle = "Kaaba bearing & compass alignment",
            category = AppletCategory.ISLAMIC,
            icon = Icons.Rounded.Explore,
            keywords = listOf("qibla", "kaaba", "makkah", "direction"),
            requirementNote = "Uses Compass & optional Location"
        ),
        AppletMeta(
            id = "hijri_calendar",
            route = "applet/hijri_calendar",
            title = "Hijri Calendar & Converter",
            subtitle = "Islamic calendar & date conversion",
            category = AppletCategory.ISLAMIC,
            icon = Icons.Rounded.CalendarMonth,
            keywords = listOf("hijri", "islamic date", "ramadan", "eid", "muharram")
        ),
        AppletMeta(
            id = "tasbeeh",
            route = "applet/tasbeeh",
            title = "Digital Tasbeeh",
            subtitle = "Distraction-free dhikr counter",
            category = AppletCategory.ISLAMIC,
            icon = Icons.Rounded.Fingerprint,
            keywords = listOf("tasbeeh", "tasbih", "dhikr", "zikr", "counter")
        ),
        AppletMeta(
            id = "dua_names",
            route = "applet/dua_names",
            title = "Duas & 99 Names",
            subtitle = "Daily supplications & Asma-ul-Husna",
            category = AppletCategory.ISLAMIC,
            icon = Icons.Rounded.MenuBook,
            keywords = listOf("dua", "99 names", "allah", "asma ul husna", "supplication")
        ),
        AppletMeta(
            id = "zakat",
            route = "applet/zakat",
            title = "Zakat Calculator",
            subtitle = "Nisab gold/silver & 2.5% calculation",
            category = AppletCategory.ISLAMIC,
            icon = Icons.Rounded.VolunteerActivism,
            keywords = listOf("zakat", "nisab", "islamic finance")
        ),

        // F. General Everyday Utilities
        AppletMeta(
            id = "qr_scanner",
            route = "applet/qr_scanner",
            title = "QR & Barcode Scanner",
            subtitle = "Live camera & gallery code reader",
            category = AppletCategory.UTILITIES,
            icon = Icons.Rounded.QrCodeScanner,
            keywords = listOf("qr", "barcode", "scan", "ean", "upc"),
            requirementNote = "Requires Camera permission"
        ),
        AppletMeta(
            id = "qr_generator",
            route = "applet/qr_generator",
            title = "QR & Wi-Fi QR Studio",
            subtitle = "Generate shareable QR & Wi-Fi codes",
            category = AppletCategory.UTILITIES,
            icon = Icons.Rounded.QrCode2,
            keywords = listOf("wifi qr", "qr generator", "share wifi")
        ),
        AppletMeta(
            id = "password_random",
            route = "applet/password_random",
            title = "Password & Random Lab",
            subtitle = "Secure passwords, RNG, dice & coin",
            category = AppletCategory.UTILITIES,
            icon = Icons.Rounded.Password,
            keywords = listOf("password", "random", "dice", "coin", "flip")
        ),
        AppletMeta(
            id = "timers_stopwatch",
            route = "applet/timers_stopwatch",
            title = "Stopwatch, Timers & Tally",
            subtitle = "Laps, multiple timers & tally counter",
            category = AppletCategory.UTILITIES,
            icon = Icons.Rounded.Schedule,
            keywords = listOf("stopwatch", "timer", "countdown", "tally", "counter")
        ),
        AppletMeta(
            id = "flashlight_magnifier",
            route = "applet/flashlight_magnifier",
            title = "Flashlight & Magnifier",
            subtitle = "Torch, SOS strobe & zoomed camera loupe",
            category = AppletCategory.UTILITIES,
            icon = Icons.Rounded.FlashlightOn,
            keywords = listOf("flashlight", "torch", "sos", "magnifier", "zoom"),
            requirementNote = "Magnifier uses Camera"
        ),
        AppletMeta(
            id = "text_tools",
            route = "applet/text_tools",
            title = "Text Utilities",
            subtitle = "Word count, case, deduplicate & replace",
            category = AppletCategory.UTILITIES,
            icon = Icons.Rounded.TextFields,
            keywords = listOf("word count", "case converter", "duplicate", "find replace")
        ),
        AppletMeta(
            id = "color_file_code",
            route = "applet/color_file_code",
            title = "Color, File Size & Dial Codes",
            subtitle = "HEX/RGB picker, byte units & IDD lookup",
            category = AppletCategory.UTILITIES,
            icon = Icons.Rounded.ColorLens,
            keywords = listOf("color", "hex", "rgb", "file size", "country code", "calling code")
        ),
        AppletMeta(
            id = "speed_test",
            route = "applet/speed_test",
            title = "Internet Speed Test",
            subtitle = "Ping, download & upload throughput",
            category = AppletCategory.UTILITIES,
            icon = Icons.Rounded.Speed,
            keywords = listOf("speed test", "ping", "mbps", "internet", "bandwidth"),
            requirementNote = "Requires Internet connection"
        ),

        // G. Small Household Utilities
        AppletMeta(
            id = "home_measure_calc",
            route = "applet/home_measure_calc",
            title = "Room, Paint, Tile & Tank",
            subtitle = "Area, paint liters, tiles & tank volume",
            category = AppletCategory.HOUSEHOLD,
            icon = Icons.Rounded.HomeRepairService,
            keywords = listOf("room area", "paint", "tile", "water tank", "volume", "diy")
        ),
        AppletMeta(
            id = "grocery_recipe_calc",
            route = "applet/grocery_recipe_calc",
            title = "Grocery Cost & Recipe Scaler",
            subtitle = "Unit price compare & scale servings",
            category = AppletCategory.HOUSEHOLD,
            icon = Icons.Rounded.Kitchen,
            keywords = listOf("grocery cost", "unit price", "recipe", "scale", "servings")
        ),
        AppletMeta(
            id = "household_appliance",
            route = "applet/calc_energy/appliance",
            title = "Appliance Power Cost",
            subtitle = "Wattage & monthly electricity bill",
            category = AppletCategory.HOUSEHOLD,
            icon = Icons.Rounded.AutoAwesome,
            keywords = listOf("appliance", "electricity", "kwh", "power")
        ),
        AppletMeta(
            id = "household_temp_units",
            route = "applet/unit_converter/kitchen",
            title = "Kitchen & Temp Converter",
            subtitle = "Oven °C/°F, cups, grams & volume",
            category = AppletCategory.HOUSEHOLD,
            icon = Icons.Rounded.SwapHoriz,
            keywords = listOf("oven", "celsius", "fahrenheit", "cooking")
        ),

        // H. Simple Personal Reminders
        AppletMeta(
            id = "life_meds",
            route = "applet/life_reminders/MEDICATION",
            title = "Medication Reminders",
            subtitle = "Simple daily dose reminders",
            category = AppletCategory.REMINDERS,
            icon = Icons.Rounded.Medication,
            keywords = listOf("medicine", "medication", "pill", "dose")
        ),
        AppletMeta(
            id = "life_water",
            route = "applet/life_reminders/WATER",
            title = "Water Reminders",
            subtitle = "Daily hydration tally & interval alerts",
            category = AppletCategory.REMINDERS,
            icon = Icons.Rounded.WaterDrop,
            keywords = listOf("water", "hydration", "drink")
        ),
        AppletMeta(
            id = "life_warranty",
            route = "applet/life_reminders/WARRANTY",
            title = "Warranty Expiry",
            subtitle = "Track product warranty end dates",
            category = AppletCategory.REMINDERS,
            icon = Icons.Rounded.Description,
            keywords = listOf("warranty", "guarantee", "expiry")
        ),
        AppletMeta(
            id = "life_subscription",
            route = "applet/life_reminders/SUBSCRIPTION",
            title = "Subscription Renewals",
            subtitle = "Upcoming renewal alerts & costs",
            category = AppletCategory.REMINDERS,
            icon = Icons.Rounded.Repeat,
            keywords = listOf("subscription", "renewal", "membership")
        ),
        AppletMeta(
            id = "life_document",
            route = "applet/life_reminders/DOCUMENT",
            title = "Document Expiry",
            subtitle = "Passport, ID & license expiry dates",
            category = AppletCategory.REMINDERS,
            icon = Icons.Rounded.Public,
            keywords = listOf("passport", "document", "license", "id expiry")
        )
    )

    fun findById(id: String): AppletMeta? = allApplets.firstOrNull { it.id == id }

    /** Applet screens that accept an optional `focus` query argument to pre-filter their list. */
    private val focusableRoutes = setOf(
        "applet/todo",
        "applet/notes",
        "applet/shopping",
        "applet/reminders",
        "applet/important_dates"
    )

    /**
     * Builds a navigation route, appending an explicit focus argument for screens that
     * support pre-filtering so plain and focused entries always match their destination.
     */
    fun routeWithFocus(route: String, focus: String?): String =
        if (route in focusableRoutes) "$route?focus=${android.net.Uri.encode(focus.orEmpty())}" else route

    fun search(query: String): List<AppletMeta> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return emptyList()
        return allApplets
            .distinctBy { it.route to it.title }
            .filter { applet ->
                applet.title.lowercase().contains(q) ||
                    applet.subtitle.lowercase().contains(q) ||
                    applet.category.title.lowercase().contains(q) ||
                    applet.keywords.any { it.contains(q) }
            }
    }

    fun byCategory(category: AppletCategory): List<AppletMeta> =
        allApplets.filter { it.category == category }
}
