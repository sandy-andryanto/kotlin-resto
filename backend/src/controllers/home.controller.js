/**
 * This file is part of the Sandy Andryanto Resto Application.
 *
 * @author     Sandy Andryanto <sandy.andryanto.official@gmail.com>
 * @copyright  2025
 *
 * For the full copyright and license information,
 * please view the LICENSE.md file that was distributed
 * with this source code.
 */

const Table = require('../models/table.model')
const Order = require('../models/order.model')
const Menu = require('../models/menu.model')

async function summary(req, res) {

    let total_sales = (await Order.sum('total_paid', { where: { status: 1 } })) || 0

    let total_orders = await Order.count({ where: { status : 1 } })
    let total_dine_in = await Order.count({ where: { status : 1, order_type: "Dine In" } })
    let total_take_away = await Order.count({ where: { status : 1, order_type: "Take Away" } })
    let tables = await Table.findAll({ order: [['id', 'ASC']] })
    let products = await Menu.findAll({ order: [['rating', 'DESC'], ['id', 'ASC']] });

    let payload = {
        total_sales: total_sales,
        total_orders: total_orders,
        total_dine_in: total_dine_in,
        total_take_away: total_take_away,
        tables: tables,
        products: products
    }

    res.status(200).send(payload);
    return;
}

async function table(req, res) {
    let payload = await Table.findAll({ order: [['id', 'ASC']] })
    res.status(200).send(payload);
    return;
}

module.exports = {
    summary,
    table
}