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

package com.frontend.app.requests

import com.frontend.app.response.CartResponse

/**
 * One cart line as the API wants it. The backend looks the menu up by `name`;
 * sending the whole CartResponse (menu_name, menu_image, ...) made every line
 * unknown, so no item was saved.
 */
data class CartLineRequest(
    val name: String,
    val qty: Int,
    val price: Double,
    val total: Double,
) {
    companion object {
        fun from(item: CartResponse) = CartLineRequest(
            name = item.menu_name,
            qty = item.qty.toInt(),
            price = item.price.toDouble(),
            total = item.price.toDouble() * item.qty.toInt(),
        )
    }
}

data class OrderRequest (
    val checkout: Number,
    val order_number: String,
    val customer_name: String,
    val order_type: String,
    val status: Number,
    val cart: List<CartLineRequest>,
    // null for Take Away: the API then stores "TAKE AWAY"
    val table_number: String?,
    val total_paid: Number,
)
