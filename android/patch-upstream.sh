#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
UPSTREAM="$ROOT/android/upstream"
PROJECT="$UPSTREAM/V2rayNG"
APP="$PROJECT/app"
JAVA="$APP/src/main/java/com/v2ray/ang"
RES="$APP/src/main/res"

if [[ ! -f "$APP/build.gradle.kts" || ! -f "$JAVA/ui/main/MainActivity.kt" ]]; then
  echo "Pinned v2rayNG source was not checked out. Use actions/checkout with recursive submodules."
  exit 1
fi

mkdir -p "$JAVA"
cp "$ROOT/android/src/main/java/com/v2ray/ang/MoghimiCloudSync.kt" "$JAVA/MoghimiCloudSync.kt"
cp "$ROOT/android/src/main/java/com/v2ray/ang/MoghimiLicenseManager.kt" "$JAVA/MoghimiLicenseManager.kt"
cp "$ROOT/android/src/main/java/com/v2ray/ang/ui/main/MoghimiProfilePage.kt" "$JAVA/ui/main/MoghimiProfilePage.kt"
cp "$ROOT/android/src/main/java/com/v2ray/ang/MoghimiSyncWorker.kt" "$JAVA/MoghimiSyncWorker.kt"
cp "$ROOT/android/src/main/java/com/v2ray/ang/ui/main/MoghimiHomeHeader.kt" "$JAVA/ui/main/MoghimiHomeHeader.kt"
cp "$ROOT/android/src/main/java/com/v2ray/ang/ui/main/MoghimiDashboard.kt" "$JAVA/ui/main/MoghimiDashboard.kt"
cp "$ROOT/android/src/main/java/com/v2ray/ang/ui/main/MoghimiSupport.kt" "$JAVA/ui/main/MoghimiSupport.kt"
mkdir -p "$RES/font" "$RES/drawable" "$RES/drawable-nodpi"
cp "$ROOT/android/src/main/res/font/tanha.ttf" "$RES/font/tanha.ttf"
cp "$ROOT/android/src/main/res/drawable-nodpi/moghimi_logo.webp" "$RES/drawable-nodpi/moghimi_logo.webp"
cp "$ROOT"/android/src/main/res/drawable/*.xml "$RES/drawable/"

python3 - "$PROJECT" <<'PY'
from pathlib import Path
import sys

project = Path(sys.argv[1])
app = project / "app"
java = app / "src/main/java/com/v2ray/ang"
res = app / "src/main/res"

def replace_once(path: Path, old: str, new: str, label: str):
    source = path.read_text(encoding="utf-8")
    count = source.count(old)
    if count != 1:
        raise SystemExit(f"Expected one match for {label} in {path}; found {count}")
    path.write_text(source.replace(old, new, 1), encoding="utf-8")

# Give the Moghimi client its own Android package and version. Keep the Kotlin namespace:
# the upstream Xray/TUN implementation and manifest component names depend on it.
gradle = app / "build.gradle.kts"
source = gradle.read_text(encoding="utf-8")
for old, new, label in [
    ('applicationId = "com.v2ray.ang"', 'applicationId = "ir.moghimi.v2ray"', "applicationId"),
    ("versionCode = 760", 'versionCode = System.getenv("MOGHIMI_VERSION_CODE")?.toIntOrNull() ?: 1', "versionCode"),
    ('versionName = "2.4.0"', 'versionName = "2.0.10"', "versionName"),
]:
    if source.count(old) != 1:
        raise SystemExit(f"Expected one Gradle match for {label}")
    source = source.replace(old, new, 1)
source = source.replace('outputFileName = "v2rayNG_', 'outputFileName = "MoghimiV2Ray_')
if 'ndkVersion = "30.0.16248370"' not in source:
    replace_marker = "compileSdk = 37"
    if source.count(replace_marker) != 1:
        raise SystemExit("Could not locate compileSdk for the pinned NDK version")
    source = source.replace(
        replace_marker,
        replace_marker + '\n    ndkVersion = "30.0.16248370"',
        1
    )

signing_marker = "    buildTypes {\n"
signing_block = """    val moghimiStoreFile = System.getenv("MOGHIMI_SIGNING_STORE_FILE")
    val moghimiStorePassword = System.getenv("MOGHIMI_SIGNING_STORE_PASSWORD")
    val moghimiKeyAlias = System.getenv("MOGHIMI_SIGNING_KEY_ALIAS")
    val moghimiKeyPassword = System.getenv("MOGHIMI_SIGNING_KEY_PASSWORD")
    if (!moghimiStoreFile.isNullOrBlank()) {
        if (moghimiStorePassword.isNullOrBlank() ||
            moghimiKeyAlias.isNullOrBlank() ||
            moghimiKeyPassword.isNullOrBlank() ||
            !file(moghimiStoreFile).isFile
        ) {
            throw GradleException("Moghimi stable signing is enabled but its keystore or credentials are incomplete.")
        }
        signingConfigs {
            create("moghimiStable") {
                storeFile = file(moghimiStoreFile)
                storePassword = moghimiStorePassword
                keyAlias = moghimiKeyAlias
                keyPassword = moghimiKeyPassword
            }
        }
        buildTypes {
            getByName("debug") {
                signingConfig = signingConfigs.getByName("moghimiStable")
            }
            getByName("release") {
                signingConfig = signingConfigs.getByName("moghimiStable")
            }
        }
    }

"""
if source.count(signing_marker) != 1:
    raise SystemExit("Could not locate Android debug build type for stable signing")
source = source.replace(signing_marker, signing_block + signing_marker, 1)
# Keep legacy native-library extraction: Root mode executes libhevsockstun.so from nativeLibraryDir.
gradle.write_text(source, encoding="utf-8")

# Apply the Moghimi palette. System dynamic colors default to off so Android 12+
# does not replace the navy/yellow/purple identity with the device wallpaper palette.
theme_file = java / "ui/compose/Theme.kt"
theme = theme_file.read_text(encoding="utf-8")
start = theme.index("private val DarkColor = darkColorScheme(")
marker = "\n)\n\n// Semantic Colors"
end = theme.index(marker, start) + 2
dark_scheme = """private val DarkColor = darkColorScheme(
    primary = Color(0xFFCEFF4D),
    onPrimary = Color(0xFF10140D),
    primaryContainer = Color(0xFF39451D),
    onPrimaryContainer = Color(0xFFE7F8B5),
    secondary = Color(0xFF7DE4C2),
    onSecondary = Color(0xFF08291F),
    secondaryContainer = Color(0xFF1F4B39),
    onSecondaryContainer = Color(0xFFC2F5DE),
    tertiary = Color(0xFFFFB85B),
    onTertiary = Color(0xFF30200A),
    tertiaryContainer = Color(0xFF59401D),
    onTertiaryContainer = Color(0xFFFFE0B4),
    error = Color(0xFFFFB4AB),
    errorContainer = Color(0xFF93000A),
    onError = Color(0xFF690005),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF090C08),
    onBackground = Color(0xFFF2F4EB),
    surface = Color(0xFF171D12),
    onSurface = Color(0xFFF2F4EB),
    surfaceVariant = Color(0xFF20281A),
    onSurfaceVariant = Color(0xFFADB69C),
    outline = Color(0xFF73815E),
    outlineVariant = Color(0xFF5A6D47),
    inverseSurface = Color(0xFFE8EBDD),
    inverseOnSurface = Color(0xFF10140D),
    inversePrimary = Color(0xFF526D13),
    scrim = Color(0xFF000000),
    surfaceTint = Color(0xFFCEFF4D),
    surfaceContainerLowest = Color(0xFF080A07),
    surfaceContainerLow = Color(0xFF10140D),
    surfaceContainer = Color(0xFF171D12),
    surfaceContainerHigh = Color(0xFF20281A),
    surfaceContainerHighest = Color(0xFF293322),
)"""
theme = theme[:start] + dark_scheme + theme[end:]
theme = theme.replace(
    'MmkvManager.decodeSettingsString(AppConfig.PREF_UI_MODE_NIGHT, "0") ?: "0"',
    'MmkvManager.decodeSettingsString(AppConfig.PREF_UI_MODE_NIGHT, "2") ?: "2"'
)
theme = theme.replace(
    "MmkvManager.decodeSettingsBool(AppConfig.PREF_DYNAMIC_COLOR, true)",
    "MmkvManager.decodeSettingsBool(AppConfig.PREF_DYNAMIC_COLOR, false)"
)
theme = theme.replace("val colorPing = Color(0xFF009966)", "val colorPing = Color(0xFF7DE4C2)")
theme = theme.replace("val colorPingRed = Color(0xFFFF0099)", "val colorPingRed = Color(0xFFFF7569)")
theme = theme.replace("val colorConfigType = Color(0xFFf97910)", "val colorConfigType = Color(0xFFC8FF38)")
theme = theme.replace("val colorFabActive = Color(0xFFf97910)", "val colorFabActive = Color(0xFFC8FF38)")
theme = theme.replace("val dividerColorDark = Color(0xFF424242)", "val dividerColorDark = Color(0xFF5A6D47)")

font_imports = """import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
"""
if "import androidx.compose.ui.text.font.FontFamily" not in theme:
    theme = theme.replace(
        "import androidx.compose.material3.MaterialTheme\n",
        "import androidx.compose.material3.MaterialTheme\n" + font_imports,
        1
    )
    if "import com.v2ray.ang.R" not in theme:
        theme = theme.replace(
            "import com.v2ray.ang.AppConfig\n",
            "import com.v2ray.ang.AppConfig\nimport com.v2ray.ang.R\n",
            1
        )

tanha_typography = """
private val TanhaFontFamily = FontFamily(
    Font(R.font.tanha, FontWeight.Normal)
)

private val MoghimiTypography = Typography().let { base ->
    base.copy(
        displayLarge = base.displayLarge.copy(fontFamily = TanhaFontFamily),
        displayMedium = base.displayMedium.copy(fontFamily = TanhaFontFamily),
        displaySmall = base.displaySmall.copy(fontFamily = TanhaFontFamily),
        headlineLarge = base.headlineLarge.copy(fontFamily = TanhaFontFamily),
        headlineMedium = base.headlineMedium.copy(fontFamily = TanhaFontFamily),
        headlineSmall = base.headlineSmall.copy(fontFamily = TanhaFontFamily),
        titleLarge = base.titleLarge.copy(fontFamily = TanhaFontFamily),
        titleMedium = base.titleMedium.copy(fontFamily = TanhaFontFamily),
        titleSmall = base.titleSmall.copy(fontFamily = TanhaFontFamily),
        bodyLarge = base.bodyLarge.copy(fontFamily = TanhaFontFamily),
        bodyMedium = base.bodyMedium.copy(fontFamily = TanhaFontFamily),
        bodySmall = base.bodySmall.copy(fontFamily = TanhaFontFamily),
        labelLarge = base.labelLarge.copy(fontFamily = TanhaFontFamily),
        labelMedium = base.labelMedium.copy(fontFamily = TanhaFontFamily),
        labelSmall = base.labelSmall.copy(fontFamily = TanhaFontFamily)
    )
}

"""
if "private val MoghimiTypography" not in theme:
    theme = theme.replace("// Semantic Colors", tanha_typography + "// Semantic Colors", 1)
theme = theme.replace(
    """MaterialTheme(
            colorScheme = colorScheme
        )""",
    """MaterialTheme(
            colorScheme = colorScheme,
            typography = MoghimiTypography
        )""",
    1
)
theme_file.write_text(theme, encoding="utf-8")

# Default new installations to Persian, while keeping any language the user has already selected.
locale_file = java / "handler/AppLocaleManager.kt"
replace_once(
    locale_file,
    """    fun initialize(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {""",
    """    fun initialize(context: Context) {
        // One-time Moghimi locale migration: treat the legacy AUTO default as Persian,
        // but do not overwrite a language explicitly selected by the user.
        if (!MmkvManager.decodeSettingsBool("moghimi_persian_locale_migrated", false)) {
            val savedLanguage = MmkvManager.decodeSettingsString(AppConfig.PREF_LANGUAGE)
            if (savedLanguage.isNullOrBlank() || savedLanguage == Language.AUTO.code) {
                MmkvManager.encodeSettings(AppConfig.PREF_LANGUAGE, Language.PERSIAN.code)
            }
            MmkvManager.encodeSettings("moghimi_persian_locale_migrated", true)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {""",
    "one-time Persian locale migration"
)
replace_once(
    locale_file,
    "MmkvManager.decodeSettingsString(AppConfig.PREF_LANGUAGE) ?: Language.AUTO.code",
    "MmkvManager.decodeSettingsString(AppConfig.PREF_LANGUAGE) ?: Language.PERSIAN.code",
    "default Persian app locale"
)

# Apply the uploaded Moghimi emblem as the launcher icon.
manifest = app / "src/main/AndroidManifest.xml"
manifest_source = manifest.read_text(encoding="utf-8")
old_icon = 'android:icon="@mipmap/ic_launcher"'
application_start = manifest_source.find("<application")
if application_start < 0:
    raise SystemExit("Could not locate the Android application manifest element")
icon_position = manifest_source.find(old_icon, application_start)
if icon_position < 0:
    raise SystemExit("Could not locate the application launcher icon attribute")
new_icon = 'android:icon="@drawable/moghimi_logo"'
manifest_source = (
    manifest_source[:icon_position]
    + new_icon
    + manifest_source[icon_position + len(old_icon):]
)
manifest.write_text(manifest_source, encoding="utf-8")

# Brand the app labels in the default and Persian resources.
default_strings = res / "values/strings.xml"
replace_once(
    default_strings,
    '<string name="app_name" translatable="false">v2rayNG</string>',
    '<string name="app_name" translatable="false">Moghimi V2Ray</string>',
    "default app name"
)
replace_once(
    default_strings,
    '<string name="title_server">Config</string>',
    '<string name="title_server">کانفیگ‌ها</string>',
    "default toolbar title"
)

fa_strings = res / "values-fa/strings.xml"
fa_text = fa_strings.read_text(encoding="utf-8")
fa_text = fa_text.replace(
    '<string name="app_name" translatable="false">v2rayNG</string>',
    '<string name="app_name" translatable="false">Moghimi V2Ray</string>',
    1
)
fa_text = fa_text.replace(
    '<string name="title_server">فایل کانفیگ</string>',
    '<string name="title_server">کانفیگ‌ها</string>',
    1
)
fa_text = fa_text.replace(
    '<string name="notification_channel_service">سرویس v2rayNG</string>',
    '<string name="notification_channel_service">سرویس مقیمی V2Ray</string>',
    1
)
if 'name="moghimi_sync"' not in fa_text:
    fa_text = fa_text.replace(
        "</resources>",
        """    <string name="moghimi_sync">همگام‌سازی کانفیگ‌های سایت مقیمی</string>
    <string name="moghimi_sync_start">در حال دریافت کانفیگ‌های سایت مقیمی…</string>
    <string name="moghimi_sync_done">%1$d کانفیگ از %2$d مورد سایت همگام شد.</string>
    <string name="moghimi_sync_error">همگام‌سازی انجام نشد: %1$s</string>
    <string name="moghimi_empty_title">هنوز کانفیگی اضافه نشده</string>
    <string name="moghimi_empty_body">با دکمه ابر، کانفیگ‌های سایت مقیمی را دریافت کن؛ یا با دکمه + کانفیگ دستی و QR اضافه کن.</string>
</resources>"""
    )
fa_strings.write_text(fa_text, encoding="utf-8")

default_text = default_strings.read_text(encoding="utf-8")
if 'name="moghimi_sync"' not in default_text:
    default_text = default_text.replace(
        "</resources>",
        """    <string name="moghimi_sync">Sync Moghimi site configs</string>
    <string name="moghimi_sync_start">Syncing Moghimi site configs…</string>
    <string name="moghimi_sync_done">Synced %1$d configs from %2$d active entries.</string>
    <string name="moghimi_sync_error">Sync failed: %1$s</string>
    <string name="moghimi_empty_title">No configurations yet</string>
    <string name="moghimi_empty_body">Use the cloud button to fetch Moghimi site configs, or use + to add a config manually or by QR.</string>
</resources>"""
    )
default_strings.write_text(default_text, encoding="utf-8")

# Add a cloud-sync action to the existing toolbar without removing manual import/QR actions.
top_bar = java / "ui/main/MainTopBar.kt"
replace_once(
    top_bar,
    "    onMenuClick: () -> Unit,\n    onAction: (MainAction) -> Unit,",
    "    onMenuClick: () -> Unit,\n    onCloudSyncClick: () -> Unit,\n    onAction: (MainAction) -> Unit,",
    "toolbar callback"
)
replace_once(
    top_bar,
    """            if (!showSearch) {
                IconButton(onClick = { onSearchToggle(true) }) {""",
    """            if (!showSearch) {
                IconButton(onClick = onCloudSyncClick) {
                    Icon(
                        painterResource(R.drawable.ic_cloud_download_24dp),
                        contentDescription = stringResource(R.string.moghimi_sync)
                    )
                }
                IconButton(onClick = { onSearchToggle(true) }) {""",
    "toolbar cloud action"
)

main_screen_file = java / "ui/main/MainScreen.kt"
main_screen = main_screen_file.read_text(encoding="utf-8")
replace_once(
    main_screen_file,
    "    mainViewModel: MainViewModel,\n    onAction: (MainAction) -> Unit,",
    "    mainViewModel: MainViewModel,\n    onCloudSyncClick: () -> Unit,\n    onAction: (MainAction) -> Unit,",
    "main screen cloud callback"
)
main_screen = main_screen_file.read_text(encoding="utf-8")
replace_once(
    main_screen_file,
    "                    onMenuClick = { scope.launch { drawerState.open() } },\n                    onAction = onAction,",
    "                    onMenuClick = { scope.launch { drawerState.open() } },\n                    onCloudSyncClick = onCloudSyncClick,\n                    onAction = onAction,",
    "main screen toolbar binding"
)

replace_once(
    main_screen_file,
    """    onNavigate: (MainDestination) -> Unit,
) {""",
    """    onNavigate: (MainDestination) -> Unit,
    showConnectionBar: Boolean = true,
) {""",
    "optional legacy connection bar"
)

# Add the compact branded header and empty state.
main_screen = main_screen_file.read_text(encoding="utf-8")
imports = """import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.v2ray.ang.R
import com.v2ray.ang.MoghimiCloudSync
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
"""
if "import androidx.compose.material3.Surface" not in main_screen:
    main_screen = main_screen.replace(
        "import androidx.compose.foundation.layout.Box\n",
        "import androidx.compose.foundation.layout.Box\n" + imports,
        1
    )
main_screen_file.write_text(main_screen, encoding="utf-8")


replace_once(
    main_screen_file,
    "    val shareQRCodeBitmap = uiState.shareQRCodeBitmap\n",
    """    val shareQRCodeBitmap = uiState.shareQRCodeBitmap
    val cloudGroupStateFlow = remember(mainViewModel) {
        mainViewModel.serverGroupState(MoghimiCloudSync.CLOUD_GROUP_ID)
    }
    val cloudGroupState by cloudGroupStateFlow.collectAsStateWithLifecycle()
""",
    "Moghimi cloud server count"
)

replace_once(
    main_screen_file,
    """                ) {
                    if (groups.size > 1) {""",
    """                ) {
                    MoghimiHomeHeader(
                        isRunning = isRunning,
                        serverCount = cloudGroupState.rows.size,
                        onCloudSyncClick = onCloudSyncClick
                    )
                    if (groups.size > 1) {""",
    "brand banner in server view"
)
replace_once(
    main_screen_file,
    """            }
            MainBottomBar(
                displayText = displayText,""",
    """            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = innerPadding.calculateTopPadding()),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    MoghimiHomeHeader(
                        isRunning = isRunning,
                        serverCount = cloudGroupState.rows.size,
                        onCloudSyncClick = onCloudSyncClick
                    )
                    Text(
                        text = androidx.compose.ui.res.stringResource(R.string.moghimi_empty_title),
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 24.dp, start = 24.dp, end = 24.dp)
                    )
                    Text(
                        text = androidx.compose.ui.res.stringResource(R.string.moghimi_empty_body),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = 10.dp, start = 28.dp, end = 28.dp)
                    )
                }
            }
            MainBottomBar(
                displayText = displayText,""",
    "empty state"
)

replace_once(
    main_screen_file,
    """            MainBottomBar(
                displayText = displayText,
                isRunning = isRunning,
                isDarkTheme = isDarkTheme,
                onAction = onAction,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .onSizeChanged { bottomBarHeightPx = it.height }
            )""",
    """            if (showConnectionBar) {
                MainBottomBar(
                    displayText = displayText,
                    isRunning = isRunning,
                    isDarkTheme = isDarkTheme,
                    onAction = onAction,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .onSizeChanged { bottomBarHeightPx = it.height }
                )
            }""",
    "conditional legacy connection bar"
)

main_screen = main_screen_file.read_text(encoding="utf-8").rstrip()
main_screen += """

@Composable
private fun MoghimiBrandBanner(isRunning: Boolean) {
    val statusColor = if (isRunning) Color(0xFF63DDB6) else Color(0xFFFFD84D)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        shape = RoundedCornerShape(25.dp),
        color = Color.Transparent,
        shadowElevation = 9.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            Color(0xFF101D38),
                            Color(0xFF20234D),
                            Color(0xFF39265B)
                        )
                    )
                )
                .padding(horizontal = 16.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFFFFD84D)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "MG",
                    color = Color(0xFF10172A),
                    fontWeight = FontWeight.Black,
                    fontSize = 16.sp
                )
            }
            Spacer(modifier = Modifier.width(13.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "MOGHIMI V2RAY",
                    color = Color(0xFFFFFFFF),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.1.sp
                )
                Text(
                    text = "سرویس‌های اختصاصی مقیمی",
                    color = Color(0xFFC7D2FE),
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = if (isRunning) "CONNECTED" else "READY",
                    color = statusColor,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = if (isRunning) "اتصال برقرار است" else "آماده اتصال",
                    color = Color(0xFFE4E8F7),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}
"""
main_screen_file.write_text(main_screen, encoding="utf-8")



# Rounded server cards with a clear selected state.
pager_file = java / "ui/main/MainServerPager.kt"
pager = pager_file.read_text(encoding="utf-8")
if "import androidx.compose.foundation.border" not in pager:
    pager = pager.replace(
        "import androidx.compose.foundation.background\n",
        "import androidx.compose.foundation.background\nimport androidx.compose.foundation.border\n",
        1
    )
if "import androidx.compose.foundation.shape.RoundedCornerShape" not in pager:
    pager = pager.replace(
        "import androidx.compose.foundation.shape.CircleShape\n",
        "import androidx.compose.foundation.shape.CircleShape\nimport androidx.compose.foundation.shape.RoundedCornerShape\n",
        1
    )
if "import androidx.compose.ui.graphics.Color" not in pager:
    pager = pager.replace(
        "import androidx.compose.material3.MaterialTheme\n",
        "import androidx.compose.material3.MaterialTheme\nimport androidx.compose.ui.graphics.Color\n",
        1
    )
replace_once(
    pager_file,
    """        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .semantics {""",
    """        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 5.dp)
            .background(
                color = if (isSelected) Color(0xFF202D52)
                else MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(18.dp)
            )
            .border(
                width = 1.dp,
                color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.82f)
                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.38f),
                shape = RoundedCornerShape(18.dp)
            )
            .clip(RoundedCornerShape(18.dp))
            .height(IntrinsicSize.Min)
            .semantics {""",
    "rounded server list cards"
)
pager = pager.replace("ItemDivider()", "Spacer(modifier = Modifier.height(6.dp))")
pager_file.write_text(pager, encoding="utf-8")


# Rebuild the upstream top bar as a compact Signal Atlas instrument header.
top_bar_file = java / "ui/main/MainTopBar.kt"
top_bar_source = top_bar_file.read_text(encoding="utf-8")
extra_imports = [
    "import androidx.compose.foundation.background",
    "import androidx.compose.foundation.border",
    "import androidx.compose.foundation.layout.Arrangement",
    "import androidx.compose.foundation.layout.Column",
    "import androidx.compose.foundation.layout.Row",
    "import androidx.compose.foundation.layout.Spacer",
    "import androidx.compose.foundation.layout.fillMaxWidth",
    "import androidx.compose.foundation.layout.height",
    "import androidx.compose.foundation.layout.padding",
    "import androidx.compose.foundation.layout.size",
    "import androidx.compose.foundation.layout.width",
    "import androidx.compose.foundation.shape.RoundedCornerShape",
    "import androidx.compose.material3.OutlinedTextField",
    "import androidx.compose.material3.Surface",
    "import androidx.compose.material3.Text",
    "import androidx.compose.ui.graphics.Color",
    "import androidx.compose.ui.text.font.FontWeight",
    "import androidx.compose.ui.unit.sp",
]
for item in extra_imports:
    if item not in top_bar_source.splitlines():
        top_bar_source = top_bar_source.replace(
            "import androidx.compose.foundation.layout.Box\n",
            "import androidx.compose.foundation.layout.Box\n" + item + "\n",
            1
        )
top_bar_start = top_bar_source.index("@Composable\nfun MainTopBar(")
custom_top_bar = """
@Composable
fun MainTopBar(
    isLoading: Boolean,
    showSearch: Boolean,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onSearchClose: () -> Unit,
    onSearchToggle: (Boolean) -> Unit,
    onMenuClick: () -> Unit,
    onCloudSyncClick: () -> Unit,
    onAction: (MainAction) -> Unit,
    onMoreMenuAction: (MainMoreMenuAction) -> Unit
) {
    var showImportMenu by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    val importMenuScrollState = rememberScrollState()
    val moreMenuScrollState = rememberScrollState()
    val statusBarHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarHeight = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val maxMenuHeight = LocalConfiguration.current.screenHeightDp.dp - statusBarHeight - navBarHeight - 20.dp

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF090C08))
            .padding(start = 13.dp, end = 13.dp, top = 7.dp, bottom = 7.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            IconButton(onClick = onMenuClick) {
                Icon(
                    painterResource(R.drawable.ic_menu_24dp),
                    contentDescription = stringResource(R.string.acc_open_menu),
                    tint = Color(0xFFC8FF38)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "PATH ARCHIVE  /  DATA SET",
                    color = Color(0xFFC8FF38),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.15.sp
                )
                Text(
                    if (showSearch) "جست‌وجوی مسیر" else "مدیریت مسیرها",
                    color = Color(0xFFF2F4EB),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black
                )
            }
            IconButton(onClick = onCloudSyncClick) {
                Icon(
                    painterResource(R.drawable.ic_cloud_download_24dp),
                    contentDescription = stringResource(R.string.moghimi_sync),
                    tint = Color(0xFF7DE4C2)
                )
            }
            if (!showSearch) {
                IconButton(onClick = { onSearchToggle(true) }) {
                    Icon(
                        painterResource(R.drawable.ic_search_24dp),
                        contentDescription = stringResource(R.string.acc_search),
                        tint = Color(0xFFF2F4EB)
                    )
                }
            } else {
                IconButton(onClick = onSearchClose) {
                    Icon(
                        painterResource(R.drawable.ic_arrow_back_24dp),
                        contentDescription = stringResource(R.string.acc_back),
                        tint = Color(0xFFC8FF38)
                    )
                }
            }
            Box(modifier = Modifier.wrapContentSize(Alignment.TopEnd)) {
                IconButton(onClick = { showImportMenu = true }) {
                    Icon(
                        painterResource(R.drawable.ic_add_24dp),
                        contentDescription = stringResource(R.string.acc_add),
                        tint = Color(0xFFC8FF38)
                    )
                }
                DropdownMenu(
                    expanded = showImportMenu,
                    onDismissRequest = { showImportMenu = false },
                    scrollState = importMenuScrollState,
                    containerColor = Color(0xFF171D12),
                    modifier = Modifier
                        .heightIn(max = maxMenuHeight)
                        .verticalScrollbar(importMenuScrollState)
                ) {
                    ImportMenuContent(
                        onAction = { action ->
                            showImportMenu = false
                            onAction(action)
                        }
                    )
                }
            }
            Box(modifier = Modifier.wrapContentSize(Alignment.TopEnd)) {
                IconButton(onClick = { showMenu = true }) {
                    Icon(
                        painterResource(R.drawable.ic_more_vert_24dp),
                        contentDescription = stringResource(R.string.acc_more),
                        tint = Color(0xFFF2F4EB)
                    )
                }
                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false },
                    scrollState = moreMenuScrollState,
                    containerColor = Color(0xFF171D12),
                    modifier = Modifier
                        .heightIn(max = maxMenuHeight)
                        .verticalScrollbar(moreMenuScrollState)
                ) {
                    MoreMenuContent { action ->
                        showMenu = false
                        onMoreMenuAction(action)
                    }
                }
            }
        }
        if (showSearch) {
            Spacer(Modifier.height(5.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text(stringResource(R.string.menu_item_search)) }
            )
        }
        Spacer(Modifier.height(6.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(
                    androidx.compose.ui.graphics.Brush.horizontalGradient(
                        listOf(Color(0xFFC8FF38), Color(0xFF35402A), Color.Transparent)
                    )
                )
        )
        if (isLoading) {
            androidx.compose.material3.LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth().height(2.dp),
                color = Color(0xFFC8FF38),
                trackColor = Color(0xFF283222)
            )
        }
    }
}
"""
top_bar_source = top_bar_source[:top_bar_start] + custom_top_bar
top_bar_file.write_text(top_bar_source, encoding="utf-8")

# Use square, numbered group selectors instead of the upstream rounded folder pills.
group_tabs_file = java / "ui/main/MainGroupTab.kt"
group_tabs = group_tabs_file.read_text(encoding="utf-8")
group_tabs = group_tabs.replace("private val TAB_BAR_PADDING = 3.dp", "private val TAB_BAR_PADDING = 4.dp")
group_tabs = group_tabs.replace("private val TAB_SPACING = 2.dp", "private val TAB_SPACING = 5.dp")
group_tabs = group_tabs.replace("private val TAB_HEIGHT = 30.dp", "private val TAB_HEIGHT = 42.dp")
if "import androidx.compose.foundation.shape.RoundedCornerShape" not in group_tabs:
    group_tabs = group_tabs.replace(
        "import androidx.compose.foundation.shape.CircleShape\n",
        "import androidx.compose.foundation.shape.CircleShape\nimport androidx.compose.foundation.shape.RoundedCornerShape\n",
        1
    )
group_tabs = group_tabs.replace("shape = CircleShape,", "shape = RoundedCornerShape(3.dp),", 1)
group_tabs = group_tabs.replace("shadowElevation = 3.dp", "shadowElevation = 0.dp")
group_tabs = group_tabs.replace(".clip(CircleShape)", ".clip(RoundedCornerShape(3.dp))")
group_tabs = group_tabs.replace(
    ".background(if (selected) colors.primary.copy(alpha = 0.12f) else Color.Transparent)",
    ".background(if (selected) Color(0xFF263419) else Color.Transparent)"
)
group_tabs = group_tabs.replace(
    ".clip(CircleShape)\n                    .background(if (selected) colors.primary else colors.onSurfaceVariant.copy(alpha = 0.55f))",
    ".clip(RoundedCornerShape(2.dp))\n                    .background(if (selected) Color(0xFFC8FF38) else Color(0xFF536047))"
)
group_tabs = group_tabs.replace(
    "color = if (selected) colors.primary else colors.onSurfaceVariant,",
    "color = if (selected) Color(0xFFC8FF38) else Color(0xFFADB69C),"
)
group_tabs = group_tabs.replace(
    "color = if (selected) colors.onPrimary else colors.surface,",
    "color = Color(0xFF090C08),"
)
group_tabs = group_tabs.replace(
    "fontWeight = FontWeight.Medium,",
    "fontWeight = if (selected) FontWeight.Black else FontWeight.Medium,",
    1
)
group_tabs_file.write_text(group_tabs, encoding="utf-8")

# Replace the generic server row with a path record. Keep all existing select/edit/share/delete actions.
pager_file = java / "ui/main/MainServerPager.kt"
pager = pager_file.read_text(encoding="utf-8")
row_start = pager.index("@Composable\nprivate fun ServerListItem(")
row_end = pager.index("\ninternal suspend fun PagerState.navigateToPageOptimized", row_start)
new_server_row = """
@Composable
private fun ServerListItem(
    row: ServerRowUiModel,
    isSelected: Boolean,
    doubleColumnDisplay: Boolean,
    actions: ServerRowActions
) {
    val testResult = if (row.testDelayMillis == 0L) {
        ""
    } else {
        stringResource(R.string.server_test_delay_value, row.testDelayMillis)
    }
    val selectedStateDescription = if (isSelected) {
        stringResource(R.string.acc_selected_server)
    } else {
        null
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .background(
                if (isSelected) Color(0xFF263419) else Color(0xFF171D12),
                RoundedCornerShape(3.dp)
            )
            .border(
                1.dp,
                if (isSelected) Color(0xFFC8FF38).copy(alpha = 0.75f) else Color(0xFF5A6D47),
                RoundedCornerShape(3.dp)
            )
            .clip(RoundedCornerShape(3.dp))
            .semantics {
                if (selectedStateDescription != null) {
                    stateDescription = selectedStateDescription
                }
            }
            .clickable { actions.select(row.guid) }
            .padding(start = 12.dp, end = 9.dp, top = 10.dp, bottom = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    if (isSelected) "ACTIVE ROUTE / SELECTED" else "PATH NODE / AVAILABLE",
                    color = if (isSelected) Color(0xFFC8FF38) else Color(0xFF76816B),
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.9.sp
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    row.remarks,
                    style = MaterialTheme.typography.bodyLarge.copy(lineBreak = LineBreak.Paragraph),
                    color = Color(0xFFF2F4EB),
                    fontWeight = if (isSelected) FontWeight.Black else FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (doubleColumnDisplay) {
                IconButton(onClick = { actions.more(row.guid, row.profile) }, Modifier.size(42.dp)) {
                    Icon(
                        painterResource(R.drawable.ic_more_vert_24dp),
                        stringResource(R.string.acc_more),
                        tint = Color(0xFFC8FF38),
                        modifier = Modifier.size(21.dp)
                    )
                }
            } else {
                IconButton(onClick = { actions.share(row.guid, row.profile) }, Modifier.size(42.dp)) {
                    Icon(
                        painterResource(R.drawable.ic_share_24dp),
                        stringResource(R.string.title_configuration_share),
                        tint = Color(0xFFADB69C),
                        modifier = Modifier.size(19.dp)
                    )
                }
                IconButton(onClick = { actions.edit(row.guid, row.profile) }, Modifier.size(42.dp)) {
                    Icon(
                        painterResource(R.drawable.ic_edit_24dp),
                        stringResource(R.string.acc_edit),
                        tint = Color(0xFFADB69C),
                        modifier = Modifier.size(19.dp)
                    )
                }
                IconButton(onClick = { actions.remove(row.guid, row.remarks) }, Modifier.size(42.dp)) {
                    Icon(
                        painterResource(R.drawable.ic_delete_24dp),
                        stringResource(R.string.acc_delete),
                        tint = Color(0xFFFF7569),
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF0C110A), RoundedCornerShape(2.dp))
                .padding(horizontal = 9.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (row.subscriptionBadge.isNotBlank()) {
                Box(
                    Modifier
                        .background(Color(0xFFC8FF38), RoundedCornerShape(2.dp))
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                ) {
                    Text(
                        row.subscriptionBadge.uppercase(),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF090C08)
                    )
                }
                Spacer(Modifier.width(7.dp))
            }
            Text(
                row.statistics,
                Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFADB69C),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                row.typeDescription,
                modifier = Modifier.padding(start = 6.dp),
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFC8FF38),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(7.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "LATENCY / REAL TEST",
                color = Color(0xFF76816B),
                fontSize = 8.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.7.sp,
                modifier = Modifier.weight(1f)
            )
            Text(
                testResult.ifBlank { "NOT TESTED" },
                style = MaterialTheme.typography.bodySmall,
                color = if (row.testDelayMillis < 0L) Color(0xFFFF7569) else Color(0xFF7DE4C2),
                fontWeight = FontWeight.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
"""
pager = pager[:row_start] + new_server_row + pager[row_end:];
pager_file.write_text(pager, encoding="utf-8")

# Automatic cloud sync at app launch, manually from toolbar, and periodically in background.
main_activity_file = java / "ui/main/MainActivity.kt"
activity = main_activity_file.read_text(encoding="utf-8")
activity = activity.replace(
    "import android.view.KeyEvent\n",
    "import android.view.KeyEvent\nimport android.widget.Toast\n",
    1
)
activity = activity.replace(
    "import androidx.lifecycle.lifecycleScope\n",
    """import androidx.lifecycle.lifecycleScope
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.v2ray.ang.MoghimiAccessDeniedException
import com.v2ray.ang.MoghimiCloudSync
import com.v2ray.ang.MoghimiSyncWorker
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
""",
    1
)
activity = activity.replace(
    "class MainActivity : HelperBaseComponentActivity() {\n",
    "class MainActivity : HelperBaseComponentActivity() {\n\n    private var moghimiSyncRunning = false\n",
    1
)
main_activity_file.write_text(activity, encoding="utf-8")
replace_once(
    main_activity_file,
    """        mainViewModel.onAction(MainAction.Initialize)

        checkAndRequestPermission(PermissionType.POST_NOTIFICATIONS) {}""",
    """        mainViewModel.onAction(MainAction.Initialize)
        scheduleMoghimiBackgroundSync()

        checkAndRequestPermission(PermissionType.POST_NOTIFICATIONS) {}""",
    "startup cloud sync"
)
replace_once(
    main_activity_file,
    """        MainScreen(
            mainViewModel = mainViewModel,
            onAction = { action ->""",
    """        MoghimiRootScreen(
            mainViewModel = mainViewModel,
            onCloudSyncClick = { syncMoghimiConfigs(autoSelect = true, silent = false) },
            onSmartConnectClick = { searching -> startSmartConnection(searching) },
            onAction = { action ->""",
    "wire custom Moghimi dashboard into the real Activity"
)

activity = main_activity_file.read_text(encoding="utf-8")
insertion = "    private fun shareToClipboard(guid: String): Boolean ="
if activity.count(insertion) != 1:
    raise SystemExit("Could not locate MainActivity insertion point")
methods = """    private fun scheduleMoghimiBackgroundSync() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = PeriodicWorkRequestBuilder<MoghimiSyncWorker>(6, TimeUnit.HOURS)
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(applicationContext).enqueueUniquePeriodicWork(
            "moghimi-site-config-sync",
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    private fun syncMoghimiConfigs(autoSelect: Boolean, silent: Boolean) {
        if (moghimiSyncRunning) return
        moghimiSyncRunning = true

        if (!silent) {
            Toast.makeText(this, R.string.moghimi_sync_start, Toast.LENGTH_SHORT).show()
        }

        lifecycleScope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    MoghimiCloudSync.sync(applicationContext)
                }
                mainViewModel.setupGroupTab(forceRefresh = true).join()
                if (autoSelect && result.importedProfiles > 0) {
                    mainViewModel.onAction(
                        MainAction.SelectGroup(MoghimiCloudSync.CLOUD_GROUP_ID)
                    )
                    val cloudServers = withTimeoutOrNull(15_000L) {
                        mainViewModel.serversForGroup(MoghimiCloudSync.CLOUD_GROUP_ID)
                            .first { servers -> servers.isNotEmpty() }
                    }
                    if (!cloudServers.isNullOrEmpty()) {
                        val selectedGuid = mainViewModel.uiState.value.selectedGuid
                        if (cloudServers.none { it.guid == selectedGuid }) {
                            mainViewModel.onAction(
                                MainAction.SelectServer(cloudServers.first().guid)
                            )
                        }
                    }
                }
                if (!silent) {
                    Toast.makeText(
                        this@MainActivity,
                        getString(
                            R.string.moghimi_sync_done,
                            result.importedProfiles,
                            result.activeEntries
                        ),
                        Toast.LENGTH_LONG
                    ).show()
                }
            } catch (error: Exception) {
                if (error is MoghimiAccessDeniedException) {
                    // The sync service removed its local server group after an authoritative
                    // denial. Refresh both the cached groups and selected tab immediately.
                    mainViewModel.setupGroupTab(forceRefresh = true).join()
                    mainViewModel.onAction(MainAction.SelectGroup(""))
                }
                if (!silent) {
                    Toast.makeText(
                        this@MainActivity,
                        getString(
                            R.string.moghimi_sync_error,
                            error.localizedMessage ?: "Unknown error"
                        ),
                        Toast.LENGTH_LONG
                    ).show()
                }
            } finally {
                moghimiSyncRunning = false
            }
        }
    }

"""
activity = activity.replace(insertion, methods + insertion, 1)
main_activity_file.write_text(activity, encoding="utf-8")

# App icon: dark navy background, yellow MG monogram and purple accent.
manifest = app / "src/main/AndroidManifest.xml"
manifest_text = manifest.read_text(encoding="utf-8")
manifest_text = manifest_text.replace(
    'android:icon="@mipmap/ic_launcher"',
    'android:icon="@drawable/ic_moghimi_launcher"',
    1
)
manifest_text = manifest_text.replace(
    'android:roundIcon="@mipmap/ic_launcher_round"',
    'android:roundIcon="@drawable/ic_moghimi_launcher"',
    1
)
query_permission = """    <uses-permission
        android:name="android.permission.QUERY_ALL_PACKAGES"
        tools:ignore="PackageVisibilityPolicy,QueryAllPackagesPermission" />
"""
if manifest_text.count(query_permission) != 1:
    raise SystemExit("Expected one broad package-visibility permission in upstream manifest")
manifest_text = manifest_text.replace(query_permission, "", 1)

root_tag = '    tools:ignore="MissingLeanbackLauncher">'
query_block = root_tag + """
    
    <!-- Only expose user-launchable apps for the optional per-app proxy picker. -->
    <queries>
        <intent>
            <action android:name="android.intent.action.MAIN" />
            <category android:name="android.intent.category.LAUNCHER" />
        </intent>
    </queries>"""
if manifest_text.count(root_tag) != 1:
    raise SystemExit("Could not locate manifest root for scoped package visibility")
manifest_text = manifest_text.replace(root_tag, query_block, 1)

manifest.write_text(manifest_text, encoding="utf-8")

launcher = res / "drawable/ic_moghimi_launcher.xml"
launcher.write_text(
    """<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <path android:fillColor="#080B16" android:pathData="M0,0h108v108h-108z" />
    <path android:fillColor="#111A2D" android:pathData="M54,8a46,46 0,1 0,0 92a46,46 0,0 0,0 -92z" />
    <path android:fillColor="#00000000" android:strokeColor="#65E6DC"
        android:strokeWidth="2.4" android:pathData="M54,14a40,40 0,1 0,0 80a40,40 0,0 0,0 -80z" />
    <path android:fillColor="#B49CFF"
        android:pathData="M27,70V38h8l19,20 19,-20h8v32h-9V51L54,69 36,51v19z" />
    <path android:fillColor="#65E6DC" android:pathData="M79,26a5,5 0,1 0,0.1 0z" />
</vector>
""",
    encoding="utf-8"
)


# Feed byte counters from the same Xray stats query used by the speed notification.
# Metering stays active even when the user disables the visual speed notification.
notification_file = java / "handler/NotificationManager.kt"
replace_once(
    notification_file,
    "import com.v2ray.ang.core.CoreServiceManager\n",
    "import com.v2ray.ang.core.CoreServiceManager\nimport com.v2ray.ang.MoghimiLicenseManager\n",
    "Moghimi traffic meter import"
)
replace_once(
    notification_file,
    "    private var speedNotificationJob: Job? = null\n",
    "    private var speedNotificationJob: Job? = null\n    private var showSpeedStats = false\n",
    "independent visual speed preference"
)
replace_once(
    notification_file,
    """    fun startSpeedNotification() {
        if (MmkvManager.decodeSettingsBool(AppConfig.PREF_SPEED_ENABLED) != true) return
        if (speedNotificationJob != null || CoreServiceManager.isRunning() == false) return

        var lastZeroSpeed = false

        speedNotificationJob = CoroutineScope(Dispatchers.IO).launch {
            while (isActive) {
                lastZeroSpeed = updateSpeedNotificationOnce(lastZeroSpeed)
                delay(QUERY_INTERVAL_MS)
            }
        }
    }""",
    """    fun startSpeedNotification() {
        showSpeedStats = MmkvManager.decodeSettingsBool(AppConfig.PREF_SPEED_ENABLED) == true
        if (speedNotificationJob != null || CoreServiceManager.isRunning() == false) return

        speedNotificationJob = CoroutineScope(Dispatchers.IO).launch {
            val service = getService() ?: return@launch
            // Validate on the VPN service process's IO dispatcher, never block service main.
            if (!MoghimiLicenseManager.beginUsageSession(service.applicationContext)) {
                return@launch
            }
            var lastZeroSpeed = false
            while (isActive && CoreServiceManager.isRunning()) {
                lastZeroSpeed = updateSpeedNotificationOnce(lastZeroSpeed)
                delay(QUERY_INTERVAL_MS)
            }
        }
    }""",
    "start quota metering independently from speed notification setting"
)
replace_once(
    notification_file,
    """    fun stopSpeedNotification() {
        speedNotificationJob?.let {
            it.cancel()
            speedNotificationJob = null
            updateNotification("", 0, 0)
        }
    }""",
    """    fun stopSpeedNotification() {
        // Hide speed text only. The same Xray counters are also the subscription meter,
        // so the polling job must keep running while the VPN tunnel is active.
        showSpeedStats = false
        updateNotification("", 0, 0)
    }""",
    "keep quota meter active when speed notification is hidden"
)
replace_once(
    notification_file,
    """        val proxyTotal = proxyUplink + proxyDownlink
        val directTotal = directUplink + directDownlink
        val zeroSpeed = proxyTotal + directTotal == 0L
        if (!zeroSpeed || !lastZeroSpeed) {""",
    """        val proxyTotal = proxyUplink + proxyDownlink
        val directTotal = directUplink + directDownlink
        val zeroSpeed = proxyTotal + directTotal == 0L

        // Xray reports byte deltas for every outbound, including direct routes.
        // Blocked traffic is excluded above; both upload and download are billed.
        getService()?.let { service ->
            MoghimiLicenseManager.recordTraffic(
                service.applicationContext,
                proxyDownlink + directDownlink,
                proxyUplink + directUplink
            )
        }

        if (showSpeedStats && (!zeroSpeed || !lastZeroSpeed)) {""",
    "record exact Xray outbound upload and download deltas"
)

# Give VPN and ordinary service notifications the same monochrome Moghimi mark.
notification_file = java / "handler/NotificationManager.kt"
notification_source = notification_file.read_text(encoding="utf-8")
notification_source = notification_source.replace(
    "R.drawable.ic_stat_name", "R.drawable.ic_moghimi_stat"
)
notification_file.write_text(notification_source, encoding="utf-8")

notification_helper_file = java / "helper/NotificationHelper.kt"
notification_helper = notification_helper_file.read_text(encoding="utf-8")
notification_helper = notification_helper.replace(
    "R.drawable.ic_stat_name", "R.drawable.ic_moghimi_stat"
)
notification_helper_file.write_text(notification_helper, encoding="utf-8")

print("Moghimi branding and Xray traffic meter patch applied.")
PY

python3 "$ROOT/android/patch-updater.py" "$PROJECT"

# Keep Xray byte counters enabled for subscription accounting even when the
# user has turned off the optional notification speed display.
python3 - "$PROJECT" <<'PY'
from pathlib import Path
import sys

project = Path(sys.argv[1])
java = project / "app/src/main/java/com/v2ray/ang"

def replace_once(path: Path, old: str, new: str, label: str):
    source = path.read_text(encoding="utf-8")
    count = source.count(old)
    if count != 1:
        raise SystemExit(f"Expected one match for {label}; found {count}")
    path.write_text(source.replace(old, new, 1), encoding="utf-8")

core_config = java / "core/CoreConfigManager.kt"
replace_once(
    core_config,
    """        // Inject or remove traffic statistics configuration based on user preference
        if (MmkvManager.decodeSettingsBool(AppConfig.PREF_SPEED_ENABLED) == true) {
            if (!json.has("stats")) {
                json.add("stats", JsonObject())
            }
            if (!json.has("policy")) {
                val policyObj = JsonObject()
                val systemObj = JsonObject()
                systemObj.addProperty("statsOutboundUplink", true)
                systemObj.addProperty("statsOutboundDownlink", true)
                policyObj.add("system", systemObj)
                json.add("policy", policyObj)
            }
        } else {
            json.remove("stats")
            // Keep user-defined policy levels, only strip the stats-related system block
            json.get("policy")?.takeIf { it.isJsonObject }?.asJsonObject?.let { policy ->
                policy.remove("system")
                if (policy.entrySet().isEmpty()) {
                    json.remove("policy")
                }
            }
        }""",
    """        // Xray traffic counters are required for Moghimi subscription accounting.
        // NotificationManager separately controls whether speed values are shown.
        if (!json.has("stats")) {
            json.add("stats", JsonObject())
        }
        val policyObj = json.get("policy")?.takeIf { it.isJsonObject }?.asJsonObject
            ?: JsonObject().also { json.add("policy", it) }
        val systemObj = policyObj.get("system")?.takeIf { it.isJsonObject }?.asJsonObject
            ?: JsonObject().also { policyObj.add("system", it) }
        systemObj.addProperty("statsOutboundUplink", true)
        systemObj.addProperty("statsOutboundDownlink", true)""",
    "keep custom-profile Xray counters enabled"
)

replace_once(
    core_config,
    """    private fun applySpeedDisabled(v2rayConfig: V2rayConfig) {
        if (MmkvManager.decodeSettingsBool(AppConfig.PREF_SPEED_ENABLED) != true) {
            v2rayConfig.stats = null
            v2rayConfig.policy?.system = null
        }
    }""",
    """    private fun applySpeedDisabled(v2rayConfig: V2rayConfig) {
        // Do not strip stats or policy.system: the Moghimi subscription meter
        // needs reset-on-query Xray counters. Visual speed text remains optional.
    }""",
    "preserve Xray counters in generated profiles"
)

vm = java / "ui/main/MainViewModel.kt"
replace_once(
    vm,
    "import java.util.concurrent.ConcurrentHashMap\n",
    "import java.util.UUID\nimport java.util.concurrent.ConcurrentHashMap\n",
    "ping request UUID import"
)
replace_once(
    vm,
    "    private var bulkTestJob: Job? = null\n",
    "    private var bulkTestJob: Job? = null\n    private var currentPingTimeoutJob: Job? = null\n    private var currentPingRequestId: String? = null\n",
    "single-server ping timeout state"
)
replace_once(
    vm,
    """            is MainServiceEvent.MeasureDelayResult -> {
                if (!uiState.value.isRunning) return
                _uiState.update { it.copy(isTesting = false, status = MainStatus.ConnectionTest(event.result)) }
            }""",
    """            is MainServiceEvent.MeasureDelayResult -> {
                currentPingTimeoutJob?.cancel()
                currentPingTimeoutJob = null
                currentPingRequestId = null
                if (!uiState.value.isRunning) return
                _uiState.update { it.copy(isTesting = false, status = MainStatus.ConnectionTest(event.result)) }
            }""",
    "clear ping timeout after real result"
)
replace_once(
    vm,
    """            is MainServiceEvent.MeasureDelayCancelled -> {
                //if (testRequests.completeCurrent(event.requestId)) resetTestStatus()
            }""",
    """            is MainServiceEvent.MeasureDelayCancelled -> {
                if (event.requestId == currentPingRequestId) {
                    currentPingTimeoutJob?.cancel()
                    currentPingTimeoutJob = null
                    currentPingRequestId = null
                    resetTestStatus()
                }
            }""",
    "handle ping cancellation event"
)
replace_once(
    vm,
    """    fun testCurrentServerRealPing() {
        if (!uiState.value.isRunning) return
        _uiState.update { it.copy(isTesting = true, status = MainStatus.Testing) }
        dataSource.testCurrentServerRealPing("")
    }""",
    """    fun testCurrentServerRealPing() {
        if (!uiState.value.isRunning) return
        currentPingTimeoutJob?.cancel()
        val requestId = UUID.randomUUID().toString()
        currentPingRequestId = requestId
        _uiState.update { it.copy(isTesting = true, status = MainStatus.Testing) }
        currentPingTimeoutJob = viewModelScope.launch {
            delay(15_000L)
            if (currentPingRequestId == requestId && uiState.value.isRunning && uiState.value.isTesting) {
                currentPingRequestId = null
                currentPingTimeoutJob = null
                resetTestStatus()
            }
        }
        dataSource.testCurrentServerRealPing(requestId)
    }""",
    "add single-server ping timeout"
)

print("Moghimi Xray metering and real-ping timeout patches applied.")
PY


# Protect Moghimi-owned cloud profiles from per-server and bulk export/share actions.
python3 - "$PROJECT" <<'PY'
from pathlib import Path
import sys

project = Path(sys.argv[1])
java = project / "app/src/main/java/com/v2ray/ang"

def replace_once(path: Path, old: str, new: str, label: str):
    source = path.read_text(encoding="utf-8")
    count = source.count(old)
    if count != 1:
        raise SystemExit(f"Expected one match for {label} in {path}; found {count}")
    path.write_text(source.replace(old, new, 1), encoding="utf-8")

# The group ID is the ownership boundary: personal/user-imported configs remain exportable.
menu_file = java / "ui/main/MainImportMenu.kt"
replace_once(
    menu_file,
    """internal fun serverMenuActions(
    isComplexProfile: Boolean,
    includeManagementActions: Boolean,
): List<ServerMenuAction> = ServerMenuAction.entries.filter { action ->
    (includeManagementActions || action.isShareAction) && (!isComplexProfile || action.supportsComplexProfiles)
}""",
    """internal fun serverMenuActions(
    isComplexProfile: Boolean,
    includeManagementActions: Boolean,
    includeShareActions: Boolean = true,
): List<ServerMenuAction> = ServerMenuAction.entries.filter { action ->
    val allowedByActionType = if (action.isShareAction) includeShareActions else includeManagementActions
    allowedByActionType && (!isComplexProfile || action.supportsComplexProfiles)
}""",
    "server menu share-action filtering"
)
replace_once(
    menu_file,
    """    more: Boolean,
    onDismiss: () -> Unit,""",
    """    more: Boolean,
    allowShareActions: Boolean = true,
    onDismiss: () -> Unit,""",
    "ShareMethodDialog allowShareActions parameter"
)
replace_once(
    menu_file,
    """        includeManagementActions = more,
    )""",
    """        includeManagementActions = more,
        includeShareActions = allowShareActions,
    )""",
    "filter share methods in dialog"
)

# Pass cloud ownership to each server row. In list mode hide the share shortcut;
# in grid mode keep the More menu for edit/delete, but filter its share actions above.
pager_file = java / "ui/main/MainServerPager.kt"
replace_once(
    pager_file,
    """    val canReorder = groupId.isNotEmpty() && searchQuery.isEmpty()
    val actions = remember(
        onSelectServer,
        onEditServer,
        onShareServer,
        onMoreServer,
        onRemoveServer,
    ) {
        ServerRowActions(
            select = onSelectServer,
            edit = onEditServer,
            share = onShareServer,
            more = onMoreServer,
            remove = onRemoveServer,
        )
    }""",
    """    val canReorder = groupId.isNotEmpty() && searchQuery.isEmpty()
    val allowShareActions = groupId != com.v2ray.ang.MoghimiCloudSync.CLOUD_GROUP_ID
    val actions = remember(
        onSelectServer,
        onEditServer,
        onShareServer,
        onMoreServer,
        onRemoveServer,
        allowShareActions,
    ) {
        ServerRowActions(
            select = onSelectServer,
            edit = onEditServer,
            share = onShareServer,
            more = onMoreServer,
            remove = onRemoveServer,
            allowShareActions = allowShareActions,
        )
    }""",
    "pass cloud ownership to server rows"
)
replace_once(
    pager_file,
    """    val more: (String, ProfileItem) -> Unit,
    val remove: (String, String) -> Unit,
)""",
    """    val more: (String, ProfileItem) -> Unit,
    val remove: (String, String) -> Unit,
    val allowShareActions: Boolean,
)""",
    "store export permission in row actions"
)
replace_once(
    pager_file,
    """            } else {
                IconButton(onClick = { actions.share(row.guid, row.profile) }, Modifier.size(42.dp)) {
                    Icon(
                        painterResource(R.drawable.ic_share_24dp),
                        stringResource(R.string.title_configuration_share),
                        tint = Color(0xFFADB69C),
                        modifier = Modifier.size(19.dp)
                    )
                }
                IconButton(onClick = { actions.edit(row.guid, row.profile) }, Modifier.size(42.dp)) {""",
    """            } else {
                if (actions.allowShareActions) {
                    IconButton(onClick = { actions.share(row.guid, row.profile) }, Modifier.size(42.dp)) {
                        Icon(
                            painterResource(R.drawable.ic_share_24dp),
                            stringResource(R.string.title_configuration_share),
                            tint = Color(0xFFADB69C),
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                IconButton(onClick = { actions.edit(row.guid, row.profile) }, Modifier.size(42.dp)) {""",
    "hide share shortcut for Moghimi server rows"
)

# Preserve the ownership bit while opening the server actions dialog.
screen_file = java / "ui/main/MainScreen.kt"
replace_once(
    screen_file,
    """@Composable
fun MainScreen(""",
    """private data class ServerActionTarget(
    val guid: String,
    val profile: ProfileItem,
    val more: Boolean,
    val allowShareActions: Boolean,
)

@Composable
fun MainScreen(""",
    "server action target model"
)
replace_once(
    screen_file,
    """    var shareTarget by remember { mutableStateOf<Triple<String, ProfileItem, Boolean>?>(null) }""",
    """    var shareTarget by remember { mutableStateOf<ServerActionTarget?>(null) }""",
    "server action state"
)
replace_once(
    screen_file,
    """    if (shareTarget != null) {
        val (guid, profile, more) = shareTarget!!
        ShareMethodDialog(
            guid = guid,
            profile = profile,
            more = more,
            onDismiss = { shareTarget = null },
            onAction = onAction,
            onRemove = removeServer,
        )
    }""",
    """    if (shareTarget != null) {
        val target = shareTarget!!
        ShareMethodDialog(
            guid = target.guid,
            profile = target.profile,
            more = target.more,
            allowShareActions = target.allowShareActions,
            onDismiss = { shareTarget = null },
            onAction = onAction,
            onRemove = removeServer,
        )
    }""",
    "apply ownership filtering to share dialog"
)
replace_once(
    screen_file,
    """                            onShareServer = { guid, profile ->
                                shareTarget = Triple(guid, profile, false)
                            },
                            onMoreServer = { guid, profile ->
                                shareTarget = Triple(guid, profile, true)
                            },""",
    """                            onShareServer = { guid, profile ->
                                shareTarget = ServerActionTarget(
                                    guid, profile, false,
                                    group.id != MoghimiCloudSync.CLOUD_GROUP_ID
                                )
                            },
                            onMoreServer = { guid, profile ->
                                shareTarget = ServerActionTarget(
                                    guid, profile, true,
                                    group.id != MoghimiCloudSync.CLOUD_GROUP_ID
                                )
                            },""",
    "set sharing permission per group"
)

# Defence in depth: reject export events at the Activity layer as well as hiding UI.
activity_file = java / "ui/main/MainActivity.kt"
replace_once(
    activity_file,
    """                    is MainAction.ShareClipboard -> shareToClipboard(action.guid)
                    is MainAction.ShareFullContent -> shareFullContentAsync(action.guid)""",
    """                    is MainAction.ShareQRCode -> {
                        if (!isMoghimiCloudProfile(action.guid)) mainViewModel.onAction(action)
                    }
                    is MainAction.ShareClipboard -> {
                        if (!isMoghimiCloudProfile(action.guid)) shareToClipboard(action.guid)
                    }
                    is MainAction.ShareFullContent -> {
                        if (!isMoghimiCloudProfile(action.guid)) shareFullContentAsync(action.guid)
                    }""",
    "block direct share events for Moghimi profiles"
)
replace_once(
    activity_file,
    """    private fun shareToClipboard(guid: String): Boolean =""",
    """    private fun isMoghimiCloudProfile(guid: String): Boolean =
        MmkvManager.decodeServerConfig(guid)?.subscriptionId == MoghimiCloudSync.CLOUD_GROUP_ID

    private fun shareToClipboard(guid: String): Boolean =""",
    "activity export guard helper"
)

# The global Export All action must skip provider-owned profiles but keep personal profiles.
view_model_file = java / "ui/main/MainViewModel.kt"
replace_once(
    view_model_file,
    """                    val ret = dataSource.shareNonCustomConfigsToClipboard(list)""",
    """                    val personalServerList = list.filter { guid ->
                        val profile = dataSource.decodeServerConfig(guid)
                        profile != null &&
                            profile.subscriptionId != com.v2ray.ang.MoghimiCloudSync.CLOUD_GROUP_ID
                    }
                    val ret = dataSource.shareNonCustomConfigsToClipboard(personalServerList)""",
    "exclude Moghimi group from Export All"
)

print("Moghimi cloud server export/share restrictions applied.")

# Improve upstream-network handover recovery.
core_manager_file = java / "core/CoreServiceManager.kt"
core_manager = core_manager_file.read_text(encoding="utf-8")
old_handover = "onHandover = { reloadCore() },"
new_handover = "onHandover = { reloadCoreWithRetry() },"
if old_handover in core_manager:
    if core_manager.count(old_handover) != 1:
        raise SystemExit("Expected exactly one network handover callback")
    core_manager = core_manager.replace(old_handover, new_handover, 1)
elif new_handover not in core_manager:
    raise SystemExit("Could not locate network handover callback")
handover_retry = """    private fun reloadCoreWithRetry() {
        val service = getService() ?: return
        var failureAlreadyReported = false
        for (attempt in 0 until 3) {
            val coreWasRunning = isRunning()
            val recovered = if (coreWasRunning) {
                reloadCore()
            } else {
                try {
                    isReloading = true
                    // A full restart must emit START_SUCCESS so the UI can recover
                    // if an earlier failed handover already marked it disconnected.
                    launchCore(service, currentVpnInterface, isReload = false)
                    true
                } catch (error: Exception) {
                    LogUtil.e(
                        AppConfig.TAG,
                        "StartCore-Manager: Failed to restart core after network loss",
                        error
                    )
                    false
                } finally {
                    isReloading = false
                }
            }
            if (recovered) return
            if (coreWasRunning) failureAlreadyReported = true
            LogUtil.w(
                AppConfig.TAG,
                "StartCore-Manager: Network recovery attempt ${attempt + 1} failed"
            )
            if (attempt < 2) {
                try {
                    Thread.sleep(1_000L * (attempt + 1))
                } catch (interrupted: InterruptedException) {
                    Thread.currentThread().interrupt()
                    return
                }
            }
        }
        if (!failureAlreadyReported && !isRunning()) {
            MessageHelper.sendMsg2UI(
                service,
                AppConfig.MSG_STATE_START_FAILURE,
                "بازیابی اتصال پس از تغییر شبکه انجام نشد؛ دوباره اتصال را بزنید."
            )
        }
        LogUtil.e(AppConfig.TAG, "StartCore-Manager: Network recovery failed after retries")
    }

"""
marker = "    private fun reloadCore(): Boolean {"
if "private fun reloadCoreWithRetry()" not in core_manager:
    if core_manager.count(marker) != 1:
        raise SystemExit("Could not locate CoreServiceManager reloadCore insertion point")
    core_manager = core_manager.replace(marker, handover_retry + marker, 1)
core_manager_file.write_text(core_manager, encoding="utf-8")


network_monitor_file = java / "service/NetworkMonitor.kt"
replace_once(
    network_monitor_file,
    """    private var upstream: Network? = null
    private var handoverJob: Job? = null""",
    """    private var upstream: Network? = null
    private var awaitingReconnect = false
    private var handoverJob: Job? = null""",
    "track complete network loss"
)
replace_once(
    network_monitor_file,
    """        override fun onAvailable(network: Network) {
            val previous = upstream
            upstream = network
            onUnderlyingNetworksChanged(arrayOf(network))
            if (previous != null && previous != network) {
                scheduleHandover(network)
            }
        }""",
    """        override fun onAvailable(network: Network) {
            val previous = upstream
            val recoveredAfterLoss = awaitingReconnect
            upstream = network
            awaitingReconnect = false
            onUnderlyingNetworksChanged(arrayOf(network))
            if (recoveredAfterLoss || (previous != null && previous != network)) {
                scheduleHandover(network)
            }
        }""",
    "reconnect on same network handle"
)
replace_once(
    network_monitor_file,
    """        override fun onLost(network: Network) {
            onUnderlyingNetworksChanged(null)
        }""",
    """        override fun onLost(network: Network) {
            if (network == upstream) {
                upstream = null
                awaitingReconnect = true
                onUnderlyingNetworksChanged(null)
            }
        }""",
    "track lost current upstream"
)
replace_once(
    network_monitor_file,
    """        upstream = null
        if (!registered) return""",
    """        upstream = null
        awaitingReconnect = false
        if (!registered) return""",
    "reset reconnect state on unregister"
)



# Apply the Moghimi Studio design system to every Compose Activity, including
# subscription, routing, app-proxy, server-editor and advanced-settings screens.
theme_file = java / "ui/compose/Theme.kt"
app = project / "app"
theme = theme_file.read_text(encoding="utf-8")
studio_dark = """private val DarkColor = darkColorScheme(
    primary = Color(0xFFB7A2FF),
    onPrimary = Color(0xFF171322),
    primaryContainer = Color(0xFF302B49),
    onPrimaryContainer = Color(0xFFF3F1FA),
    secondary = Color(0xFF8FD3F4),
    onSecondary = Color(0xFF10202A),
    secondaryContainer = Color(0xFF213B50),
    onSecondaryContainer = Color(0xFFD8F1FF),
    tertiary = Color(0xFF83DDBB),
    onTertiary = Color(0xFF0B251D),
    tertiaryContainer = Color(0xFF1E493B),
    onTertiaryContainer = Color(0xFFD0F8E8),
    error = Color(0xFFFF817F),
    errorContainer = Color(0xFF4A232B),
    onError = Color(0xFF321014),
    onErrorContainer = Color(0xFFFFE1E0),
    background = Color(0xFF0B0C13),
    onBackground = Color(0xFFF3F1FA),
    surface = Color(0xFF151827),
    onSurface = Color(0xFFF3F1FA),
    surfaceVariant = Color(0xFF202438),
    onSurfaceVariant = Color(0xFFB5B4C6),
    outline = Color(0xFF777B94),
    outlineVariant = Color(0xFF343A55),
    inverseSurface = Color(0xFFF3F1FA),
    inverseOnSurface = Color(0xFF151827),
    inversePrimary = Color(0xFF62509A),
    scrim = Color(0xFF000000),
    surfaceTint = Color(0xFFB7A2FF),
    surfaceContainerLowest = Color(0xFF090A10),
    surfaceContainerLow = Color(0xFF10121D),
    surfaceContainer = Color(0xFF151827),
    surfaceContainerHigh = Color(0xFF1D2133),
    surfaceContainerHighest = Color(0xFF252A3D),
)"""
import re
theme, dark_count = re.subn(
    r"private val DarkColor = darkColorScheme\([\s\S]*?\n\)",
    lambda _: studio_dark,
    theme,
    count=1
)
if dark_count != 1:
    raise SystemExit("Could not replace the global dark Material color scheme")
theme, default_count = re.subn(
    r"darkTheme: Boolean = resolveDarkTheme\(\)",
    "darkTheme: Boolean = true",
    theme,
    count=1
)
if default_count != 1:
    raise SystemExit("Could not set the Studio dark appearance as the default")
theme, scheme_count = re.subn(
    r"    val colorScheme = when \{[\s\S]*?\n    \}\n    val snackbarController",
    "    val colorScheme = DarkColor\\n    val snackbarController",
    theme,
    count=1
)
if scheme_count != 1:
    raise SystemExit("Could not lock the app-wide Material palette to Studio colors")
theme = theme.replace(
    "isAppearanceLightStatusBars = !darkTheme",
    "isAppearanceLightStatusBars = false"
).replace(
    "isAppearanceLightNavigationBars = !darkTheme",
    "isAppearanceLightNavigationBars = false"
)
theme_file.write_text(theme, encoding="utf-8")

# Match native Activity transition/window surfaces with the Compose palette.
for theme_path in (
    app / "src/main/res/values/themes.xml",
    app / "src/main/res/values-night/themes.xml",
):
    if not theme_path.exists():
        continue
    native_theme = theme_path.read_text(encoding="utf-8")
    native_theme = native_theme.replace("#FFFFFFFF", "#FF0B0C13")
    native_theme = native_theme.replace("#FF1C1B1F", "#FF0B0C13")
    theme_path.write_text(native_theme, encoding="utf-8")

print("Moghimi Studio global Material palette applied to all Compose screens.")



# Turn the shared page header and preference rows into the Studio component language.
components_file = java / "ui/compose/Components.kt"
components = components_file.read_text(encoding="utf-8")
components = components.replace(
    "import androidx.compose.foundation.clickable\n",
    "import androidx.compose.foundation.clickable\nimport androidx.compose.foundation.layout.Arrangement\n",
    1
)
old_header_title = """            title = {
                if (isSearchActive) {
                    SearchInputField(
                        query = searchQuery,
                        onQueryChange = onSearchQueryChange,
                        placeholder = searchPlaceholder
                    )
                } else {
                    Text(text = title)
                }
            },"""
new_header_title = """            title = {
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = "MOGHIMI / STUDIO",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        letterSpacing = 1.15.sp
                    )
                    if (isSearchActive) {
                        SearchInputField(
                            query = searchQuery,
                            onQueryChange = onSearchQueryChange,
                            placeholder = searchPlaceholder
                        )
                    } else {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            },"""
if components.count(old_header_title) != 1:
    raise SystemExit("Could not locate shared AppTopBar title slot")
components = components.replace(old_header_title, new_header_title, 1)
components_file.write_text(components, encoding="utf-8")

settings_item_file = java / "ui/compose/SettingsItem.kt"
settings_items = settings_item_file.read_text(encoding="utf-8")
settings_items = settings_items.replace(
    "import androidx.compose.foundation.clickable\n",
    "import androidx.compose.foundation.clickable\nimport androidx.compose.foundation.background\nimport androidx.compose.foundation.shape.RoundedCornerShape\n",
    1
)
settings_items = settings_items.replace(
    "import androidx.compose.ui.draw.rotate\n",
    "import androidx.compose.ui.draw.rotate\nimport androidx.compose.ui.draw.clip\n",
    1
)
old_row_modifier = """        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(enabled = enabled, onClick = onClick) else Modifier)
            .padding(16.dp),"""
new_row_modifier = """        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 3.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .then(if (onClick != null) Modifier.clickable(enabled = enabled, onClick = onClick) else Modifier)
            .padding(horizontal = 15.dp, vertical = 13.dp),"""
if settings_items.count(old_row_modifier) != 1:
    raise SystemExit("Could not locate shared settings item row")
settings_items = settings_items.replace(old_row_modifier, new_row_modifier, 1)
settings_item_file.write_text(settings_items, encoding="utf-8")

# Replace inherited signal colors as well as surfaces; no upstream orange/grey accents remain.
theme = theme.replace("Color(0xFF009966)", "Color(0xFF83DDBB)")
theme = theme.replace("Color(0xFFFF0099)", "Color(0xFFFF817F)")
theme = theme.replace("Color(0xFFf97910)", "Color(0xFFB7A2FF)")
theme = theme.replace("Color(0xFF9C9C9C)", "Color(0xFF777B94)")
theme = theme.replace("Color(0xFF646464)", "Color(0xFF454A62)")
theme = theme.replace("Color(0xFF424242)", "Color(0xFF343A55)")
theme_file.write_text(theme, encoding="utf-8")

print("Shared Studio header, preference rows and semantic colors applied.")


PY

echo "Prepared branded Android source under $PROJECT"
