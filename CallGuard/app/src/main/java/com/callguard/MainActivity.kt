package com.callguard
import android.Manifest
import android.app.Activity
import android.app.role.RoleManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.CallLog
import android.provider.ContactsContract
import android.telecom.TelecomManager
import android.view.Gravity
import android.widget.*
import android.graphics.Color

class MainActivity : Activity() {
 private val bg=Color.rgb(15,18,28); private val panel=Color.rgb(29,34,49); private val accent=0xFF9984FF.toInt()
 private lateinit var root:LinearLayout; private lateinit var number:EditText
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);home(); permissions()}
 private fun home(){
  root=LinearLayout(this).apply{orientation=1;setPadding(20,28,20,20);setBackgroundColor(bg)}
  root.addView(TextView(this).apply{text="CallGuard";textSize=29f;setTextColor(-1)})
  root.addView(TextView(this).apply{text="Marcador privado · Android 10+";textSize=13f;setTextColor(0xFFB9BED0.toInt());setPadding(0,4,0,16)})
  number=EditText(this).apply{hint="Ingresa un número";textSize=24f;setTextColor(-1);setHintTextColor(0xFF9298AA.toInt());setSingleLine();setPadding(14,8,14,8);setBackgroundColor(panel);inputType=3}
  root.addView(number,LinearLayout.LayoutParams(-1,60))
  val grid=GridLayout(this).apply{columnCount=3}
  listOf("1","2","3","4","5","6","7","8","9","*","0","#").forEach{k->grid.addView(Button(this).apply{text=k;textSize=21f;setTextColor(-1);setBackgroundTintList(android.content.res.ColorStateList.valueOf(panel));setOnClickListener{number.append(k)}},GridLayout.LayoutParams().apply{width=0;height=52;columnSpec=GridLayout.spec(GridLayout.UNDEFINED,1f);setMargins(3,3,3,3)})}
  root.addView(grid)
  root.addView(btn("LLAMAR"){dial()})
  root.addView(btn("Contactos"){contacts()});root.addView(btn("Llamadas recientes"){recents()})
  root.addView(btn("Protección contra spam"){spam()});root.addView(btn("Hacer predeterminado"){dialerRole()})
  setContentView(root)
 }
 private fun btn(s:String,act:()->Unit)=Button(this).apply{text=s;isAllCaps=false;setTextColor(-1);setBackgroundTintList(android.content.res.ColorStateList.valueOf(panel));setOnClickListener{act()}}
 private fun permissions(){val a=arrayOf(Manifest.permission.READ_CONTACTS,Manifest.permission.READ_CALL_LOG,Manifest.permission.CALL_PHONE,Manifest.permission.READ_PHONE_STATE);val m=a.filter{checkSelfPermission(it)!=PackageManager.PERMISSION_GRANTED};if(m.isNotEmpty())requestPermissions(m.toTypedArray(),10)}
 private fun dialerRole(){if(Build.VERSION.SDK_INT>=29){val r=getSystemService(RoleManager::class.java);if(r.isRoleAvailable(RoleManager.ROLE_DIALER)&&!r.isRoleHeld(RoleManager.ROLE_DIALER))startActivityForResult(r.createRequestRoleIntent(RoleManager.ROLE_DIALER),11)else Toast.makeText(this,"CallGuard ya es el marcador predeterminado",0).show()}}
 private fun dial(){val n=number.text.toString().trim();if(n.isBlank())return;if(checkSelfPermission(Manifest.permission.CALL_PHONE)!=0){requestPermissions(arrayOf(Manifest.permission.CALL_PHONE),12);return};try{startActivity(Intent(Intent.ACTION_CALL,Uri.parse("tel:"+Uri.encode(n))))}catch(e:Exception){startActivity(Intent(Intent.ACTION_DIAL,Uri.parse("tel:"+Uri.encode(n))))}}
 private fun contacts(){val a=mutableListOf<String>();if(checkSelfPermission(Manifest.permission.READ_CONTACTS)==0)contentResolver.query(ContactsContract.CommonDataKinds.Phone.CONTENT_URI,arrayOf("display_name","data1"),null,null,"display_name ASC")?.use{c->while(c.moveToNext()&&a.size<150)a.add(c.getString(0)+"\n"+c.getString(1))};list("Contactos",a.ifEmpty{listOf("Sin contactos")})}
 private fun recents(){val a=mutableListOf<String>();if(checkSelfPermission(Manifest.permission.READ_CALL_LOG)==0)contentResolver.query(CallLog.Calls.CONTENT_URI,arrayOf("name","number","type"),null,null,"date DESC")?.use{c->while(c.moveToNext()&&a.size<100){val t=when(c.getInt(2)){1->"Entrante";2->"Saliente";3->"Perdida";else->"Llamada"};a.add((c.getString(0)?:c.getString(1))+" · "+t)}};list("Llamadas recientes",a.ifEmpty{listOf("Sin llamadas")})}
 private fun spam(){
  val p=getSharedPreferences("callguard",0);val l=LinearLayout(this).apply{orientation=1;setPadding(22,24,22,20);setBackgroundColor(bg)}
  l.addView(TextView(this).apply{text="Protección contra spam";textSize=24f;setTextColor(-1)})
  fun toggle(s:String,k:String,d:Boolean){l.addView(CheckBox(this).apply{text=s;setTextColor(-1);buttonTintList=android.content.res.ColorStateList.valueOf(accent);isChecked=p.getBoolean(k,d);setOnCheckedChangeListener{_,v->p.edit().putBoolean(k,v).apply()}})}
  toggle("Bloquear privados u ocultos","block_private",true);toggle("Bloquear números fuera de contactos","block_unknown",false);toggle("Bloquear números de lista negra","block_reported",true)
  val b=EditText(this).apply{hint="Número a bloquear";setTextColor(-1);setHintTextColor(0xFF9298AA.toInt())};l.addView(b)
  l.addView(Button(this).apply{text="Añadir a lista negra";setOnClickListener{saveNum("blocked",b.text.toString());b.text.clear()}})
  val w=EditText(this).apply{hint="Número permitido";setTextColor(-1);setHintTextColor(0xFF9298AA.toInt())};l.addView(w)
  l.addView(Button(this).apply{text="Añadir a lista permitida";setOnClickListener{saveNum("allowed",w.text.toString());w.text.clear()}})
  l.addView(Button(this).apply{text="Volver";setOnClickListener{home()}});setContentView(l)
 }
 private fun saveNum(key:String,s:String){val n=s.filter{it.isDigit()||it=='+'};if(n.isNotBlank()){val p=getSharedPreferences("callguard",0);val set=p.getStringSet(key,emptySet())?.toMutableSet()?:mutableSetOf();set.add(n);p.edit().putStringSet(key,set).apply();Toast.makeText(this,"Guardado",0).show()}}
 private fun list(title:String,items:List<String>){val l=LinearLayout(this).apply{orientation=1;setPadding(20,20,20,20);setBackgroundColor(bg)};l.addView(TextView(this).apply{text=title;textSize=24f;setTextColor(-1)});val s=ScrollView(this);val c=LinearLayout(this).apply{orientation=1};items.forEach{x->c.addView(TextView(this).apply{text=x;textSize=16f;setTextColor(-1);setPadding(12,12,12,12)})};s.addView(c);l.addView(s,LinearLayout.LayoutParams(-1,0,1f));l.addView(Button(this).apply{text="Volver";setOnClickListener{home()}});setContentView(l)}
}
