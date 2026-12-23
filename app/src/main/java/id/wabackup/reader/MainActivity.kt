package id.wabackup.reader
import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.net.Uri
import android.widget.*
import android.database.sqlite.SQLiteDatabase
import java.io.File
class MainActivity:Activity(){
 private var backup:Uri?=null
 private var busy=false
 private var keyFile:Uri?=null
 private lateinit var key:EditText
 private lateinit var status:TextView
 private lateinit var format:Spinner
 private lateinit var output:TextView
 override fun onCreate(b:Bundle?){super.onCreate(b);window.addFlags(8192)
 val layout=LinearLayout(this).apply{orientation=1;setPadding(24,32,24,24)}
 fun button(label:String,action:()->Unit){layout.addView(Button(this).apply{text=label;setOnClickListener{action()}})}
 layout.addView(TextView(this).apply{text="WA Backup Reader • Offline";textSize=24f})
 status=TextView(this);layout.addView(status)
 button("Pilih backup"){pick(1)}
 format=Spinner(this);format.adapter=ArrayAdapter(this,android.R.layout.simple_spinner_dropdown_item,listOf("Auto","crypt12","crypt14","crypt15"));layout.addView(format)
 key=EditText(this).apply{hint="Key 64 karakter hex";inputType=129};layout.addView(key)
 button("Import file key"){pick(2)}
 output=TextView(this).apply{setTextIsSelectable(true)}
 button("Buka backup"){open()}
 val scroll=ScrollView(this);scroll.addView(output);layout.addView(scroll,LinearLayout.LayoutParams(-1,0,1f));setContentView(layout)
 }
 private fun pick(n:Int){startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply{type="*/*";addCategory(Intent.CATEGORY_OPENABLE)},n)}
 override fun onActivityResult(r:Int,c:Int,d:Intent?){super.onActivityResult(r,c,d);if(c==RESULT_OK){if(r==1)backup=d?.data else keyFile=d?.data;status.text=if(r==1)"Backup dipilih" else "File key dipilih"}}
 private fun open(){if(busy)return;val uri=backup?:return;busy=true;val k=key.text.toString();val f=keyFile;val fmt=format.selectedItem.toString();status.text="Memproses...";Thread{
 val src=File(cacheDir,"backup.tmp");val dst=File(cacheDir,"messages.tmp")
 try{contentResolver.openInputStream(uri)!!.use{input->src.outputStream().use{out->val buf=ByteArray(65536);var total=0L;while(true){val n=input.read(buf);if(n<0)break;total+=n;require(total<=1024L*1024*1024){"Backup maksimal 1 GiB"};out.write(buf,0,n)}}}
 val bytes=if(k.isNotBlank())Crypto.hex(k) else Crypto.fileKey(contentResolver.openInputStream(requireNotNull(f))!!.use{it.readBytes()})
 try{Crypto.decrypt(src,dst,bytes,fmt)}finally{bytes.fill(0)}
 val result=StringBuilder()
 SQLiteDatabase.openDatabase(dst.path,null,SQLiteDatabase.OPEN_READONLY).use{db->
 val tables=mutableSetOf<String>();db.rawQuery("SELECT name FROM sqlite_master WHERE type='table'",null).use{while(it.moveToNext())tables.add(it.getString(0))}
 val table=if("message" in tables)"message" else "messages"
 val cols=mutableSetOf<String>();db.rawQuery("PRAGMA table_info("+table+")",null).use{while(it.moveToNext())cols.add(it.getString(1))}
 val msg=if("text_data" in cols)"text_data" else "data"
 val sender=if("key_remote_jid" in cols)"key_remote_jid" else if("chat_row_id" in cols)"chat_row_id" else "NULL"
 db.rawQuery("SELECT "+sender+",timestamp,"+msg+" FROM "+table+" WHERE "+msg+" IS NOT NULL ORDER BY timestamp DESC LIMIT 1000",null).use{while(it.moveToNext()){result.append(it.getString(0)).append(" • ").append(java.util.Date(it.getLong(1))).append("\n").append(it.getString(2)).append("\n\n")}}
 }
 runOnUiThread{status.text="Backup dibuka (maks. 1000 pesan)";output.text=result.toString();key.text.clear()}
 }catch(e:Exception){runOnUiThread{status.text=e.message?:"Gagal membuka backup"}}finally{src.delete();dst.delete();runOnUiThread{busy=false}}
 }.start()}
}