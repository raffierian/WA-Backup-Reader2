package id.wabackup.reader
import java.io.*
import java.util.zip.InflaterInputStream
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
object Crypto {
 fun hex(s:String):ByteArray { val v=s.filterNot { it.isWhitespace() }; require(v.matches(Regex("[0-9a-fA-F]{64}"))) { "Key harus 64 karakter hex" }; return ByteArray(32){v.substring(it*2,it*2+2).toInt(16).toByte()} }
 fun fileKey(b:ByteArray):ByteArray {
  if(b.size==32 || b.size==131) return b.takeLast(32).toByteArray()
  val prefix="aced0005757200025b42acf317f8060854e00200007870".chunked(2).map{it.toInt(16).toByte()}.toByteArray()
  if(b.size>=27 && b.copyOfRange(0,23).contentEquals(prefix)) { val n=java.nio.ByteBuffer.wrap(b,23,4).int; if(n in listOf(32,131) && b.size==27+n) return b.takeLast(32).toByteArray() }
  return hex(b.toString(Charsets.US_ASCII))
 }
 private fun hmac(k:ByteArray,m:ByteArray)=Mac.getInstance("HmacSHA256").run { init(SecretKeySpec(k,"HmacSHA256")); doFinal(m) }
 fun derive(k:ByteArray)=hmac(hmac(ByteArray(32),k),"backup encryption".toByteArray()+byteArrayOf(1))
 private fun cipher(k:ByteArray,iv:ByteArray)=Cipher.getInstance("AES/GCM/NoPadding").apply{init(Cipher.DECRYPT_MODE,SecretKeySpec(k,"AES"),GCMParameterSpec(128,iv))}
 fun decrypt(src:File,dst:File,key:ByteArray,format:String) {
  require(src.length() in 100..(32L*1024*1024)) { "Backup maksimal 32 MiB pada versi ini" }
  val b=src.readBytes(); val candidates=mutableListOf<Pair<Int,Int>>()
  if(format=="crypt12" || format=="Auto") candidates.add(67 to 51)
  if(format!="crypt12") {
   var len=0; var p=0; var shift=0
   while(p<3){val x=b[p++].toInt() and 255;len=len or ((x and 127) shl shift);if(x<128)break;shift+=7}
   for(start in listOf(p,p+1)) { val end=start+len; if(end in 20..minOf(4096,b.size-32)) for(i in start until end-16) if((b[i].toInt() and 255)==16) candidates.add(end to i+1) }
  }
  val derived=derive(key); val keys=when(format){"crypt15"->listOf(derived,key);"crypt12","crypt14"->listOf(key);else->listOf(key,derived)}
  try { for((offset,ivOffset) in candidates.distinct()) for(k in keys) for(tail in listOf(16,20,0,4)) {
   val end=b.size-tail; if(end<=offset+16 || ivOffset+16>offset)continue
   val iv=b.copyOfRange(ivOffset,ivOffset+16)
   val plain=try { cipher(k,iv).doFinal(b,offset,end-offset) } catch(_:java.security.GeneralSecurityException){continue}
   try { val signature="SQLite format 3\u0000".toByteArray(); val input=if(plain.size>=16 && plain.copyOfRange(0,16).contentEquals(signature)) ByteArrayInputStream(plain) else InflaterInputStream(ByteArrayInputStream(plain))
    input.use { stream -> val head=ByteArray(16); DataInputStream(stream).readFully(head); require(head.contentEquals(signature)); dst.outputStream().use { out -> out.write(head); val buf=ByteArray(65536); var total=16L; while(true){val n=stream.read(buf);if(n<0)break;total+=n;require(total<=512L*1024*1024){"Database terlalu besar"};out.write(buf,0,n)} } }; return
   } catch(_:Exception){dst.delete()} finally {plain.fill(0)}
  }; error("Dekripsi gagal: key tidak cocok, format belum didukung, atau backup rusak") } finally {derived.fill(0);b.fill(0)}
 }
}