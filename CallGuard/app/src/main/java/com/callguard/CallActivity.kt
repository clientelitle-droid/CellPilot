package com.callguard
import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.telecom.Call
import android.view.Gravity
import android.widget.*
class CallActivity:Activity(){
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);val c=CallRepository.call
  val l=LinearLayout(this).apply{orientation=1;gravity=Gravity.CENTER;setPadding(28,28,28,28);setBackgroundColor(Color.rgb(15,18,28))}
  l.addView(TextView(this).apply{text=c?.details?.handle?.schemeSpecificPart?:"Llamada";textSize=25f;setTextColor(-1);gravity=Gravity.CENTER})
  if(c?.state==Call.STATE_RINGING){l.addView(Button(this).apply{text="CONTESTAR";setOnClickListener{c.answer(0);finish()}});l.addView(Button(this).apply{text="RECHAZAR";setOnClickListener{c.reject(false,null);finish()}})}
  else l.addView(Button(this).apply{text="COLGAR";setOnClickListener{c?.disconnect();finish()}})
  setContentView(l)
 }
}
