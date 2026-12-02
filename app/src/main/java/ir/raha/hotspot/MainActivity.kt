package ir.raha.hotspot
import android.os.Bundle
import android.content.Intent
import android.net.VpnService
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.border
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
class MainActivity : ComponentActivity() {
 private var pending: Intent? = null
 private var activityResumed by mutableStateOf(false)
 override fun onResume(){super.onResume();activityResumed=true}
 override fun onPause(){activityResumed=false;super.onPause()}
 private val backupSettings = registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
 if(uri!=null) runCatching {
 val prefs=getSharedPreferences("appearance",MODE_PRIVATE)
 val json=org.json.JSONObject()
 prefs.all.forEach { (key,value) -> if(value is Set<*>) json.put(key,org.json.JSONArray(value.toList())) else json.put(key,value) }
 val output=contentResolver.openOutputStream(uri) ?: error("Cannot open backup")
 output.bufferedWriter().use { it.write(json.toString()) }
 }.onFailure { android.widget.Toast.makeText(this,"Backup failed / خطای پشتیبان‌گیری",android.widget.Toast.LENGTH_LONG).show() }
 }
 private val restoreSettings = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
 if(uri!=null && FirewallService.state!="active" && FirewallService.state!="starting") runCatching {
 val input=contentResolver.openInputStream(uri) ?: error("Cannot open backup")
 val data=input.use { stream -> val out=java.io.ByteArrayOutputStream(); val buffer=ByteArray(4096); while(true){val n=stream.read(buffer);if(n<0)break;require(out.size()+n<=262144);out.write(buffer,0,n)};out.toByteArray() }
 val json=org.json.JSONObject(String(data,Charsets.UTF_8))
 val prefs=getSharedPreferences("appearance",MODE_PRIVATE)
 val edit=prefs.edit()
 val modes= listOf("mode")+ (1..3).map{"profileMode"+it}
 val packages=listOf("selected")+(1..3).map{"profileApps"+it}
 val durations=listOf("minutes")+(1..3).map{"profileMinutes"+it}
 modes.forEach { key -> if(json.has(key)) edit.putString(key,Mode.valueOf(json.getString(key)).name) }
 packages.forEach { key -> if(json.has(key)){val a=json.getJSONArray(key);require(a.length()<=10000);edit.putStringSet(key,(0 until a.length()).map{a.getString(it)}.toSet())} }
 durations.forEach { key -> if(json.has(key)) edit.putInt(key,json.getInt(key).coerceIn(0,1440)) }
 if(json.has("language")) edit.putString("language",json.getString("language").also{require(it in listOf("system","fa","en"))})
 if(json.has("theme")) edit.putString("theme",json.getString("theme").also{require(it in listOf("system","light","dark"))})
 edit.putBoolean("autoStartHotspot",false).putBoolean("autoStopHotspot",false)
 check(edit.commit());recreate()
 }.onFailure { android.widget.Toast.makeText(this,"Restore failed / خطای بازیابی",android.widget.Toast.LENGTH_LONG).show() }
 }
 private val exportHistory = registerForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
 if(uri!=null) runCatching { contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { out ->
 out.appendLine("end_epoch_ms,duration_ms,packets,bytes,mode")
 getSharedPreferences("history",MODE_PRIVATE).getString("sessions","").orEmpty().lineSequence().filter { it.split('|').size==5 }.forEach { out.appendLine(it.replace('|',',')) }
 } }.onFailure { android.widget.Toast.makeText(this,"CSV export failed",android.widget.Toast.LENGTH_LONG).show() }
 }
 private val consent = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
 if(result.resultCode == RESULT_OK) pending?.let { startForegroundService(it) }; pending=null
 }
 override fun onCreate(savedInstanceState: Bundle?) {
 super.onCreate(savedInstanceState)
 val prefs=getSharedPreferences("appearance", MODE_PRIVATE)
 val apps=packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0).map { it.activityInfo.packageName to it.loadLabel(packageManager).toString() }.distinctBy { it.first }.sortedBy { it.second.lowercase() }
 setContent {
 var language by remember { mutableStateOf(prefs.getString("language","system") ?: "system") }
 var theme by remember { mutableStateOf(prefs.getString("theme","system") ?: "system") }
 val fa=language=="fa" || (language=="system" && resources.configuration.locales[0].language=="fa")
 fun tr(en:String, persian:String)=if(fa) persian else en
 val dark=theme=="dark" || (theme=="system" && isSystemInDarkTheme())
 val family = androidx.compose.ui.text.font.FontFamily(androidx.compose.ui.text.font.Font(R.font.vazirmatn_regular), androidx.compose.ui.text.font.Font(R.font.vazirmatn_bold, androidx.compose.ui.text.font.FontWeight.Bold))
val defaults = Typography()
val typography = defaults.copy(displayLarge=defaults.displayLarge.copy(fontFamily=family),displayMedium=defaults.displayMedium.copy(fontFamily=family),displaySmall=defaults.displaySmall.copy(fontFamily=family),headlineLarge=defaults.headlineLarge.copy(fontFamily=family),headlineMedium=defaults.headlineMedium.copy(fontFamily=family),headlineSmall=defaults.headlineSmall.copy(fontFamily=family),titleLarge=defaults.titleLarge.copy(fontFamily=family),titleMedium=defaults.titleMedium.copy(fontFamily=family),titleSmall=defaults.titleSmall.copy(fontFamily=family),bodyLarge=defaults.bodyLarge.copy(fontFamily=family),bodyMedium=defaults.bodyMedium.copy(fontFamily=family),bodySmall=defaults.bodySmall.copy(fontFamily=family),labelLarge=defaults.labelLarge.copy(fontFamily=family),labelMedium=defaults.labelMedium.copy(fontFamily=family),labelSmall=defaults.labelSmall.copy(fontFamily=family))

 val colors=if(dark) darkColorScheme(primary=Color(0xFF67D9D0),secondary=Color(0xFF9CBFE8)) else lightColorScheme(primary=Color(0xFF006B68),secondary=Color(0xFF234D78),background=Color(0xFFF3F7FA))
 CompositionLocalProvider(LocalLayoutDirection provides if(fa) LayoutDirection.Rtl else LayoutDirection.Ltr) {
 MaterialTheme(colorScheme=colors,typography=typography) {
 var tab by remember { mutableIntStateOf(0) }
 var mode by remember { mutableStateOf(runCatching { Mode.valueOf(prefs.getString("mode","ALL") ?: "ALL") }.getOrDefault(Mode.ALL)) }
 var selected by remember { mutableStateOf(prefs.getStringSet("selected",emptySet())?.toSet() ?: emptySet()) }
 var minutes by remember { mutableIntStateOf(prefs.getInt("minutes",0)) }
 var state by remember { mutableStateOf(FirewallService.state) }
 var bytes by remember { mutableLongStateOf(0) }
 var history by remember { mutableStateOf("") }
 var mobile by remember { mutableStateOf(MobileCounters.read()) }
 var hotspot by remember { mutableStateOf("unknown") }
 var autoStop by remember { mutableStateOf(prefs.getBoolean("autoStopHotspot",false)) }
 var autoStart by remember { mutableStateOf(prefs.getBoolean("autoStartHotspot",false)) }
 var remaining by remember { mutableLongStateOf(0) }
 var query by remember { mutableStateOf("") }
 var profile by remember { mutableIntStateOf(1) }
 var sortByPackage by remember { mutableStateOf(false) }
 var packets by remember { mutableLongStateOf(0) }
 val active=state=="active"
 val busy=active || state=="starting"
 fun toggle(on:Boolean){if(!on){stopService(Intent(this@MainActivity,FirewallService::class.java))}else{pending=Intent(this@MainActivity,FirewallService::class.java).setAction(FirewallService.START).putExtra("autoStopHotspot",autoStop).putExtra("minutes",minutes).putExtra("mode",mode.name).putStringArrayListExtra("packages",ArrayList(selected));val request=VpnService.prepare(this@MainActivity);if(request!=null)consent.launch(request)else{pending?.let{startForegroundService(it)};pending=null}}}
 LaunchedEffect(mode,selected,minutes){prefs.edit().putString("mode",mode.name).putStringSet("selected",selected).putInt("minutes",minutes).apply()}
 LaunchedEffect(hotspot,activityResumed){if(activityResumed && hotspot=="active" && autoStart && FirewallService.state=="idle" && VpnService.prepare(this@MainActivity)==null && (mode!=Mode.BLOCK || selected.isNotEmpty())) toggle(true)}
 fun modeName(m:Mode)=when(m){Mode.ALL->tr("Block all","مسدودسازی همه");Mode.ALLOW->tr("Allow selected","فهرست سفید");Mode.BLOCK->tr("Block selected","فهرست سیاه")}
 DisposableEffect(Unit){val monitor=HotspotMonitor(this@MainActivity){hotspot=it};monitor.start();onDispose{monitor.close()}}
 LaunchedEffect(activityResumed){while(activityResumed){state=FirewallService.state;bytes=FirewallService.bytes.get();packets=FirewallService.packets.get();remaining=FirewallService.remainingSeconds();history=getSharedPreferences("history",MODE_PRIVATE).getString("sessions","") ?: "";mobile=MobileCounters.read();delay(3000)}}
 Scaffold(bottomBar={NavigationBar { listOf(tr("Home","خانه"),tr("Apps","برنامه‌ها"),tr("Stats","آمار"),tr("Settings","تنظیمات")).forEachIndexed { i,label -> NavigationBarItem(selected=tab==i,onClick={tab=i},icon={Text(listOf("⌂","▦","▥","⚙")[i],style=MaterialTheme.typography.titleLarge)},label={Text(label)}) } }}) { padding ->
 LazyColumn(Modifier.fillMaxSize().padding(padding).padding(horizontal=20.dp),verticalArrangement=Arrangement.spacedBy(12.dp),contentPadding=PaddingValues(vertical=16.dp)){
 item { Text(tr("Raha Hotspot","رها هات‌اسپات"),style=MaterialTheme.typography.headlineMedium) }
 when(tab){
 0->{
 item { Button(onClick={toggle(!active)},enabled=state!="starting" && (active || mode!=Mode.BLOCK || selected.isNotEmpty()),modifier=Modifier.fillMaxWidth().height(64.dp)){Text(if(active) tr("Stop protection","خاموش کردن محافظت") else tr("Start protection","روشن کردن محافظت"),style=MaterialTheme.typography.titleLarge)} }
 item { Box(Modifier.fillMaxWidth(),contentAlignment=Alignment.Center){Column(Modifier.size(210.dp).border(5.dp,if(hotspot=="active") Color(0xFF16A36A) else MaterialTheme.colorScheme.outline,CircleShape),verticalArrangement=Arrangement.Center,horizontalAlignment=Alignment.CenterHorizontally){Text("◉",style=MaterialTheme.typography.displayMedium);Text(when(hotspot){"active"->tr("Hotspot active","هات‌اسپات فعال");"inactive"->tr("Hotspot inactive","هات‌اسپات غیرفعال");else->tr("Hotspot unknown","وضعیت نامشخص")})}} }
 item { Card(Modifier.fillMaxWidth()){Column(Modifier.padding(16.dp)){Row(verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text(tr("Internet control","کنترل اینترنت"),style=MaterialTheme.typography.titleMedium);Text(when(state){"active"->tr("Blocking active","محافظت فعال");"starting"->tr("Starting","در حال اتصال");"error","revoked"->tr("VPN stopped or failed","خطا یا توقف VPN");else->tr("Inactive","غیرفعال")})};Switch(checked=active,enabled=state!="starting" && (active || mode!=Mode.BLOCK || selected.isNotEmpty()),onCheckedChange={on->toggle(on)})};Text(modeName(mode));if(active && remaining>0) Text(tr("Remaining seconds: ","ثانیه باقی‌مانده: ")+remaining);Text(tr("Dropped bytes: ","بایت مسدودشده: ")+bytes);Text(tr("Dropped packets: ","بسته‌های مسدودشده: ")+packets)}} }
 item { OutlinedButton(onClick={startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS))},modifier=Modifier.fillMaxWidth()){Text(tr("Wireless settings","تنظیمات شبکه"))} }
 if(state=="error" || state=="revoked") item { Card(Modifier.fillMaxWidth(),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.errorContainer)){Text(tr("Protection stopped. Local internet may be available again.","محافظت متوقف شده است. اینترنت گوشی ممکن است دوباره برقرار باشد."),modifier=Modifier.padding(16.dp))} }
 item { Text(tr("Experimental: hotspot compatibility is unverified. Internet may return if VPN stops. Another VPN may disconnect.","آزمایشی: سازگاری هات‌اسپات تأیید نشده است. با توقف VPN اینترنت ممکن است برقرار شود و VPN دیگر قطع شود."),style=MaterialTheme.typography.bodySmall) }
 }
 1->{item{Text(tr("Firewall mode","حالت فایروال"),style=MaterialTheme.typography.titleLarge);Mode.entries.forEach{m->Row(verticalAlignment=Alignment.CenterVertically){RadioButton(mode==m,{mode=m;selected=emptySet()},enabled=!busy);Text(modeName(m))}}}
 if(mode!=Mode.ALL){item{OutlinedTextField(query,{query=it},modifier=Modifier.fillMaxWidth(),label={Text(tr("Search apps","جستجوی برنامه‌ها"))})};item { Row(verticalAlignment=Alignment.CenterVertically){Checkbox(sortByPackage,{sortByPackage=it});Text(tr("Sort by package","مرتب‌سازی براساس بسته"))}; Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){OutlinedButton(enabled=!busy,onClick={selected=selected+apps.filter{it.first.contains(query,true)||it.second.contains(query,true)}.map{it.first}}){Text(tr("Select results","انتخاب نتایج"))};OutlinedButton(enabled=!busy,onClick={selected=emptySet()}){Text(tr("Clear selection","لغو انتخاب"))}} };items(apps.filter{it.first.contains(query,true)||it.second.contains(query,true)}.let{if(sortByPackage)it.sortedBy{a->a.first}else it},key={it.first}){(pkg,label)->Row(verticalAlignment=Alignment.CenterVertically){Checkbox(pkg in selected,{checked->selected=if(checked)selected+pkg else selected-pkg},enabled=!busy);Column{Text(label);Text(pkg,style=MaterialTheme.typography.bodySmall)}}}}}
 2->{item{Card(Modifier.fillMaxWidth()){Column(Modifier.padding(16.dp)){Text(tr("Mobile totals since boot (not per client)","مجموع اینترنت موبایل از زمان روشن شدن (نه به تفکیک دستگاه)"));Text(mobile?.let{"RX ${it.first} B / TX ${it.second} B"}?:tr("Unavailable","در دسترس نیست"));Text(tr("Dropped bytes: ","بایت مسدودشده: ")+bytes)}}}
 item { Card(Modifier.fillMaxWidth()){Column(Modifier.padding(16.dp)){Text(tr("Recorded blocked traffic","ترافیک مسدودشده ثبت‌شده"));listOf(1,7,30).forEach{days->val cutoff=System.currentTimeMillis()-days*86400000L;val total=history.lineSequence().map{it.split('|')}.filter{it.size==5 && (it[0].toLongOrNull()?:0)>=cutoff}.sumOf{it[3].toLongOrNull()?:0};Text("$days "+tr("days: ","روز: ")+total+" B");val max=history.lineSequence().map{it.split('|')}.filter{it.size==5}.sumOf{it[3].toLongOrNull()?:0};LinearProgressIndicator(progress={if(max>0)(total.toDouble()/max).toFloat().coerceIn(0f,1f) else 0f},modifier=Modifier.fillMaxWidth())};Text(tr("Completed sessions only; up to 50 records","فقط نشست‌های پایان‌یافته؛ حداکثر ۵۰ رکورد"),style=MaterialTheme.typography.bodySmall);OutlinedButton(onClick={exportHistory.launch("raha-hotspot-history.csv")}){Text(tr("Export CSV","خروجی CSV"))}}} }
 item{Text(tr("Recent sessions","نشست‌های اخیر"));OutlinedButton(onClick={getSharedPreferences("history",MODE_PRIVATE).edit().clear().apply();history=""}){Text(tr("Clear history","پاک کردن تاریخچه"))}}
 items(history.lines().filter{it.isNotBlank()}){line->val f=line.split('|');if(f.size==5)Card(Modifier.fillMaxWidth()){Column(Modifier.padding(12.dp)){Text(java.text.DateFormat.getDateTimeInstance().format(java.util.Date(f[0].toLongOrNull()?:0)));Text("${f[1].toLongOrNull()?.div(1000)} "+tr("seconds","ثانیه")+" · ${f[3]} B");Text(runCatching{modeName(Mode.valueOf(f[4]))}.getOrDefault(f[4]))}}}}
 3->{item{Text(tr("Language","زبان"));listOf("system" to tr("Device language","زبان دستگاه"),"fa" to "فارسی","en" to "English").forEach{(v,l)->Row(verticalAlignment=Alignment.CenterVertically){RadioButton(language==v,{language=v;prefs.edit().putString("language",v).apply()});Text(l)}}}
 item{Text(tr("Appearance","ظاهر"));listOf("system" to tr("System","سیستم"),"light" to tr("Light","روشن"),"dark" to tr("Dark","تاریک")).forEach{(v,l)->Row(verticalAlignment=Alignment.CenterVertically){RadioButton(theme==v,{theme=v;prefs.edit().putString("theme",v).apply()});Text(l)}}}
 item { Text(tr("Protection profiles","پروفایل‌های محافظت"));Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){(1..3).forEach{n->FilterChip(profile==n,{profile=n},label={Text(n.toString())})}};Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){OutlinedButton(enabled=!busy,onClick={prefs.edit().putString("profileMode"+profile,mode.name).putStringSet("profileApps"+profile,selected).putInt("profileMinutes"+profile,minutes).apply()}){Text(tr("Save profile","ذخیره پروفایل"))};OutlinedButton(enabled=!busy,onClick={mode=runCatching{Mode.valueOf(prefs.getString("profileMode"+profile,"ALL")?:"ALL")}.getOrDefault(Mode.ALL);selected=prefs.getStringSet("profileApps"+profile,emptySet())?.toSet()?:emptySet();minutes=prefs.getInt("profileMinutes"+profile,0)}){Text(tr("Load profile","بارگذاری پروفایل"))}} }
 item{Text(tr("Auto stop (minutes)","توقف خودکار (دقیقه)"));listOf(0,15,30,60,120,480).chunked(3).forEach{group->Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){group.forEach{n->FilterChip(minutes==n,{minutes=n},label={Text(if(n==0)tr("Unlimited","نامحدود") else n.toString())},enabled=!busy)}}}}
 item{Text(tr("Hotspot automation (Android 16+)","خودکارسازی هات‌اسپات (اندروید ۱۶ به بالا)"));Row(verticalAlignment=Alignment.CenterVertically){Switch(autoStart,{autoStart=it;prefs.edit().putBoolean("autoStartHotspot",it).apply()},enabled=android.os.Build.VERSION.SDK_INT>=36);Text(tr("Start when hotspot detected while app is open","شروع هنگام تشخیص هات‌اسپات در برنامه باز"))};Row(verticalAlignment=Alignment.CenterVertically){Switch(autoStop,{autoStop=it;prefs.edit().putBoolean("autoStopHotspot",it).apply()},enabled=android.os.Build.VERSION.SDK_INT>=36 && !busy);Text(tr("Stop when hotspot turns off","توقف هنگام خاموش شدن هات‌اسپات"))}}
 item{Card(Modifier.fillMaxWidth()){Column(Modifier.padding(16.dp)){Text(tr("Diagnostics","عیب‌یابی"),style=MaterialTheme.typography.titleMedium);Text("Android API: "+android.os.Build.VERSION.SDK_INT);Text("VPN: "+state);Text(tr("Last failure: ","آخرین خطا: ")+getSharedPreferences("diagnostics",MODE_PRIVATE).getString("lastFailure","—"));Text("Hotspot: "+hotspot);Text(tr("VPN permission: ","مجوز VPN: ")+(if(VpnService.prepare(this@MainActivity)==null)tr("Granted","داده شده") else tr("Required","نیازمند مجوز")));Text(tr("Leak and tethering tests require a real device","آزمون نشت و اشتراک اینترنت نیازمند دستگاه واقعی است"))}}}
 item{Text(tr("Settings backup","پشتیبان تنظیمات"));OutlinedButton(onClick={backupSettings.launch("raha-hotspot-settings.json")}){Text(tr("Export settings","پشتیبان‌گیری"))};OutlinedButton(enabled=!busy,onClick={restoreSettings.launch(arrayOf("application/json"))}){Text(tr("Restore settings","بازیابی تنظیمات"))};Text(tr("Restoring disables automation for safety.","بازیابی برای ایمنی خودکارسازی را غیرفعال می‌کند."))}
 item{Card(Modifier.fillMaxWidth()){Column(Modifier.padding(16.dp)){Text(tr("Recovery and battery","بازیابی و باتری"),style=MaterialTheme.typography.titleMedium);Text(tr("If protection stops, restart it manually. Automatic restart after VPN revocation is unsafe.","اگر محافظت متوقف شد، آن را دستی روشن کنید. شروع خودکار پس از لغو مجوز VPN ایمن نیست."));OutlinedButton(onClick={startActivity(Intent(Settings.ACTION_VPN_SETTINGS))}){Text(tr("VPN settings","تنظیمات VPN"))};OutlinedButton(onClick={startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.parse("package:"+packageName)))}){Text(tr("App and battery settings","تنظیمات برنامه و باتری"))}}}}
 item{Text("1.0.0 RC13")}}
 }
 }
 }
 }
 }
 }
 }
}
