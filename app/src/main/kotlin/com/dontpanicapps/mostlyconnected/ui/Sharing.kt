package com.dontpanicapps.mostlyconnected.ui

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.dontpanicapps.mostlyconnected.R
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.BitMatrix
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.io.File

/** Il QR di un link: si disegna e si rilegge sul telefono, senza rete. */
object Qr {
    private const val DARK = 0xFF2E2825.toInt()
    /** Oltre questa lunghezza i quadratini diventano troppo fitti per una fotocamera: meglio il link. */
    const val COMFORTABLE = 900

    fun matrix(text: String): BitMatrix = QRCodeWriter().encode(
        text, BarcodeFormat.QR_CODE, 0, 0,
        mapOf(EncodeHintType.ERROR_CORRECTION to if (text.length < 400) ErrorCorrectionLevel.M else ErrorCorrectionLevel.L, EncodeHintType.MARGIN to 0),
    )

    /** Un biglietto da mandare o proiettare: titolo, QR e una riga che dice cosa farne. Sempre su fondo chiaro, altrimenti non si legge. */
    fun card(context: Context, link: String, title: String, footer: String): Bitmap {
        val width = 1080
        fun text(s: String, size: Float, lines: Int, bold: Boolean) = StaticLayout.Builder.obtain(s, 0, s.length, TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = DARK; textSize = size; typeface = ResourcesCompat.getFont(context, if (bold) R.font.figtree_extrabold else R.font.figtree_medium) }, width - 160)
            .setAlignment(Layout.Alignment.ALIGN_CENTER).setMaxLines(lines).setEllipsize(TextUtils.TruncateAt.END).build()
        val head = text(title, 64f, 2, bold = true)
        val foot = text(footer, 38f, 3, bold = false)
        val side = 860
        val top = 80 + head.height + 50
        val out = Bitmap.createBitmap(width, top + side + 50 + foot.height + 80, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        c.drawColor(android.graphics.Color.WHITE)
        c.save(); c.translate(80f, 80f); head.draw(c); c.restore()
        val m = matrix(link)
        // Moduli interi, senza sfumature: un QR sfocato si legge male dopo la compressione di una chat.
        val cell = side / m.width
        val left = (width - cell * m.width) / 2
        val paint = Paint().apply { color = DARK }
        val y0 = top + (side - cell * m.height) / 2
        for (y in 0 until m.height) for (x in 0 until m.width) if (m[x, y]) c.drawRect(RectF((left + x * cell).toFloat(), (y0 + y * cell).toFloat(), (left + (x + 1) * cell).toFloat(), (y0 + (y + 1) * cell).toFloat()), paint)
        c.save(); c.translate(80f, (top + side + 50).toFloat()); foot.draw(c); c.restore()
        return out
    }

    /** Il testo di un QR dentro un'immagine, o null. */
    fun read(image: Bitmap): String? {
        val pixels = IntArray(image.width * image.height)
        image.getPixels(pixels, 0, image.width, 0, 0, image.width, image.height)
        val source = RGBLuminanceSource(image.width, image.height, pixels)
        val hints = mapOf(DecodeHintType.TRY_HARDER to true)
        // Prima com'è, poi in negativo: qualcuno manda la foto di uno schermo scuro.
        for (s in listOf(source, source.invert())) runCatching { return QRCodeReader().decode(BinaryBitmap(HybridBinarizer(s)), hints).text }
        return null
    }

    fun read(context: Context, uri: Uri): String? = runCatching {
        fun open() = context.contentResolver.openInputStream(uri)!!
        val size = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        open().use { BitmapFactory.decodeStream(it, null, size) }
        var step = 1
        while (maxOf(size.outWidth, size.outHeight) / step > 2000) step *= 2
        open().use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = step }) }?.let(::read)
    }.getOrNull()
}

/** Invio alle altre app del telefono: messaggi, posta, archivi. Sceglie sempre il giocatore a chi. */
object Sharing {
    private const val FOLDER = "condivisi"

    fun text(context: Context, text: String) = send(context, Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text))

    fun image(context: Context, image: Bitmap, text: String, name: String) {
        val uri = file(context, "$name.png") { out -> image.compress(Bitmap.CompressFormat.PNG, 100, out) }
        // Chi non sa mostrare testo e immagine insieme tiene almeno l'immagine, che contiene tutto.
        send(context, Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_TEXT, text), uri)
    }

    fun csv(context: Context, text: String, name: String) =
        send(context, Intent(Intent.ACTION_SEND).setType("text/csv").putExtra(Intent.EXTRA_SUBJECT, name), file(context, "$name.csv") { it.write(text.toByteArray()) })

    private fun file(context: Context, name: String, write: (java.io.OutputStream) -> Unit): Uri {
        val folder = File(context.cacheDir, FOLDER).apply { mkdirs() }
        // Resta solo l'ultimo invio per tipo: il resto non serve più.
        folder.listFiles()?.filter { System.currentTimeMillis() - it.lastModified() > 24 * 3600_000L }?.forEach { it.delete() }
        val f = File(folder, name.replace(Regex("[^\\p{L}\\p{N} ._-]"), "").trim().ifBlank { "mostly-connected" })
        f.outputStream().use(write)
        return FileProvider.getUriForFile(context, context.packageName + ".files", f)
    }

    private fun send(context: Context, intent: Intent, uri: Uri? = null) {
        if (uri != null) {
            intent.putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            // Serve anche all'anteprima nel foglio di condivisione.
            intent.clipData = ClipData.newRawUri(null, uri)
        }
        context.startActivity(Intent.createChooser(intent, null))
    }
}

/** La fotocamera è quella di Google Play Services: l'app non chiede il permesso di usarla. */
object Scanner {
    fun start(context: Context, onText: (String) -> Unit, onFail: () -> Unit) = runCatching {
        val scanner = GmsBarcodeScanning.getClient(context, GmsBarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).enableAutoZoom().build())
        scanner.startScan().addOnSuccessListener { it.rawValue?.let(onText) ?: onFail() }.addOnFailureListener { onFail() }
        Unit
    }.getOrElse { onFail() }
}
