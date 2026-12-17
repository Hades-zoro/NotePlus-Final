package ir.notplus.app

import android.app.*
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.*
import android.text.TextWatcher
import android.text.Editable
import org.json.JSONArray
import org.json.JSONObject

class MainActivity : Activity() {
    data class Entry(var title:String, var body:String, var time:Long, var done:Boolean=false)
    private val notes = mutableListOf<Entry>()
    private val tasks = mutableListOf<Entry>()
    private val prefs by lazy { getSharedPreferences("noteplus", MODE_PRIVATE) }
    private lateinit var list: LinearLayout
    private lateinit var search: EditText
    private lateinit var notesTab: TextView
    private lateinit var tasksTab: TextView
    private var page = 0
    private val bg=Color.rgb(0,0,0)
    private val card=Color.rgb(34,34,34)
    private val accent=Color.rgb(255,174,0)
    private val white=Color.rgb(245,245,245)
    private val muted=Color.rgb(145,145,145)
    private fun dp(n:Int)= (n*resources.displayMetrics.density).toInt()
    private fun shape(color:Int, radius:Int=18): GradientDrawable = GradientDrawable().apply { setColor(color); cornerRadius=dp(radius).toFloat() }
    override fun onCreate(savedInstanceState:Bundle?) { super.onCreate(savedInstanceState); window.statusBarColor=bg; window.navigationBarColor=bg; load(); screen() }
    private fun label(s:String,size:Float,color:Int,bold:Boolean=false)=TextView(this).apply {
        text=s; textSize=size; setTextColor(color); gravity=Gravity.RIGHT
        if(bold) setTypeface(null,Typeface.BOLD)
    }
    private fun screen() {
        val root=LinearLayout(this).apply { orientation=1; setPadding(dp(20),dp(18),dp(20),dp(8)); setBackgroundColor(bg); layoutDirection=View.LAYOUT_DIRECTION_RTL }
        val top=LinearLayout(this).apply { gravity=Gravity.CENTER_VERTICAL; orientation=0 }
        val settings=TextView(this).apply { text="⚙"; textSize=25f; setTextColor(white); gravity=Gravity.CENTER; setOnClickListener { AlertDialog.Builder(this@MainActivity).setTitle("نوت پلاس").setMessage("یادداشت‌ها و کارهای شما روی همین دستگاه ذخیره می‌شوند.").setPositiveButton("باشه",null).show() } }
        top.addView(settings,LinearLayout.LayoutParams(dp(42),dp(44)))
        val folder=TextView(this).apply { text="▱"; textSize=27f; setTextColor(white); gravity=Gravity.CENTER; setOnClickListener { page=0; render() } }
        top.addView(folder,LinearLayout.LayoutParams(dp(42),dp(44)))
        top.addView(View(this),LinearLayout.LayoutParams(0,1,1f))
        root.addView(top)
        val heading=label(if(page==0) "یادداشت‌ها" else "کارها",30f,white,true).apply { setPadding(0,dp(22),0,dp(14)) }
        root.addView(heading)
        search=EditText(this).apply {
            hint=if(page==0) "جستجوی یادداشت‌ها" else "جستجوی کارها"; textSize=15f
            setTextColor(white); setHintTextColor(muted); setSingleLine(true); gravity=Gravity.CENTER_VERTICAL or Gravity.RIGHT
            background=shape(card,32); setPadding(dp(18),0,dp(18),0)
        }
        root.addView(search,LinearLayout.LayoutParams(-1,dp(54)))
        val area=FrameLayout(this)
        val scroll=ScrollView(this).apply { clipToPadding=false; setPadding(0,dp(16),0,dp(84)) }
        list=LinearLayout(this).apply { orientation=1 }
        scroll.addView(list); area.addView(scroll,FrameLayout.LayoutParams(-1,-1))
        val fab=TextView(this).apply { text="＋"; textSize=38f; gravity=Gravity.CENTER; setTextColor(Color.WHITE); background=shape(accent,60); elevation=dp(8).toFloat(); setOnClickListener { edit(-1) } }
        val fabLp=FrameLayout.LayoutParams(dp(68),dp(68),Gravity.BOTTOM or Gravity.LEFT).apply { leftMargin=dp(14); bottomMargin=dp(14) }
        area.addView(fab,fabLp)
        root.addView(area,LinearLayout.LayoutParams(-1,0,1f))
        val bottom=LinearLayout(this).apply { orientation=0; gravity=Gravity.CENTER; setPadding(0,dp(8),0,dp(4)); setBackgroundColor(bg) }
        tasksTab=navItem("☑\nکارها",1); notesTab=navItem("▤\nیادداشت‌ها",0)
        bottom.addView(tasksTab,LinearLayout.LayoutParams(0,dp(64),1f)); bottom.addView(notesTab,LinearLayout.LayoutParams(0,dp(64),1f))
        root.addView(bottom)
        search.addTextChangedListener(object:TextWatcher { override fun beforeTextChanged(s:CharSequence?,st:Int,c:Int,a:Int){}; override fun onTextChanged(s:CharSequence?,st:Int,b:Int,c:Int){ render() }; override fun afterTextChanged(e:Editable?){} })
        setContentView(root); render()
    }
    private fun navItem(text:String,target:Int)=TextView(this).apply { this.text=text; textSize=15f; gravity=Gravity.CENTER; setOnClickListener { if(page!=target){page=target;screen()} } }
    private fun render() {
        list.removeAllViews()
        notesTab.setTextColor(if(page==0) white else muted); tasksTab.setTextColor(if(page==1) white else muted)
        val source=if(page==0) notes else tasks
        val q=search.text.toString()
        val found=source.withIndex().filter { it.value.title.contains(q,true)||it.value.body.contains(q,true) }.sortedByDescending { it.value.time }
        if(found.isEmpty()) { list.addView(label(if(q.isEmpty()) if(page==0) "هنوز یادداشتی نداری" else "هنوز کاری ثبت نکردی" else "موردی پیدا نشد",15f,muted).apply { gravity=Gravity.CENTER; setPadding(0,dp(50),0,dp(50)) }); return }
        val columns=LinearLayout(this).apply { orientation=0; gravity=Gravity.TOP }
        val left=LinearLayout(this).apply { orientation=1 }; val right=LinearLayout(this).apply { orientation=1 }
        found.forEachIndexed { index,item ->
            val e=item.value
            val box=LinearLayout(this).apply { orientation=1; setPadding(dp(15),dp(15),dp(15),dp(14)); background=shape(card,22); layoutDirection=View.LAYOUT_DIRECTION_RTL }
            val title=label(e.title.ifBlank { "بدون عنوان" },17f,white,true)
            box.addView(title)
            if(e.body.isNotBlank()) box.addView(label(e.body,14f,muted).apply { setPadding(0,dp(14),0,dp(12)); maxLines=5 })
            if(page==1) box.addView(label(if(e.done) "انجام شد ✓" else "در انتظار انجام",12f,if(e.done) accent else muted).apply { setPadding(0,dp(12),0,0); setOnClickListener { e.done=!e.done; save(); render() } })
            box.addView(label(android.text.format.DateFormat.format("d MMM",e.time).toString(),11f,muted).apply { setPadding(0,dp(12),0,0) })
            box.setOnClickListener { edit(item.index) }
            val lp=LinearLayout.LayoutParams(0,-2,1f); lp.setMargins(dp(4),dp(4),dp(4),dp(8))
            if(index%2==0) left.addView(box,lp) else right.addView(box,lp)
        }
        columns.addView(left,LinearLayout.LayoutParams(0,-2,1f)); columns.addView(right,LinearLayout.LayoutParams(0,-2,1f)); list.addView(columns)
    }
    private fun edit(index:Int) {
        val source=if(page==0) notes else tasks
        val old=if(index>=0) source[index] else Entry("","",0)
        val wrap=LinearLayout(this).apply { orientation=1; setPadding(dp(18),0,dp(18),0); layoutDirection=View.LAYOUT_DIRECTION_RTL }
        val title=EditText(this).apply { hint="عنوان"; setText(old.title); setTextColor(white); setHintTextColor(muted) }
        val body=EditText(this).apply { hint=if(page==0) "متن یادداشت" else "توضیحات کار"; minLines=4; setText(old.body); setTextColor(white); setHintTextColor(muted) }
        wrap.addView(title); wrap.addView(body)
        AlertDialog.Builder(this).setTitle(if(index>=0) "ویرایش" else if(page==0) "یادداشت جدید" else "کار جدید").setView(wrap)
            .setNegativeButton("انصراف",null).setPositiveButton("ذخیره"){_,_->
                val t=title.text.toString().trim(); val b=body.text.toString().trim()
                if(t.isNotEmpty()||b.isNotEmpty()) { val e=Entry(t,b,System.currentTimeMillis(),old.done); if(index>=0) source[index]=e else source.add(e); save(); render() }
            }.setNeutralButton(if(index>=0) "حذف" else "",null).create().also { dialog -> dialog.setOnShowListener { dialog.getButton(AlertDialog.BUTTON_NEUTRAL)?.setOnClickListener { if(index>=0){source.removeAt(index);save();dialog.dismiss();render()} } }; dialog.show() }
    }
    private fun save() { fun pack(items:List<Entry>):String { val a=JSONArray(); items.forEach { a.put(JSONObject().put("title",it.title).put("body",it.body).put("time",it.time).put("done",it.done)) }; return a.toString() }; prefs.edit().putString("notes",pack(notes)).putString("tasks",pack(tasks)).apply() }
    private fun load() { fun unpack(key:String,target:MutableList<Entry>) { try { val a=JSONArray(prefs.getString(key,"[]")); for(i in 0 until a.length()){val o=a.getJSONObject(i);target.add(Entry(o.optString("title"),o.optString("body"),o.optLong("time"),o.optBoolean("done"))) } } catch(_:Exception){} }; unpack("notes",notes);unpack("tasks",tasks) }
}
