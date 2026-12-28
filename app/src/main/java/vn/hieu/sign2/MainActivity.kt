package vn.hieu.sign2

import android.Manifest
import android.app.AlertDialog
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.SystemClock
import android.view.Gravity
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity(), LocationListener {
    private lateinit var db: SignDb
    private lateinit var lm: LocationManager
    private lateinit var gps: TextView
    private lateinit var speedView: TextView
    private lateinit var nearby: TextView
    private lateinit var signs: LinearLayout
    private lateinit var events: LinearLayout
    private var fix: Location? = null
    private var recording = false
    private var lastSave = 0L
    private val alerted = mutableSetOf<Long>()
    private val rc = 4102
    private fun dp(n:Int)=(n*resources.displayMetrics.density).toInt()
    private fun txt(s:String,n:Float,color:Int)=TextView(this).apply { text=s;textSize=n;setTextColor(color);setPadding(0,dp(5),0,dp(5)) }
    private fun btn(s:String, f:()->Unit)=Button(this).apply { text=s;isAllCaps=false;setOnClickListener{f()} }
    private fun panel()=LinearLayout(this).apply { orientation=1;setPadding(dp(14),dp(12),dp(14),dp(12));setBackgroundColor(0xFF252B33.toInt());layoutParams=LinearLayout.LayoutParams(-1,-2).apply{topMargin=dp(12)} }

    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        db=SignDb(this);lm=getSystemService(Context.LOCATION_SERVICE) as LocationManager
        androidx.core.view.WindowCompat.setDecorFitsSystemWindows(window,true)
        window.statusBarColor=0xFF17191D.toInt();window.navigationBarColor=0xFF101114.toInt()
        val root=LinearLayout(this).apply{orientation=1;setBackgroundColor(0xFF17191D.toInt())}
        val scroll=ScrollView(this)
        val body=LinearLayout(this).apply{orientation=1;setPadding(dp(16),dp(16),dp(16),dp(28))}
        body.addView(TextView(this).apply{text="HieuSign2";textSize=28f;setTextColor(-1);setTypeface(null,1)})
        body.addView(txt("TRỢ LÝ BIỂN BÁO • TỐC ĐỘ • HÀNH TRÌNH",12f,0xFF9EABB9.toInt()))
        val speed=panel()
        gps=txt("Đang chờ tín hiệu GPS…",14f,0xFFB8C5D3.toInt())
        speedView=txt("--",60f,-1).apply{gravity=Gravity.CENTER}
        speed.addView(gps);speed.addView(speedView);speed.addView(txt("km/h • TỐC ĐỘ GPS",12f,0xFF80CBC4.toInt()).apply{gravity=Gravity.CENTER})
        body.addView(speed)
        val alert=panel();alert.addView(txt("BIỂN BÁO / HẠN CHẾ GẦN VỊ TRÍ",13f,0xFF80CBC4.toInt()))
        nearby=txt("Chưa có dữ liệu biển báo có tọa độ.",16f,-1);alert.addView(nearby);body.addView(alert)
        val rec=LinearLayout(this)
        rec.addView(btn("● BẮT ĐẦU GHI"){recording=true;lastSave=0L;toast("Bắt đầu ghi hành trình")},LinearLayout.LayoutParams(0,dp(52),1f))
        rec.addView(btn("■ DỪNG GHI"){recording=false;toast("Đã dừng ghi")},LinearLayout.LayoutParams(0,dp(52),1f));body.addView(rec)
        val actions=LinearLayout(this)
        actions.addView(btn("＋ THÊM BIỂN BÁO"){addSign()},LinearLayout.LayoutParams(0,dp(50),1f))
        actions.addView(btn("LÀM MỚI GPS"){if(permission())startGps()else askGps()},LinearLayout.LayoutParams(0,dp(50),1f));body.addView(actions)
        body.addView(txt("BIỂN BÁO ĐÃ LƯU",14f,0xFF80CBC4.toInt()))
        signs=LinearLayout(this).apply{orientation=1};body.addView(signs)
        body.addView(txt("NHẬT KÝ HÀNH TRÌNH / CẢNH BÁO",14f,0xFF80CBC4.toInt()))
        events=LinearLayout(this).apply{orientation=1};body.addView(events)
        body.addView(btn("CÀI ĐẶT GIAO DIỆN"){settings()})
        body.addView(txt("Lưu ý: hiện cảnh báo theo biển báo người dùng tự nhập có tọa độ GPS; chưa có dữ liệu biển báo toàn quốc đã kiểm chứng.",12f,0xFFFFCC80.toInt()))
        scroll.addView(body);root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f));setContentView(root)
        refreshSigns();refreshEvents()
        if(permission())startGps()else askGps()
    }
    private fun toast(s:String)=Toast.makeText(this,s,Toast.LENGTH_SHORT).show()
    private fun permission()=ActivityCompat.checkSelfPermission(this,Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED||ActivityCompat.checkSelfPermission(this,Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED
    private fun askGps(){ActivityCompat.requestPermissions(this,arrayOf(Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION),rc)}
    @Suppress("MissingPermission")
    private fun startGps(){
        if(!permission())return
        try{
            if(lm.isProviderEnabled(LocationManager.GPS_PROVIDER)){lm.requestLocationUpdates(LocationManager.GPS_PROVIDER,1000L,2f,this);lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)?.let{onLocationChanged(it)}}
            else gps.text="GPS đang tắt. Hãy bật Định vị trên điện thoại."
        }catch(_:SecurityException){gps.text="Chưa được cấp quyền vị trí."}
    }
    override fun onLocationChanged(location:Location){
        fix=location
        val kmh=if(location.hasSpeed())location.speed*3.6f else 0f
        gps.text="GPS %.5f, %.5f • sai số ±%.0f m".format(Locale.US,location.latitude,location.longitude,location.accuracy)
        speedView.text="%.0f".format(Locale.getDefault(),kmh)
        val found=db.all().mapNotNull{s->if(s.latitude==null||s.longitude==null)null else{val target=Location("sign").apply{latitude=s.latitude;longitude=s.longitude};s to location.distanceTo(target)}}.filter{it.second<=it.first.radius}.sortedBy{it.second}
        if(found.isEmpty()){nearby.text="Không có biển báo đã lưu trong vùng cảnh báo.";alerted.clear()}
        else{
            nearby.text=found.take(5).joinToString("\n\n"){p->"⚠ "+p.first.type+": "+p.first.value+"\n"+p.first.location+" • cách %.0f m".format(Locale.getDefault(),p.second)}
            found.forEach{p->if(alerted.add(p.first.id)){db.log("BIỂN BÁO GẦN",p.first.type+": "+p.first.value,location.latitude,location.longitude,kmh,System.currentTimeMillis());refreshEvents()}}
        }
        if(recording&&SystemClock.elapsedRealtime()-lastSave>=15000L){db.log("HÀNH TRÌNH","Điểm GPS",location.latitude,location.longitude,kmh,System.currentTimeMillis());lastSave=SystemClock.elapsedRealtime();refreshEvents()}
    }
    private data class SignChoice(val code:String,val title:String,val glyph:String,val needsValue:Boolean=false)
    private val signChoices = listOf(
        SignChoice("P.130","Cấm dừng xe và đỗ xe","✕"),
        SignChoice("P.131a","Cấm đỗ xe","╱"),
        SignChoice("P.131b","Cấm đỗ xe ngày lẻ","1"),
        SignChoice("P.131c","Cấm đỗ xe ngày chẵn","2"),
        SignChoice("P.123a","Cấm rẽ trái","↰"),
        SignChoice("P.123b","Cấm rẽ phải","↱"),
        SignChoice("P.124a","Cấm quay đầu xe","↶"),
        SignChoice("P.124b","Cấm ô tô quay đầu xe","🚗"),
        SignChoice("P.124c","Cấm rẽ trái và quay đầu","↰↶"),
        SignChoice("P.124d","Cấm rẽ phải và quay đầu","↱↶"),
        SignChoice("P.124e","Cấm ô tô rẽ trái và quay đầu","🚗↰"),
        SignChoice("P.124f","Cấm ô tô rẽ phải và quay đầu","🚗↱"),
        SignChoice("P.127","Tốc độ tối đa cho phép","60",true),
        SignChoice("P.127a","Tốc độ tối đa ban đêm","60",true),
        SignChoice("R.420","Bắt đầu khu đông dân cư","🏙"),
        SignChoice("R.421","Hết khu đông dân cư","🏙̸"),
        SignChoice("P.101","Đường cấm","⛔"),
        SignChoice("P.102","Cấm đi ngược chiều","⛔"),
        SignChoice("P.103a","Cấm xe ô tô","🚗"),
        SignChoice("P.104","Cấm xe máy","🏍"),
        SignChoice("P.105","Cấm ô tô và xe máy","🚗🏍"),
        SignChoice("P.125","Cấm vượt","⇄"),
        SignChoice("P.128","Cấm sử dụng còi","🔊"),
        SignChoice("P.136","Cấm đi thẳng","↑"),
        SignChoice("P.137","Cấm rẽ trái, rẽ phải","↰↱"),
        SignChoice("P.138","Cấm đi thẳng, rẽ trái","↑↰"),
        SignChoice("P.139","Cấm đi thẳng, rẽ phải","↑↱")
    )
    private fun addSign(){
        val labels=signChoices.map{"${it.glyph}   ${it.code} — ${it.title}"}.toTypedArray()
        AlertDialog.Builder(this).setTitle("Chọn đúng biển báo theo QCVN 41:2024")
            .setItems(labels){_,which->showSignDetails(signChoices[which])}
            .setNegativeButton("HỦY",null).show()
    }
    private fun showSignDetails(choice:SignChoice){
        val value=EditText(this).apply{
            hint=if(choice.needsValue)"Nhập số km/h trên biển (ví dụ 59, 60, 70, 80)" else "Giá trị bổ sung (nếu có)"
            if(choice.needsValue){inputType=2;setText("60")}
        }
        val road=EditText(this).apply{hint="Tên đường / tuyến / chiều áp dụng"}
        val direction=EditText(this).apply{hint="Hướng xe chạy (ví dụ: hướng Đông, chiều về trung tâm)"}
        val radius=EditText(this).apply{hint="Khoảng cách cảnh báo (m)";setText("300");inputType=2}
        val schedule=EditText(this).apply{hint="Thời gian hiệu lực (ví dụ: 06:00–09:00; để trống nếu cả ngày)"}
        val current=fix
        val coords=if(current==null)"Chưa có GPS fix — cần ghim vị trí sau khi định vị." else
            "GPS: %.6f, %.6f • sai số ±%.0f m".format(Locale.US,current.latitude,current.longitude,current.accuracy)
        val form=LinearLayout(this).apply{
            orientation=1;setPadding(dp(20),0,dp(20),0)
            addView(txt("${choice.glyph}   ${choice.code} — ${choice.title}",18f,-1))
            addView(txt(coords,12f,0xFF80CBC4.toInt()))
            if(choice.needsValue)addView(txt("Giá trị trên biển là dữ liệu bắt buộc; không tự suy ra từ khu dân cư.",12f,0xFFFFCC80.toInt()))
            addView(value);addView(road);addView(direction);addView(schedule);addView(radius)
        }
        AlertDialog.Builder(this).setTitle("Khai báo hiệu lực biển")
            .setView(form)
            .setPositiveButton("LƯU"){_,_->
                if(choice.needsValue && value.text.toString().toIntOrNull()==null){
                    toast("Vui lòng nhập tốc độ hợp lệ (km/h).");return@setPositiveButton
                }
                val description=buildString{
                    append(choice.title)
                    if(value.text.isNotBlank())append(" • "+value.text.toString().trim()+(if(choice.needsValue)" km/h" else ""))
                }
                val metadata=listOf(road.text.toString().trim(),direction.text.toString().trim(),
                    if(schedule.text.isNotBlank())"Hiệu lực: "+schedule.text.toString().trim() else "")
                    .filter{it.isNotBlank()}.joinToString(" • ")
                val loc=listOf(metadata,if(current!=null)"GPS ${"%.6f".format(Locale.US,current.latitude)}, ${"%.6f".format(Locale.US,current.longitude)}" else "Chưa ghim GPS").filter{it.isNotBlank()}.joinToString(" | ")
                db.add("${choice.code} • ${choice.title}",description,loc,current?.latitude,current?.longitude,
                    (radius.text.toString().toIntOrNull()?:300).coerceIn(30,3000))
                refreshSigns();toast("Đã lưu ${choice.code}"+if(current==null)" — chưa có tọa độ GPS" else " cùng tọa độ GPS")
            }.setNegativeButton("HỦY",null).show()
    }
    private fun refreshSigns(){
        if(!::signs.isInitialized)return
        signs.removeAllViews()
        db.all().forEach{s->
            val card=panel();card.addView(txt(s.type+" • "+s.value,17f,-1))
            val coords=if(s.latitude!=null)"GPS %.5f, %.5f • bán kính %d m".format(Locale.US,s.latitude,s.longitude,s.radius)else"Chưa có tọa độ GPS"
            card.addView(txt(s.location+"\n"+coords,12f,0xFFB0BEC5.toInt()))
            val row=LinearLayout(this);row.addView(btn("SỬA"){edit(s)});row.addView(btn("XÓA"){AlertDialog.Builder(this).setMessage("Xóa biển báo này?").setPositiveButton("Xóa"){_,_->db.delete(s.id);refreshSigns()}.setNegativeButton("Hủy",null).show()})
            card.addView(row);signs.addView(card)
        }
        if(db.all().isEmpty())signs.addView(txt("Chưa có dữ liệu. Thêm biển báo để lưu kèm tọa độ GPS.",13f,0xFFB0BEC5.toInt()))
    }
    private fun refreshEvents(){
        if(!::events.isInitialized)return
        events.removeAllViews()
        db.events(50).forEach{e->events.addView(txt(SimpleDateFormat("dd/MM HH:mm:ss",Locale.getDefault()).format(Date(e.time))+" • "+e.kind+"\n"+e.detail+"\n%.5f, %.5f • %.0f km/h".format(Locale.US,e.latitude,e.longitude,e.speedKmh),12f,0xFFD7DEE7.toInt()))}
        if(db.events().isEmpty())events.addView(txt("Nhật ký sẽ xuất hiện khi ghi hành trình hoặc phát hiện biển báo đã lưu.",12f,0xFFB0BEC5.toInt()))
    }
    private fun edit(item:SignItem){val v=EditText(this).apply{setText(item.value)};AlertDialog.Builder(this).setTitle("Sửa biển báo").setView(v).setPositiveButton("Lưu"){_,_->db.update(item.id,v.text.toString());refreshSigns()}.setNegativeButton("Hủy",null).show()}
    private fun settings(){
        val prefs=getSharedPreferences("settings",MODE_PRIVATE);val opts=arrayOf("Theo hệ thống","Sáng","Tối")
        AlertDialog.Builder(this).setTitle("Giao diện").setSingleChoiceItems(opts,prefs.getInt("theme",2)){d,n->prefs.edit().putInt("theme",n).apply();d.dismiss();toast("Đã lưu lựa chọn giao diện")}.setNegativeButton("Đóng",null).show()
    }
    override fun onRequestPermissionsResult(requestCode:Int,permissions:Array<out String>,results:IntArray){super.onRequestPermissionsResult(requestCode,permissions,results);if(requestCode==rc&&permission())startGps()else gps.text="Chưa cấp quyền GPS: không thể xác định vị trí/tốc độ."}
    override fun onResume(){super.onResume();if(::lm.isInitialized&&permission())startGps()}
    override fun onPause(){super.onPause();if(::lm.isInitialized)lm.removeUpdates(this)}
}