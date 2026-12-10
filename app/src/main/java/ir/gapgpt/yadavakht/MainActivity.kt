package ir.gapgpt.yadavakht

import android.app.*
import android.content.*
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*

private const val PREF = "tasks"
private const val CHANNEL = "reminders"

class MainActivity : Activity() {
    private val cal = Calendar.getInstance()
    private var selected = ""
    private var dark = false
    private lateinit var root: LinearLayout
    private lateinit var list: LinearLayout
    private lateinit var monthLabel: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        selected = dateKey(cal)
        createChannel()
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED)
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 71)
        render()
    }

    private fun render() {
        val bg = if (dark) Color.rgb(25,31,37) else Color.rgb(246,247,249)
        val fg = if (dark) Color.WHITE else Color.rgb(28,43,52)
        root = LinearLayout(this).apply { orientation=1; setPadding(18,18,18,12); setBackgroundColor(bg) }
        val head=LinearLayout(this).apply { gravity=Gravity.CENTER_VERTICAL }
        head.addView(text("یادآخت",24,fg,true), LinearLayout.LayoutParams(0,-2,1f))
        head.addView(button(if(dark) "☀" else "☾") { dark=!dark; render() })
        root.addView(head)
        root.addView(text("برنامه‌ریزی روزانه",14,Color.GRAY))
        val nav=LinearLayout(this).apply { gravity=Gravity.CENTER_VERTICAL; setPadding(0,18,0,8) }
        nav.addView(button("‹") { cal.add(Calendar.MONTH,-1); render() })
        monthLabel=text("",18,fg,true).apply { gravity=Gravity.CENTER }
        nav.addView(monthLabel,LinearLayout.LayoutParams(0,-2,1f))
        nav.addView(button("›") { cal.add(Calendar.MONTH,1); render() })
        root.addView(nav)
        val jy=jalali(cal.get(Calendar.YEAR),cal.get(Calendar.MONTH)+1,1)
        monthLabel.text="${months[jy[1]-1]} ${jy[0]}"
        val grid=GridLayout(this).apply { columnCount=7; rowCount=7 }
        listOf("ش","ی","د","س","چ","پ","ج").forEach { grid.addView(text(it,13,Color.GRAY,true),cell()) }
        val first=cal.clone() as Calendar; first.set(Calendar.DAY_OF_MONTH,1)
        val offset=(first.get(Calendar.DAY_OF_WEEK)+5)%7
        for(i in 0 until offset) grid.addView(text("",14,fg),cell())
        val days=cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        for(day in 1..days) {
            val c=cal.clone() as Calendar; c.set(Calendar.DAY_OF_MONTH,day)
            val key=dateKey(c); val jd=jalali(c.get(Calendar.YEAR),c.get(Calendar.MONTH)+1,day)[2]
            val v=text("$jd",14,if(key==selected) Color.WHITE else fg,true).apply {
                gravity=Gravity.CENTER; background=rounded(if(key==selected) Color.rgb(36,90,112) else bg)
                setOnClickListener { selected=key; render() }
            }
            grid.addView(v,cell())
        }
        root.addView(grid)
        val chosen=fromKey(selected); val j=jalali(chosen.get(Calendar.YEAR),chosen.get(Calendar.MONTH)+1,chosen.get(Calendar.DAY_OF_MONTH))
        val row=LinearLayout(this).apply { gravity=Gravity.CENTER_VERTICAL; setPadding(0,16,0,8) }
        row.addView(text("${weekdays[(chosen.get(Calendar.DAY_OF_WEEK)+5)%7]} ${j[2]} ${months[j[1]-1]}",18,fg,true),LinearLayout.LayoutParams(0,-2,1f))
        row.addView(button("＋ افزودن کار") { addTask() }); root.addView(row)
        val scroll=ScrollView(this); list=LinearLayout(this).apply { orientation=1 }; scroll.addView(list); root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        showTasks()
        val bottom=LinearLayout(this).apply { gravity=Gravity.CENTER; setPadding(0,10,0,0) }
        bottom.addView(button("گزارش کارها") { report() }); root.addView(bottom)
        setContentView(root)
    }

    private fun showTasks() {
        list.removeAllViews(); val arr=allTasks(); var count=0
        for(i in 0 until arr.length()) {
            val t=arr.getJSONObject(i); if(t.optString("date")!=selected) continue; count++
            val card=LinearLayout(this).apply { orientation=1; setPadding(14,10,14,10); background=rounded(if(dark) Color.rgb(43,51,58) else Color.WHITE); setMargins(0,5,0,5) }
            val line=LinearLayout(this).apply { gravity=Gravity.CENTER_VERTICAL }
            val cb=CheckBox(this).apply { isChecked=t.optBoolean("done"); setOnCheckedChangeListener { _,checked->t.put("done",checked); save(arr); showTasks() } }
            line.addView(cb)
            line.addView(text(t.optString("title"),16,if(dark) Color.WHITE else Color.rgb(30,43,50),true),LinearLayout.LayoutParams(0,-2,1f))
            line.addView(text(t.optString("time"),14,Color.rgb(36,90,112),true))
            line.addView(button("×") { arr.remove(i); save(arr); showTasks() })
            card.addView(line)
            card.addView(text("${t.optString("category")}  •  ${t.optString("priority")}  •  ${t.optString("repeat")}",12,Color.GRAY))
            list.addView(card)
        }
        if(count==0) list.addView(text("برای این روز کاری ثبت نشده است.",15,Color.GRAY).apply { gravity=Gravity.CENTER; setPadding(0,28,0,28) })
    }

    private fun addTask() {
        val box=LinearLayout(this).apply { orientation=1; setPadding(18,8,18,0) }
      
        val title=EditText(this).apply { hint="عنوان کار"; isSingleLine=true }; box.addView(title)

        val category=Spinner(this).apply { adapter=adapter(listOf("شخصی","درس","کار","سلامتی","متفرقه")) }; box.addView(label("دسته‌بندی")); box.addView(category)
        val priority=Spinner(this).apply { adapter=adapter(listOf("معمولی","مهم","فوری")) }; box.addView(label("اولویت")); box.addView(priority)
        val repeat=Spinner(this).apply { adapter=adapter(listOf("بدون تکرار","روزانه","هفتگی","ماهانه")) }; box.addView(label("تکرار")); box.addView(repeat)
        val early=Spinner(this).apply { adapter=adapter(listOf("بدون یادآوری دوم","۵ دقیقه قبل","۱۵ دقیقه قبل","۱ ساعت قبل")) }; box.addView(label("یادآوری دوم")); box.addView(early)
        val time=Calendar.getInstance(); val timeText=TextView(this).apply { text="ساعت: ${String.format("%02d:%02d",time.get(Calendar.HOUR_OF_DAY),time.get(Calendar.MINUTE))}"; setPadding(0,12,0,12) }; box.addView(timeText)
        timeText.setOnClickListener { TimePickerDialog(this,{_,h,m->time.set(Calendar.HOUR_OF_DAY,h);time.set(Calendar.MINUTE,m);timeText.text="ساعت: ${String.format("%02d:%02d",h,m)}"},time.get(Calendar.HOUR_OF_DAY),time.get(Calendar.MINUTE),true).show() }
        AlertDialog.Builder(this).setTitle("کار جدید").setView(box).setNegativeButton("انصراف",null).setPositiveButton("ذخیره") { _,_->
            val name=title.text.toString().trim(); if(name.isEmpty()){toast("عنوان کار را وارد کن");return@setPositiveButton}
            val arr=allTasks(); val id=System.currentTimeMillis()
            val task=JSONObject().put("id",id).put("title",name).put("date",selected).put("hour",time.get(Calendar.HOUR_OF_DAY)).put("minute",time.get(Calendar.MINUTE)).put("time",timeText.text.toString().removePrefix("ساعت: ")).put("category",category.selectedItem.toString()).put("priority",priority.selectedItem.toString()).put("repeat",repeat.selectedItem.toString()).put("early",early.selectedItemPosition).put("done",false)
            arr.put(task); save(arr); schedule(task,id,false); render()
        }.show()
    }

    private fun schedule(t:JSONObject,id:Long,second:Boolean) {
        val c=fromKey(t.getString("date")); c.set(Calendar.HOUR_OF_DAY,t.getInt("hour")); c.set(Calendar.MINUTE,t.getInt("minute")); c.set(Calendar.SECOND,0)
        if(second) c.add(Calendar.MINUTE,-when(t.optInt("early")){1->5;2->15;3->60;else->0})
        if(c.timeInMillis<=System.currentTimeMillis()) return
        val intent=Intent(this,AlarmReceiver::class.java).putExtra("title",if(second) "یادآوری نزدیک است: ${t.getString("title")}" else t.getString("title")).putExtra("id",id.toInt()+(if(second) 1 else 0))
        val pi=PendingIntent.getBroadcast(this,id.toInt()+(if(second) 1 else 0),intent,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val am=getSystemService(ALARM_SERVICE) as AlarmManager
        if(Build.VERSION.SDK_INT>=23) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,c.timeInMillis,pi) else am.setExact(AlarmManager.RTC_WAKEUP,c.timeInMillis,pi)
        if(!second && t.optInt("early")>0) schedule(t,id,true)
    }

    private fun report() {
        val a=allTasks(); var done=0; for(i in 0 until a.length()) if(a.getJSONObject(i).optBoolean("done")) done++
        AlertDialog.Builder(this).setTitle("گزارش کارها").setMessage("مجموع: ${a.length()}\nانجام‌شده: $done\nباقی‌مانده: ${a.length()-done}").setPositiveButton("بستن",null).show()
    }
    private fun createChannel(){ if(Build.VERSION.SDK_INT>=26) getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel(CHANNEL,"یادآورها",NotificationManager.IMPORTANCE_HIGH)) }
    private fun allTasks()=JSONArray(getSharedPreferences(PREF,0).getString("list","[]"))
    private fun save(a:JSONArray){getSharedPreferences(PREF,0).edit().putString("list",a.toString()).apply()}
    private fun adapter(xs:List<String>)=ArrayAdapter(this,android.R.layout.simple_spinner_dropdown_item,xs)
    private fun label(s:String)=TextView(this).apply { text=s; textSize=12f; setTextColor(Color.GRAY) }
    private fun text(s:String,size:Int,color:Int,bold:Boolean=false)=TextView(this).apply { text=s; textSize=size.toFloat(); setTextColor(color); if(bold) setTypeface(null,1); setPadding(5,6,5,6) }
    private fun button(s:String,click:()->Unit)=Button(this).apply { text=s; isAllCaps=false; setOnClickListener { click() } }
    private fun cell()=GridLayout.LayoutParams().apply { width=0; height=42; columnSpec=GridLayout.spec(GridLayout.UNDEFINED,1f); setMargins(1,1,1,1) }
    private fun rounded(color:Int)=android.graphics.drawable.GradientDrawable().apply { setColor(color); cornerRadius=18f }
    private fun LinearLayout.setMargins(l:Int,t:Int,r:Int,b:Int){ (layoutParams as? LinearLayout.LayoutParams)?.setMargins(l,t,r,b) }
    private fun toast(s:String)=Toast.makeText(this,s,Toast.LENGTH_SHORT).show()
    private fun dateKey(c:Calendar)=SimpleDateFormat("yyyy-MM-dd",Locale.US).format(c.time)
    private fun fromKey(s:String):Calendar { val c=Calendar.getInstance(); val p=s.split("-"); c.set(p[0].toInt(),p[1].toInt()-1,p[2].toInt(),0,0,0); c.set(Calendar.MILLISECOND,0); return c }
    private val months=listOf("فروردین","اردیبهشت","خرداد","تیر","مرداد","شهریور","مهر","آبان","آذر","دی","بهمن","اسفند")
    private val weekdays=listOf("دوشنبه","سه‌شنبه","چهارشنبه","پنجشنبه","جمعه","شنبه","یکشنبه")
    private fun jalali(gy:Int,gm:Int,gd:Int):IntArray {
        val gdm=intArrayOf(0,31,59,90,120,151,181,212,243,273,304,334); var jy:Int
        var gy2=gy-1600; val gm0=gm-1; val gd0=gd-1
        var gdn=365*gy2+(gy2+3)/4-(gy2+99)/100+(gy2+399)/400+gdm[gm0]+gd0
        if(gm0>1 && (gy%4==0 && gy%100!=0 || gy%400==0)) gdn++
        var jdn=gdn-79; val jnp=jdn/12053; jdn%=12053
        jy=979+33*jnp+4*(jdn/1461); jdn%=1461
        if(jdn>=366){jy+=(jdn-1)/365;jdn=(jdn-1)%365}
        val jm=if(jdn<186) 1+jdn/31 else 7+(jdn-186)/30
        val jd=if(jdn<186) 1+jdn%31 else 1+(jdn-186)%30
        return intArrayOf(jy,jm,jd)
    }
}

class AlarmReceiver: BroadcastReceiver() {
    override fun onReceive(context:Context,intent:Intent) {
        val manager=context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val n=if(Build.VERSION.SDK_INT>=26) Notification.Builder(context,"reminders") else Notification.Builder(context)
        n.setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle("یادآخت").setContentText(intent.getStringExtra("title")?:"زمان انجام کار رسیده است").setAutoCancel(true)
        manager.notify(intent.getIntExtra("id",0),n.build())
    }
}
