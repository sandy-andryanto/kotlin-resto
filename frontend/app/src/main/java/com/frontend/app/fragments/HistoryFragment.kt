/**
 * This file is part of the Sandy Andryanto Sandy Resto Application.
 *
 * @author Sandy Andryanto <sandy.andryanto.official@gmail.com>
 * @copyright 2025
 *
 * For the full copyright and license information,
 * please view the LICENSE.md file that was distributed
 * with this source code.
 */

package com.frontend.app.fragments

import android.net.Uri
import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.text.TextWatcher
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.facebook.shimmer.ShimmerFrameLayout
import com.frontend.app.R
import com.frontend.app.adapters.OrderHistoryAdapter
import com.frontend.app.helpers.AppHelper
import com.frontend.app.response.OrderResponse
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import okhttp3.Call
import okhttp3.Callback
import okhttp3.Response
import java.io.IOException
import android.text.Editable
import androidx.core.widget.NestedScrollView

// TODO: Rename parameter arguments, choose names that match
// the fragment initialization parameters, e.g. ARG_ITEM_NUMBER
private const val ARG_PARAM1 = "param1"
private const val ARG_PARAM2 = "param2"

/**
 * A simple [Fragment] subclass.
 * Use the [HistoryFragment.newInstance] factory method to
 * create an instance of this fragment.
 */
class HistoryFragment : Fragment() {
    // TODO: Rename and change types of parameters
    private var param1: String? = null
    private var param2: String? = null
    private var _page: Int = 1
    private var _limit: Int = 10
    private var _search: String? = null
    private var loadingPage: Boolean = false
    private var hasMore: Boolean = true
    private var historyAdapter: OrderHistoryAdapter? = null

    var page: Int
        get() = _page
        set(value) {
            _page = value
        }

    var limit: Int
        get() = _limit
        set(value) {
            _limit = value
        }

    var search: String?
        get() = _search
        set(value) {
            _search = value
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        arguments?.let {
            param1 = it.getString(ARG_PARAM1)
            param2 = it.getString(ARG_PARAM2)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        // Inflate the layout for this fragment
        return inflater.inflate(R.layout.fragment_history, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val searchEditText = view.findViewById<EditText>(R.id.searchEditText)
        val handler = Handler(Looper.getMainLooper())
        var workRunnable: Runnable? = null
        searchEditText.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                // cancel previous runnable
                workRunnable?.let { handler.removeCallbacks(it) }
            }

            override fun afterTextChanged(s: Editable?) {
                workRunnable = Runnable {
                    if (!isAdded) return@Runnable
                    search = s.toString().trim().ifEmpty { null }
                    loadData(view, reset = true)
                }
                handler.postDelayed(workRunnable!!, 500) // Delay in ms
            }
        })

        val scrollView = view.findViewById<NestedScrollView>(R.id.mainContent)
        scrollView.setOnScrollChangeListener { _, _, scrollY, _, _ ->
            val content = scrollView.getChildAt(0)
            val diff = content.bottom - (scrollView.height + scrollY)
            // next page when the user reaches the end (only one request at a time,
            // and only while the server still has rows)
            if (diff <= 0 && !loadingPage && hasMore) {
                loadData(view, reset = false)
            }
        }

        loadData(view, reset = true)
    }

    // reset = first page (new search / first open): replaces the list.
    // otherwise the next page is appended to the list (the old code replaced the
    // whole list and its page counter ran away past the last page).
    private fun loadData(view: View, reset: Boolean) {
        if (loadingPage && !reset) return

        val shimmerLoader = view.findViewById<ShimmerFrameLayout>(R.id.shimmerContent)
        val recyclerView = view.findViewById<RecyclerView>(R.id.recyclerOrder)
        val mainContent = view.findViewById<NestedScrollView>(R.id.mainContent)
        val ctx = requireContext()

        val requestPage = if (reset) 1 else page + 1
        val requestSearch = search
        var url = "api/history/list?limit=${limit}&page=${requestPage}"
        if (!requestSearch.isNullOrBlank()) {
            url += "&search=${Uri.encode(requestSearch)}"
        }
        val request = AppHelper.getHttpRequest(ctx, url)

        loadingPage = true
        if (reset) {
            hasMore = true
            recyclerView.layoutManager = LinearLayoutManager(ctx)
            shimmerLoader.visibility = View.VISIBLE
            shimmerLoader.startShimmer()
            mainContent.visibility = View.GONE
        }

        val type = object : TypeToken<List<OrderResponse>>() {}.type
        AppHelper.apiCall<List<OrderResponse>>(
            ctx, request, type,
            onSuccess = { data ->
                loadingPage = false
                // an answer for an older search must not overwrite the newer one
                if (requestSearch == search) {
                    page = requestPage
                    hasMore = data.size >= limit
                    if (reset || historyAdapter == null) {
                        historyAdapter = OrderHistoryAdapter(data)
                        recyclerView.adapter = historyAdapter
                    } else {
                        historyAdapter?.addAll(data)
                    }
                }
                shimmerLoader.stopShimmer()
                shimmerLoader.visibility = View.GONE
                mainContent.visibility = View.VISIBLE
            },
            onError = { message ->
                loadingPage = false
                hasMore = false
                shimmerLoader.stopShimmer()
                shimmerLoader.visibility = View.GONE
                mainContent.visibility = View.VISIBLE
                AppHelper.showToast(ctx, message, true)
            }
        )
    }

    companion object {
        /**
         * Use this factory method to create a new instance of
         * this fragment using the provided parameters.
         *
         * @param param1 Parameter 1.
         * @param param2 Parameter 2.
         * @return A new instance of fragment HistoryFragment.
         */
        // TODO: Rename and change types and number of parameters
        @JvmStatic
        fun newInstance(param1: String, param2: String) =
            HistoryFragment().apply {
                arguments = Bundle().apply {
                    putString(ARG_PARAM1, param1)
                    putString(ARG_PARAM2, param2)
                }
            }
    }
}