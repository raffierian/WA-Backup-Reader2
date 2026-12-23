package id.wabackup.reader
import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.net.Uri
import android.widget.*
import android.view.View
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.database.sqlite.SQLiteDatabase
import android.provider.OpenableColumns
import java.io.File
class MainActivity:Activity(){
 private var backup:Uri?=null
 private var keyFile:Uri?=null
 private var busy=false
 private var dark=false
 private var db:SQLiteDatabase?=null
 private var table="message";private var msg="text_data";private var sender="chat_row_id";private var outgoing="0"
 private var selected:String?=null
 private var page=0
 private var query=""
 private var screen="Home"
 private lateinit var root:LinearLayout
 private lateinit var body:LinearLayout
 private lateinit var status:TextView
 private lateinit var key:EditText
 private lateinit var format:Spinner
 private var fileName="Belum ada backup"
 private var size=0L
 private val green=Color.rgb(6,95,70)
 private val accent=Color.rgb(16,185,129)
 private val fg get()=if(dark)Color.WHITE else Color.rgb(15,23,42)
 private val bg get()=if(dark)Color.rgb(15,23,42) else Color.rgb(241,245,249)
 private val panel get()=if(dark)Color.rgb(30,41,59) else Color.WHITE
 private fun dp(n:Int)=(n*resources.displayMetrics.density).toInt()
 private fun rounded(c:Int,r:Int=16)=GradientDrawable().apply{setColor(c);cornerRadius=dp(r).toFloat()}
 private fun text(s:String,n:Int=14,bold:Boolean=false,c:Int=fg)=TextView(this).apply{text=s;textSize=n.toFloat();setTextColor(c);if(bold)setTypeface(null,Typeface.BOLD);setPadding(dp(4),dp(5),dp(4),dp(5))}
 private fun column()=LinearLayout(this).apply{orientation=1}
 private fun card(parent:LinearLayout):LinearLayout=column().also{it.background=rounded(panel);it.setPadding(dp(14),dp(12),dp(14),dp(12));parent.addView(it,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(12)})}
 private fun button(parent:LinearLayout,s:String,action:()->Unit){parent.addView(Button(this).apply{text=s;isAllCaps=false;setTextColor(Color.WHITE);background=rounded(green,12);setOnClickListener{action()}},LinearLayout.LayoutParams(-1,dp(48)).apply{topMargin=dp(6);bottomMargin=dp(6)})}
 override fun onCreate(b:Bundle?){super.onCreate(b);window.addFlags(8192);window.statusBarColor=green;window.navigationBarColor=green;dark=getPreferences(0).getBoolean("dark",false);File(cacheDir,"messages.tmp").delete();File(cacheDir,"compressed.tmp").delete();File(cacheDir,"backup.tmp").delete();render("Home")}
 private fun render(tab:String){screen=tab;root=column();root.setBackgroundColor(bg);root.fitsSystemWindows=true
 val header=column();header.setBackgroundColor(green);header.setPadding(dp(20),dp(12),dp(20),dp(12));header.addView(text("WA Backup Reader",23,true,Color.WHITE));header.addView(text("PRIVATE  •  OFFLINE  •  v1.0",11,false,Color.WHITE));root.addView(header)
 val scroll=ScrollView(this);body=column();body.setPadding(dp(16),dp(16),dp(16),dp(16));scroll.addView(body);root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
 val nav=LinearLayout(this);nav.setBackgroundColor(panel);for(t in listOf("Home","Chats","Statistik","Settings")){nav.addView(TextView(this).apply{text=t;gravity=17;setTextColor(if(t==tab)accent else fg);setTypeface(null,Typeface.BOLD);setOnClickListener{if(!busy){selected=null;page=0;query="";render(t)}}},LinearLayout.LayoutParams(0,dp(56),1f))};root.addView(nav);setContentView(root)
 when(tab){"Home"->home();"Chats"->chats();"Statistik"->stats();else->settings()}
 }
 private fun home(){val hero=card(body);hero.background=rounded(green);hero.addView(text("Your chats. Your privacy.",24,true,Color.WHITE));hero.addView(text("Buka backup WhatsApp tanpa restore. Semua data tetap di perangkat.",14,false,Color.WHITE))
 val c=card(body);c.addView(text("Import backup",20,true));c.addView(text(fileName));c.addView(text(if(size>0)String.format("%.1f MB",size/1048576.0) else "Crypt12 / Crypt14 / Crypt15 • Maks. 1 GiB"));button(c,"Pilih file backup"){pick(1)}
 format=Spinner(this);format.adapter=ArrayAdapter(this,android.R.layout.simple_spinner_dropdown_item,listOf("Auto","crypt12","crypt14","crypt15"));c.addView(format)
 key=EditText(this).apply{hint="Key 64 karakter hex";inputType=129;setTextColor(fg);setHintTextColor(Color.GRAY)};c.addView(key);button(c,if(keyFile==null)"Import file key" else "File key dipilih"){pick(2)}
 status=text("");c.addView(status);button(c,"Dekripsi & buka backup"){open()}
 if(db!=null)button(body,"Lanjut membaca chat"){render("Chats")}
 }
 private fun pick(n:Int){if(busy)return;startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply{type="*/*";addCategory(Intent.CATEGORY_OPENABLE)},n)}
 override fun onActivityResult(r:Int,c:Int,d:Intent?){super.onActivityResult(r,c,d);if(c==RESULT_OK){if(r==1){backup=d?.data;fileName="Backup dipilih";size=0;backup?.let{u->contentResolver.query(u,null,null,null,null)?.use{if(it.moveToFirst()){val a=it.getColumnIndex(OpenableColumns.DISPLAY_NAME);val z=it.getColumnIndex(OpenableColumns.SIZE);if(a>=0)fileName=it.getString(a);if(z>=0)size=it.getLong(z)}}}}else keyFile=d?.data;render("Home")}}
 private fun open(){if(busy)return;val uri=backup?:run{status.text="Pilih backup terlebih dahulu";return};val k=key.text.toString();val f=keyFile;if(k.isBlank()&&f==null){status.text="Masukkan key";return};busy=true;val fmt=format.selectedItem.toString();status.text="Menyalin backup...";db?.close();db=null
 Thread{val src=File(cacheDir,"backup.tmp");val dst=File(cacheDir,"messages.tmp");dst.delete()
 try{contentResolver.openInputStream(uri)!!.use{input->src.outputStream().use{out->val buf=ByteArray(65536);var total=0L;while(true){val n=input.read(buf);if(n<0)break;total+=n;require(total<=1024L*1024*1024){"Backup maksimal 1 GiB"};out.write(buf,0,n)}}}
 runOnUiThread{status.text="Mendekripsi dan memverifikasi backup..."}
 val bytes=if(k.isNotBlank())Crypto.hex(k) else Crypto.fileKey(contentResolver.openInputStream(requireNotNull(f))!!.use{it.readBytes()})
 try{Crypto.decrypt(src,dst,bytes,fmt)}finally{bytes.fill(0)}
 val database=SQLiteDatabase.openDatabase(dst.path,null,SQLiteDatabase.OPEN_READONLY)
 val tables=mutableSetOf<String>();database.rawQuery("SELECT name FROM sqlite_master WHERE type='table'",null).use{while(it.moveToNext())tables.add(it.getString(0))}
 table=if("message" in tables)"message" else "messages";val cols=mutableSetOf<String>();database.rawQuery("PRAGMA table_info("+table+")",null).use{while(it.moveToNext())cols.add(it.getString(1))}
 msg=if("text_data" in cols)"text_data" else "data";sender=if("key_remote_jid" in cols)"key_remote_jid" else if("chat_row_id" in cols)"chat_row_id" else error("Skema chat tidak didukung");outgoing=if("from_me" in cols)"from_me" else if("key_from_me" in cols)"key_from_me" else "0"
 db=database;runOnUiThread{busy=false;key.text.clear();keyFile=null;selected=null;page=0;query="";render("Chats")}
 }catch(e:Exception){dst.delete();runOnUiThread{busy=false;status.text=e.message?:"Gagal membuka backup"}}finally{src.delete()}
 }.start()}
 private fun search(){val input=EditText(this).apply{hint="Cari pesan";setText(query);setTextColor(fg)};body.addView(input);button(body,"Cari"){query=input.text.toString();page=0;render("Chats")}}
 private fun chats(){val d=db?:run{body.addView(text("Belum ada backup terbuka",20,true));button(body,"Import backup"){render("Home")};return}
 try{if(selected==null){body.addView(text("Percakapan",26,true));search();val args=if(query.isBlank()) emptyArray<String>() else arrayOf("%"+query+"%");val filter=if(query.isBlank())"" else " AND "+msg+" LIKE ?"
 d.rawQuery("SELECT CAST("+sender+" AS TEXT),MAX(timestamp),COUNT(*) FROM "+table+" WHERE "+msg+" IS NOT NULL AND "+sender+" IS NOT NULL"+filter+" GROUP BY "+sender+" ORDER BY MAX(timestamp) DESC LIMIT 50 OFFSET "+page*50,args).use{while(it.moveToNext()){val id=it.getString(0);val c=card(body);c.addView(text("●  "+id,17,true));c.addView(text(it.getLong(2).toString()+" pesan • "+java.util.Date(it.getLong(1))));c.setOnClickListener{selected=id;page=0;render("Chats")}}}
 }else{button(body,"‹ Daftar percakapan"){selected=null;page=0;render("Chats")};body.addView(text(selected!!,22,true));search();val args=mutableListOf(selected!!);val filter=if(query.isBlank())"" else {args.add("%"+query+"%");" AND "+msg+" LIKE ?"}
 d.rawQuery("SELECT timestamp,"+msg+","+outgoing+" FROM "+table+" WHERE CAST("+sender+" AS TEXT)=? AND "+msg+" IS NOT NULL"+filter+" ORDER BY timestamp DESC LIMIT 50 OFFSET "+page*50,args.toTypedArray()).use{while(it.moveToNext()){val row=LinearLayout(this);val mine=it.getInt(2)==1;row.gravity=if(mine)5 else 3;val bubble=column();bubble.background=rounded(if(mine)if(dark)green else Color.rgb(209,250,229) else panel,16);bubble.setPadding(dp(12),dp(8),dp(12),dp(8));bubble.addView(text(it.getString(1),15).apply{setTextIsSelectable(true)});bubble.addView(text(java.text.SimpleDateFormat("dd MMM yyyy HH:mm",java.util.Locale.getDefault()).format(java.util.Date(it.getLong(0))),11));row.addView(bubble,LinearLayout.LayoutParams((resources.displayMetrics.widthPixels*0.72).toInt(),-2));body.addView(row,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(8)})}}}
 if(page>0)button(body,"Halaman sebelumnya"){page--;render("Chats")};button(body,"Halaman berikutnya"){page++;render("Chats")}
 }catch(e:Exception){body.addView(text(e.message?:"Skema tidak didukung"))}}
 private fun stats(){body.addView(text("Statistik backup",26,true));val d=db?:return;try{d.rawQuery("SELECT COUNT(*),COUNT(DISTINCT "+sender+") FROM "+table+" WHERE "+msg+" IS NOT NULL",null).use{if(it.moveToFirst()){val c=card(body);c.addView(text(it.getLong(0).toString(),30,true));c.addView(text("Pesan teks"));val a=card(body);a.addView(text(it.getLong(1).toString(),30,true));a.addView(text("Percakapan"))}}}catch(e:Exception){body.addView(text("Statistik tidak tersedia"))}}
 private fun settings(){body.addView(text("Pengaturan",26,true));button(body,if(dark)"Gunakan light mode" else "Gunakan dark mode"){dark=!dark;getPreferences(0).edit().putBoolean("dark",dark).apply();render("Settings")};button(body,"Tutup backup & hapus cache"){db?.close();db=null;File(cacheDir,"messages.tmp").delete();backup=null;keyFile=null;fileName="Belum ada backup";size=0;render("Home")};body.addView(text("Offline • Screenshot diblokir • Database sementara disimpan di cache privat aplikasi."))}
 override fun onDestroy(){if(!busy){db?.close();File(cacheDir,"messages.tmp").delete()};super.onDestroy()}
}