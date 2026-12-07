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

const auth = require("../config/auth")
const sequelize = require('../config/sequelize')
const Order = require('../models/order.model')
const Cart = require('../models/cart.model')
const Table = require('../models/table.model')
const Menu = require('../models/menu.model')
const validate = require('validate.js');

// Old clients send Mongo-style decimals ({ "$numberDecimal": "3.5" }); accept those and plain numbers.
function toNumber(value) {
    if (value !== null && typeof value === 'object' && '$numberDecimal' in value) {
        return parseFloat(value['$numberDecimal'])
    }
    return parseFloat(value)
}

function isId(id) {
    return /^\d+$/.test(String(id))
}


async function pending(req, res) {
    let datas = await Order.findAll({ where: { status: 0 }, order: [['created_at', 'DESC'], ['id', 'DESC']] });
    res.status(200).send(datas);
    return;
}


async function items(req, res) {
    let tables = await Table.findAll({ where: { status: 1 }, order: [['id', 'ASC']] })
    let menus = await Menu.findAll({ where: { status: 1 }, order: [['rating', 'DESC'], ['id', 'ASC']] });
    res.status(200).send({ tables: tables, menus: menus });
    return;
}

// Data for the "create order" screen: free tables, active menu and a fresh order
// number / customer name (the Android client expects the same shape as /order/detail).
async function initial(req, res) {
    let tables = await Table.findAll({ where: { status: 1 }, order: [['id', 'ASC']] })
    let menus = await Menu.findAll({ where: { status: 1 }, order: [['rating', 'DESC'], ['id', 'ASC']] });
    const now = new Date()
    const pad = (n, len = 2) => String(n).padStart(len, '0')
    const stamp = `${now.getFullYear()}${pad(now.getMonth() + 1)}${pad(now.getDate())}`
    const orderNumber = `${stamp}${pad(now.getHours())}${pad(now.getMinutes())}${pad(now.getSeconds())}${Math.floor(100 + Math.random() * 900)}`

    res.status(200).send({
        tables: tables,
        menus: menus,
        cart: [],
        order: {
            order_number: orderNumber,
            customer_name: `Customer ${stamp}`,
            table_number: '',
            order_type: '',
            status: 0
        }
    });
    return;
}

async function save(req, res) {

    const rules = {
        customer_name: {
            presence: { message: "is required" },
            length: {
                minimum: 6,
                maximum: 50,
                tooShort: "needs to be at least %{count} characters long",
                tooLong: "needs to be at most %{count} characters long"
            }
        },
        order_type: {
            presence: { message: "is required" },
        }
    }

    const validationResult = validate(req.body, rules);

    if (validationResult) {
        res.status(400).json({ error: validationResult });
        return;
    }

    if (!['Dine In', 'Take Away'].includes(req.body.order_type)) {
        res.status(400).json({ error: "Order type must be Dine In or Take Away" });
        return;
    }

    if (req.body.order_type === 'Dine In' && !req.body.table_number) {
        res.status(400).json({ error: "Table number is required for Dine In orders" });
        return;
    }

    if (!req.body.cart || (Array.isArray(req.body.cart) && req.body.cart.length === 0)) {
        res.status(400).json({ error: "Cart is empty" });
        return;
    }

    if (!Array.isArray(req.body.cart) || req.body.cart.some((row) => !(parseInt(row.qty) > 0) || !Number.isFinite(toNumber(row.price)))) {
        res.status(400).json({ error: "Cart items need a valid name, qty and price" });
        return;
    }

    let user = await auth.authUser(req)

    if (!user) {
        res.status(401).json({ message: 'Invalid Token' });
        return;
    }

    let cartData = req.body.cart
    let order_number = req.body.order_number || `${new Date().getFullYear()}${new Date().getTime()}`
    let total_item = cartData.length
    let total_paid = toNumber(req.body.total_paid) || 0
    let tableNumber = req.body.table_number ? req.body.table_number : 'TAKE AWAY'
    let status = parseInt(req.body.status)
    if (!Number.isFinite(status)) {
        status = 0
    }

    // Everything below succeeds or fails together (the Mongo version had no such guarantee).
    const t = await sequelize.transaction();

    try {
        await Cart.destroy({ where: { order_number: order_number }, transaction: t })

        for (const row of cartData) {

            let menu = await Menu.findOne({ where: { name: row.name || row.menu_name || '' }, transaction: t })

            if (menu === null) {
                continue
            }

            let qty = parseInt(row.qty)
            let price = toNumber(row.price)
            let total = price * qty

            await Cart.create({
                order_number: order_number,
                menu_image: menu.image,
                menu_name: menu.name,
                qty: qty,
                price: price,
                total: total
            }, { transaction: t });

            if (req.body.checkout) {
                await menu.increment('rating', { by: qty, transaction: t })
            }
        }

        let orderCurrent = await Order.findOne({ where: { order_number: order_number }, transaction: t })

        if (orderCurrent === null) {
            await Order.create({
                order_number: order_number,
                table_number: tableNumber,
                order_type: req.body.order_type,
                customer_name: req.body.customer_name,
                cashier_name: user.name,
                total_item: total_item,
                total_paid: total_paid,
                status: status
            }, { transaction: t });
        } else {
            orderCurrent.table_number = tableNumber
            orderCurrent.order_type = req.body.order_type
            orderCurrent.customer_name = req.body.customer_name
            orderCurrent.cashier_name = user.name
            orderCurrent.total_item = total_item
            orderCurrent.total_paid = total_paid
            orderCurrent.status = status
            await orderCurrent.save({ transaction: t })
        }

        if (req.body.order_type === 'Dine In') {
            await Table.update(
                { status: status },
                { where: { name: req.body.table_number }, transaction: t }
            )
        }

        await t.commit()
    } catch (err) {
        await t.rollback()
        throw err
    }

    res.status(200).send({ message: req.body.checkout ? "Your order has been completed." : "Your order has been saved as draft." });
    return;
}



async function detail(req, res) {

    let id = req.params.id;
    let order = isId(id) ? await Order.findByPk(Number(id)) : null

    if (order === null) {
        res.status(400).json({ error: 'These order do not match our records.' });
        return;
    }

    let cart = await Cart.findAll({ where: { order_number: order.order_number }, order: [['id', 'ASC']] })
    let tables = await Table.findAll({ order: [['id', 'ASC']] })
    let additional = await Menu.findAll({ where: { status: 1 }, order: [['rating', 'DESC'], ['id', 'ASC']] })

    let payload = {
        order: order,
        cart: cart,
        tables: tables,
        menus: additional,
        additional: additional
    }

    res.status(200).send(payload);
    return;
}

async function dineIn(req, res) {

    let id = req.params.id;
    // The open (status 0) order of the table. Finished orders of the same table
    // (status 1) used to be returned too, which made checkout load an old bill.
    let order = await Order.findOne({ where: { table_number: id, status: 0 }, order: [['id', 'DESC']] })

    if (order === null) {
        res.status(400).json({ error: 'These order do not match our records.' });
        return;
    }

    let carts = await Cart.findAll({ where: { order_number: order.order_number }, order: [['id', 'ASC']] })
    let menus = await Menu.findAll()
    let obj = []

    carts.forEach((c) => {
        let mn = menus.find((m) => m.name === c.menu_name)
        if (mn) {
            obj.push({
                // the app identifies cart lines by menu id
                _id: mn.id,
                id: mn.id,
                image: mn.image,
                name: mn.name,
                price: mn.price,
                category: mn.category,
                rating: mn.rating,
                qty: c.qty,
                total: c.total
            })
        }
    })

    res.status(200).send({ order: order, cart: obj });
    return;
}

module.exports = {
    pending,
    save,
    detail,
    items,
    initial,
    dineIn
}
