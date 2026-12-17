
package com.pop.fox

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Base64
import android.util.Log
import android.view.Gravity
import android.view.View
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets

@Suppress("DEPRECATION")
class MainActivity : Activity() {

    companion object {
        private const val TAG = "N5CR4_IMAGE"
        private const val IMAGE_PICKER_REQUEST = 4102
        private const val MAX_IMAGE_DIMENSION = 1200
        private const val MAX_IMAGE_BYTES = 200 * 1024
    }

    private val pagesBaseUrl =
        "https://ailrhame.github.io/klencod-kotlin-N5CR4_PopUp_NativeAlerts_NoCounter_v4/"

    private var selectedImageData = ""
    private var generatedLink = ""
    private var previewBitmap: Bitmap? = null

    private lateinit var imagePreview: ImageView
    private lateinit var imageStatus: TextView
    private lateinit var removeImageButton: Button
    private lateinit var linkView: TextView
    private lateinit var copyButton: Button
    private lateinit var shareButton: Button

    private data class ProcessedImage(
        val dataUri: String,
        val preview: Bitmap
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUI()
    }

    private fun buildUI() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(42, 54, 42, 36)
        }

        val scroll = ScrollView(this)
        scroll.addView(root)
        setContentView(scroll)

        root.addView(
            TextView(this).apply {
                text = "POP-UP  @N5CR4"
                textSize = 25f
                gravity = Gravity.CENTER
                setPadding(0, 0, 0, 24)
            }
        )

        fun field(
            hintText: String,
            inputType: Int,
            lines: Int = 1
        ): EditText {
            return EditText(this).apply {
                hint = hintText
                this.inputType = inputType
                minLines = lines
                if (lines > 1) {
                    gravity = Gravity.TOP
                }
            }
        }

        fun label(value: String) {
            root.addView(
                TextView(this).apply {
                    text = value
                    textSize = 14f
                    setPadding(0, 14, 0, 2)
                }
            )
        }

        val name = field(
            "اسم الرابط (مثلاً N5CR4)",
            android.text.InputType.TYPE_CLASS_TEXT
        )

        val target = field(
            "رابط اختياري بعد انتهاء التنبيهات",
            android.text.InputType.TYPE_CLASS_TEXT or
                android.text.InputType.TYPE_TEXT_VARIATION_URI
        )

        val linkType = Spinner(this).apply {
            adapter = ArrayAdapter(
                this@MainActivity,
                android.R.layout.simple_spinner_dropdown_item,
                listOf(
                    "رابط التنبيهات الأصلية",
                    "محاكاة تجميد المتصفح — واجهة داكنة"
                )
            )
        }

        val customMessage = field(
            "الرسالة المخصصة التي ستظهر داخل المحاكاة",
            android.text.InputType.TYPE_CLASS_TEXT or
                android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE,
            4
        ).apply {
            setText("هذه محاكاة بصرية لتجميد الصفحة فقط. يمكنك إنهاؤها في أي وقت.")
        }

        val count = field(
            "عدد التنبيهات (1 إلى 30)",
            android.text.InputType.TYPE_CLASS_NUMBER
        ).apply {
            setText("8")
        }

        val mode = Spinner(this).apply {
            adapter = ArrayAdapter(
                this@MainActivity,
                android.R.layout.simple_spinner_dropdown_item,
                listOf(
                    "هجين: رسائل مختلفة ثم تكرار رسالة",
                    "رسالة واحدة مكررة فقط"
                )
            )
        }

        val unique = field(
            "الرسائل المختلفة — كل رسالة في سطر",
            android.text.InputType.TYPE_CLASS_TEXT or
                android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE,
            4
        ).apply {
            setText(
                "ماذا يحدث هنا؟\n" +
                    "تنبيه!\n" +
                    "هل أنت متأكد؟\n" +
                    "انتظر قليلاً..."
            )
        }

        val repeat = field(
            "الرسالة التي تتكرر",
            android.text.InputType.TYPE_CLASS_TEXT or
                android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE,
            2
        ).apply {
            setText("😂 لن تنتهي بهذه السرعة!")
        }

        val pause = Spinner(this).apply {
            adapter = ArrayAdapter(
                this@MainActivity,
                android.R.layout.simple_spinner_dropdown_item,
                listOf(
                    "0 ثانية",
                    "1 ثانية",
                    "2 ثانية",
                    "3 ثوانٍ",
                    "4 ثوانٍ",
                    "5 ثوانٍ"
                )
            )
            setSelection(2)
        }

        label("نوع الرابط")
        root.addView(linkType)

        label("اسم الرابط")
        root.addView(name)

        label("رسالة المحاكاة المخصصة")
        root.addView(customMessage)

        label("رابط اختياري بعد انتهاء التنبيهات")
        root.addView(target)

        label("صورة اختيارية من معرض الهاتف")

        val chooseImageButton = Button(this).apply {
            text = "اختيار صورة من الهاتف"
            setOnClickListener {
                openImagePicker()
            }
        }
        root.addView(chooseImageButton)

        imagePreview = ImageView(this).apply {
            visibility = View.GONE
            adjustViewBounds = true
            scaleType = ImageView.ScaleType.FIT_CENTER
            maxHeight = 650
            setPadding(0, 12, 0, 12)
        }
        root.addView(imagePreview)

        imageStatus = TextView(this).apply {
            text = "لم يتم اختيار صورة"
            textSize = 12f
            setPadding(0, 4, 0, 4)
        }
        root.addView(imageStatus)

        removeImageButton = Button(this).apply {
            text = "إزالة الصورة"
            visibility = View.GONE
            setOnClickListener {
                clearSelectedImage()
            }
        }
        root.addView(removeImageButton)

        label("عدد التنبيهات")
        root.addView(count)

        label("نظام الرسائل")
        root.addView(mode)

        label("الرسائل الفريدة")
        root.addView(unique)

        label("الرسالة المتكررة")
        root.addView(repeat)

        label("مدة الانتظار بين النوافذ")
        root.addView(pause)

        root.addView(
            TextView(this).apply {
                text = "روابط التنبيهات تحافظ على سلوكها الحالي. نوع محاكاة التجميد يعرض " +
                    "طبقة داكنة داخل الصفحة ورسالة مخصصة؛ لا يعلّق المتصفح ولا يعطّل أزراره، " +
                    "ويمكن إنهاؤه من زر الخروج أو بإغلاق علامة التبويب."
                textSize = 12f
                setPadding(0, 18, 0, 12)
            }
        )

        val generateButton = Button(this).apply {
            text = "إنشاء رابط التنبيهات"
        }
        root.addView(generateButton)

        label("رابط المشاركة")

        linkView = TextView(this).apply {
            setTextIsSelectable(true)
            textSize = 12f
        }
        root.addView(linkView)

        copyButton = Button(this).apply {
            text = "نسخ الرابط"
            visibility = View.GONE
        }
        root.addView(copyButton)

        shareButton = Button(this).apply {
            text = "مشاركة الرابط"
            visibility = View.GONE
        }
        root.addView(shareButton)

        generateButton.setOnClickListener {
            generateLink(
                name,
                target,
                count,
                mode,
                unique,
                repeat,
                pause,
                linkType,
                customMessage
            )
        }

        copyButton.setOnClickListener {
            if (generatedLink.isNotBlank()) {
                copy(generatedLink)
                toast("تم نسخ الرابط")
            }
        }

        shareButton.setOnClickListener {
            if (generatedLink.isNotBlank()) {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, generatedLink)
                }

                startActivity(
                    Intent.createChooser(intent, "مشاركة الرابط")
                )
            }
        }
    }

    private fun openImagePicker() {
        try {
            val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
                type = "image/*"
                addCategory(Intent.CATEGORY_OPENABLE)
            }

            startActivityForResult(
                Intent.createChooser(intent, "اختر صورة واحدة"),
                IMAGE_PICKER_REQUEST
            )
        } catch (error: Exception) {
            Log.e(TAG, "Cannot open image picker", error)
            toast("تعذر فتح معرض الصور")
        }
    }

    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (
            requestCode != IMAGE_PICKER_REQUEST ||
            resultCode != RESULT_OK
        ) {
            return
        }

        val uri = data?.data

        if (uri == null) {
            toast("لم يتم اختيار صورة")
            return
        }

        try {
            imageStatus.text = "جارٍ معالجة الصورة..."

            val processed = processImage(uri)

            selectedImageData = processed.dataUri

            previewBitmap?.let {
                if (!it.isRecycled) {
                    it.recycle()
                }
            }

            previewBitmap = processed.preview
            imagePreview.setImageBitmap(processed.preview)
            imagePreview.visibility = View.VISIBLE

            imageStatus.text = "تم اختيار الصورة بنجاح"
            removeImageButton.visibility = View.VISIBLE

            Log.i(
                TAG,
                "Image processed successfully. Data size: ${selectedImageData.length}"
            )

            toast("تم اختيار الصورة بنجاح")

        } catch (error: Exception) {
            Log.e(TAG, "Image selection failed", error)

            selectedImageData = ""
            imagePreview.setImageDrawable(null)
            imagePreview.visibility = View.GONE
            imageStatus.text = "تعذرت معالجة الصورة"
            removeImageButton.visibility = View.GONE

            toast("تعذرت قراءة الصورة. جرّب صورة أخرى")
        }
    }

    private fun processImage(uri: Uri): ProcessedImage {
        var bitmap: Bitmap? = null

        try {
            bitmap = decodeImage(uri)

            var workingBitmap = bitmap
                ?: throw IllegalStateException("Image decoder returned null")

            val largestSide = maxOf(
                workingBitmap.width,
                workingBitmap.height
            )

            if (largestSide <= 0) {
                throw IllegalArgumentException("Invalid image dimensions")
            }

            if (largestSide > MAX_IMAGE_DIMENSION) {
                val ratio =
                    MAX_IMAGE_DIMENSION.toFloat() / largestSide.toFloat()

                val newWidth =
                    (workingBitmap.width * ratio).toInt().coerceAtLeast(1)

                val newHeight =
                    (workingBitmap.height * ratio).toInt().coerceAtLeast(1)

                val resized = Bitmap.createScaledBitmap(
                    workingBitmap,
                    newWidth,
                    newHeight,
                    true
                )

                if (resized !== workingBitmap) {
                    workingBitmap.recycle()
                    workingBitmap = resized
                    bitmap = resized
                }
            }

            var quality = 80
            var outputBytes: ByteArray

            while (true) {
                val stream = ByteArrayOutputStream()

                val compressed = workingBitmap.compress(
                    Bitmap.CompressFormat.JPEG,
                    quality,
                    stream
                )

                if (!compressed) {
                    throw IllegalStateException("JPEG compression failed")
                }

                outputBytes = stream.toByteArray()

                if (outputBytes.size <= MAX_IMAGE_BYTES) {
                    break
                }

                if (quality > 50) {
                    quality -= 10
                    continue
                }

                val newWidth =
                    (workingBitmap.width * 0.8f).toInt().coerceAtLeast(1)

                val newHeight =
                    (workingBitmap.height * 0.8f).toInt().coerceAtLeast(1)

                if (
                    newWidth == workingBitmap.width ||
                    newHeight == workingBitmap.height ||
                    newWidth < 200 ||
                    newHeight < 200
                ) {
                    break
                }

                val resized = Bitmap.createScaledBitmap(
                    workingBitmap,
                    newWidth,
                    newHeight,
                    true
                )

                if (resized !== workingBitmap) {
                    workingBitmap.recycle()
                    workingBitmap = resized
                    bitmap = resized
                }

                quality = 65
            }

            if (outputBytes.isEmpty()) {
                throw IllegalStateException("Compressed image is empty")
            }

            val encoded = Base64.encodeToString(
                outputBytes,
                Base64.NO_WRAP
            )

            val dataUri = "data:image/jpeg;base64,$encoded"

            val preview = BitmapFactory.decodeByteArray(
                outputBytes,
                0,
                outputBytes.size
            ) ?: throw IllegalStateException("Cannot create image preview")

            return ProcessedImage(
                dataUri = dataUri,
                preview = preview
            )

        } catch (error: Exception) {
            Log.e(TAG, "Image conversion error", error)
            throw error
        } finally {
            bitmap?.let {
                if (!it.isRecycled) {
                    it.recycle()
                }
            }
        }
    }

    private fun decodeImage(uri: Uri): Bitmap {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(
                contentResolver,
                uri
            )

            return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                decoder.isMutableRequired = false

                val width = info.size.width
                val height = info.size.height

                if (width <= 0 || height <= 0) {
                    throw IllegalArgumentException(
                        "Invalid image dimensions: ${width}x$height"
                    )
                }

                val largestSide = maxOf(width, height)

                if (largestSide > MAX_IMAGE_DIMENSION) {
                    val ratio =
                        MAX_IMAGE_DIMENSION.toFloat() / largestSide.toFloat()

                    val targetWidth =
                        (width * ratio).toInt().coerceAtLeast(1)

                    val targetHeight =
                        (height * ratio).toInt().coerceAtLeast(1)

                    decoder.setTargetSize(
                        targetWidth,
                        targetHeight
                    )
                }
            }
        }

        return decodeLegacyImage(uri)
    }

    private fun decodeLegacyImage(uri: Uri): Bitmap {
        val bytes = contentResolver.openInputStream(uri)?.use {
            it.readBytes()
        } ?: throw IllegalStateException("Cannot open selected image")

        if (bytes.isEmpty()) {
            throw IllegalArgumentException("Selected image is empty")
        }

        val bounds = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }

        BitmapFactory.decodeByteArray(
            bytes,
            0,
            bytes.size,
            bounds
        )

        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw IllegalArgumentException("Unsupported image format")
        }

        val options = BitmapFactory.Options().apply {
            inSampleSize = calculateSampleSize(
                bounds.outWidth,
                bounds.outHeight,
                MAX_IMAGE_DIMENSION,
                MAX_IMAGE_DIMENSION
            )

            inPreferredConfig = Bitmap.Config.ARGB_8888
            inJustDecodeBounds = false
        }

        return BitmapFactory.decodeByteArray(
            bytes,
            0,
            bytes.size,
            options
        ) ?: throw IllegalArgumentException("Image decoding failed")
    }

    private fun calculateSampleSize(
        width: Int,
        height: Int,
        requestedWidth: Int,
        requestedHeight: Int
    ): Int {
        var sampleSize = 1

        if (height > requestedHeight || width > requestedWidth) {
            var halfHeight = height / 2
            var halfWidth = width / 2

            while (
                halfHeight / sampleSize >= requestedHeight &&
                halfWidth / sampleSize >= requestedWidth
            ) {
                sampleSize *= 2
            }
        }

        return sampleSize.coerceAtLeast(1)
    }

    private fun clearSelectedImage() {
        selectedImageData = ""

        imagePreview.setImageDrawable(null)
        imagePreview.visibility = View.GONE

        previewBitmap?.let {
            if (!it.isRecycled) {
                it.recycle()
            }
        }

        previewBitmap = null

        imageStatus.text = "لم يتم اختيار صورة"
        removeImageButton.visibility = View.GONE

        toast("تمت إزالة الصورة")
    }

    private fun generateLink(
        name: EditText,
        target: EditText,
        count: EditText,
        mode: Spinner,
        unique: EditText,
        repeat: EditText,
        pause: Spinner,
        linkType: Spinner,
        customMessage: EditText
    ) {
        val isFreezeSimulation = linkType.selectedItemPosition == 1
        val simulationMessage = customMessage.text.toString().trim()

        if (isFreezeSimulation && simulationMessage.isBlank()) {
            toast("أدخل الرسالة المخصصة للمحاكاة")
            customMessage.requestFocus()
            return
        }

        val total = count.text.toString().toIntOrNull() ?: 0

        if (!isFreezeSimulation && total !in 1..30) {
            toast("اختر عدداً بين 1 و30")
            return
        }

        val destination = normalizeUrl(target.text.toString())

        if (
            target.text.toString().isNotBlank() &&
            destination.isEmpty()
        ) {
            toast("أدخل رابط وجهة صحيحاً أو اترك الخانة فارغة")
            return
        }

        val uniqueLines = unique.text.toString()
            .lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val repeatedMessage = repeat.text.toString().trim()

        if (!isFreezeSimulation && repeatedMessage.isEmpty() && uniqueLines.isEmpty()) {
            toast("أدخل رسالة واحدة على الأقل")
            return
        }

        val messages = if (isFreezeSimulation || mode.selectedItemPosition == 1) {
            JSONArray()
        } else {
            JSONArray(uniqueLines)
        }

        val finalRepeat = if (isFreezeSimulation) {
            ""
        } else if (repeatedMessage.isNotEmpty()) {
            repeatedMessage
        } else {
            uniqueLines.lastOrNull().orEmpty()
        }

        val payload = JSONObject()
            .put(
                "name",
                name.text.toString().trim().ifEmpty { "Pop-up" }
            )
            .put("type", if (isFreezeSimulation) "freeze" else "alerts")
            .put("customMessage", simulationMessage)
            .put("messages", messages)
            .put("repeat", finalRepeat)
            .put("count", if (isFreezeSimulation) 1 else total)
            .put("pause", if (isFreezeSimulation) 0 else pause.selectedItemPosition)
            .put("url", destination)
            .put("image", selectedImageData)

        val encoded = Base64.encodeToString(
            payload.toString().toByteArray(StandardCharsets.UTF_8),
            Base64.URL_SAFE or
                Base64.NO_WRAP or
                Base64.NO_PADDING
        )

        val slug = name.text.toString().trim().ifEmpty {
            "Pop-up"
        }

        generatedLink = Uri.parse(pagesBaseUrl)
            .buildUpon()
            .appendQueryParameter("name", slug)
            .appendQueryParameter("payload", encoded)
            .build()
            .toString()

        linkView.text = generatedLink

        copyButton.visibility = View.VISIBLE
        shareButton.visibility = View.VISIBLE

        toast(if (isFreezeSimulation) "تم إنشاء رابط محاكاة التجميد" else "تم إنشاء الرابط")
    }

    private fun normalizeUrl(raw: String): String {
        val value = raw.trim()

        if (value.isEmpty()) {
            return ""
        }

        val candidate = if (
            value.startsWith("http://", true) ||
            value.startsWith("https://", true)
        ) {
            value
        } else {
            "https://$value"
        }

        return try {
            val uri = Uri.parse(candidate)

            if (
                (uri.scheme == "http" || uri.scheme == "https") &&
                !uri.host.isNullOrBlank()
            ) {
                uri.toString()
            } else {
                ""
            }
        } catch (error: Exception) {
            ""
        }
    }

    private fun copy(value: String) {
        val clipboard =
            getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager

        clipboard.setPrimaryClip(
            ClipData.newPlainText("Pop-up link", value)
        )
    }

    private fun toast(message: String) {
        Toast.makeText(
            this,
            message,
            Toast.LENGTH_SHORT
        ).show()
    }

    override fun onDestroy() {
        super.onDestroy()

        previewBitmap?.let {
            if (!it.isRecycled) {
                it.recycle()
            }
        }

        previewBitmap = null
    }
}