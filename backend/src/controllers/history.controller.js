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

const { Op } = require('sequelize')
const Order = require('../models/order.model')
const Cart = require('../models/cart.model')

// Case-insensitive "contains" match; escape LIKE wildcards typed by the user.
function contains(keyword) {
    return { [Op.iLike]: `%${String(keyword).replace(/[\\%_]/g, '\\$&')}%` }
}

async function list(req, res) {

    let page = Math.max(parseInt(req.query.page) || 1, 1);
    let limit = Math.min(Math.max(parseInt(req.query.limit) || 10, 1), 100);
    let offset = ((page-1)*limit)

    let filter = {
        status : 1
    }

    if(req.query.search){
        let keyword = req.query.search
        filter = {
            [Op.and]: [
                { status: 1 },
                {
                    [Op.or]: [
                        { order_number: contains(keyword) },
                        { table_number: contains(keyword) },
                        { order_type: contains(keyword) },
                        { customer_name: contains(keyword) },
                        { cashier_name: contains(keyword) }
                    ]
                }
            ]
        }
    }

    let orders = await Order.findAll({ where: filter, limit: limit, offset: offset, order: [['created_at', 'DESC'], ['id', 'DESC']] });
    res.status(200).send(orders);
    return;
}

async function detail(req, res) {

    let id = req.params.id;
    let order = /^\d+$/.test(id) ? await Order.findByPk(Number(id)) : null
  
    if(order === null){
        res.status(400).json({ error: 'These order do not match our records.' });
        return;
    }

    let cart  = await Cart.findAll({ where: { order_number: order.order_number } })

    let payload = {
        order: order,
        cart: cart
    }

    res.status(200).send(payload);
    return;
}

module.exports = {
    list,
    detail
}