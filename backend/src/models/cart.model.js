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

const { DataTypes } = require('sequelize');
const sequelize = require('../config/sequelize');
const { withLegacyId, decimalField, notEmpty } = require('./base');

// Cart rows belong to an order through the order_number string (same as before).
const Cart = sequelize.define('Cart', {
    order_number: { type: DataTypes.STRING, allowNull: false, validate: notEmpty },
    menu_image: { type: DataTypes.STRING, allowNull: true },
    menu_name: { type: DataTypes.STRING, allowNull: false, validate: notEmpty },
    qty: { type: DataTypes.INTEGER, allowNull: false, defaultValue: 0 },
    price: decimalField(DataTypes, 'price', 10, 2),
    total: decimalField(DataTypes, 'total', 12, 2),
    status: { type: DataTypes.INTEGER, allowNull: false, defaultValue: 1 }
}, {
    tableName: 'carts',
    indexes: [{ fields: ['order_number'] }]
});

module.exports = withLegacyId(Cart);
