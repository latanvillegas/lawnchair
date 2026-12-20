package app.lawnchair.search.algorithms.engine.provider.web

import android.content.Context
import android.net.Uri
import android.util.Log
import app.lawnchair.preferences2.PreferenceManager2
import app.lawnchair.preferences2.firstCached
import com.android.launcher3.R
import java.io.IOException
import kotlin.coroutines.resume
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Response
import okhttp3.Request
import org.json.JSONArray

/**
 * A WebSearchProvider that uses user-defined URLs for searching and suggestions.
 */
object CustomWebSearchProvider : WebSearchProvider {
    private const val TAG = "CustomWebSearchProvider"

    override val id: String = "custom"

    /**
     * The label for this search provider.
     *
     * This label is dynamic. If the user provides a name for the custom search provider,
     * that name will be used. Otherwise, a default label will be used.
     *
     * Note: This property returns a raw [String], not a `@StringRes`. The UI layer
     * is responsible for handling this and displaying the appropriate string resource
     * if the user-provided name is not available.
     *
     * For simplicity in the [WebSearchProvider] interface, this property points to a
     * generic string resource ([R.string.search_provider_custom]) as a fallback.
     */
    override val label: Int = R.string.search_provider_custom

    override val iconRes: Int = R.drawable.ic_search

    private var searchUrlTemplate: String = ""
    private var suggestionsUrlTemplate: String = ""
    private var displayName: String = ""
    private val okHttpClient = OkHttpClient()

    fun getDisplayName(): String = displayName

    override fun configure(context: Context): WebSearchProvider {
        val prefs = PreferenceManager2.getInstance(context)
        searchUrlTemplate = prefs.webSuggestionProviderUrl.firstCached()
        suggestionsUrlTemplate = prefs.webSuggestionProviderSuggestionsUrl.firstCached()
        displayName = prefs.webSuggestionProviderName.firstCached()
        return this
    }

    override fun getSuggestions(query: String): Flow<List<String>> = flow {
        if (query.isBlank() || suggestionsUrlTemplate.isBlank()) {
            emit(emptyList())
            return@flow
        }

        try {
            val encodedQuery = Uri.encode(query)
            val url = suggestionsUrlTemplate.replace("%s", encodedQuery)

            val request = Request.Builder().url(url).build()
            val suggestions = suspendCancellableCoroutine<List<String>> { continuation ->
                val call = okHttpClient.newCall(request)
                continuation.invokeOnCancellation { call.cancel() }
                call.enqueue(object : Callback {
                    override fun onFailure(call: Call, e: IOException) {
                        continuation.resume(emptyList())
                    }

                    override fun onResponse(call: Call, response: Response) {
                        val results = response.use {
                            if (!continuation.isActive || !it.isSuccessful) {
                                emptyList()
                            } else {
                                runCatching { parseOpenSearchResponse(it.body.string()) }
                                    .getOrDefault(emptyList())
                            }
                        }
                        continuation.resume(results)
                    }
                })
            }
            emit(suggestions)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Exception text may contain the user's custom URL and query.
            Log.w(TAG, "Error during suggestion retrieval")
            emit(emptyList())
        }
    }.flowOn(Dispatchers.IO)

    override fun getSearchUrl(query: String): String {
        if (searchUrlTemplate.isBlank()) {
            // Fallback to a default search engine if the user's template is invalid.
            return GoogleWebSearchProvider.getSearchUrl(query)
        }
        val encodedQuery = Uri.encode(query)
        return searchUrlTemplate.replace("%s", encodedQuery)
    }

    private fun parseOpenSearchResponse(responseBody: String): List<String> {
        return try {
            val jsonArray = JSONArray(responseBody)
            val suggestionsArray = jsonArray.getJSONArray(1)
            (0 until suggestionsArray.length()).map { suggestionsArray.getString(it) }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to parse custom provider response")
            emptyList()
        }
    }

    override fun toString(): String = id
}
