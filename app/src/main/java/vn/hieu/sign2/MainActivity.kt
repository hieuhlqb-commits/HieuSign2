package vn.hieu.sign2

import android.app.AlertDialog
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    private lateinit var db: SignDb
    private lateinit var list: LinearLayout
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        db = SignDb(this)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(20,24,20,20) }
        root.addView(TextView(this).apply { text = "HieuSign2 • Biển báo & giới hạn đường"; textSize = 22f })
        val actions = LinearLayout(this)
        actions.addView(Button(this).apply { text = "＋ Thêm biển báo"; setOnClickListener { addSign() } }, LinearLayout.LayoutParams(0,-2,1f))
        actions.addView(Button(this).apply { text = "Cài đặt"; setOnClickListener { settings() } }, LinearLayout.LayoutParams(0,-2,1f))
        root.addView(actions)
        root.addView(TextView(this).apply { text = "Dữ liệu do bạn xác nhận được lưu trên thiết bị."; textSize = 13f })
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val scroll = ScrollView(this); scroll.addView(list); root.addView(scroll, LinearLayout.LayoutParams(-1,0,1f))
        setContentView(root); refresh()
    }
    private fun addSign() {
        val type = EditText(this).apply { hint = "Loại: Tốc độ / Cấm rẽ / Cấm dừng..." }
        val value = EditText(this).apply { hint = "Giá trị (vd: 50 km/h)" }
        val location = EditText(this).apply { hint = "Tên đường / vị trí / chiều đường" }
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; addView(type); addView(value); addView(location) }
        AlertDialog.Builder(this).setTitle("Thêm dữ liệu biển báo").setView(box)
            .setPositiveButton("Lưu") { _,_ -> if(type.text.isNotBlank()) { db.add(type.text.toString(),value.text.toString(),location.text.toString()); refresh() } }
            .setNegativeButton("Hủy",null).show()
    }
    private fun settings() {
        val prefs = getSharedPreferences("settings", MODE_PRIVATE)
        val choices = arrayOf("Theo hệ thống","Sáng","Tối")
        AlertDialog.Builder(this).setTitle("Chế độ giao diện")
            .setSingleChoiceItems(choices,prefs.getInt("theme",0)) { d,which -> prefs.edit().putInt("theme",which).apply(); d.dismiss(); Toast.makeText(this,"Đã lưu lựa chọn",Toast.LENGTH_SHORT).show() }
            .setNegativeButton("Đóng",null).show()
    }
    private fun refresh() {
        list.removeAllViews()
        db.all().forEach { item ->
            val line = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(8,10,8,10) }
            line.addView(TextView(this).apply { text = "${item.type} • ${item.value}\n${item.location}"; textSize = 17f })
            val row = LinearLayout(this)
            row.addView(Button(this).apply { text="Sửa"; setOnClickListener { edit(item) } })
            row.addView(Button(this).apply { text="Xóa"; setOnClickListener { AlertDialog.Builder(this@MainActivity).setMessage("Xóa dữ liệu này?").setPositiveButton("Xóa") { _,_ -> db.delete(item.id); refresh() }.setNegativeButton("Hủy",null).show() } })
            line.addView(row); list.addView(line)
            list.addView(View(this).apply { setBackgroundColor(0xFFDDDDDD.toInt()); layoutParams=LinearLayout.LayoutParams(-1,1) })
        }
    }
    private fun edit(item: SignItem) {
        val value = EditText(this).apply { setText(item.value) }
        AlertDialog.Builder(this).setTitle("Sửa giá trị").setView(value)
            .setPositiveButton("Lưu") { _,_ -> db.update(item.id,value.text.toString()); refresh() }
            .setNegativeButton("Hủy",null).show()
    }
}
