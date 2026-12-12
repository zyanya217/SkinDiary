package app.skindiary.data.product

import app.skindiary.domain.ProductGuess
import app.skindiary.domain.buildProductGuess
import java.io.FileNotFoundException
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

sealed interface LookupResult {
    data class Found(val guess: ProductGuess) : LookupResult
    data object NotFound : LookupResult
    data object NetworkError : LookupResult
}

/** 用條碼向 Open Beauty Facts 查產品；只有掃描當下會連網 */
class BarcodeLookupClient @Inject constructor() {
    suspend fun lookup(barcode: String): LookupResult = withContext(Dispatchers.IO) {
        if (!barcode.all { it.isDigit() }) return@withContext LookupResult.NotFound
        val url = URL("$BASE_URL/$barcode.json?fields=$FIELDS")
        val connection = url.openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            // Open Beauty Facts 要求帶上可辨識的 User-Agent
            connection.setRequestProperty("User-Agent", USER_AGENT)
            if (connection.responseCode == HttpURLConnection.HTTP_NOT_FOUND) {
                return@withContext LookupResult.NotFound
            }
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            parse(body)
        } catch (e: FileNotFoundException) {
            LookupResult.NotFound
        } catch (e: IOException) {
            LookupResult.NetworkError
        } catch (e: org.json.JSONException) {
            LookupResult.NetworkError
        } finally {
            connection.disconnect()
        }
    }

    private fun parse(body: String): LookupResult {
        val root = JSONObject(body)
        val product = root.optJSONObject("product")
        if (root.optInt("status", 0) != 1 || product == null) return LookupResult.NotFound
        val name = product.optString("product_name")
        if (name.isBlank()) return LookupResult.NotFound
        return LookupResult.Found(
            buildProductGuess(
                name = name,
                brand = product.optString("brands").substringBefore(','),
                categories = product.optString("categories"),
                ingredientsText = product.optString("ingredients_text"),
            ),
        )
    }

    private companion object {
        const val BASE_URL = "https://world.openbeautyfacts.org/api/v2/product"
        const val FIELDS = "product_name,brands,categories,ingredients_text"
        const val USER_AGENT = "SkinDiary/1.0 (Android; personal use)"
        const val TIMEOUT_MS = 10_000
    }
}
