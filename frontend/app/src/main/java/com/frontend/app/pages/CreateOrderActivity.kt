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

package com.frontend.app.pages

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewTreeObserver
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.Button
import android.widget.EditText
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.addTextChangedListener
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.facebook.shimmer.ShimmerFrameLayout
import com.frontend.app.R
import com.frontend.app.adapters.MenuOrderAdapter
import com.frontend.app.adapters.MenuOrderHandleAdapter
import com.frontend.app.helpers.AppHelper
import com.frontend.app.requests.CartLineRequest
import com.frontend.app.requests.OrderRequest
import com.frontend.app.response.CartResponse
import com.frontend.app.response.ErrorResponse
import com.frontend.app.response.OrderInitResponse
import com.frontend.app.response.ProductResponse
import com.frontend.app.response.SuccessResponse
import com.frontend.app.response.TableResponse
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.chip.Chip
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.google.gson.Gson
import okhttp3.Call
import okhttp3.Callback
import okhttp3.Response
import java.io.IOException

class CreateOrderActivity : AppCompatActivity() {

    private lateinit var viewMenu: View
    private lateinit var viewOrder: View
    private lateinit var viewCheckOut: View
    private var _tables: List<TableResponse> = mutableListOf()
    private var _cart: MutableList<CartResponse> = mutableListOf()
    private var _menuOriginals: List<ProductResponse> = emptyList()
    private var _filtered: String = "all"
    private var _orderNumber: String = ""
    private val orderTypeOptions = listOf("Dine In", "Take Away")
    private var selectedOrderType: String? = null
    private var selectedTableNumber: String? = null

    var tables: List<TableResponse>
        get() = _tables
        set(value) {
            _tables = value
        }

    var cart: MutableList<CartResponse>
        get() = _cart
        set(value) {
            _cart = value
        }

    var orderNumber: String
        get() = _orderNumber
        set(value) {
            _orderNumber = value
        }

    var menuOriginals: List<ProductResponse>
        get() = _menuOriginals
        set(value) {
            _menuOriginals = value
        }

    var filtered: String
        get() = _filtered
        set(value) {
            _filtered = value
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        supportActionBar?.hide()
        setContentView(R.layout.activity_create_order)

        val btnSubmit = findViewById<Button>(R.id.btnSubmit)
        val recyclerProduct = findViewById<RecyclerView>(R.id.recyclerProduct)
        val recyclerOrderDetail = findViewById<RecyclerView>(R.id.recyclerOrderDetail)
        val btnBackClicked = findViewById<Button>(R.id.btnCloseOrder)
        val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNavOrder)
        val chipAppetizer = findViewById<Chip>(R.id.chipAppetizer)
        val chipMainCourse = findViewById<Chip>(R.id.chipMainCourse)
        val chipDessert = findViewById<Chip>(R.id.chipDessert)
        val chipAll = findViewById<Chip>(R.id.chipAll)
        val searchEditText = findViewById<EditText>(R.id.searchEditText)
        val selectedColor = "#FFA500"
        val txtCustomerNameLayout = findViewById<TextInputLayout>(R.id.txtCustomerNameLayout)
        val txtCustomerName = findViewById<TextInputEditText>(R.id.txtCustomerName)
        val optionOrderTypeLayout = findViewById<TextInputLayout>(R.id.optionOrderTypeLayout)
        val optionOrderType = findViewById<AutoCompleteTextView>(R.id.optionOrderType)
        val optionTableNumberLayout = findViewById<TextInputLayout>(R.id.optionTableNumberLayout)
        val optionTableNumber = findViewById<AutoCompleteTextView>(R.id.optionTableNumber)

        viewMenu = findViewById(R.id.viewMenu)
        viewOrder = findViewById(R.id.viewOrder)
        viewCheckOut = findViewById(R.id.viewCheckOut)

        recyclerProduct.layoutManager = LinearLayoutManager(this@CreateOrderActivity)
        recyclerOrderDetail.layoutManager = LinearLayoutManager(this@CreateOrderActivity)

        btnBackClicked.setOnClickListener {
            AppHelper.openMain(this, "order")
        }

        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_order_menu -> showOnly(viewMenu)
                R.id.nav_order_detail -> showOnly(viewOrder)
                R.id.nav_order_checkout -> showOnly(viewCheckOut)
            }
            true
        }

        btnSubmit.setOnClickListener {

            optionOrderTypeLayout.error = ""
            optionTableNumberLayout.error = ""
            txtCustomerNameLayout.error = ""

            var isValid = true
            val customer = txtCustomerName.text.toString()

            if (selectedOrderType == null) {
                optionOrderTypeLayout.error = "Order type is required"
                isValid = false
            }

            if(selectedOrderType == "Dine In" && selectedTableNumber == null){
                optionTableNumberLayout.error = "Table number is required"
                isValid = false
            }

            if(customer.trim().length < 6){
                txtCustomerNameLayout.error = "Customer name must be at least 6 characters"
                isValid = false
            } else if (customer.trim().length > 50) {
                txtCustomerNameLayout.error = "Customer name must be at most 50 characters"
                isValid = false
            }

            if (isValid) {
                showConfirmationDialog()
            }
        }

        chipAppetizer.setOnClickListener {
            filtered = "Appetizer"
            chipAppetizer.chipBackgroundColor =
                ColorStateList.valueOf(Color.parseColor(selectedColor))
            chipMainCourse.chipBackgroundColor = ColorStateList.valueOf(Color.parseColor("#C71585"))
            chipDessert.chipBackgroundColor = ColorStateList.valueOf(Color.parseColor("#808000"))
            chipAll.chipBackgroundColor = ColorStateList.valueOf(Color.parseColor("#2F4F4F"))
            val filtered = menuOriginals.filter { it.category == "Appetizer" }
            recyclerProduct.adapter = MenuOrderAdapter(filtered) { item -> handleClicked(item) }
        }

        chipMainCourse.setOnClickListener {
            filtered = "Main Course"
            chipAppetizer.chipBackgroundColor = ColorStateList.valueOf(Color.parseColor("#0000CD"))
            chipMainCourse.chipBackgroundColor =
                ColorStateList.valueOf(Color.parseColor(selectedColor))
            chipDessert.chipBackgroundColor = ColorStateList.valueOf(Color.parseColor("#808000"))
            chipAll.chipBackgroundColor = ColorStateList.valueOf(Color.parseColor("#2F4F4F"))
            val filtered = menuOriginals.filter { it.category == "Main Course" }
            recyclerProduct.adapter = MenuOrderAdapter(filtered) { item -> handleClicked(item) }
        }

        chipDessert.setOnClickListener {
            filtered = "Dessert"
            chipAppetizer.chipBackgroundColor = ColorStateList.valueOf(Color.parseColor("#0000CD"))
            chipMainCourse.chipBackgroundColor = ColorStateList.valueOf(Color.parseColor("#C71585"))
            chipDessert.chipBackgroundColor =
                ColorStateList.valueOf(Color.parseColor(selectedColor))
            chipAll.chipBackgroundColor = ColorStateList.valueOf(Color.parseColor("#2F4F4F"))
            val filtered = menuOriginals.filter { it.category == "Dessert" }
            recyclerProduct.adapter = MenuOrderAdapter(filtered) { item -> handleClicked(item) }
        }

        chipAll.setOnClickListener {
            filtered = "All"
            chipAppetizer.chipBackgroundColor = ColorStateList.valueOf(Color.parseColor("#0000CD"))
            chipMainCourse.chipBackgroundColor = ColorStateList.valueOf(Color.parseColor("#C71585"))
            chipDessert.chipBackgroundColor = ColorStateList.valueOf(Color.parseColor("#808000"))
            chipAll.chipBackgroundColor = ColorStateList.valueOf(Color.parseColor(selectedColor))
            recyclerProduct.adapter =
                MenuOrderAdapter(menuOriginals) { item -> handleClicked(item) }
        }

        searchEditText.addTextChangedListener { editable ->
            val keyword = editable.toString().lowercase()
            val result = menuOriginals.filter {
                it.name.lowercase().contains(keyword) ||
                        it.category.lowercase().contains(keyword)
            }
            recyclerProduct.adapter = MenuOrderAdapter(result) { item -> handleClicked(item) }
        }

        val orderTypeAdapterOption = ArrayAdapter(
            this@CreateOrderActivity,
            android.R.layout.simple_dropdown_item_1line,
            orderTypeOptions
        )
        optionOrderType.setAdapter(orderTypeAdapterOption)
        optionOrderType.setOnItemClickListener { _, _, position, _ ->
            val selected = orderTypeOptions[position].toString()
            selectedOrderType = selected
            if (position == 0) {
                optionTableNumberLayout.visibility = View.VISIBLE
                btnSubmit.setText("SAVE ORDER")
            } else {
                optionTableNumberLayout.visibility = View.GONE
                btnSubmit.setText("CHECKOUT NOW")
            }
        }

        optionTableNumber.setOnItemClickListener { _, _, position, _ ->
            var selected = tables[position]
            selectedTableNumber = selected.name
        }

        bottomNav.selectedItemId = R.id.nav_order_menu

        val rootView = findViewById<View>(android.R.id.content)
        rootView.viewTreeObserver.addOnPreDrawListener(object : ViewTreeObserver.OnPreDrawListener {
            override fun onPreDraw(): Boolean {
                rootView.viewTreeObserver.removeOnPreDrawListener(this)
                loadData(this@CreateOrderActivity)
                return true
            }
        })


        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
    }

    private fun loadData(context: Context) {
        val optionTableNumber = findViewById<AutoCompleteTextView>(R.id.optionTableNumber)
        val txtOrderNumber = findViewById<TextInputEditText>(R.id.txtOrderNumber)
        val txtCustomerName = findViewById<TextInputEditText>(R.id.txtCustomerName)
        val recyclerProduct = findViewById<RecyclerView>(R.id.recyclerProduct)
        val shimmerLoader = findViewById<ShimmerFrameLayout>(R.id.shimmerContent)
        val mainContent = findViewById<ScrollView>(R.id.mainContent)
        val request = AppHelper.getHttpRequest(context, "api/order/initial")

        recyclerProduct.layoutManager = LinearLayoutManager(context)
        shimmerLoader.visibility = View.VISIBLE
        shimmerLoader.startShimmer()
        mainContent.visibility = View.GONE

        AppHelper.apiCall<OrderInitResponse>(
            context, request, OrderInitResponse::class.java,
            onSuccess = { data ->
                val tableList = data.tables ?: emptyList()
                val menus = data.menus ?: emptyList()
                tables = tableList
                optionTableNumber.setAdapter(
                    ArrayAdapter(
                        this@CreateOrderActivity,
                        android.R.layout.simple_dropdown_item_1line,
                        tableList.map { it.name }
                    )
                )
                recyclerProduct.adapter = MenuOrderAdapter(menus) { item -> handleClicked(item) }
                menuOriginals = menus
                orderNumber = data.order?.order_number ?: ""
                txtOrderNumber.setText(orderNumber)
                txtCustomerName.setText(data.order?.customer_name ?: "")
                shimmerLoader.stopShimmer()
                shimmerLoader.visibility = View.GONE
                mainContent.visibility = View.VISIBLE
            },
            onError = { message ->
                shimmerLoader.stopShimmer()
                shimmerLoader.visibility = View.GONE
                mainContent.visibility = View.VISIBLE
                AppHelper.showToast(context, message, true)
            }
        )
    }

    private fun handleClicked(menu: ProductResponse) {
        val recyclerOrderDetail = findViewById<RecyclerView>(R.id.recyclerOrderDetail)
        val newCart = CartResponse(
            orderNumber,
            menu.image,
            menu.name,
            1,
            menu.price,
            menu.price
        )
        val checkMenu = cart.filter { it.menu_name == menu.name }
        if (checkMenu.isEmpty()) {
            val currentCart = cart
            currentCart.add(newCart)
        } else {
            val currentCart = cart
            val index = currentCart.indexOfFirst { it.menu_name == menu.name }
            if (index != -1) {
                val newQty = currentCart[index].qty.toInt() + 1
                val newTotal = currentCart[index].price.toDouble() * newQty
                currentCart[index].qty = newQty
                currentCart[index].total = newTotal
            }
            cart = currentCart
        }

        recyclerOrderDetail.adapter = MenuOrderHandleAdapter(
            items = cart,
            onAddItem = { item -> onAddItem(item) },
            onLessItem = { item -> onLessItem(item) },
            onRemoveItem = { item -> onRemoveItem(item) }
        )

        calculateAll()
    }

    private fun onAddItem(item: CartResponse) {
        try {
            val recyclerOrderDetail = findViewById<RecyclerView>(R.id.recyclerOrderDetail)
            val currentCart = cart
            val index = currentCart.indexOfFirst { it.menu_name == item.menu_name }
            if (index != -1) {
                val newQty = currentCart[index].qty.toInt() + 1
                val newTotal = currentCart[index].price.toDouble() * newQty
                currentCart[index].qty = newQty
                currentCart[index].total = newTotal
            }
            cart = currentCart
            recyclerOrderDetail.adapter = MenuOrderHandleAdapter(
                items = cart,
                onAddItem = { item -> onAddItem(item) },
                onLessItem = { item -> onLessItem(item) },
                onRemoveItem = { item -> onRemoveItem(item) }
            )
            calculateAll()
        } catch (e: Exception) {
            println("Error on AddItem : ${e.message}")
        }
    }

    private fun onLessItem(item: CartResponse) {
        try {
            val recyclerOrderDetail = findViewById<RecyclerView>(R.id.recyclerOrderDetail)
            val currentCart = cart
            val index =
                currentCart.indexOfFirst { it.menu_name == item.menu_name && it.qty.toInt() > 1 }
            if (index != -1) {
                val newQty = currentCart[index].qty.toInt() - 1
                val newTotal = currentCart[index].price.toDouble() * newQty
                currentCart[index].qty = newQty
                currentCart[index].total = newTotal
            }
            cart = currentCart
            recyclerOrderDetail.adapter = MenuOrderHandleAdapter(
                items = cart,
                onAddItem = { item -> onAddItem(item) },
                onLessItem = { item -> onLessItem(item) },
                onRemoveItem = { item -> onRemoveItem(item) }
            )
            calculateAll()
        } catch (e: Exception) {
            println("Error on onLessItem : ${e.message}")
        }
    }

    private fun onRemoveItem(item: CartResponse) {
        try {
            val recyclerOrderDetail = findViewById<RecyclerView>(R.id.recyclerOrderDetail)
            val currentCart = cart
            val index = currentCart.indexOfFirst { it.menu_name == item.menu_name }
            if (index != -1) {
                currentCart.removeAt(index)
            }
            cart = currentCart
            recyclerOrderDetail.adapter = MenuOrderHandleAdapter(
                items = cart,
                onAddItem = { item -> onAddItem(item) },
                onLessItem = { item -> onLessItem(item) },
                onRemoveItem = { item -> onRemoveItem(item) }
            )
            calculateAll()
        } catch (e: Exception) {
            println("Error on onRemoveItem : ${e.message}")
        }
    }

    private fun calculateAll() {
        var totalItem: Number = 0
        var totalAll: Number = 0
        val currentCart = cart
        val txtTotalPaidItem = findViewById<TextView>(R.id.txtTotalPaidItem)
        val txtTotalPayment = findViewById<TextView>(R.id.txtTotalPayment)
        val txtTotalItem = findViewById<TextView>(R.id.txtTotalItem)
        val btnSubmit = findViewById<TextView>(R.id.btnSubmit)

        currentCart.forEach {
            totalAll = totalAll.toDouble() + it.total.toDouble()
            totalItem = totalItem.toInt() + it.qty.toInt()
        }

        if (currentCart.isEmpty()) {
            btnSubmit.isEnabled = false
            txtTotalPaidItem.visibility = View.GONE
            txtTotalPayment.text = "0.00"
            txtTotalItem.text = totalItem.toString()
        } else {
            btnSubmit.isEnabled = true
            txtTotalPaidItem.text = "TOTAL PAID  \$ ${String.format("%.2f", totalAll.toDouble())}"
            txtTotalPayment.text = "${String.format("%.2f", totalAll.toDouble())}"
            txtTotalPaidItem.visibility = View.VISIBLE
            txtTotalItem.text = totalItem.toString()
        }

    }

    private fun showOnly(viewToShow: View) {
        val allViews = listOf(viewMenu, viewOrder, viewCheckOut)
        allViews.forEach { it.visibility = if (it == viewToShow) View.VISIBLE else View.GONE }
    }

    private fun showConfirmationDialog() {
        AlertDialog.Builder(this@CreateOrderActivity)
            .setTitle("Order Confirmation")
            .setMessage("Do you want to confirm this action ?")
            .setPositiveButton("Yes, Continue") { dialog, _ ->
                dialog.dismiss()
                onSubmit()
            }
            .setNegativeButton("No") { dialog, _ ->
                dialog.dismiss()
            }
            .show()
    }

    private fun onSubmit() {
        val context = this@CreateOrderActivity
        val isTakeAway = selectedOrderType == "Take Away"
        val orderType = selectedOrderType ?: return

        val dialog = AppHelper.progressDialog(context)

        // total paid comes from the cart itself (it used to be read from the
        // "total items" field, i.e. the number of pieces instead of the amount)
        val totalPaid = cart.sumOf { it.price.toDouble() * it.qty.toInt() }

        val formData = OrderRequest(
            checkout = if (isTakeAway) 1 else 0,
            order_number = findViewById<TextInputEditText>(R.id.txtOrderNumber).text.toString(),
            customer_name = findViewById<TextInputEditText>(R.id.txtCustomerName).text.toString().trim(),
            order_type = orderType,
            status = if (isTakeAway) 1 else 0,
            cart = cart.map { CartLineRequest.from(it) },
            table_number = if (isTakeAway) null else selectedTableNumber,
            total_paid = totalPaid
        )

        val request = AppHelper.postHttpRequest(context, "api/order/save", formData)

        AppHelper.apiCall<SuccessResponse>(
            context, request, SuccessResponse::class.java,
            onSuccess = { result ->
                dialog.dismiss()
                AppHelper.showToast(context, result.message, false)
                AppHelper.openMain(context, if (isTakeAway) "history" else "order")
            },
            onError = { message ->
                dialog.dismiss()
                AppHelper.showToast(context, message, true)
            }
        )
    }
}