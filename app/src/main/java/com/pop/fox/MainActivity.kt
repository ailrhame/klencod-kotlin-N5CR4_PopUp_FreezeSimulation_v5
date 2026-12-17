private fun generateLink(
    name: EditText,
    target: EditText,
    linkType: Spinner,
    count: EditText,
    mode: Spinner,
    unique: EditText,
    repeat: EditText,
    pause: Spinner,
    duration: EditText,
    customMessage: EditText
) {
    val typeIndex = linkType.selectedItemPosition
    val typeName = LINK_TYPE_VALUES.getOrElse(typeIndex) { "alerts" }
    val isAlerts = typeName == "alerts"

    val durationSeconds = duration.text.toString().toIntOrNull() ?: 0
    val customMsg = customMessage.text.toString().trim()

    if (!isAlerts && durationSeconds !in 1..600) {
        toast("أدخل مدة بين 1 و600 ثانية")
        duration.requestFocus()
        return
    }

    val total = count.text.toString().toIntOrNull() ?: 0
    if (isAlerts && total !in 1..30) {
        toast("اختر عدداً بين 1 و30")
        return
    }

    val destination = normalizeUrl(target.text.toString())
    if (target.text.toString().isNotBlank() && destination.isEmpty()) {
        toast("أدخل رابط وجهة صحيحاً أو اترك الخانة فارغة")
        return
    }

    val uniqueLines = unique.text.toString().lines().map { it.trim() }.filter { it.isNotEmpty() }
    val repeatedMessage = repeat.text.toString().trim()

    if (isAlerts && repeatedMessage.isEmpty() && uniqueLines.isEmpty()) {
        toast("أدخل رسالة واحدة على الأقل")
        return
    }

    val payload = JSONObject()
        .put("name", name.text.toString().trim().ifEmpty { "Pop-up" })
        .put("type", typeName)
        .put("url", destination)

    if (isAlerts) {
        val messages = if (mode.selectedItemPosition == 1) {
            JSONArray()
        } else {
            JSONArray(uniqueLines)
        }
        val finalRepeat = if (repeatedMessage.isNotEmpty()) {
            repeatedMessage
        } else {
            uniqueLines.lastOrNull().orEmpty()
        }

        payload
            .put("messages", messages)
            .put("repeat", finalRepeat)
            .put("count", total)
            .put("pause", pause.selectedItemPosition)
            .put("image", selectedImageData)
            .put("duration", 0)
            .put("customMessage", "")
    } else {
        // تجميد/انهيار/إغراق — لا نحمّل الصورة ولا الرسائل في الرابط
        // حتى لا يتجاوز طول URL حدود المتصفح (٨ كيلوبايت على الجوال)
        payload
            .put("duration", durationSeconds)
            .put("customMessage", customMsg)
            .put("messages", JSONArray())
            .put("repeat", "")
            .put("count", 0)
            .put("pause", 0)
            .put("image", "")
    }

    val encoded = Base64.encodeToString(
        payload.toString().toByteArray(StandardCharsets.UTF_8),
        Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
    )

    val slug = name.text.toString().trim().ifEmpty { "Pop-up" }

    generatedLink = Uri.parse(pagesBaseUrl)
        .buildUpon()
        .appendQueryParameter("name", slug)
        .appendQueryParameter("payload", encoded)
        .build()
        .toString()

    linkView.text = generatedLink
    copyButton.visibility = View.VISIBLE
    shareButton.visibility = View.VISIBLE
    toast("تم إنشاء الرابط — النوع: $typeName")
}