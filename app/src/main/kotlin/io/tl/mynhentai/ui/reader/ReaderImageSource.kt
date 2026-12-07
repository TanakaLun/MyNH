package io.tl.mynhentai.ui.reader

import java.io.File
import java.io.IOException
import java.io.InputStream
import java.net.URI
import okhttp3.OkHttpClient
import okhttp3.Request

internal fun openReaderImage(source: String, client: OkHttpClient): InputStream {
    if (source.startsWith("file:")) return File(URI(source)).inputStream()
    val response = client.newCall(Request.Builder().url(source).build()).execute()
    if (!response.isSuccessful) {
        val code = response.code
        response.close()
        throw IOException("Image request failed: HTTP $code")
    }
    return response.body.byteStream()
}
