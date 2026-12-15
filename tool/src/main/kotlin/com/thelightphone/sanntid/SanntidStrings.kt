package com.thelightphone.sanntid

/**
 * Every user-facing string in the app, in one place per language.
 *
 * Deliberately plain Kotlin objects rather than Android string resources. Resource lookup follows
 * the *system* locale, and overriding that in-app is normally done with
 * `AppCompatDelegate.setApplicationLocales` — `androidx.appcompat` is a blocked import for tool
 * modules, so that route is closed. Selecting the language ourselves is both simpler and the only
 * thing that actually works inside the sandbox.
 *
 * Norwegian is the default: the app only covers Norway (Entur), so every user is here.
 */
enum class AppLanguage(val code: String) {
    NB("nb"),
    EN("en"),
    ;

    /** Label shown in the language row — always in its own language, never translated. */
    val ownLabel: String get() = when (this) {
        NB -> "Norsk"
        EN -> "English"
    }

    companion object {
        val Default: AppLanguage = NB

        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: Default
    }
}

fun stringsFor(language: AppLanguage): SanntidStrings = when (language) {
    AppLanguage.NB -> NbStrings
    AppLanguage.EN -> EnStrings
}

interface SanntidStrings {
    val appTitle: String
    val loading: String
    val searchStopTitle: String
    val changePlace: String
    val changePlaceBar: String
    val favouritesHeading: String
    val findStopHeading: String
    val nearMe: String
    val language: String
    val version: String
    val data: String
    val noDepartures: String
    val emptySearch: String
    val refresh: String
    val backToSearch: String
    val backToDepartures: String
    val back: String
    val networkError: String
    val locationPermission: String
    val locationUnavailable: String
    val noStopsNearby: String
    val cancelled: String
    val now: String

    val settings: String
    val showPlatforms: String
    val livePosition: String
    val departuresPerDirection: String
    val walkTime: String
    val showModes: String
    val off: String
    val on: String
    val show: String
    val hide: String
    val livePositionDetail: String
    val walkTimeDetail: String
    val allModes: String
    fun someModes(shown: Int, all: Int): String
    val allHidden: String
    val moreDepartures: String
    val loadingPosition: String
    val noLivePosition: String
    val tripFinished: String
    val hasLeft: String
    val yourStop: String

    fun platform(mode: TransportMode, code: String): String
    fun notStarted(clock: String): String
    fun atStop(stop: String): String
    fun between(from: String, to: String): String
    fun stopsAway(count: Int): String
    fun earlierStops(count: Int): String
    fun fromMinutes(minutes: Int): String

    fun stopNotFound(query: String): String
    fun addFavourite(stop: String): String
    fun removeFavourite(stop: String): String
    fun minutes(count: Long): String
    fun delaySuffix(minutes: Long): String
    fun modeLabel(mode: TransportMode): String

    /** "120 m" below a kilometre, "1,4 km" above — decimal separator follows the language. */
    fun distance(distanceKm: Double): String
}

private const val PACKAGE_NAME = "com.sanntid.lp3"

internal object NbStrings : SanntidStrings {
    override val appTitle = "Sanntid"
    override val loading = "Laster…"
    override val searchStopTitle = "Søk holdeplass"
    override val changePlace = "Bytt sted"
    override val changePlaceBar = "BYTT STED"
    override val favouritesHeading = "FAVORITTER"
    override val findStopHeading = "FINN HOLDEPLASS"
    override val nearMe = "Nær meg"
    override val language = "Språk"
    override val version = "Versjon"
    override val data = "Data"
    override val noDepartures = "Ingen avganger nå."
    override val emptySearch = "Skriv inn et stoppested."
    override val refresh = "Oppdater"
    override val backToSearch = "Tilbake til søk"
    override val backToDepartures = "Tilbake til avganger"
    override val back = "Tilbake"
    override val networkError =
        "Sanntid trenger nettforbindelse. Koble til wi-fi eller sett inn et data-SIM for å hente avganger."
    override val locationPermission =
        if (LOCATION_NEEDS_ADB) {
            "Sanntid mangler tilgang til posisjon. LightOS gir ikke denne tilgangen til app-er selv; " +
                "den må gis via adb:\npm grant $PACKAGE_NAME android.permission.ACCESS_FINE_LOCATION"
        } else {
            "Sanntid trenger tilgang til posisjon. Gi tilgang, og trykk Nær meg igjen."
        }
    override val locationUnavailable =
        "Fant ikke posisjonen din. Sjekk at posisjon er slått på, og prøv igjen."
    override val noStopsNearby = "Fant ingen holdeplasser nær deg."
    override val cancelled = "avlyst"
    override val now = "nå"

    override val settings = "Innstillinger"
    override val showPlatforms = "Spor og plattform"
    override val livePosition = "Live-posisjon"
    override val departuresPerDirection = "Avganger per retning"
    override val walkTime = "Gangtid"
    override val showModes = "Transport"
    override val off = "Av"
    override val on = "På"
    override val show = "Vis"
    override val hide = "Skjul"
    override val livePositionDetail = "Trykk på en avgang for å se hvor den er."
    override val walkTimeDetail = "Skjuler avganger du ikke rekker."
    override val allModes = "Alle"
    override fun someModes(shown: Int, all: Int) = "$shown av $all"
    override val allHidden = "Alle avganger er skjult av innstillingene."
    override val moreDepartures = "FLERE AVGANGER"
    override val loadingPosition = "Finner posisjon…"
    override val noLivePosition = "Ingen live-posisjon"
    override val tripFinished = "Framme på endestoppet"
    override val hasLeft = "Har gått fra stoppet ditt"
    override val yourStop = "ditt stopp"

    override fun platform(mode: TransportMode, code: String) = when (mode) {
        TransportMode.Metro, TransportMode.Rail -> "spor $code"
        else -> "plattform $code"
    }
    override fun notStarted(clock: String) = "Ikke startet, går $clock"
    override fun atStop(stop: String) = "Ved $stop"
    override fun between(from: String, to: String) = "Mellom $from og $to"
    override fun stopsAway(count: Int) = if (count == 1) "Neste stopp er ditt" else "$count stopp unna"
    override fun earlierStops(count: Int) = "$count tidligere stopp"
    override fun fromMinutes(minutes: Int) = "Viser avganger fra $minutes min"

    override fun stopNotFound(query: String) = "Fant ikke holdeplass: $query"
    override fun addFavourite(stop: String) = "Legg $stop til favoritter"
    override fun removeFavourite(stop: String) = "Fjern $stop fra favoritter"
    override fun minutes(count: Long) = if (count == 1L) "1 min" else "$count min"
    override fun delaySuffix(minutes: Long) = "+$minutes min forsinket"

    override fun modeLabel(mode: TransportMode) = when (mode) {
        TransportMode.Metro -> "T-bane"
        TransportMode.Tram -> "Trikk"
        TransportMode.Bus -> "Buss"
        TransportMode.Coach -> "Ekspressbuss"
        TransportMode.Rail -> "Tog"
        TransportMode.Ferry -> "Ferge"
    }

    override fun distance(distanceKm: Double) = if (distanceKm < 1.0) {
        "${(distanceKm * 1000).toInt()} m"
    } else {
        "%.1f km".format(distanceKm).replace('.', ',')
    }
}

internal object EnStrings : SanntidStrings {
    override val appTitle = "Sanntid"
    override val loading = "Loading…"
    override val searchStopTitle = "Search stop"
    override val changePlace = "Change stop"
    override val changePlaceBar = "CHANGE STOP"
    override val favouritesHeading = "FAVOURITES"
    override val findStopHeading = "FIND A STOP"
    override val nearMe = "Near me"
    override val language = "Language"
    override val version = "Version"
    override val data = "Data"
    override val noDepartures = "No departures right now."
    override val emptySearch = "Enter a stop name."
    override val refresh = "Refresh"
    override val backToSearch = "Back to search"
    override val backToDepartures = "Back to departures"
    override val back = "Back"
    override val networkError =
        "Sanntid needs a network connection. Join wi-fi or insert a data SIM to fetch departures."
    override val locationPermission =
        if (LOCATION_NEEDS_ADB) {
            "Sanntid has no location permission. LightOS does not grant this to apps itself; " +
                "it has to be given over adb:\npm grant $PACKAGE_NAME android.permission.ACCESS_FINE_LOCATION"
        } else {
            "Sanntid needs location access. Allow it, then tap Near me again."
        }
    override val locationUnavailable =
        "Couldn't get your position. Check that location is switched on, and try again."
    override val noStopsNearby = "No stops found near you."
    override val cancelled = "cancelled"
    override val now = "now"

    override val settings = "Settings"
    override val showPlatforms = "Platform"
    override val livePosition = "Live position"
    override val departuresPerDirection = "Departures per direction"
    override val walkTime = "Walking time"
    override val showModes = "Transport"
    override val off = "Off"
    override val on = "On"
    override val show = "Show"
    override val hide = "Hide"
    override val livePositionDetail = "Tap a departure to see where it is."
    override val walkTimeDetail = "Hides departures you cannot reach."
    override val allModes = "All"
    override fun someModes(shown: Int, all: Int) = "$shown of $all"
    override val allHidden = "Your settings hide every departure here."
    override val moreDepartures = "MORE DEPARTURES"
    override val loadingPosition = "Finding position…"
    override val noLivePosition = "No live position"
    override val tripFinished = "At its last stop"
    override val hasLeft = "Has left your stop"
    override val yourStop = "your stop"

    override fun platform(mode: TransportMode, code: String) = when (mode) {
        TransportMode.Metro, TransportMode.Rail -> "platform $code"
        else -> "stop $code"
    }
    override fun notStarted(clock: String) = "Not started, leaves $clock"
    override fun atStop(stop: String) = "At $stop"
    override fun between(from: String, to: String) = "Between $from and $to"
    override fun stopsAway(count: Int) = if (count == 1) "Next stop is yours" else "$count stops away"
    override fun earlierStops(count: Int) = if (count == 1) "1 earlier stop" else "$count earlier stops"
    override fun fromMinutes(minutes: Int) = "Showing departures from $minutes min"

    override fun stopNotFound(query: String) = "No stop found: $query"
    override fun addFavourite(stop: String) = "Add $stop to favourites"
    override fun removeFavourite(stop: String) = "Remove $stop from favourites"
    override fun minutes(count: Long) = if (count == 1L) "1 min" else "$count min"
    override fun delaySuffix(minutes: Long) = "+$minutes min late"

    // Stop and destination names come from Entur and stay Norwegian whichever language is set —
    // translating a mode label is useful, "inventing" a Norwegian place name in English is not.
    override fun modeLabel(mode: TransportMode) = when (mode) {
        TransportMode.Metro -> "Metro"
        TransportMode.Tram -> "Tram"
        TransportMode.Bus -> "Bus"
        TransportMode.Coach -> "Coach"
        TransportMode.Rail -> "Train"
        TransportMode.Ferry -> "Ferry"
    }

    override fun distance(distanceKm: Double) = if (distanceKm < 1.0) {
        "${(distanceKm * 1000).toInt()} m"
    } else {
        "%.1f km".format(distanceKm)
    }
}
