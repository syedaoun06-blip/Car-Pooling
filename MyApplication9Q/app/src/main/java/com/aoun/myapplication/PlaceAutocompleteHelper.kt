package com.aoun.myapplication

import android.content.Context
import android.location.Geocoder
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.Filter
import android.widget.Filterable
import org.json.JSONArray
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

object PlaceAutocompleteHelper {

    fun setupAutocomplete(
        context: Context,
        autoCompleteTextView: AutoCompleteTextView,
        onPlaceSelected: (PlaceSuggestion) -> Unit
    ) {
        val adapter = PlaceAutocompleteAdapter(context)
        autoCompleteTextView.setAdapter(adapter)
        autoCompleteTextView.setOnItemClickListener { parent, _, position, _ ->
            val suggestion = parent.getItemAtPosition(position) as? PlaceSuggestion
            if (suggestion != null) {
                onPlaceSelected(suggestion)
            }
        }
    }

    fun searchPlaces(query: String): List<PlaceSuggestion> {
        val list = ArrayList<PlaceSuggestion>()
        var connection: HttpURLConnection? = null
        try {
            val encodedQuery = URLEncoder.encode(query, "UTF-8")
            val urlString = "https://nominatim.openstreetmap.org/search?format=json&q=$encodedQuery&limit=5"
            val url = URL(urlString)
            connection = url.openConnection() as HttpURLConnection
            connection.apply {
                requestMethod = "GET"
                setRequestProperty("User-Agent", "MyCarpoolApp/1.0 (contact: carpoolapp@example.com)")
                connectTimeout = 5000
                readTimeout = 5000
            }

            val responseCode = connection.responseCode
            if (responseCode == HttpURLConnection.HTTP_OK) {
                val reader = BufferedReader(InputStreamReader(connection.inputStream))
                val response = StringBuilder()
                var line: String?
                while (reader.readLine().also { line = it } != null) {
                    response.append(line)
                }
                reader.close()

                val jsonArray = JSONArray(response.toString())
                for (i in 0 until jsonArray.length()) {
                    val obj = jsonArray.getJSONObject(i)
                    val displayName = obj.optString("display_name", "")
                    val lat = obj.optDouble("lat", 0.0)
                    val lon = obj.optDouble("lon", 0.0)
                    if (displayName.isNotEmpty()) {
                        list.add(PlaceSuggestion(displayName, lat, lon))
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            connection?.disconnect()
        }
        return list
    }

    // Geocoder fallback
    fun getCoordinatesFromAddress(context: Context, addressStr: String): PlaceSuggestion? {
        if (addressStr.isEmpty()) return null
        try {
            val geocoder = Geocoder(context, Locale.getDefault())
            val addresses = geocoder.getFromLocationName(addressStr, 1)
            if (!addresses.isNullOrEmpty()) {
                val address = addresses[0]
                return PlaceSuggestion(addressStr, address.latitude, address.longitude)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return null
    }

    fun reverseGeocode(lat: Double, lng: Double): String? {
        var connection: HttpURLConnection? = null
        try {
            val urlString = "https://nominatim.openstreetmap.org/reverse?format=json&lat=$lat&lon=$lng&zoom=10"
            val url = URL(urlString)
            connection = url.openConnection() as HttpURLConnection
            connection.apply {
                requestMethod = "GET"
                setRequestProperty("User-Agent", "MyCarpoolApp/1.0 (contact: carpoolapp@example.com)")
                connectTimeout = 5000
                readTimeout = 5000
            }
            if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                val reader = java.io.BufferedReader(java.io.InputStreamReader(connection.inputStream))
                val response = StringBuilder()
                var line: String?
                while (reader.readLine().also { line = it } != null) {
                    response.append(line)
                }
                reader.close()

                val json = org.json.JSONObject(response.toString())
                val addressObj = json.optJSONObject("address")
                if (addressObj != null) {
                    return addressObj.optString("city", null)
                        ?: addressObj.optString("town", null)
                        ?: addressObj.optString("village", null)
                        ?: addressObj.optString("suburb", null)
                        ?: addressObj.optString("county", null)
                        ?: addressObj.optString("state", null)
                }
                val displayName = json.optString("display_name", "")
                if (displayName.isNotEmpty()) {
                    return displayName.split(",").firstOrNull()?.trim()
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            connection?.disconnect()
        }
        return null
    }
}

class PlaceAutocompleteAdapter(context: Context) :
    ArrayAdapter<PlaceSuggestion>(context, android.R.layout.simple_dropdown_item_1line), Filterable {
    
    private val suggestions = ArrayList<PlaceSuggestion>()

    override fun getCount(): Int = suggestions.size

    override fun getItem(position: Int): PlaceSuggestion? {
        return if (position >= 0 && position < suggestions.size) suggestions[position] else null
    }

    override fun getFilter(): Filter {
        return object : Filter() {
            override fun performFiltering(constraint: CharSequence?): FilterResults {
                val results = FilterResults()
                if (!constraint.isNullOrEmpty()) {
                    val list = PlaceAutocompleteHelper.searchPlaces(constraint.toString())
                    results.values = list
                    results.count = list.size
                }
                return results
            }

            @Suppress("UNCHECKED_CAST")
            override fun publishResults(constraint: CharSequence?, results: FilterResults?) {
                suggestions.clear()
                if (results != null && results.count > 0) {
                    val list = results.values as? List<PlaceSuggestion>
                    if (list != null) {
                        suggestions.addAll(list)
                    }
                    notifyDataSetChanged()
                } else {
                    notifyDataSetInvalidated()
                }
            }
        }
    }
}
